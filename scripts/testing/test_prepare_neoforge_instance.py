from __future__ import annotations

import json
import tempfile
import unittest
import zipfile
from pathlib import Path

from prepare_neoforge_instance import InstanceError, read_instance_versions, stage_instance


def write_mod_jar(path: Path, mod_id: str) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(path, "w") as archive:
        archive.writestr(
            "META-INF/neoforge.mods.toml",
            f'[[mods]]\nmodId="{mod_id}"\nversion="1.0"\n',
        )


def write_aicraft_config(path: Path, *, idea_limit: int = -1, craft_limit: int = -1) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(
        "# Test fixture\n"
        f"ideaRequestsPerCooldown = {idea_limit}\n"
        f"craftsPerCooldown = {craft_limit}\n"
        'cooldown = "24h"\n',
        encoding="utf-8",
    )


def make_instance(
    root: Path,
    *,
    minecraft: str = "1.21.1",
    neoforge: str = "21.1.268",
) -> Path:
    root.mkdir(parents=True, exist_ok=True)
    (root / "mmc-pack.json").write_text(
        json.dumps(
            {
                "components": [
                    {"uid": "net.minecraft", "version": minecraft},
                    {"uid": "net.neoforged", "version": neoforge},
                ]
            }
        ),
        encoding="utf-8",
    )
    world = root / "minecraft" / "saves" / "testing"
    world.mkdir(parents=True)
    (world / "level.dat").write_bytes(b"owner-world-level-data")
    (world / "session.lock").write_text("source lock remains", encoding="utf-8")
    config = root / "minecraft" / "config"
    config.mkdir(parents=True)
    (config / "neoforge-server.toml").write_text("test-config=true\n", encoding="utf-8")
    write_aicraft_config(config / "aicraft-server.toml")
    defaultconfigs = root / "minecraft" / "defaultconfigs"
    write_aicraft_config(defaultconfigs / "aicraft-server.toml")
    return root


class NeoForgeInstanceStagingTests(unittest.TestCase):
    def setUp(self) -> None:
        self.temp = tempfile.TemporaryDirectory()
        self.root = Path(self.temp.name)
        self.instance = make_instance(self.root / "1.21.1 NeoForge")
        self.server = self.root / "isolated-server"
        self.build_jar = self.root / "build" / "aicraft-2.0.0.jar"
        write_mod_jar(self.build_jar, "aicraft")

    def tearDown(self) -> None:
        self.temp.cleanup()

    def test_reads_versions_from_launcher_manifest(self) -> None:
        self.assertEqual(
            ("1.21.1", "21.1.268"),
            read_instance_versions(self.instance),
        )

    def test_rejects_wrong_minecraft_version(self) -> None:
        wrong = make_instance(self.root / "wrong-instance", minecraft="1.20.1")
        with self.assertRaisesRegex(InstanceError, "Expected Minecraft 1.21.1"):
            read_instance_versions(wrong)

    def test_stages_world_config_and_only_fresh_aicraft_jar(self) -> None:
        mods = self.instance / "minecraft" / "mods"
        write_mod_jar(mods / "aicraft-clean-room-test.jar", "aicraft")
        write_mod_jar(mods / "fixture-not-allowlisted.jar", "fixture_only")

        source_world = self.instance / "minecraft" / "saves" / "testing"
        source_config = self.instance / "minecraft" / "config" / "aicraft-server.toml"
        source_default = self.instance / "minecraft" / "defaultconfigs" / "aicraft-server.toml"
        world_hash_before = source_world.joinpath("level.dat").read_bytes()
        config_before = source_config.read_bytes()
        default_before = source_default.read_bytes()

        report = stage_instance(self.instance, self.server, self.build_jar)

        self.assertEqual("21.1.268", report["neoforge_version"])
        self.assertTrue(report["source_world_unchanged"])
        self.assertTrue(report["disposable_world_matches_source"])
        self.assertTrue(report["aicraft_server_config_regenerated_from_mod_spec"])
        self.assertTrue(report["source_aicraft_server_config_unchanged"])
        self.assertTrue(report["source_default_aicraft_server_config_unchanged"])
        self.assertEqual(1, report["source_aicraft_jar_count_replaced"])
        self.assertEqual(["fixture-not-allowlisted.jar"], report["non_aicraft_mod_jars_not_loaded"])
        self.assertEqual(
            ["aicraft-2.0.0.jar"],
            sorted(path.name for path in (self.server / "mods").glob("*.jar")),
        )
        self.assertEqual(
            b"owner-world-level-data",
            (self.server / "testing" / "level.dat").read_bytes(),
        )
        self.assertFalse((self.server / "testing" / "session.lock").exists())
        self.assertTrue((source_world / "session.lock").exists())
        self.assertTrue((self.server / "config" / "neoforge-server.toml").is_file())
        self.assertFalse((self.server / "config" / "aicraft-server.toml").exists())
        self.assertFalse((self.server / "defaultconfigs" / "aicraft-server.toml").exists())
        self.assertEqual(world_hash_before, (source_world / "level.dat").read_bytes())
        self.assertEqual(config_before, source_config.read_bytes())
        self.assertEqual(default_before, source_default.read_bytes())
        props = (self.server / "server.properties").read_text(encoding="utf-8")
        self.assertIn("online-mode=false", props)
        self.assertIn("server-ip=127.0.0.1", props)
        self.assertTrue((self.server / "aicraft-instance-stage-report.json").is_file())

    def test_rejects_output_inside_original_instance(self) -> None:
        with self.assertRaisesRegex(InstanceError, "outside the supplied source instance"):
            stage_instance(
                self.instance,
                self.instance / "run" / "server",
                self.build_jar,
            )

    def test_rejects_invalid_built_jar(self) -> None:
        invalid = self.root / "build" / "wrong-mod.jar"
        write_mod_jar(invalid, "other_mod")
        with self.assertRaisesRegex(InstanceError, "does not declare"):
            stage_instance(self.instance, self.server, invalid)

    def test_rejects_missing_test_world(self) -> None:
        (self.instance / "minecraft" / "saves" / "testing" / "level.dat").unlink()
        with self.assertRaisesRegex(InstanceError, "test world is missing"):
            stage_instance(self.instance, self.server, self.build_jar)

    def test_rejects_enabled_legacy_craft_limit(self) -> None:
        config = self.instance / "minecraft" / "config" / "aicraft-server.toml"
        write_aicraft_config(config, craft_limit=5)
        with self.assertRaisesRegex(InstanceError, "craftsPerCooldown"):
            stage_instance(self.instance, self.server, self.build_jar)

    def test_rejects_enabled_legacy_idea_limit(self) -> None:
        config = self.instance / "minecraft" / "config" / "aicraft-server.toml"
        write_aicraft_config(config, idea_limit=50)
        with self.assertRaisesRegex(InstanceError, "ideaRequestsPerCooldown"):
            stage_instance(self.instance, self.server, self.build_jar)


if __name__ == "__main__":
    unittest.main(verbosity=2)
