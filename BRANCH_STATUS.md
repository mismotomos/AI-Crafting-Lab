# Branch status — `feat/stack-aware-mechanics`

**Role:** first stack-aware mechanics prototype and initial battery/enchantment/state preservation experiment.
**Status:** ARCHIVED / SUPERSEDED — original PR closed.
**PR:** [#1](https://github.com/mismotomos/AI-Crafting-Lab/pull/1), closed unmerged; marked superseded by PR #2.
**Audited HEAD before this status file:** `42c9d83d595f08c0d609c6279b74e211aaf7d310`.

## Why this branch exists
It is the first prototype for using real stack state and registered mechanics in AI-crafted results. PR #1 was explicitly closed because PR #2 became the retained implementation path.

## Work recorded as done
- Added early preservation of item components and stack state in both generation modes.
- Added checks for matching live mechanics for wings, batteries, and enchantments.
- Added battery/component state handling for reused item implementations.
- Added debug-command and documentation updates.
- Restricted generated mechanic selection to non-combat functionality.

## Open work / next actions
- Do not reopen or merge PR #1; it is superseded by PR #2.
- Use PR #2 for the retained item-mechanics line and compare with PR #14 before porting any isolated fix.
- Keep this branch as a historical reference until the owner approves deletion.

## Validation boundary
The existence of code and the old PR description is not proof of current compatibility or end-to-end state persistence.
## Memory
Canonical owner memory: [restart branch](https://github.com/mismotomos/AI-Crafting-Lab/tree/chief/restart-2.0.0-from-original).
