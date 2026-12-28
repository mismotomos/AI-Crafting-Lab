# Branch status — `chief/original-clean-room-rewrite`

**Role:** clean-room rewrite stream for a fully independently authored AICraft implementation.  
**Status:** ACTIVE — clean-room domain components and diagnostics exist; runtime pipeline incomplete; exact-head build currently FAILS.  
**Current HEAD (last checked 2026-12-28):** `82d4f4761901dcd2d367a4a2e63f3482d34a072e`.  
**Target:** Minecraft 1.21.1 / NeoForge 21.1.244+ / Java 21.  
**Stage 1 percentage:** last defensible estimate remains approximately 53%; unchanged. New design/domain/test-command work is not feature acceptance.

## Purpose

This branch is the destination for a genuinely original mod. It must not be presented as fully original while inherited AICraftingTable/NeoForge implementation code or assets remain in its tree or final JAR.

The preservation branch is only a comparison and safety stream. Transfer owner requirements and black-box acceptance cases here, never old implementation code.

## Mandatory product and originality rules

- The final result is a new AICraft implementation, not a copied/renamed version of the old mod.
- The original 2.0.0 JAR is a black-box behavior contract only.
- No BORON code, prompts, tests, resources, UI, config, API/module text or lightly adapted implementation.
- No copying, decompiling, reconstructing, lightly adapting or renaming inherited AICraftingTable code.
- New first-party implementation belongs under `com.mismotomos.aicraft`.
- Stage 1 is one recipe-time design stage: understand the actual nine ingredients, choose one existing behavior template and create a fresh AICraft output. No arbitrary Java/script generation or model-authored executable behavior.
- Every mechanic required by the requested object must be proven on the exact new output. Missing/unknown mechanics remain red; name, texture and class-name similarity are not proof.
- Other ingredients contribute only through individually supported and tested state/material transfer routes.
- Discover the complete loaded ITEM/BLOCK registry, but distinguish "discovered" from "supported by a trusted fresh-output adapter".
- Preserve the one-JAR normal installation path.
- Keep all applicable license/attribution notices while covered inherited content remains. Reassess notices only after a provenance and final-JAR scan proves the material is gone.

## Work completed on this branch

1. **Independent template composition domain core** — `src/main/java/com/mismotomos/aicraft/composition/TemplateCompositionEngine.java`. It evaluates one candidate at a time, requires one fresh-output route, separates VERIFIED/MISSING/UNKNOWN/REJECTED, uses ingredient roles only as ranking hints, and rejects cross-template mechanic fusion. Original code commit: `6e623a91daf275103d57ab9b5b586d3002426b52`.
2. **Independent recipe intent analyzer** — `CraftIntentAnalyzer.java`. It models immutable facts for all nine slots, separate tool/armor/block/book/brush/food/other output families, material roles, explicit ambiguity on recipe/name conflict, and required state-transfer flags. Deterministic fixtures include mixed-material mining pickaxe, conflicting requested name, helmet, netherite-anvil material pattern, brush, turquoise book, enchantments and energy state. Current refinement commit: `7ef0ebf49a5f6236a0439a89785838acfe8c08d9`.
3. **Live crafting-recipe sampler** — `RecipeBatchSampler.java`. It enumerates loaded Minecraft crafting recipes, chooses actual Ingredient alternatives, constructs test 3x3 inputs, verifies the source recipe match, treats the source result only as an expectation/oracle, deduplicates recipe IDs and records a seed. Current file commit: `0c2cbfd62470f7a452ec6bd02fa191363ca00c6b`.
4. **Diagnostic command skeleton** — `DegCraftingCommand.java`. Registers permission-gated `/degcrafting [count]` with default 10 and bounded count. It reports sampled recipes and has a verifier hook for the production Stage 1 service. The hook is not currently installed; until it is, the command explicitly reports INCONCLUSIVE and never claims it generated or passed an output. Command commit: `336e6a2e06bd74979012be9d8336a02353c6ee7e`.
5. **Feature Preservation Lock** — `docs/FEATURE_PRESERVATION_LOCK.md`. Establishes permanent feature IDs, stepwise acceptance states and a no-regression removal rule. The current matrix is explicitly an initial inventory, not a claim of exhaustive parity.
6. **End-to-end Stage 1 blueprint** — `docs/STAGE1_END_TO_END_ARCHITECTURE.md`. Defines the common crafting pipeline, intent resolver, full template catalogue, fresh output adapters, state-transfer ledger, red/green rules, variation history, batch testing and staged delivery order.
7. **Random-test and intent requirements handoff** — `docs/STAGE1_CRAFT_INTENT_AND_BATCH_TEST.md`.
8. **Originality and clean-room plan** — `docs/CLEAN_ROOM_ORIGINAL_REWRITE.md` remains the top-level source of truth for branch boundaries and release gates.

