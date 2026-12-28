from __future__ import annotations

import json
import tempfile
import unittest
from pathlib import Path

from launch_minecraft_client import ClientLaunchError, find_neoforge_profile, server_has_player_joined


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
        with self.assertRaisesRegex(ClientLaunchError, "found \\[\\]"):
            find_neoforge_profile(self.versions, "21.1.268")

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
