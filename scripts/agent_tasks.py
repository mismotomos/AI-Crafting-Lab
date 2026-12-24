#!/usr/bin/env python3
"""List persistent owner tasks and guard the owner-controlled coding-agent prompt."""

from __future__ import annotations

import argparse
import hashlib
from pathlib import Path
import sys

ROOT = Path(__file__).resolve().parents[1]
PROMPT_FILE = ROOT / "AGENT_PROMPT.md"
TASKS_FILE = ROOT / "AGENT_TASKS.md"

# Git blob SHA-1 for the owner-approved AGENT_PROMPT.md. Update only after an
# explicit owner-approved prompt revision; AGENT_PROMPT.md itself is CODEOWNERS-protected.
EXPECTED_PROMPT_GIT_BLOB_SHA = "28919a6fa76dc7318f72a38dcbe64ff3fbaa47da"


def git_blob_sha(path: Path) -> str:
    content = path.read_bytes()
    header = b"blob " + str(len(content)).encode("ascii") + b"\0"
    return hashlib.sha1(header + content).hexdigest()


def read_tasks() -> list[tuple[bool, str]]:
    if not TASKS_FILE.is_file():
        raise FileNotFoundError(f"Missing persistent task file: {TASKS_FILE}")
    tasks: list[tuple[bool, str]] = []
    for line in TASKS_FILE.read_text(encoding="utf-8").splitlines():
        stripped = line.strip()
        if stripped.startswith("- [x] "):
            tasks.append((True, stripped[6:]))
        elif stripped.startswith("- [ ] "):
            tasks.append((False, stripped[6:]))
    return tasks


def verify() -> int:
    if not PROMPT_FILE.is_file():
        print("ERROR: AGENT_PROMPT.md is missing.", file=sys.stderr)
        return 2
    actual = git_blob_sha(PROMPT_FILE)
    if actual != EXPECTED_PROMPT_GIT_BLOB_SHA:
        print(
            "ERROR: AGENT_PROMPT.md differs from the owner-approved version. "
            "Do not rewrite the agent prompt; request an owner-approved update.\n"
            f"Expected Git blob SHA: {EXPECTED_PROMPT_GIT_BLOB_SHA}\n"
            f"Actual Git blob SHA:   {actual}",
            file=sys.stderr,
        )
        return 1

    required = [
        ROOT / "AGENTS.md",
        ROOT / "AI_HANDOFF.md",
        ROOT / "PORTING_STATUS.md",
        TASKS_FILE,
    ]
    missing = [str(path.relative_to(ROOT)) for path in required if not path.is_file()]
    if missing:
        print("ERROR: required project context files are missing: " + ", ".join(missing),
              file=sys.stderr)
        return 2

    tasks = read_tasks()
    if not tasks:
        print("ERROR: AGENT_TASKS.md contains no checklist tasks.", file=sys.stderr)
        return 2
    completed = sum(1 for done, _ in tasks if done)
    print(
        f"Agent contract OK | prompt locked | tasks: {completed}/{len(tasks)} marked complete "
        f"| {len(tasks) - completed} still open"
    )
    return 0


def list_tasks() -> int:
    tasks = read_tasks()
    for done, task in tasks:
        print(f"[{'x' if done else ' '}] {task}")
    completed = sum(1 for done, _ in tasks if done)
    print(f"\n{completed}/{len(tasks)} marked complete")
    return 0


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true", help="verify the protected agent prompt and task files")
    parser.add_argument("--list", action="store_true", help="print the persistent owner task checklist")
    args = parser.parse_args()
    if args.list:
        return list_tasks()
    return verify()


if __name__ == "__main__":
    raise SystemExit(main())
