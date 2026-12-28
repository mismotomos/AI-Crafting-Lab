# DEC-20261228-003 — Feature Preservation Lock and fast Stage 1 pipeline

**Owner request (2026-12-28):** preserve all original functions and move forward as quickly as possible without losing the idea of the AI crafting mod.  
**Clean-room implementation branch:** `chief/original-clean-room-rewrite`.  
**Clean-room HEAD when this handoff was written:** `90a9adcf14109a75c83e0dad88c65390c10c9955`.  
**Stage 1 percentage:** unchanged. The domain work and command skeleton do not count as accepted runtime functionality.

## Owner's architecture in one sentence

Read the exact nine-slot recipe, understand what object the player intends, search the full eligible loaded ITEM/BLOCK catalogue, select one behavior template, create a completely new AICraft object, transfer only supported ingredient properties, verify that the exact new output really works, then persist its data and variation history.

The source template never becomes the crafted result. A name, picture, class-name match or model claim cannot prove a mechanic. Required but unimplemented/unverified mechanics stay red / MISSING or UNKNOWN.

## New preservation controls

The clean-room branch now contains:
- `docs/FEATURE_PRESERVATION_LOCK.md`: initial 30-entry functional ledger, permanent feature IDs, stepwise acceptance states (DISCOVERED → SPECIFIED → IMPLEMENTED → LOGIC_TESTED → SERVER_VERIFIED → CLIENT_VERIFIED → PARITY_ACCEPTED), and the no-regression removal rule.
- `docs/STAGE1_END_TO_END_ARCHITECTURE.md`: the single shared pipeline and concrete implementation sequence.
- `docs/STAGE1_CRAFT_INTENT_AND_BATCH_TEST.md`: intent/batch-test handoff.

The 30 IDs are an initial inventory, not a claim that the original 2.0.0 artifact's complete behavior has been discovered. CR-001 must continue auditing every observable block/item, GUI/menu, command, asset, data, config, saved-data, network and interaction path from the original JAR as a black-box reference. The original source must not be copied or reconstructed.

## Independently authored additions

On `chief/original-clean-room-rewrite`:
- `TemplateCompositionEngine`: selects one exact compatible template + fresh-output adapter; requires all requested mechanics/transfers on that one candidate; separates VERIFIED/MISSING/UNKNOWN/REJECTED; refuses cross-template behavior fusion. Original code commit `6e623a91daf275103d57ab9b5b586d3002426b52`.
- `CraftIntentAnalyzer`: immutable nine-slot facts, semantic ingredient roles, material-aware patterns and name/pattern conflict → AMBIGUOUS. Covers non-combat utility/tool, armor, block/anvil, brush, book and food intent families. Latest implementation commit `7ef0ebf49a5f6236a0439a89785838acfe8c08d9`.
- `RecipeBatchSampler`: reads real loaded `RecipeType.CRAFTING` recipes from a server, tries actual Ingredient alternatives, constructs input-grid copies, verifies source recipe match, treats source output only as an expectation oracle, deduplicates recipe IDs and records a seed. Latest implementation commit `0c2cbfd62470f7a452ec6bd02fa191363ca00c6b`.
- `DegCraftingCommand`: permission-gated `/degcrafting [count]` (default 10) and a future-verifier hook. Latest command commit `336e6a2e06bd74979012be9d8336a02353c6ee7e`. **No production generation verifier is installed yet.** The command must report INCONCLUSIVE while the shared crafting pipeline is not connected; it must never claim PASS merely because an input recipe exists or a source output is non-empty.

## Honest verification state

An early sampler build failed because `DataComponents` and the recipe type were imported from incorrect 1.21.1 packages/names. These imports were corrected to `net.minecraft.core.component.DataComponents` and `RecipeType.CRAFTING`. Subsequent CI runs were cancelled by rapid follow-on pushes. **No exact-current-HEAD Build or runtime result has been confirmed for HEAD `90a9adcf14109a75c83e0dad88c65390c10c9955`.** Re-run and fix remaining errors before claiming success.

The clean-room bootstrap, live ItemStack snapshot bridge, full registry adapter, fresh AICraft output service, block registration/output path, state-transfer read-back, player menu integration and runtime verifier are still open. `/degcrafting` currently prepares and reports recipe samples; the generation/verification hook is not installed.

## Fastest reliable implementation order

1. Verify and fix exact-head build; add self-tests for the sampler and command result contracts.
2. Build the first-party runtime bootstrap and live nine-slot RecipeSnapshot adapter.
3. Bridge the complete eligible loaded ITEM/BLOCK registry catalogue to the one-template composition engine.
4. Complete one normal fresh-item vertical slice using the same Stage 1 service as the player menu.
5. Immediately complete a real placeable AICraft block slice, including an anvil material-pattern test. The result authorization contract must accept both new AICraft items and new AICraft blocks.
6. Implement each remaining supported safe family through a typed adapter and exact-output mechanic inspection.
7. Add per-field state transfer with read-back and restart tests: energy state, enchantments, durability and other supported values.
8. Install the production verifier in `/degcrafting`; only then use random batches as real end-to-end generation tests.
9. Complete client/server/save/network/parity gates before retiring inherited source/resources.

Random batch acceptance: choose ten unique sampleable loaded recipes and keep the seed/IDs; use original recipe output only as the expected family/name oracle; run the same production pipeline as normal player crafting; verify fresh AICraft identity, correct family/name, real mechanics, transfers, block placeability, provenance and persistence. No duplicate recipes to pad the count; no player/world mutation; short batches are reported as short; unknown behavior is INCONCLUSIVE/FAIL, never PASS.

No percentage increase for documents, domain helpers, sample preparation or an unverified build. Preserve main, primary integration and start-testing; leave PR #14 untouched. Keep inherited licenses/attributions until provenance and final-JAR inspection verify the covered material is gone.
