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


def screenshot_schedule(timeout_seconds: int, interval_seconds: int) -> tuple[int, ...]:
    if not 1 <= interval_seconds <= 60:
        raise ValueError("Screenshot interval must be between 1 and 60 seconds.")
    if timeout_seconds < 1:
        raise ValueError("Timeout must be positive.")
    return tuple(range(interval_seconds, timeout_seconds + 1, interval_seconds))


def launch_and_join(
    minecraft_directory: Path,
    version_marker: str,
    server: str,
    port: int,
    server_log: Path,
    client_log: Path,
    timeout_seconds: int,
    screenshot_prefix: Path | None = None,
    screenshot_interval_seconds: int = 10,
    post_join_capture_seconds: int = 30,
) -> str:
    if not 0 <= post_join_capture_seconds <= 120:
        raise ValueError("Post-join capture hold must be between 0 and 120 seconds.")
    screenshot_marks = screenshot_schedule(timeout_seconds, screenshot_interval_seconds)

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
        captured_marks: set[int] = set()
        welcome_click_attempts: set[int] = set()
        joined = False
        joined_at: float | None = None
        joined_screenshot_captured = False
        try:
            while True:
                now = time.monotonic()
                elapsed = int(now - started)
                for click_mark in (25, 35):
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

                if not joined and server_has_player_joined(server_log, username):
                    joined = True
                    joined_at = time.monotonic()
                    print("[FULL_MINECRAFT_CLIENT] CLIENT_JOIN_CONFIRMED")
                if joined and joined_at is not None and not joined_screenshot_captured:
                    join_capture_delay = min(5, post_join_capture_seconds)
                    if time.monotonic() >= joined_at + join_capture_delay:
                        if screenshot_prefix is not None:
                            shot = screenshot_prefix.with_name(f"{screenshot_prefix.stem}-joined.png")
                            capture_screenshot(shot)
                            capture_window_title(shot.with_suffix(".window.txt"))
                        joined_screenshot_captured = True

                return_code = process.poll()
                if not joined and return_code is not None:
                    raise ClientLaunchError(
                        f"Minecraft exited before joining the server (exit={return_code}).\n"
                        f"Client log tail:\n{tail(client_log)}"
                    )

                now = time.monotonic()
                if not joined and now >= deadline:
                    break
                if joined and joined_at is not None and now >= joined_at + post_join_capture_seconds:
                    break
                time.sleep(0.5)

            if not joined:
                if screenshot_prefix is not None and not captured_marks:
                    shot = screenshot_prefix.with_name(f"{screenshot_prefix.stem}-timeout.png")
                    capture_screenshot(shot)
                    capture_window_title(shot.with_suffix(".window.txt"))
                raise ClientLaunchError(
                    f"Test player {username!r} did not join {server}:{port} "
                    f"within {timeout_seconds}s. Screenshots captured at {sorted(captured_marks)}.\n"
                    f"Client log tail:\n{tail(client_log)}\n"
                    f"Server log tail:\n{tail(server_log)}"
                )
            print(
                f"[FULL_MINECRAFT_CLIENT] SCREENSHOT_SCHEDULE_PASS interval={screenshot_interval_seconds}s "
                f"marks={sorted(captured_marks)} post_join_hold={post_join_capture_seconds}s"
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
    parser.add_argument("--screenshot-prefix", type=Path)
    parser.add_argument("--screenshot-interval", type=int, default=10)
    parser.add_argument("--post-join-capture-seconds", type=int, default=30)
    parser.add_argument("--timeout", type=int, default=150)
    args = parser.parse_args(argv)

    if not 1 <= args.timeout <= 300:
        print("[FULL_MINECRAFT_CLIENT] FAIL: timeout must be 1..300 seconds", file=sys.stderr)
        return 2
    if not 1 <= args.screenshot_interval <= 60:
        print("[FULL_MINECRAFT_CLIENT] FAIL: screenshot interval must be 1..60 seconds", file=sys.stderr)
        return 2
    if not 0 <= args.post_join_capture_seconds <= 120:
        print("[FULL_MINECRAFT_CLIENT] FAIL: post-join capture hold must be 0..120 seconds", file=sys.stderr)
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
            args.screenshot_interval,
            args.post_join_capture_seconds,
        )
    except (ClientLaunchError, OSError, ValueError) as exc:
        print(f"[FULL_MINECRAFT_CLIENT] FAIL: {exc}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
