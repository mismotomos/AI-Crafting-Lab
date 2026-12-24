# Branch status — `feat/registry-mechanic-descriptors`

**Role:** historical early implementation snapshot for mechanic descriptors, tool-action verification, enchantment compatibility, and state-aware idea behavior.
**Status:** ARCHIVE CANDIDATE — no independent active diff against current `main`.
**Audited HEAD before this status file:** `3938283adf6e1b8f7d5479e960ce657eb94a7c00`.

## Why this branch exists
It preserves an early sequence of item-mechanic and registry-related implementation commits. Its code snapshot is an ancestor of the current mainline history; the current branch's only unique delta against main at audit time was the duplicate owner-memory file.

## Work recorded as done in its historical commits
- Added checks for real NeoForge tool abilities and shape-specific tool actions.
- Added enchantment support/compatibility validation before transfer.
- Added real flight checks for wing/glider ideas.
- Tightened utility item prompt/result schema and mechanics validation.

## Open work / next actions
- Do not use this branch as a new implementation base; its code is already represented in newer repository history.
- Keep as an archival ref until the owner approves deleting redundant branches.
- For current descriptor/index work, use the active generated-block/restart integration path and the latest CORE-02 handoff, not this snapshot.
- No current standalone PR is associated with this branch.

## Validation boundary
This status reflects branch comparison against current main and recorded historical commits. It does not claim that all old behaviors still pass on the current runtime.
## Memory
Canonical owner memory: [restart branch](https://github.com/mismotomos/AI-Crafting-Lab/tree/chief/restart-2.0.0-from-original).
