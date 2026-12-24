# Branch status — `chief/generated-blocks-neoforge`

**Role:** generated-block implementation and integration branch; shared block runtime, block textures/models, and trusted block implementation support.
**Status:** ACTIVE FEATURE BRANCH — review/integration candidate.
**PR:** [#11](https://github.com/mismotomos/AI-Crafting-Lab/pull/11), open draft, targets `main`.
**Audited HEAD before this status file:** `24376b7e6b96156dc87609cbcb4b81184b4b7400`.

## Why this branch exists
It restores and ports the generated-block subsystem from the original AICraftingTable 2.0.0 lineage to Minecraft 1.21.1 / NeoForge, while adding the block-side runtime needed by the AI crafting flow. It is not the canonical owner-memory branch.

## Work recorded as done
- Registered generated cube, slab, stairs, fence, wall, and cross variants with corresponding AIBlockItems.
- Added shared placed-block behavior and block-entity/model-data persistence.
- Added GeneratedBlock/GeneratedResult planning structures and block image/face processing.
- Added persisted block-face textures, bounded texture payload handling, login loading, client atlas/model restoration, and block diagnostics.
- Added a generic block-item installer and routed selected block implementations through trusted AICraft adapters.
- Added trusted Item/Block adapter dispatch fixtures and checks rejecting BlockState evidence from a different registered block candidate.
- Preserved generated-block output counts and relevant saved/synchronized result data, as documented in PR #11 and the branch commits.

## Open work / next actions
- Complete generated-block resource JSON (blockstates, models, loot tables, and data tags) and the original 2.0.0 resource-parity audit.
- Resolve review findings and run exact-HEAD CI.
- Verify block placement, rendering, breaking, save/reload, login sync, client and dedicated-server behavior in a real NeoForge runtime.
- Complete special turquoise-book identity configuration using the actual modpack registry ID; do not guess it.
- Reconcile with the canonical restart branch before integration; do not merge directly or independently into main.

## Validation boundary
The PR describes source and fixture work. Full client/server runtime, resource parity, and end-to-end modpack behavior remain NOT TESTED / incomplete.
## Memory
Canonical owner memory and full engineering journal: [primary branch](https://github.com/mismotomos/AI-Crafting-Lab/tree/chief/restart-2.0.0-from-original). Record this branch's changes in this file.
