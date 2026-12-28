#!/usr/bin/env python3
"""Launch the installed NeoForge client under a virtual display and join localhost.

minecraft-launcher-lib's generated test identity is used only for this isolated
development smoke test. No Microsoft account, password, or personal token is used.
"""
from __future__ import annotations

import argparse
import json
import os
import subprocess
import sys
import shutil
import time
from pathlib import Path
from typing import Any


class ClientLaunchError(RuntimeError):
    """Raised when the graphical client does not connect to the test server."""


def find_neoforge_profile(versions_dir: Path, version_marker: str) -> str:
    if not versions_dir.is_dir():
        raise ClientLaunchError(f"Minecraft versions directory is missing: {versions_dir}")

    candidates: list[str] = []
    for profile_dir in sorted(versions_dir.iterdir()):
        if not profile_dir.is_dir() or version_marker not in profile_dir.name:
            continue
        profile_json = profile_dir / f"{profile_dir.name}.json"
        if not profile_json.is_file():
            continue
        try:
            profile: dict[str, Any] = json.loads(profile_json.read_text(encoding="utf-8"))
        except (OSError, json.JSONDecodeError):
            continue
        if profile.get("inheritsFrom") == "1.21.1":
            candidates.append(profile_dir.name)

    if len(candidates) != 1:
        raise ClientLaunchError(
            "Expected exactly one NeoForge 1.21.1 profile matching "
            f"{version_marker!r}, found {candidates!r}"
        )
    return candidates[0]


def configure_quick_play_options(
    options: dict[str, Any],
    server: str,
    port: int,
) -> dict[str, Any]:
    """Add Minecraft's supported Quick Play multiplayer launch arguments."""
    if not server.strip() or not 1 <= port <= 65535:
        raise ClientLaunchError("A valid server address and port are required.")
    configured = dict(options)
    configured.update({
        "server": server,
        "port": str(port),
        "quickPlayMultiplayer": f"{server}:{port}",
        "quickPlayPath": "quickPlay/aicraft-ci-login.json",
    })
    return configured


def server_has_player_joined(server_log: Path, username: str) -> bool:
    if not server_log.is_file():
        return False
    try:
        log_text = server_log.read_text(encoding="utf-8", errors="replace").casefold()
    except OSError:
        return False
    return username.casefold() in log_text and "joined the game" in log_text


def tail(path: Path, lines: int = 45) -> str:
    if not path.is_file():
        return "<log not created>"
    return "\n".join(
        path.read_text(encoding="utf-8", errors="replace").splitlines()[-lines:]
    )


def launch_and_join(
    minecraft_directory: Path,
    version_marker: str,
    server: str,
    port: int,
    server_log: Path,
    client_log: Path,
    timeout_seconds: int,
) -> str:
    try:
        import minecraft_launcher_lib
    except ImportError as exc:
        raise ClientLaunchError(
            "minecraft-launcher-lib is not installed; install the pinned 8.0 package."
        ) from exc

    minecraft_directory = minecraft_directory.resolve()
    # Revalidate vanilla files before creating the modded launch command.
    minecraft_launcher_lib.install.install_minecraft_version(
        "1.21.1", str(minecraft_directory)
    )
    profile_id = find_neoforge_profile(
        minecraft_directory / "versions", version_marker
    )

    options = minecraft_launcher_lib.utils.generate_test_options()
    username = str(options.get("username", "")).strip()
    if not username:
        raise ClientLaunchError("minecraft-launcher-lib returned an empty test username.")

    options = configure_quick_play_options(options, server, port)
    options.update({
        "customResolution": True,
        "resolutionWidth": "1280",
        "resolutionHeight": "720",
        "jvmArguments": ["-Xms512M", "-Xmx2G"],
    })
    command = minecraft_launcher_lib.command.get_minecraft_command(
        profile_id, str(minecraft_directory), options
    )
    if "--quickPlayMultiplayer" not in command:
        raise ClientLaunchError(
            "Generated Minecraft command does not contain --quickPlayMultiplayer; "
            "refusing to report a GUI launch without the requested server join."
        )
    quick_play_index = command.index("--quickPlayMultiplayer")
    if quick_play_index + 1 >= len(command) or command[quick_play_index + 1] != f"{server}:{port}":
        raise ClientLaunchError("Generated Quick Play target does not match the test server.")
    if not command or (not Path(command[0]).exists() and shutil.which(command[0]) is None):
        raise ClientLaunchError("Minecraft launcher command has no usable Java executable.")

    client_log.parent.mkdir(parents=True, exist_ok=True)
    env = os.environ.copy()
    env["LIBGL_ALWAYS_SOFTWARE"] = "1"
    env.setdefault("MESA_GL_VERSION_OVERRIDE", "4.5")

    with client_log.open("w", encoding="utf-8", errors="replace") as output:
        process = subprocess.Popen(
            command,
            cwd=minecraft_directory,
            stdout=output,
            stderr=subprocess.STDOUT,
            env=env,
        )
        deadline = time.monotonic() + timeout_seconds
        joined = False
        try:
            while time.monotonic() < deadline:
                if server_has_player_joined(server_log, username):
                    joined = True
                    break
                return_code = process.poll()
                if return_code is not None:
                    raise ClientLaunchError(
                        f"Minecraft exited before joining the server (exit={return_code}).\n"
                        f"Client log tail:\n{tail(client_log)}"
                    )
                time.sleep(1)

            if not joined:
                raise ClientLaunchError(
                    f"Test player {username!r} did not join {server}:{port} "
                    f"within {timeout_seconds}s.\n"
                    f"Client log tail:\n{tail(client_log)}\n"
                    f"Server log tail:\n{tail(server_log)}"
                )
        finally:
            if process.poll() is None:
                process.terminate()
                try:
                    process.wait(timeout=15)
                except subprocess.TimeoutExpired:
                    process.kill()
                    process.wait(timeout=10)

    print(f"[FULL_MINECRAFT_CLIENT] profile={profile_id}")
    print(f"[FULL_MINECRAFT_CLIENT] local_test_player={username}")
    print(f"[FULL_MINECRAFT_CLIENT] quick_play_target={server}:{port}")
    print("[FULL_MINECRAFT_CLIENT] CLIENT_LOGIN_PASS")
    return username


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--minecraft-directory", type=Path, required=True)
    parser.add_argument("--version-marker", default="21.1.268")
    parser.add_argument("--server", default="127.0.0.1")
    parser.add_argument("--port", type=int, default=25565)
    parser.add_argument("--server-log", type=Path, required=True)
    parser.add_argument("--client-log", type=Path, required=True)
    parser.add_argument("--timeout", type=int, default=150)
    args = parser.parse_args(argv)

    if not 1 <= args.timeout <= 300:
        print("[FULL_MINECRAFT_CLIENT] FAIL: timeout must be 1..300 seconds", file=sys.stderr)
        return 2

    try:
        launch_and_join(
            args.minecraft_directory,
            args.version_marker,
            args.server,
            args.port,
            args.server_log,
            args.client_log,
            args.timeout,
        )
    except (ClientLaunchError, OSError, ValueError) as exc:
        print(f"[FULL_MINECRAFT_CLIENT] FAIL: {exc}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
