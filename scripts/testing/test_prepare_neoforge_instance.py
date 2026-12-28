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


def make_instance(root: Path, *, minecraft: str = "1.21.1", neoforge: str = "21.1.268") -> Path:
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
    (config / "aicraft-server.toml").write_text(
        "#Legacy requests are opt-in only.\n"
        "ideaRequestsPerCooldown = -1\n"
        "craftsPerCooldown = -1\n"
        'cooldown = "24h"\n',
        encoding="utf-8",
    )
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

        report = stage_instance(self.instance, self.server, self.build_jar)

        self.assertEqual("21.1.268", report["neoforge_version"])
        self.assertTrue(report["source_world_unchanged"])
        self.assertTrue(report["disposable_world_matches_source"])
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
        self.assertTrue((self.instance / "minecraft" / "saves" / "testing" / "session.lock").exists())
        self.assertTrue((self.server / "config" / "neoforge-server.toml").is_file())
        self.assertFalse((self.server / "config" / "aicraft-server.toml").exists())
        self.assertTrue(report["aicraft_server_config_regenerated_from_mod_spec"])
        self.assertTrue(report["source_aicraft_server_config_unchanged"])
        self.assertTrue(report["source_default_aicraft_server_config_unchanged"])
        self.assertEqual(
            "ideaRequestsPerCooldown = -1\ncraftsPerCooldown = -1\ncooldown = \"24h\"\n",
            "\n".join(
                line for line in
                (self.instance / "minecraft" / "config" / "aicraft-server.toml")
                .read_text(encoding="utf-8").splitlines()
                if not line.startswith("#")
            ) + "\n",
        )
        self.assertIn("online-mode=true", (self.server / "server.properties").read_text())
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

    def test_rejects_enabled_legacy_craft_limit(self) -> None:
        config = self.instance / "minecraft" / "config" / "aicraft-server.toml"
        config.write_text(
            "ideaRequestsPerCooldown = -1\n"
            "craftsPerCooldown = 5\n"
            'cooldown = "24h"\n',
            encoding="utf-8",
        )
        with self.assertRaisesRegex(InstanceError, "craftsPerCooldown"):
            stage_instance(self.instance, self.server, self.build_jar)

    def test_rejects_missing_test_world(self) -> None:
        (self.instance / "minecraft" / "saves" / "testing" / "level.dat").unlink()
        with self.assertRaisesRegex(InstanceError, "test world is missing"):
            stage_instance(self.instance, self.server, self.build_jar)


if __name__ == "__main__":
    unittest.main(verbosity=2)
