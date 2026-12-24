# Branch status — `feat/idea-mechanic-status-stack-state`

**Role:** ITEM-01 — live registry/stack-aware mechanics validation, red/unknown idea status, and compatible item state transfer.
**Status:** ACTIVE REVIEW CANDIDATE — foundational feature PR.
**PR:** [#2](https://github.com/mismotomos/AI-Crafting-Lab/pull/2), open draft, targets `main`.
**Audited HEAD before this status file:** `54d21a81708a91c71cb430e65e86ee022d8ed6db`.

## Why this branch exists
It implements the item-side mechanic and recipe-context layer: understand the actual nine input stacks, detect the intended tool shape, inspect real implementation evidence, and prevent an AI suggestion from claiming a mechanic it cannot support.

## Work recorded as done
- Added complete ingredient snapshots with registry IDs, Java classes, components, durability, attributes, block properties, and live energy evidence.
- Added loaded item/block registry catalogue discovery.
- Recognized mixed-material pickaxe geometry using exact slot positions and distinct registered ingredient identities.
- Added mechanic status and explanations to the idea packet/GUI; missing required mechanics render red and unknown evidence must not be counted as verified.
- Added real-stack based validation and exact implementation selection through the item generation path.
- Added compatibility checks for enchantments and book modifier behavior; retained generated texture identity where the existing AICraft modifier workflow applies.
- Added debug/self-test coverage and a special-book marker tag mechanism.

## Open work / next actions
- Reconcile with the canonical restart branch and newer generated-block/offline-AI branches before integration; avoid duplicate source edits.
- Ensure all ordinary crafting outputs are fresh AICraft identities rather than returned vanilla/mod templates.
- Complete same-output mechanic proof, full component/capability transfer, save/load, sync, and unknown-vs-missing behavior.
- Run exact-HEAD CI, debug self-tests, client/server tests, and target-modpack checks.
- Keep PR #2 draft until its dependencies and acceptance tests are resolved.

## Validation boundary
The PR describes source and deterministic verification coverage. Actual in-game execution and full arbitrary-mod capability behavior are not established by this branch description.
## Memory
Canonical owner memory: [restart branch](https://github.com/mismotomos/AI-Crafting-Lab/tree/chief/restart-2.0.0-from-original).
