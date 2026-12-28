#!/usr/bin/env python3
"""Stage the supplied MultiMC/Prism instance into a disposable NeoForge server.

The source instance is read-only: only a copied world/config and the freshly
built AICraft JAR are placed in the generated server directory.
"""
from __future__ import annotations

import argparse
import hashlib
import json
import re
import shutil
import sys
import zipfile
from pathlib import Path
from typing import Any

EXPECTED_MINECRAFT = "1.21.1"
AICRAFT_MOD_ID = "aicraft"
MOD_METADATA_FILES = (
    "META-INF/neoforge.mods.toml",
    "META-INF/mods.toml",
)
MOD_ID_PATTERN = re.compile(
    r"""(?m)^\s*modId\s*=\s*["']([^"']+)["']\s*(?:#.*)?$"""
)


class InstanceError(RuntimeError):
    """Raised when the supplied instance cannot be staged safely."""


def sha256_file(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def validate_unlimited_aicraft_server_config(path: Path) -> None:
    """Require the owner instance's legacy quotas to remain explicitly disabled."""
    if not path.is_file():
        raise InstanceError(f"Missing supplied AICraft server config: {path}")

    content = path.read_text(encoding="utf-8")
    required = {
        "ideaRequestsPerCooldown": r'(?m)^\s*ideaRequestsPerCooldown\s*=\s*-1\s*(?:#.*)?    pack_file = instance_root / "mmc-pack.json"
    if not pack_file.is_file():
        raise InstanceError(f"Missing launcher manifest: {pack_file}")

    try:
        pack = json.loads(pack_file.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError) as exc:
        raise InstanceError(f"Cannot read launcher manifest: {exc}") from exc

    versions: dict[str, set[str]] = {
        "net.minecraft": set(),
        "net.neoforged": set(),
    }
    for component in pack.get("components", []):
        uid = component.get("uid")
        if uid in versions:
            version = component.get("version")
            if isinstance(version, str) and version.strip():
                versions[uid].add(version.strip())

    minecraft_versions = versions["net.minecraft"]
    neoforge_versions = versions["net.neoforged"]
    if len(minecraft_versions) != 1 or len(neoforge_versions) != 1:
        raise InstanceError(
            "mmc-pack.json must define exactly one Minecraft and one NeoForge version."
        )

    minecraft_version = next(iter(minecraft_versions))
    neoforge_version = next(iter(neoforge_versions))
    if minecraft_version != EXPECTED_MINECRAFT:
        raise InstanceError(
            f"Expected Minecraft {EXPECTED_MINECRAFT}, found {minecraft_version}."
        )
    return minecraft_version, neoforge_version


def jar_mod_ids(jar_path: Path) -> set[str]:
    """Read declared mod IDs without loading or executing a mod."""
    try:
        with zipfile.ZipFile(jar_path) as archive:
            for metadata_path in MOD_METADATA_FILES:
                try:
                    metadata = archive.read(metadata_path).decode("utf-8")
                except KeyError:
                    continue
                return set(MOD_ID_PATTERN.findall(metadata))
    except (OSError, zipfile.BadZipFile) as exc:
        raise InstanceError(f"Invalid mod archive {jar_path.name}: {exc}") from exc
    return set()


def _copy_directory(source: Path, destination: Path) -> bool:
    if not source.is_dir():
        return False
    shutil.copytree(source, destination, dirs_exist_ok=True)
    return True


def stage_instance(
    instance_root: Path,
    server_root: Path,
    built_aicraft_jar: Path,
    *,
    port: int = 25565,
) -> dict[str, Any]:
    instance_root = instance_root.resolve()
    server_root = server_root.resolve()
    built_aicraft_jar = built_aicraft_jar.resolve()

    if server_root == instance_root or instance_root in server_root.parents:
        raise InstanceError("Server output must be outside the supplied source instance.")
    if not 1024 <= port <= 65535:
        raise InstanceError("Server port must be between 1024 and 65535.")

    minecraft_version, neoforge_version = read_instance_versions(instance_root)
    minecraft_root = instance_root / "minecraft"
    world_source = minecraft_root / "saves" / "testing"
    level_dat = world_source / "level.dat"
    mods_source = minecraft_root / "mods"

    if not level_dat.is_file():
        raise InstanceError(f"Supplied test world is missing {level_dat}.")
    if not built_aicraft_jar.is_file():
        raise InstanceError(f"Built AICraft JAR is missing: {built_aicraft_jar}")
    built_mod_ids = jar_mod_ids(built_aicraft_jar)
    if AICRAFT_MOD_ID not in built_mod_ids:
        raise InstanceError(
            f"Built JAR does not declare the required mod ID '{AICRAFT_MOD_ID}'."
        )

    server_root.mkdir(parents=True, exist_ok=True)
    source_level_hash_before = sha256_file(level_dat)
    world_destination = server_root / "testing"
    if world_destination.exists():
        shutil.rmtree(world_destination)
    shutil.copytree(
        world_source,
        world_destination,
        ignore=shutil.ignore_patterns("session.lock"),
    )

    source_config_dir = minecraft_root / "config"
    source_aicraft_config = source_config_dir / "aicraft-server.toml"
    validate_unlimited_aicraft_server_config(source_aicraft_config)
    source_aicraft_config_hash_before = sha256_file(source_aicraft_config)

    source_defaultconfigs_dir = minecraft_root / "defaultconfigs"
    source_default_aicraft_config = source_defaultconfigs_dir / "aicraft-server.toml"
    source_default_aicraft_config_hash_before = (
        sha256_file(source_default_aicraft_config)
        if source_default_aicraft_config.is_file() else None
    )
    if source_default_aicraft_config.is_file():
        validate_unlimited_aicraft_server_config(source_default_aicraft_config)

    copied_config = _copy_directory(source_config_dir, server_root / "config")
    copied_defaultconfigs = _copy_directory(
        source_defaultconfigs_dir, server_root / "defaultconfigs"
    )

    # Do not feed a potentially stale owner TOML into a new ModConfigSpec.
    # Preserve and hash-check the owner files; remove only their disposable copies.
    staged_aicraft_config = server_root / "config" / "aicraft-server.toml"
    if staged_aicraft_config.exists():
        staged_aicraft_config.unlink()
    staged_default_aicraft_config = server_root / "defaultconfigs" / "aicraft-server.toml"
    if staged_default_aicraft_config.exists():
        staged_default_aicraft_config.unlink()
    aicraft_server_config_regenerated_from_mod_spec = True

    # This project test lane deliberately loads the generated AICraft build only.
    # Other JARs are counted and reported, never silently presented as tested.
    source_jars = sorted(mods_source.glob("*.jar")) if mods_source.is_dir() else []
    source_aicraft_jars = [
        jar for jar in source_jars if AICRAFT_MOD_ID in jar_mod_ids(jar)
    ]
    skipped_non_aicraft_jars = [
        jar.name for jar in source_jars if AICRAFT_MOD_ID not in jar_mod_ids(jar)
    ]

    mods_destination = server_root / "mods"
    mods_destination.mkdir(parents=True, exist_ok=True)
    for existing in mods_destination.glob("*.jar"):
        existing.unlink()
    destination_jar = mods_destination / "aicraft-2.0.0.jar"
    shutil.copy2(built_aicraft_jar, destination_jar)

    (server_root / "eula.txt").write_text("eula=true\n", encoding="utf-8")
    properties = (
        "level-name=testing\n"
        "server-ip=127.0.0.1\n"
        f"server-port={port}\n"
        "online-mode=true\n"
        "gamemode=creative\n"
        "force-gamemode=true\n"
        "difficulty=peaceful\n"
        "spawn-protection=0\n"
        "view-distance=5\n"
        "simulation-distance=5\n"
        "enable-command-block=true\n"
        "motd=AI Crafting Lab isolated NeoForge test\n"
    )
    (server_root / "server.properties").write_text(properties, encoding="utf-8")

    source_level_hash_after = sha256_file(level_dat)
    copied_level_hash = sha256_file(world_destination / "level.dat")
    source_aicraft_config_hash_after = sha256_file(source_aicraft_config)
    source_default_aicraft_config_hash_after = (
        sha256_file(source_default_aicraft_config)
        if source_default_aicraft_config.is_file() else None
    )
    if source_level_hash_before != source_level_hash_after:
        raise InstanceError("Source world changed while staging; refusing acceptance.")
    if source_level_hash_before != copied_level_hash:
        raise InstanceError("Disposable world copy does not match the supplied world.")
    if source_aicraft_config_hash_before != source_aicraft_config_hash_after:
        raise InstanceError("Source AICraft server config changed while staging.")
    if source_default_aicraft_config_hash_before != source_default_aicraft_config_hash_after:
        raise InstanceError("Source default AICraft server config changed while staging.")
    if staged_aicraft_config.exists() or staged_default_aicraft_config.exists():
        raise InstanceError("Stale AICraft server config remained in the disposable staging area.")

    report: dict[str, Any] = {
        "minecraft_version": minecraft_version,
        "neoforge_version": neoforge_version,
        "source_instance": str(instance_root),
        "source_world": str(world_source),
        "disposable_server_world": str(world_destination),
        "source_world_level_dat_sha256": source_level_hash_before,
        "source_world_unchanged": True,
        "disposable_world_matches_source": True,
        "copied_config": copied_config,
        "copied_defaultconfigs": copied_defaultconfigs,
        "aicraft_server_config_regenerated_from_mod_spec": aicraft_server_config_regenerated_from_mod_spec,
        "source_aicraft_server_config_sha256": source_aicraft_config_hash_before,
        "source_aicraft_server_config_unchanged": True,
        "source_default_aicraft_server_config_unchanged": (
            source_default_aicraft_config_hash_before == source_default_aicraft_config_hash_after
        ),
        "source_mod_jar_count": len(source_jars),
        "source_aicraft_jar_count_replaced": len(source_aicraft_jars),
        "non_aicraft_mod_jars_not_loaded": skipped_non_aicraft_jars,
        "loaded_mods": [destination_jar.name],
        "server_port": port,
        "online_mode": True,
    }
    (server_root / "aicraft-instance-stage-report.json").write_text(
        json.dumps(report, indent=2, sort_keys=True) + "\n",
        encoding="utf-8",
    )
    return report


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--instance-root", type=Path, required=True)
    parser.add_argument("--server-root", type=Path, required=True)
    parser.add_argument("--aicraft-jar", type=Path, required=True)
    parser.add_argument("--port", type=int, default=25565)
    args = parser.parse_args(argv)

    try:
        report = stage_instance(
            args.instance_root,
            args.server_root,
            args.aicraft_jar,
            port=args.port,
        )
    except InstanceError as exc:
        print(f"[NEOFORGE_INSTANCE] FAIL: {exc}", file=sys.stderr)
        return 2

    print("[NEOFORGE_INSTANCE] STAGE_PASS")
    print(f"[NEOFORGE_INSTANCE] Minecraft={report['minecraft_version']}")
    print(f"[NEOFORGE_INSTANCE] NeoForge={report['neoforge_version']}")
    print(f"[NEOFORGE_INSTANCE] Source JARs={report['source_mod_jar_count']}")
    print(
        "[NEOFORGE_INSTANCE] Replaced source AICraft JARs="
        f"{report['source_aicraft_jar_count_replaced']}"
    )
    print(
        "[NEOFORGE_INSTANCE] Non-AICraft JARs not loaded="
        f"{len(report['non_aicraft_mod_jars_not_loaded'])}"
    )
    print("[NEOFORGE_INSTANCE] Source world unchanged; disposable copy verified")
    print(f"[NEOFORGE_INSTANCE] Report={args.server_root / 'aicraft-instance-stage-report.json'}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
,
        "craftsPerCooldown": r'(?m)^\s*craftsPerCooldown\s*=\s*-1\s*(?:#.*)?    pack_file = instance_root / "mmc-pack.json"
    if not pack_file.is_file():
        raise InstanceError(f"Missing launcher manifest: {pack_file}")

    try:
        pack = json.loads(pack_file.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError) as exc:
        raise InstanceError(f"Cannot read launcher manifest: {exc}") from exc

    versions: dict[str, set[str]] = {
        "net.minecraft": set(),
        "net.neoforged": set(),
    }
    for component in pack.get("components", []):
        uid = component.get("uid")
        if uid in versions:
            version = component.get("version")
            if isinstance(version, str) and version.strip():
                versions[uid].add(version.strip())

    minecraft_versions = versions["net.minecraft"]
    neoforge_versions = versions["net.neoforged"]
    if len(minecraft_versions) != 1 or len(neoforge_versions) != 1:
        raise InstanceError(
            "mmc-pack.json must define exactly one Minecraft and one NeoForge version."
        )

    minecraft_version = next(iter(minecraft_versions))
    neoforge_version = next(iter(neoforge_versions))
    if minecraft_version != EXPECTED_MINECRAFT:
        raise InstanceError(
            f"Expected Minecraft {EXPECTED_MINECRAFT}, found {minecraft_version}."
        )
    return minecraft_version, neoforge_version


def jar_mod_ids(jar_path: Path) -> set[str]:
    """Read declared mod IDs without loading or executing a mod."""
    try:
        with zipfile.ZipFile(jar_path) as archive:
            for metadata_path in MOD_METADATA_FILES:
                try:
                    metadata = archive.read(metadata_path).decode("utf-8")
                except KeyError:
                    continue
                return set(MOD_ID_PATTERN.findall(metadata))
    except (OSError, zipfile.BadZipFile) as exc:
        raise InstanceError(f"Invalid mod archive {jar_path.name}: {exc}") from exc
    return set()


def _copy_directory(source: Path, destination: Path) -> bool:
    if not source.is_dir():
        return False
    shutil.copytree(source, destination, dirs_exist_ok=True)
    return True


def stage_instance(
    instance_root: Path,
    server_root: Path,
    built_aicraft_jar: Path,
    *,
    port: int = 25565,
) -> dict[str, Any]:
    instance_root = instance_root.resolve()
    server_root = server_root.resolve()
    built_aicraft_jar = built_aicraft_jar.resolve()

    if server_root == instance_root or instance_root in server_root.parents:
        raise InstanceError("Server output must be outside the supplied source instance.")
    if not 1024 <= port <= 65535:
        raise InstanceError("Server port must be between 1024 and 65535.")

    minecraft_version, neoforge_version = read_instance_versions(instance_root)
    minecraft_root = instance_root / "minecraft"
    world_source = minecraft_root / "saves" / "testing"
    level_dat = world_source / "level.dat"
    mods_source = minecraft_root / "mods"

    if not level_dat.is_file():
        raise InstanceError(f"Supplied test world is missing {level_dat}.")
    if not built_aicraft_jar.is_file():
        raise InstanceError(f"Built AICraft JAR is missing: {built_aicraft_jar}")
    built_mod_ids = jar_mod_ids(built_aicraft_jar)
    if AICRAFT_MOD_ID not in built_mod_ids:
        raise InstanceError(
            f"Built JAR does not declare the required mod ID '{AICRAFT_MOD_ID}'."
        )

    server_root.mkdir(parents=True, exist_ok=True)
    source_level_hash_before = sha256_file(level_dat)
    world_destination = server_root / "testing"
    if world_destination.exists():
        shutil.rmtree(world_destination)
    shutil.copytree(
        world_source,
        world_destination,
        ignore=shutil.ignore_patterns("session.lock"),
    )

    copied_config = _copy_directory(minecraft_root / "config", server_root / "config")
    copied_defaultconfigs = _copy_directory(
        minecraft_root / "defaultconfigs", server_root / "defaultconfigs"
    )

    # This project test lane deliberately loads the generated AICraft build only.
    # Other JARs are counted and reported, never silently presented as tested.
    source_jars = sorted(mods_source.glob("*.jar")) if mods_source.is_dir() else []
    source_aicraft_jars = [
        jar for jar in source_jars if AICRAFT_MOD_ID in jar_mod_ids(jar)
    ]
    skipped_non_aicraft_jars = [
        jar.name for jar in source_jars if AICRAFT_MOD_ID not in jar_mod_ids(jar)
    ]

    mods_destination = server_root / "mods"
    mods_destination.mkdir(parents=True, exist_ok=True)
    for existing in mods_destination.glob("*.jar"):
        existing.unlink()
    destination_jar = mods_destination / "aicraft-2.0.0.jar"
    shutil.copy2(built_aicraft_jar, destination_jar)

    (server_root / "eula.txt").write_text("eula=true\n", encoding="utf-8")
    properties = (
        "level-name=testing\n"
        "server-ip=127.0.0.1\n"
        f"server-port={port}\n"
        "online-mode=true\n"
        "gamemode=creative\n"
        "force-gamemode=true\n"
        "difficulty=peaceful\n"
        "spawn-protection=0\n"
        "view-distance=5\n"
        "simulation-distance=5\n"
        "enable-command-block=true\n"
        "motd=AI Crafting Lab isolated NeoForge test\n"
    )
    (server_root / "server.properties").write_text(properties, encoding="utf-8")

    source_level_hash_after = sha256_file(level_dat)
    copied_level_hash = sha256_file(world_destination / "level.dat")
    if source_level_hash_before != source_level_hash_after:
        raise InstanceError("Source world changed while staging; refusing acceptance.")
    if source_level_hash_before != copied_level_hash:
        raise InstanceError("Disposable world copy does not match the supplied world.")

    report: dict[str, Any] = {
        "minecraft_version": minecraft_version,
        "neoforge_version": neoforge_version,
        "source_instance": str(instance_root),
        "source_world": str(world_source),
        "disposable_server_world": str(world_destination),
        "source_world_level_dat_sha256": source_level_hash_before,
        "source_world_unchanged": True,
        "disposable_world_matches_source": True,
        "copied_config": copied_config,
        "copied_defaultconfigs": copied_defaultconfigs,
        "source_mod_jar_count": len(source_jars),
        "source_aicraft_jar_count_replaced": len(source_aicraft_jars),
        "non_aicraft_mod_jars_not_loaded": skipped_non_aicraft_jars,
        "loaded_mods": [destination_jar.name],
        "server_port": port,
        "online_mode": True,
    }
    (server_root / "aicraft-instance-stage-report.json").write_text(
        json.dumps(report, indent=2, sort_keys=True) + "\n",
        encoding="utf-8",
    )
    return report


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--instance-root", type=Path, required=True)
    parser.add_argument("--server-root", type=Path, required=True)
    parser.add_argument("--aicraft-jar", type=Path, required=True)
    parser.add_argument("--port", type=int, default=25565)
    args = parser.parse_args(argv)

    try:
        report = stage_instance(
            args.instance_root,
            args.server_root,
            args.aicraft_jar,
            port=args.port,
        )
    except InstanceError as exc:
        print(f"[NEOFORGE_INSTANCE] FAIL: {exc}", file=sys.stderr)
        return 2

    print("[NEOFORGE_INSTANCE] STAGE_PASS")
    print(f"[NEOFORGE_INSTANCE] Minecraft={report['minecraft_version']}")
    print(f"[NEOFORGE_INSTANCE] NeoForge={report['neoforge_version']}")
    print(f"[NEOFORGE_INSTANCE] Source JARs={report['source_mod_jar_count']}")
    print(
        "[NEOFORGE_INSTANCE] Replaced source AICraft JARs="
        f"{report['source_aicraft_jar_count_replaced']}"
    )
    print(
        "[NEOFORGE_INSTANCE] Non-AICraft JARs not loaded="
        f"{len(report['non_aicraft_mod_jars_not_loaded'])}"
    )
    print("[NEOFORGE_INSTANCE] Source world unchanged; disposable copy verified")
    print(f"[NEOFORGE_INSTANCE] Report={args.server_root / 'aicraft-instance-stage-report.json'}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
,
        "cooldown": r'(?m)^\s*cooldown\s*=\s*"24h"\s*(?:#.*)?    pack_file = instance_root / "mmc-pack.json"
    if not pack_file.is_file():
        raise InstanceError(f"Missing launcher manifest: {pack_file}")

    try:
        pack = json.loads(pack_file.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError) as exc:
        raise InstanceError(f"Cannot read launcher manifest: {exc}") from exc

    versions: dict[str, set[str]] = {
        "net.minecraft": set(),
        "net.neoforged": set(),
    }
    for component in pack.get("components", []):
        uid = component.get("uid")
        if uid in versions:
            version = component.get("version")
            if isinstance(version, str) and version.strip():
                versions[uid].add(version.strip())

    minecraft_versions = versions["net.minecraft"]
    neoforge_versions = versions["net.neoforged"]
    if len(minecraft_versions) != 1 or len(neoforge_versions) != 1:
        raise InstanceError(
            "mmc-pack.json must define exactly one Minecraft and one NeoForge version."
        )

    minecraft_version = next(iter(minecraft_versions))
    neoforge_version = next(iter(neoforge_versions))
    if minecraft_version != EXPECTED_MINECRAFT:
        raise InstanceError(
            f"Expected Minecraft {EXPECTED_MINECRAFT}, found {minecraft_version}."
        )
    return minecraft_version, neoforge_version


def jar_mod_ids(jar_path: Path) -> set[str]:
    """Read declared mod IDs without loading or executing a mod."""
    try:
        with zipfile.ZipFile(jar_path) as archive:
            for metadata_path in MOD_METADATA_FILES:
                try:
                    metadata = archive.read(metadata_path).decode("utf-8")
                except KeyError:
                    continue
                return set(MOD_ID_PATTERN.findall(metadata))
    except (OSError, zipfile.BadZipFile) as exc:
        raise InstanceError(f"Invalid mod archive {jar_path.name}: {exc}") from exc
    return set()


def _copy_directory(source: Path, destination: Path) -> bool:
    if not source.is_dir():
        return False
    shutil.copytree(source, destination, dirs_exist_ok=True)
    return True


def stage_instance(
    instance_root: Path,
    server_root: Path,
    built_aicraft_jar: Path,
    *,
    port: int = 25565,
) -> dict[str, Any]:
    instance_root = instance_root.resolve()
    server_root = server_root.resolve()
    built_aicraft_jar = built_aicraft_jar.resolve()

    if server_root == instance_root or instance_root in server_root.parents:
        raise InstanceError("Server output must be outside the supplied source instance.")
    if not 1024 <= port <= 65535:
        raise InstanceError("Server port must be between 1024 and 65535.")

    minecraft_version, neoforge_version = read_instance_versions(instance_root)
    minecraft_root = instance_root / "minecraft"
    world_source = minecraft_root / "saves" / "testing"
    level_dat = world_source / "level.dat"
    mods_source = minecraft_root / "mods"

    if not level_dat.is_file():
        raise InstanceError(f"Supplied test world is missing {level_dat}.")
    if not built_aicraft_jar.is_file():
        raise InstanceError(f"Built AICraft JAR is missing: {built_aicraft_jar}")
    built_mod_ids = jar_mod_ids(built_aicraft_jar)
    if AICRAFT_MOD_ID not in built_mod_ids:
        raise InstanceError(
            f"Built JAR does not declare the required mod ID '{AICRAFT_MOD_ID}'."
        )

    server_root.mkdir(parents=True, exist_ok=True)
    source_level_hash_before = sha256_file(level_dat)
    world_destination = server_root / "testing"
    if world_destination.exists():
        shutil.rmtree(world_destination)
    shutil.copytree(
        world_source,
        world_destination,
        ignore=shutil.ignore_patterns("session.lock"),
    )

    copied_config = _copy_directory(minecraft_root / "config", server_root / "config")
    copied_defaultconfigs = _copy_directory(
        minecraft_root / "defaultconfigs", server_root / "defaultconfigs"
    )

    # This project test lane deliberately loads the generated AICraft build only.
    # Other JARs are counted and reported, never silently presented as tested.
    source_jars = sorted(mods_source.glob("*.jar")) if mods_source.is_dir() else []
    source_aicraft_jars = [
        jar for jar in source_jars if AICRAFT_MOD_ID in jar_mod_ids(jar)
    ]
    skipped_non_aicraft_jars = [
        jar.name for jar in source_jars if AICRAFT_MOD_ID not in jar_mod_ids(jar)
    ]

    mods_destination = server_root / "mods"
    mods_destination.mkdir(parents=True, exist_ok=True)
    for existing in mods_destination.glob("*.jar"):
        existing.unlink()
    destination_jar = mods_destination / "aicraft-2.0.0.jar"
    shutil.copy2(built_aicraft_jar, destination_jar)

    (server_root / "eula.txt").write_text("eula=true\n", encoding="utf-8")
    properties = (
        "level-name=testing\n"
        "server-ip=127.0.0.1\n"
        f"server-port={port}\n"
        "online-mode=true\n"
        "gamemode=creative\n"
        "force-gamemode=true\n"
        "difficulty=peaceful\n"
        "spawn-protection=0\n"
        "view-distance=5\n"
        "simulation-distance=5\n"
        "enable-command-block=true\n"
        "motd=AI Crafting Lab isolated NeoForge test\n"
    )
    (server_root / "server.properties").write_text(properties, encoding="utf-8")

    source_level_hash_after = sha256_file(level_dat)
    copied_level_hash = sha256_file(world_destination / "level.dat")
    if source_level_hash_before != source_level_hash_after:
        raise InstanceError("Source world changed while staging; refusing acceptance.")
    if source_level_hash_before != copied_level_hash:
        raise InstanceError("Disposable world copy does not match the supplied world.")

    report: dict[str, Any] = {
        "minecraft_version": minecraft_version,
        "neoforge_version": neoforge_version,
        "source_instance": str(instance_root),
        "source_world": str(world_source),
        "disposable_server_world": str(world_destination),
        "source_world_level_dat_sha256": source_level_hash_before,
        "source_world_unchanged": True,
        "disposable_world_matches_source": True,
        "copied_config": copied_config,
        "copied_defaultconfigs": copied_defaultconfigs,
        "source_mod_jar_count": len(source_jars),
        "source_aicraft_jar_count_replaced": len(source_aicraft_jars),
        "non_aicraft_mod_jars_not_loaded": skipped_non_aicraft_jars,
        "loaded_mods": [destination_jar.name],
        "server_port": port,
        "online_mode": True,
    }
    (server_root / "aicraft-instance-stage-report.json").write_text(
        json.dumps(report, indent=2, sort_keys=True) + "\n",
        encoding="utf-8",
    )
    return report


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--instance-root", type=Path, required=True)
    parser.add_argument("--server-root", type=Path, required=True)
    parser.add_argument("--aicraft-jar", type=Path, required=True)
    parser.add_argument("--port", type=int, default=25565)
    args = parser.parse_args(argv)

    try:
        report = stage_instance(
            args.instance_root,
            args.server_root,
            args.aicraft_jar,
            port=args.port,
        )
    except InstanceError as exc:
        print(f"[NEOFORGE_INSTANCE] FAIL: {exc}", file=sys.stderr)
        return 2

    print("[NEOFORGE_INSTANCE] STAGE_PASS")
    print(f"[NEOFORGE_INSTANCE] Minecraft={report['minecraft_version']}")
    print(f"[NEOFORGE_INSTANCE] NeoForge={report['neoforge_version']}")
    print(f"[NEOFORGE_INSTANCE] Source JARs={report['source_mod_jar_count']}")
    print(
        "[NEOFORGE_INSTANCE] Replaced source AICraft JARs="
        f"{report['source_aicraft_jar_count_replaced']}"
    )
    print(
        "[NEOFORGE_INSTANCE] Non-AICraft JARs not loaded="
        f"{len(report['non_aicraft_mod_jars_not_loaded'])}"
    )
    print("[NEOFORGE_INSTANCE] Source world unchanged; disposable copy verified")
    print(f"[NEOFORGE_INSTANCE] Report={args.server_root / 'aicraft-instance-stage-report.json'}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
,
    }
    invalid = [key for key, pattern in required.items() if not re.search(pattern, content)]
    if invalid:
        raise InstanceError(
            "The supplied AICraft server config must keep legacy quotas disabled "
            "and cooldown at 24h: " + ", ".join(invalid)
        )


def read_instance_versions(instance_root: Path) -> tuple[str, str]:
    pack_file = instance_root / "mmc-pack.json"
    if not pack_file.is_file():
        raise InstanceError(f"Missing launcher manifest: {pack_file}")

    try:
        pack = json.loads(pack_file.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError) as exc:
        raise InstanceError(f"Cannot read launcher manifest: {exc}") from exc

    versions: dict[str, set[str]] = {
        "net.minecraft": set(),
        "net.neoforged": set(),
    }
    for component in pack.get("components", []):
        uid = component.get("uid")
        if uid in versions:
            version = component.get("version")
            if isinstance(version, str) and version.strip():
                versions[uid].add(version.strip())

    minecraft_versions = versions["net.minecraft"]
    neoforge_versions = versions["net.neoforged"]
    if len(minecraft_versions) != 1 or len(neoforge_versions) != 1:
        raise InstanceError(
            "mmc-pack.json must define exactly one Minecraft and one NeoForge version."
        )

    minecraft_version = next(iter(minecraft_versions))
    neoforge_version = next(iter(neoforge_versions))
    if minecraft_version != EXPECTED_MINECRAFT:
        raise InstanceError(
            f"Expected Minecraft {EXPECTED_MINECRAFT}, found {minecraft_version}."
        )
    return minecraft_version, neoforge_version


def jar_mod_ids(jar_path: Path) -> set[str]:
    """Read declared mod IDs without loading or executing a mod."""
    try:
        with zipfile.ZipFile(jar_path) as archive:
            for metadata_path in MOD_METADATA_FILES:
                try:
                    metadata = archive.read(metadata_path).decode("utf-8")
                except KeyError:
                    continue
                return set(MOD_ID_PATTERN.findall(metadata))
    except (OSError, zipfile.BadZipFile) as exc:
        raise InstanceError(f"Invalid mod archive {jar_path.name}: {exc}") from exc
    return set()


def _copy_directory(source: Path, destination: Path) -> bool:
    if not source.is_dir():
        return False
    shutil.copytree(source, destination, dirs_exist_ok=True)
    return True


def stage_instance(
    instance_root: Path,
    server_root: Path,
    built_aicraft_jar: Path,
    *,
    port: int = 25565,
) -> dict[str, Any]:
    instance_root = instance_root.resolve()
    server_root = server_root.resolve()
    built_aicraft_jar = built_aicraft_jar.resolve()

    if server_root == instance_root or instance_root in server_root.parents:
        raise InstanceError("Server output must be outside the supplied source instance.")
    if not 1024 <= port <= 65535:
        raise InstanceError("Server port must be between 1024 and 65535.")

    minecraft_version, neoforge_version = read_instance_versions(instance_root)
    minecraft_root = instance_root / "minecraft"
    world_source = minecraft_root / "saves" / "testing"
    level_dat = world_source / "level.dat"
    mods_source = minecraft_root / "mods"

    if not level_dat.is_file():
        raise InstanceError(f"Supplied test world is missing {level_dat}.")
    if not built_aicraft_jar.is_file():
        raise InstanceError(f"Built AICraft JAR is missing: {built_aicraft_jar}")
    built_mod_ids = jar_mod_ids(built_aicraft_jar)
    if AICRAFT_MOD_ID not in built_mod_ids:
        raise InstanceError(
            f"Built JAR does not declare the required mod ID '{AICRAFT_MOD_ID}'."
        )

    server_root.mkdir(parents=True, exist_ok=True)
    source_level_hash_before = sha256_file(level_dat)
    world_destination = server_root / "testing"
    if world_destination.exists():
        shutil.rmtree(world_destination)
    shutil.copytree(
        world_source,
        world_destination,
        ignore=shutil.ignore_patterns("session.lock"),
    )

    copied_config = _copy_directory(minecraft_root / "config", server_root / "config")
    copied_defaultconfigs = _copy_directory(
        minecraft_root / "defaultconfigs", server_root / "defaultconfigs"
    )

    # This project test lane deliberately loads the generated AICraft build only.
    # Other JARs are counted and reported, never silently presented as tested.
    source_jars = sorted(mods_source.glob("*.jar")) if mods_source.is_dir() else []
    source_aicraft_jars = [
        jar for jar in source_jars if AICRAFT_MOD_ID in jar_mod_ids(jar)
    ]
    skipped_non_aicraft_jars = [
        jar.name for jar in source_jars if AICRAFT_MOD_ID not in jar_mod_ids(jar)
    ]

    mods_destination = server_root / "mods"
    mods_destination.mkdir(parents=True, exist_ok=True)
    for existing in mods_destination.glob("*.jar"):
        existing.unlink()
    destination_jar = mods_destination / "aicraft-2.0.0.jar"
    shutil.copy2(built_aicraft_jar, destination_jar)

    (server_root / "eula.txt").write_text("eula=true\n", encoding="utf-8")
    properties = (
        "level-name=testing\n"
        "server-ip=127.0.0.1\n"
        f"server-port={port}\n"
        "online-mode=true\n"
        "gamemode=creative\n"
        "force-gamemode=true\n"
        "difficulty=peaceful\n"
        "spawn-protection=0\n"
        "view-distance=5\n"
        "simulation-distance=5\n"
        "enable-command-block=true\n"
        "motd=AI Crafting Lab isolated NeoForge test\n"
    )
    (server_root / "server.properties").write_text(properties, encoding="utf-8")

    source_level_hash_after = sha256_file(level_dat)
    copied_level_hash = sha256_file(world_destination / "level.dat")
    if source_level_hash_before != source_level_hash_after:
        raise InstanceError("Source world changed while staging; refusing acceptance.")
    if source_level_hash_before != copied_level_hash:
        raise InstanceError("Disposable world copy does not match the supplied world.")

    report: dict[str, Any] = {
        "minecraft_version": minecraft_version,
        "neoforge_version": neoforge_version,
        "source_instance": str(instance_root),
        "source_world": str(world_source),
        "disposable_server_world": str(world_destination),
        "source_world_level_dat_sha256": source_level_hash_before,
        "source_world_unchanged": True,
        "disposable_world_matches_source": True,
        "copied_config": copied_config,
        "copied_defaultconfigs": copied_defaultconfigs,
        "source_mod_jar_count": len(source_jars),
        "source_aicraft_jar_count_replaced": len(source_aicraft_jars),
        "non_aicraft_mod_jars_not_loaded": skipped_non_aicraft_jars,
        "loaded_mods": [destination_jar.name],
        "server_port": port,
        "online_mode": True,
    }
    (server_root / "aicraft-instance-stage-report.json").write_text(
        json.dumps(report, indent=2, sort_keys=True) + "\n",
        encoding="utf-8",
    )
    return report


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--instance-root", type=Path, required=True)
    parser.add_argument("--server-root", type=Path, required=True)
    parser.add_argument("--aicraft-jar", type=Path, required=True)
    parser.add_argument("--port", type=int, default=25565)
    args = parser.parse_args(argv)

    try:
        report = stage_instance(
            args.instance_root,
            args.server_root,
            args.aicraft_jar,
            port=args.port,
        )
    except InstanceError as exc:
        print(f"[NEOFORGE_INSTANCE] FAIL: {exc}", file=sys.stderr)
        return 2

    print("[NEOFORGE_INSTANCE] STAGE_PASS")
    print(f"[NEOFORGE_INSTANCE] Minecraft={report['minecraft_version']}")
    print(f"[NEOFORGE_INSTANCE] NeoForge={report['neoforge_version']}")
    print(f"[NEOFORGE_INSTANCE] Source JARs={report['source_mod_jar_count']}")
    print(
        "[NEOFORGE_INSTANCE] Replaced source AICraft JARs="
        f"{report['source_aicraft_jar_count_replaced']}"
    )
    print(
        "[NEOFORGE_INSTANCE] Non-AICraft JARs not loaded="
        f"{len(report['non_aicraft_mod_jars_not_loaded'])}"
    )
    print("[NEOFORGE_INSTANCE] Source world unchanged; disposable copy verified")
    print(f"[NEOFORGE_INSTANCE] Report={args.server_root / 'aicraft-instance-stage-report.json'}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