## What is deliberately NOT complete

- The independent entrypoint/bootstrap and full runtime are not implemented.
- The new intent analyzer is not yet fed by a live `ItemStack` snapshot adapter.
- The all-mod registry catalogue is not yet bridged into the clean-room composition engine.
- Fresh AICraft item/block/food/armor/brush/etc. output adapters are not yet integrated with the clean-room pipeline.
- The template decision core is not yet the service used by the crafting menu.
- State transfer adapters and read-back verification are not integrated end-to-end.
- `/degcrafting 10` has a real sampling path but no installed full generation verifier yet; no true generation PASS can be reported.
- The exact current HEAD does not yet have a verified successful build/runtime result.
- Graphical client, dedicated-server behavior, world reload, networking/reconnect, full modpack and complete original 2.0.0 parity are not yet accepted.
- Inherited AICraftingTable source/assets remain in the transitional starting snapshot and have not yet been replaced.

## Next implementation queue — shortest reliable route

1. Run and fix the exact-head Java 21 / Gradle build; add self-test coverage for the new sampler and command contract.
2. Build the first-party runtime bootstrap and live nine-slot `RecipeSnapshot` adapter.
3. Bridge the live registry catalogue to the one-template composition engine.
4. Implement one fully working fresh-item vertical slice using the shared Stage 1 service.
5. Immediately implement a first-class placeable block vertical slice, including an anvil material-pattern test; do not let an item-only output contract reject blocks.
6. Implement supported utility tool, armor, food, brush, book and other safe output adapters individually.
7. Add state-transfer read-back and persistence tests (energy state, enchantments, durability, etc.).
8. Install the same production verifier into `/degcrafting`; run reproducible random and deterministic acceptance suites.
9. Complete client/server/save/network/parity gates, then replace/remove inherited source/resources and inspect the final JAR.

## Verification rule

A domain self-test, successful compile, command registration or documentation entry is not a runtime feature pass. A feature moves through DISCOVERED → SPECIFIED → IMPLEMENTED → LOGIC_TESTED → SERVER_VERIFIED → CLIENT_VERIFIED → PARITY_ACCEPTED, with justified N/A only where appropriate. No percentage uplift for this branch/domain-only milestone or an unverified build.

Do not modify `main`, the primary integration branch, `start-testing` or PR #14 without explicit owner authorization.


## Canonical owner requirements source

All scope, implementation and acceptance work must derive from `archive/project-memory/Original owner pastes`. This is the verbatim archive of the owner's actual messages. Every new Chief/agent must read it first. Never rewrite, paraphrase, correct, shorten, translate, reorder or annotate messages in that file. Only append complete owner-authored messages verbatim and chronologically. Keep assistant-authored architecture proposals and task handoffs in separate documents. When a proposed engineering detail is not explicitly stated in the owner archive, label it as a proposal, not as an owner requirement. Latest archive commit: `29d9869802ebf845c399b93f85c0fb9ea3f16323`.


## Current execution snapshot — 2026-12-28

**Latest checked HEAD:** `82d4f4761901dcd2d367a4a2e63f3482d34a072e`. Re-fetch before every change; this is a snapshot.

**Latest exact-head CI:** Build workflow run [52333055685](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52333055685) — **FAIL** on this exact SHA. `compileJava` reports `RecipeBatchSampler.java:173`: unresolved `isAllowedBatchOutput(ItemStack)`. The first follow-up task is isolated in `agent/cr-011-sampler-buildfix`. Do not call the branch buildable or publish a JAR until an exact-current-HEAD Build passes.

**Recent independently authored domain work present at the checked HEAD:** extensible registry/template catalog; craft-intent analysis including safe block shapes; intent-to-template decision planner; verification suite integration. These remain domain/planning code, not a live crafting-table feature or runtime output implementation. Check the exact file contents/HEAD before reusing prior descriptions.

**Swarm coordination:** canonical owner memory, entry prompt, master prompt and task queue were updated on `archive/project-memory` on 2026-12-28. Slots CR-011..CR-017 are defined there. New agent work must use fresh named CLAIMs in Issue #5; CR-011 has an isolated write branch and CR-012..CR-017 are read-only audits. No parallel writes to the shared clean-room branch.

**Hard remaining gaps:** no independent bootstrap/runtime; no live ItemStack-to-nine-slot snapshot bridge; no live complete ITEM/BLOCK registry bridge; no integrated fresh AICraft item/block output factory; no complete state-transfer/read-back/persistence integration; no production verifier installed in `/degcrafting`; no full client/server/save/network/parity acceptance; inherited implementation/resources remain in this transitional starting snapshot and must be replaced before calling the result fully original.

**Protected:** `main`, `start-testing`, `chief/restart-2.0.0-from-original` and PR #14 remain untouched by the clean-room stream. No merge/cherry-pick without owner authorization.
