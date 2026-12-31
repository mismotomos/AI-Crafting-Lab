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
import secrets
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

def is_minecraft_window_title(title: str) -> bool:
    return "minecraft" in title.casefold()


def find_visible_minecraft_window() -> tuple[str, str] | None:
    """Find Minecraft by its visible X11 window title without requiring a window manager focus."""
    if shutil.which("xdotool") is None:
        return None

    searches = (
        ["xdotool", "search", "--onlyvisible", "--name", "Minecraft"],
        ["xdotool", "search", "--onlyvisible", "--name", "."],
    )
    seen: set[str] = set()
    for command in searches:
        try:
            result = subprocess.run(
                command, capture_output=True, text=True, timeout=5, check=False
            )
        except (OSError, subprocess.TimeoutExpired):
            continue
        if result.returncode != 0:
            continue
        for window_id in reversed(result.stdout.split()):
            if not window_id.isdigit() or window_id in seen:
                continue
            seen.add(window_id)
            try:
                title = subprocess.run(
                    ["xdotool", "getwindowname", window_id],
                    capture_output=True, text=True, timeout=5, check=False
                )
            except (OSError, subprocess.TimeoutExpired):
                continue
            window_title = title.stdout.strip()
            if title.returncode == 0 and is_minecraft_window_title(window_title):
                return window_id, window_title
    return None


def server_has_chat_probe(server_log: Path, username: str, marker: str) -> bool:
    """Require the exact synthetic player to send a message from the in-world chat UI."""
    if not server_log.is_file():
        return False
    try:
        lines = server_log.read_text(encoding="utf-8", errors="replace").casefold().splitlines()
    except OSError:
        return False
    expected_user = f"<{username.casefold()}>"
    expected_marker = marker.casefold()
    return any(expected_user in line and expected_marker in line for line in lines)


def send_in_world_chat_probe(marker: str) -> bool:
    """Send a harmless unique chat message directly to the visible Minecraft X11 window."""
    if shutil.which("xdotool") is None:
        print("[FULL_MINECRAFT_CLIENT] CHAT_PROBE_UNAVAILABLE: xdotool missing", file=sys.stderr)
        return False
    try:
        window = find_visible_minecraft_window()
        if window is None:
            print("[FULL_MINECRAFT_CLIENT] CHAT_PROBE_MINECRAFT_WINDOW_NOT_FOUND", file=sys.stderr)
            return False
        window_id, window_title = window
        focused = subprocess.run(
            ["xdotool", "windowfocus", "--sync", window_id],
            capture_output=True, text=True, timeout=5, check=False,
        )
        if focused.returncode != 0:
            details = (focused.stderr or focused.stdout).strip()
            print(f"[FULL_MINECRAFT_CLIENT] CHAT_PROBE_FOCUS_WARNING: {details}", file=sys.stderr)

        commands = (
            ["xdotool", "key", "--window", window_id, "--clearmodifiers", "t"],
            ["xdotool", "type", "--window", window_id, "--clearmodifiers", "--delay", "35", marker],
            ["xdotool", "key", "--window", window_id, "--clearmodifiers", "Return"],
        )
        for command in commands:
            result = subprocess.run(
                command, capture_output=True, text=True, timeout=8, check=False
            )
            if result.returncode != 0:
                details = (result.stderr or result.stdout).strip()
                print(f"[FULL_MINECRAFT_CLIENT] CHAT_PROBE_SEND_ERROR: {details}", file=sys.stderr)
                return False
        print(f"[FULL_MINECRAFT_CLIENT] CHAT_PROBE_WINDOW={window_id} TITLE={window_title}")
    except (OSError, subprocess.TimeoutExpired) as exc:
        print(f"[FULL_MINECRAFT_CLIENT] CHAT_PROBE_SEND_ERROR: {exc}", file=sys.stderr)
        return False
    print(f"[FULL_MINECRAFT_CLIENT] CHAT_PROBE_SENT={marker}")
    return True


def tail(path: Path, lines: int = 45) -> str:
    if not path.is_file():
        return "<log not created>"
    return "\n".join(
        path.read_text(encoding="utf-8", errors="replace").splitlines()[-lines:]
    )


def capture_screenshot(path: Path) -> bool:
    """Capture the current virtual X11 screen for headless-client diagnostics."""
    path.parent.mkdir(parents=True, exist_ok=True)
    try:
        result = subprocess.run(
            ["import", "-window", "root", str(path)],
            capture_output=True,
            text=True,
            timeout=15,
            check=False,
        )
    except (OSError, subprocess.TimeoutExpired) as exc:
        print(f"[FULL_MINECRAFT_CLIENT] SCREENSHOT_ERROR: {exc}", file=sys.stderr)
        return False
    if result.returncode != 0:
        details = (result.stderr or result.stdout).strip()
        print(f"[FULL_MINECRAFT_CLIENT] SCREENSHOT_ERROR: {details}", file=sys.stderr)
        return False
    print(f"[FULL_MINECRAFT_CLIENT] SCREENSHOT_CAPTURED={path}")
    return path.is_file() and path.stat().st_size > 0


def capture_window_title(path: Path) -> None:
    """Record the focused X11 window title when xdotool is available."""
    try:
        result = subprocess.run(
            ["xdotool", "getactivewindow", "getwindowname"],
            capture_output=True,
            text=True,
            timeout=5,
            check=False,
        )
    except (OSError, subprocess.TimeoutExpired):
        return
    if result.returncode == 0:
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(result.stdout.strip() + "\n", encoding="utf-8")
        print(f"[FULL_MINECRAFT_CLIENT] WINDOW_TITLE={result.stdout.strip()}")


