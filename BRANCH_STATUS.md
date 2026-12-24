# Branch status — `chief/mechanics-and-debug-fixes`

**Role:** focused mechanics-validation and debug-regression work from the earlier item-mechanics implementation.
**Status:** HISTORICAL FIX BRANCH — not currently attached to an open PR.
**Audited HEAD before this status file:** `820ee26ded112785d7eebb3be0f76c763e9d6650`.

## Why this branch exists
It contains a focused series of fixes for recipe-shape recognition, live stack inspection, mechanic verification, and diagnostics. It must not be treated as the current integration base without comparing it to the newer PR #2 / restart implementation.

## Work recorded as done
Commit history records:
- Use live recipe ItemStacks for idea-shape and mechanic checks.
- Accept arbitrary registered ingredient materials for mixed-material pickaxe heads.
- Require real flight behavior for wing ideas instead of trusting names or descriptions.
- Fail closed when copied-item energy state cannot be verified.
- Prevent cached items from bypassing enchanted-book target validation.
- Expand debug self-tests around real stack mechanics.
- Update the mechanic validator, recipe-shape matcher, idea prompt path, debug command, result model, screen/renderer, stack snapshot, and result-selection packet.

## Open work / next actions
- Compare each candidate fix against the newer active branch before porting; do not merge this whole branch blindly.
- Identify which fixes are already present in PR #2 / PR #14 and which, if any, are missing.
- For any cherry-pick, record exact source and destination SHAs and run the relevant verification suite.
- Run the debug self-tests in a real Minecraft server; a compiled test is not runtime execution.

## Validation boundary
This branch's commit messages and source diff establish recorded changes, not live verification. No current open PR or exact-HEAD runtime report is associated with this branch.
## Memory
Use the canonical owner memory on [the restart branch](https://github.com/mismotomos/AI-Crafting-Lab/tree/chief/restart-2.0.0-from-original). Keep this branch's own findings and checklist here.
