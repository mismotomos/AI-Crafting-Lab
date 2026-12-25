# Restart status — 2026-12-24

The primary historical regression has been identified and documented in the [canonical binary audit](https://github.com/mismotomos/AI-Crafting-Lab/blob/archive/project-memory/docs/RESTART_BINARY_AUDIT.md).

- First prompt-level drift: commit 34492b89f59fb664355da0a63a987479f45731fb.
- First actual output regression: commit cbb2805aacfd41ac516bb42e96c16da4f8c5e610. External registered Item/BlockItem instances replaced the original AICraft MainItem/MainFoodItem output factories.
- Generated texture path was then skipped for reused items by 098413013e867a6fc49c80b0f4117c1de9473fe3.
- Original no-key ProxyItemGenerator fallback was removed by 40e6b1889cc081e2302ec17a5cf645dc2d9b1baa.
- Shape-only auto-tool inference was introduced in 40e6... and broadened in 83e5...; d5bcd514... now gates it by requested result name.
- Source provenance: imported editable source is 1.2.0/NeoForge 21.1.241, not a matching source reconstruction for the supplied 2.0.0/NeoForge >=21.1.244 JAR.

Current restart PR #14 reverses the output-template conflation, but remains WIP. Armor and operational EnergyStorage adapters are incomplete; original proxy compatibility is not restored; gameplay tests are NOT TESTED.

Historical candidate compile/test status is superseded by the latest restart head. Check the latest PR #14 Actions run before claiming any build status.


## Latest correction — enchantments and 1.21.1 API

The latest energy-adapter build attempt exposed one invalid API reference: `DataComponents.ENCHANTABLE` does not exist on Minecraft 1.21.1. It has been removed. Generated AICraft tools use their normal durability/single-stack configuration, and supported mining/durability enchantments are granted by the vanilla item tags `enchantable/mining`, `enchantable/mining_loot`, and `enchantable/durability`. Incompatible enchantments remain recorded as provenance, not activated. New debug fixtures verify book enchant transfer and transfer from an already-enchanted input tool. The resource audit now checks all three tag files. Awaiting CI.


## Original recipe-remainder behavior restored for AICraft outputs (2026-12-24)

Binary inspection of the original `ResultSlotItemHandler` showed that it called `RecipeManager.getRemainingItemsFor` on a `TransientCraftingContainer`, then mapped the compact shaped input's `left`/`top` offsets back to the player's 3x3 grid. The current source had only used each input item's own `getCraftingRemainingItem()`, losing recipe-specific remainder behavior. The restart now restores the original recipe-aware remainder lookup and position mapping **while keeping the crafted output exclusively as a new AICraft result**. If the current grid has no vanilla recipe match (the normal case for saved AI recipes), per-item remainders remain the fallback. Added `ResultSlotItemHandler.selfTestRemainingItemMapping()` and included it in `/aicraft debug selftest`. Standard existing vanilla items are not made outputs by this change; the AICraft-only result authorization remains intact.