def dismiss_first_run_welcome() -> bool:
    """Click the first-run Continue button that blocks Quick Play in a fresh profile."""
    if shutil.which("xdotool") is None:
        print("[FULL_MINECRAFT_CLIENT] FIRST_RUN_DISMISS_UNAVAILABLE: xdotool missing")
        return False
    try:
        result = subprocess.run(
            ["xdotool", "mousemove", "--sync", "640", "672", "click", "1"],
            capture_output=True,
            text=True,
            timeout=10,
            check=False,
        )
    except (OSError, subprocess.TimeoutExpired) as exc:
        print(f"[FULL_MINECRAFT_CLIENT] FIRST_RUN_DISMISS_ERROR: {exc}")
        return False
    if result.returncode != 0:
        details = (result.stderr or result.stdout).strip()
        print(f"[FULL_MINECRAFT_CLIENT] FIRST_RUN_DISMISS_ERROR: {details}")
        return False
    print("[FULL_MINECRAFT_CLIENT] FIRST_RUN_CONTINUE_CLICK_SENT")
    return True


def launch_and_join(
    minecraft_directory: Path,
    version_marker: str,
    server: str,
    port: int,
    server_log: Path,
    client_log: Path,
    timeout_seconds: int,
    screenshot_prefix: Path | None = None,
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
        started = time.monotonic()
        deadline = started + timeout_seconds
        screenshot_marks = (15, 45, 90, 130)
        captured_marks: set[int] = set()
        welcome_click_attempts: set[int] = set()
        joined = False
        probe_verified = False
        probe_marker = "AICRAFT_INWORLD_PROBE_" + secrets.token_hex(6)
        probe_attempts = 0
        last_probe_at = 0.0
        try:
            while time.monotonic() < deadline:
                now = time.monotonic()
                elapsed = int(now - started)
                for click_mark in (25, 35):
                    # Only dismiss a first-run welcome overlay before joining.
                    # Never click the game window after it may have entered a world.
                    if not joined and elapsed >= click_mark and click_mark not in welcome_click_attempts:
                        dismiss_first_run_welcome()
                        welcome_click_attempts.add(click_mark)
                        if screenshot_prefix is not None:
                            shot = screenshot_prefix.with_name(
                                f"{screenshot_prefix.stem}-after-welcome-{click_mark}s.png"
                            )
                            time.sleep(2)
                            capture_screenshot(shot)
                            capture_window_title(shot.with_suffix(".window.txt"))
                for mark in screenshot_marks:
                    if screenshot_prefix is not None and elapsed >= mark and mark not in captured_marks:
                        shot = screenshot_prefix.with_name(
                            f"{screenshot_prefix.stem}-t{mark}s.png"
                        )
                        capture_screenshot(shot)
                        capture_window_title(shot.with_suffix(".window.txt"))
                        captured_marks.add(mark)

                if server_has_player_joined(server_log, username):
                    joined = True
                    if server_has_chat_probe(server_log, username, probe_marker):
                        probe_verified = True
                        break
                    if probe_attempts < 10 and (probe_attempts == 0 or now - last_probe_at >= 4):
                        send_in_world_chat_probe(probe_marker)
                        probe_attempts += 1
                        last_probe_at = now

                return_code = process.poll()
                if return_code is not None:
                    raise ClientLaunchError(
                        f"Minecraft exited before an in-world chat probe (exit={return_code}).\n"
                        f"Client log tail:\n{tail(client_log)}"
                    )
                time.sleep(1)

            if not joined or not probe_verified:
                if screenshot_prefix is not None:
                    shot = screenshot_prefix.with_name(f"{screenshot_prefix.stem}-in-world-timeout.png")
                    capture_screenshot(shot)
                    capture_window_title(shot.with_suffix(".window.txt"))
                raise ClientLaunchError(
                    f"Test player {username!r} did not complete an in-world chat probe on {server}:{port} "
                    f"within {timeout_seconds}s (joined={joined}, probe_attempts={probe_attempts}).\n"
                    f"Client log tail:\n{tail(client_log)}\n"
                    f"Server log tail:\n{tail(server_log)}"
                )

            if process.poll() is not None:
                raise ClientLaunchError("Minecraft exited immediately after the in-world chat probe.")
            if screenshot_prefix is not None:
                time.sleep(2)
                shot = screenshot_prefix.with_name(f"{screenshot_prefix.stem}-in-world.png")
                if not capture_screenshot(shot):
                    raise ClientLaunchError("Could not capture the verified in-world Minecraft screenshot.")
                capture_window_title(shot.with_suffix(".window.txt"))
            if not server_has_chat_probe(server_log, username, probe_marker):
                raise ClientLaunchError("The in-world chat probe disappeared from the dedicated-server log.")
            print(f"[FULL_MINECRAFT_CLIENT] IN_WORLD_CHAT_PROBE_PASS={probe_marker}")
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
    parser.add_argument("--screenshot-prefix", type=Path)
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
            args.screenshot_prefix,
        )
    except (ClientLaunchError, OSError, ValueError) as exc:
        print(f"[FULL_MINECRAFT_CLIENT] FAIL: {exc}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
