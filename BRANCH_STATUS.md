# Branch status — `feat/ai-prompt-policy`

**Role:** original PROMPT-01 prompt/schema hardening experiment.
**Status:** LEGACY / SUPERSEDED FOR REVIEW — do not integrate wholesale.
**Audited HEAD before this status file:** `2d34c1c4c85b8769d7c5369c822a84233ab929c3`.

## Why this branch exists
This is the earlier prompt-policy implementation branch. It was based on an older shared implementation point and its diff includes overlap with item/runtime changes. The isolated successor is `feat/ai-prompt-policy-isolated` / PR #9.

## Work recorded as done
- Hardened structured idea and item-result prompts.
- Added JSON/schema validation for item output and recipe-shape matching.
- Used live ItemStack identity for prompt recipe-shape detection.
- Corrected prompt text separators and response validation imports.
- Added/updated the prompt and generator path, but the branch is not an isolated prompt-only diff against the newest integration base.

## Open work / next actions
- Treat PR #9 / `feat/ai-prompt-policy-isolated` as the reviewable PROMPT-01 successor.
- Do not merge this branch directly or copy its full diff into the restart branch.
- Compare individual useful prompt changes against PR #9 before considering a selective cherry-pick.
- Keep this branch as historical evidence until the owner approves deletion.

## Validation boundary
The branch contains source changes and commit history; no separate current PR or runtime report is associated with this ref.
## Memory
Canonical owner memory and engineering journal: [restart branch](https://github.com/mismotomos/AI-Crafting-Lab/tree/chief/restart-2.0.0-from-original).
