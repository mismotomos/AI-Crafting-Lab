from __future__ import annotations

import json
import tempfile
import unittest
from pathlib import Path

from launch_minecraft_client import (
    ClientLaunchError,
    configure_quick_play_options,
    find_neoforge_profile,
    screenshot_schedule,
    server_has_player_joined,
)


class NeoForgeClientLaunchTests(unittest.TestCase):
    def setUp(self) -> None:
        self.temp = tempfile.TemporaryDirectory()
        self.versions = Path(self.temp.name) / "versions"
        self.versions.mkdir()

    def tearDown(self) -> None:
        self.temp.cleanup()

    def write_profile(self, profile_id: str, inherits_from: str = "1.21.1") -> None:
        profile = self.versions / profile_id
        profile.mkdir()
        (profile / f"{profile_id}.json").write_text(
            json.dumps({"id": profile_id, "inheritsFrom": inherits_from}),
            encoding="utf-8",
        )

    def test_selects_exact_neoforge_profile(self) -> None:
        self.write_profile("neoforge-21.1.268")
        self.write_profile("neoforge-21.1.267")
        self.assertEqual(
            "neoforge-21.1.268",
            find_neoforge_profile(self.versions, "21.1.268"),
        )

    def test_rejects_missing_or_wrong_parent_profile(self) -> None:
        self.write_profile("neoforge-21.1.268", inherits_from="1.20.1")
        with self.assertRaises(ClientLaunchError):
            find_neoforge_profile(self.versions, "21.1.268")

    def test_configures_quick_play_target_for_minecraft_121(self) -> None:
        options = configure_quick_play_options(
            {"username": "AICraftTest", "uuid": "00000000-0000-0000-0000-000000000001", "token": ""},
            "127.0.0.1",
            25565,
        )
        self.assertEqual("127.0.0.1:25565", options["quickPlayMultiplayer"])
        self.assertEqual("quickPlay/aicraft-ci-login.json", options["quickPlayPath"])
        self.assertEqual("127.0.0.1", options["server"])
        self.assertEqual("25565", options["port"])

    def test_rejects_invalid_quick_play_target(self) -> None:
        with self.assertRaises(ClientLaunchError):
            configure_quick_play_options({}, "127.0.0.1", 70000)

    def test_screenshot_schedule_uses_ten_second_intervals(self) -> None:
        self.assertEqual(
            (10, 20, 30, 40, 50, 60),
            screenshot_schedule(65, 10),
        )

    def test_screenshot_schedule_rejects_unsafe_intervals(self) -> None:
        with self.assertRaises(ValueError):
            screenshot_schedule(60, 0)
        with self.assertRaises(ValueError):
            screenshot_schedule(60, 61)

    def test_detects_only_the_expected_test_player_join(self) -> None:
        server_log = Path(self.temp.name) / "server.log"
        server_log.write_text(
            "[Server thread/INFO]: OtherUser joined the game\n",
            encoding="utf-8",
        )
        self.assertFalse(server_has_player_joined(server_log, "AICraftTest"))
        with server_log.open("a", encoding="utf-8") as output:
            output.write("[Server thread/INFO]: AICraftTest joined the game\n")
        self.assertTrue(server_has_player_joined(server_log, "AICraftTest"))


if __name__ == "__main__":
    unittest.main(verbosity=2)
