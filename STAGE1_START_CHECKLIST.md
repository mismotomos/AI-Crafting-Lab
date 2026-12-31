# Stage 1 — implementation start checklist

**Owner:** mismotomos  
**Canonical memory:** `archive/project-memory`  
**Active clean-room implementation branch:** `chief/original-clean-room-rewrite`  
**Preservation/reference branch:** `chief/restart-2.0.0-from-original` (read-only for the clean-room stream)  
**Tracking:** [PR #14](https://github.com/mismotomos/AI-Crafting-Lab/pull/14), draft  
**Product baseline:** original `AICraftingTable-1.21.1-2.0.0 (1).jar`, SHA-256 `6f7a31e119c04e46c694a18af91b38e21a78c1ccdd4489a95921432310e78971`  
**Scope:** Stage 1 only — create the new item's base functionality during the crafting operation.

This checklist is an execution plan, not a feature-completion claim.

> **Authority correction (2026-12-28):** Owner decision DEC-20261228-002 in Control Room Issue #5 comment 8154360958 requires a fully original clean-room implementation. This checklist describes the required observable player features and acceptance outcomes, not permission to copy old implementation source. The active code stream is `chief/original-clean-room-rewrite`; the original AICraftingTable 2.0.0 JAR and `chief/restart-2.0.0-from-original` are black-box/reference-only for this stream. No source, decompiled/reconstructed implementation, assets, prompts, tests, UI, config or API/module wording may be copied or lightly adapted from AICraftingTable or BORON. Replace inherited material with independently authored equivalents, preserve applicable notices until provenance/artifact scans justify changes, and keep `main`, `start-testing` and PR #14 untouched absent explicit owner approval. Requirements below remain binding as observable behaviour but do not override the clean-room originality boundary.
 All unchecked or partial items need source evidence and tests before they can be marked complete.

## 0. Non-negotiable Stage 1 product contract

- Improve the original AICraftingTable 2.0.0 crafting and AI-item idea. Do not replace it with a different mod or generic recipe picker.
- Preserve the original table/menu, idea flow, result selection, item/food/brush/block outputs, texture pipeline, recipes, data, persistence, synchronization and user experience wherever they work.
- One item-development stage during crafting: Stage 1 creates a useful base item/block, its initial working mechanics, compatible transferred state, first visual identity and provenance.
- Stage 2 is later post-creation balancing/refinement and starts only after Stage 1 is accepted. Stage 3 remains undefined. `Just` is the weakest AI-analysis quality and does not disable server validation.
- Do not rewrite whole existing subsystems unless a reproducible defect proves it necessary and a parity/compatibility/rollback plan exists.

## 1. Stage 1 pipeline — required order

```text
3x3 CRAFT INPUT
  → PLAYER INTENT + EXACT RECIPE CONTEXT
  → SLOT / MATERIAL / ROLE / PATTERN CLASSIFICATION
  → COMPLETE LIVE TEMPLATE CATALOGUE SEARCH
  → TEMPLATE SELECTION (REFERENCE ONLY)
  → TRUSTED COMPILED AICRAFT ADAPTER
  → FRESH CUSTOM AICRAFT OUTPUT
  → ACTUAL INGREDIENT STATE TRANSFER
  → SERVER MECHANIC VALIDATION (RED / GREEN / UNKNOWN / ORDINARY)
  → STRICT VISUAL ARCHITECT + INITIAL TEXTURE
  → PROVENANCE / SAVE / SYNC
  → SAME-CONCEPT VARIATION SUPPORT
```

A template is never an ordinary crafting result. No `new ItemStack(templateItem)`, no `block.asItem()` result, and no existing external stack returned as output. The new result has its own AICraft identity, name, saved data, texture identity and provenance.

## 2. Implementation work packages and status

Status labels are intentionally conservative:
- **FOUNDATION EXISTS** — source implementation is present; its full acceptance may still be open.
- **PARTIAL / VERIFY** — some code or fixtures exist, but required behavior is incomplete or unverified.
- **OPEN** — implementation or evidence is not established by the current audit.
- **STATIC BUG** — source-confirmed defect, not yet live-runtime reproduced.

### A. Original 2.0.0 baseline and parity

- [ ] **PARTIAL / VERIFY** — use the supplied 2.0.0 JAR as immutable behavioral reference; compare source classes, assets, data, UI, recipes, item/block types, persistence and packets.
- [ ] Complete the class/resource parity matrix; each missing entry must be classified as intentionally absent, replaced by an equivalent, or a real regression.
- [ ] Restore and test original behavior before calling the restart complete.
- [ ] Record all parity claims against exact commit SHA and evidence.

### B. Craft context and player intent

- [ ] **PARTIAL / VERIFY** — capture all nine slots in row-major order, exact registry IDs, namespace, count, actual ItemStack components/state, Java classes/hierarchy, tags, properties and ingredient roles.
- [ ] Make target name, player intent, recipe shape, ingredient roles and selected output concept mutually consistent.
- [ ] Ensure result name describes the item the player is actually trying to create; do not make a misleading name for a non-functional object.
- [ ] Keep ingredient names and serialized data untrusted; they must not override server evidence.

### C. Pattern classification

- [ ] **PARTIAL / VERIFY** — explicitly classify pickaxe, axe, shovel, hoe, armor pieces, brush, staff/rod/wand, food, block and ordinary-item patterns separately.
- [ ] Do not classify every shaped recipe as a tool.
- [ ] Check the actual arrangement and materials. The known mixed-material pickaxe shape uses three distinct head identities in slots 0/1/2 and compatible handle/shaft items in slots 4/7.
- [ ] Add positive and negative fixtures for each supported pattern, including arbitrary modded materials and misleading non-tool shapes.
- [ ] Add armor-slot/pattern fixtures; unsupported armor mechanics remain UNKNOWN/RED, never inferred from the name.

### D. Complete template discovery

- [x] **FOUNDATION LIVE-VERIFIED** — source walks every entry in both `BuiltInRegistries.ITEM` and `BuiltInRegistries.BLOCK`; no manual mod-ID list. Exact-head compatibility CREATE and second-process RELOAD found a third-party Waystones item and block by full namespaced ID.
- [x] Complete descriptor index records full registry ID, mod owner, Java class and hierarchy, tags, components, attributes, block properties and reachable mechanic evidence. Runtime search output showed these fields for actual Waystones registrations.
- [x] Bounded search and pagination are implemented for the complete loaded, generation-allowed index. Compatibility log showed 408 eligible ITEM entries and 1,109 eligible BLOCK entries, page 1-20 with `hasMore=true`; exact external item/block queries succeeded before and after reload.
- [x] Mechanic UNKNOWN evidence remains visible for otherwise permitted candidates: Waystones search output retained `unclassified_hook=UNKNOWN`, and the Waystone block retained UNKNOWN facts instead of being marked VERIFIED. The separate generation allow-filter still excludes known disallowed combat/explosive item classes/IDs and AICraft's own generated bases; it does not silently convert unknown mechanic evidence into a pass.
- [x] Private/unregistered helper classes hidden inside arbitrary mod JARs cannot be universally introspected without exposed APIs or trusted integrations; this boundary is explicit.
- [~] **SCOPE LIMIT** — live compatibility was verified against a pinned five-mod fixture (JEI, Curios API, Waystones, Balm and mezz_config), not the owner's full 172-mod pack. The full graphical run logged `EXTRA_MOD_JAR_COUNT=0`; it verifies the client/base mod, not every user mod.

### E. Template → trusted adapter → new AICraft output

- [ ] **FIREWORK ROCKET OPEN** — the current allow filter excludes `minecraft:firework_rocket` through the `rocket` ID fragment and `FireworkRocketItem` class blocklist, and there is no dedicated fresh AICraft-native FireworkRocketItem output adapter. The fireworks use case is not accepted until a trusted output adapter preserves native in-game launch behavior and a runtime test proves it.
- [~] **PARTIAL** — template descriptors remain references/evidence; further item/block families and original 2.0.0 parity remain open.
- [x] Supported item/block outputs are created as fresh AICraft stacks with their own stable identity and saved state in the verified feature paths.
- [x] Real trusted adapters are present for the verified mechanics: block placement families, brush, armor/tool state, utility EnergyStorage, Visual Architect output, and native Elytra gliding.
- [x] Native Elytra route is narrowly gated: exact `minecraft:elytra` plus explicit `output_adapter_id=aicraft:elytra_gliding`; output is a fresh `AICraftElytraItem extends ElytraItem`, not a renamed generic item.
- [~] More item/Block families still need real, compiled, individually tested adapters; empty placeholder classes are not accepted.
- [x] If the Elytra adapter is not explicitly selected, the legacy fallback remains generic and mechanic UNKNOWN; wrong/mismatched trusted adapter selections fail closed.

### F. Mechanic status contract

- [~] **PARTIAL** — RED means the requested or semantically implied mechanic is absent, unsupported, or incomplete; remaining mechanic families still need their own output-level verification.
- [x] GREEN/VERIFIED is gated on required mechanics working on the same fresh AICraft output and being validated against the server-side result; native Elytra activation and tick hooks are verified on the generated output itself.
- [x] UNKNOWN remains distinct from VERIFIED and is never treated as green. The no-adapter legacy Elytra route stays generic/UNKNOWN; invalid adapter/template pairings are rejected.
- [x] ORDINARY / NEUTRAL remains the basic-item state where no special mechanic is requested or implied.
- [x] Cumulative AND semantics are used for the implemented mechanic checks; unverified mechanics are not made green by another successful adapter.
- [x] Tooltips retain precise missing/unverified mechanic reasons; the unsupported-Elytra UNKNOWN regression contract remains green.

### G. Real ItemStack state transfer

- [x] Inspect the exact real ingredient ItemStack and its nine-slot source position for implemented transfer adapters; charge is never inferred from a default template probe.
- [x] Charged EnergyStorage input transfers to a fresh AICraft output: dedicated-server acceptance uses 735/1200 FE and verifies output capability read-back.
- [x] Distinguish CHARGED, EMPTY, NO_CAPABILITY and UNKNOWN. Missing capability is not zero charge; invalid capacity, out-of-range stored values and failed getters fail closed.
- [x] Register a real output EnergyStorage capability with stored charge, capacity, receive/extract permissions and per-stack persistence; CREATE/save/second-process RELOAD verifies the values.
- [x] Pre-enchanted pickaxe transfer remains covered by the accepted native enchantment runtime test (Efficiency III, Unbreaking II, Mending I).
- [~] Durability, damage, native attributes and enchantments have verified adapters; broader CustomData/NBT, fluid/container and arbitrary trusted mod-capability transfer are still incomplete.
- [x] Q-05 and EnergyStorage transfers record APPLIED / PRESERVED_NOT_APPLIED / MISSING / UNKNOWN with exact source slot, source values and reason; APPLIED requires output read-back.
- [~] Save/load/restart and texture login synchronization are tested. Inventory move, reconnect, multiplayer and full client-side energy synchronization remain open.

### H. Visual Architect and textures

- [x] **STATIC 16×16 BUG CLOSED** — the selected output resolution is no longer unconditionally forced to 16×16 by the final TextureManager/SpritePixelizer path.
- [x] Keep 16×16 as the default for ordinary inventory pixel art.
- [~] The production data contract accepts a justified Visual Architect choice of 24×24 or 32×32 with an explicit reason; exact server acceptance verifies all three sizes. Actual external-AI decisions and owner visual approval remain untested.
- [x] Preserve selected final dimensions through normalization, saved world PNG, output metadata/hash, login networking, client DynamicItemInstance creation and second-process reload. Exact client markers passed for 16×16, 24×24 and 32×32.
- [~] Native pixelizer and alpha/nearest-neighbor handling are source/runtime tested; owner visual review of centered silhouette, pixel clusters and quality is still open.
- [~] Recipe-aware visual composition is represented in the prompt/data contract but needs real external provider output and owner review before closing.

### I. Learn/retrieve craft examples

- [~] **PARTIAL / VERIFIED** — per-player accepted item- and block-craft database and bounded retrieval are implemented. SavedData v3 records explicit `ITEM`/`BLOCK` kind, full nine row-major slot evidence (registry IDs, classes, display names, counts, damage, semantic roles, component summaries and item tags), plus concept/output/template/visual-description/variation/provenance metadata. Older records without `OutputKind` load as `ITEM`. Exact/moved-slot ranking and full nine-slot save/reload were verified on a real NeoForge server.
- [x] **VERIFIED SUBFEATURE** — current player's accepted AICraft item and block crafts can retrieve up to three examples for local GPT idea planning and block visual planning. Exact positional recipes rank above moved/related layouts. Item example JSON and block visual-only prompt serialization pass before and after real server restart; historical mechanic status is explicitly marked as not evidence, and output kind remains distinct.
- [x] **VERIFIED COMPATIBILITY** — existing public legacy proxy requests remain unchanged. Retrieved examples are routed to local GPT idea/block generation; the old proxy fallback is preserved without adding retrieval fields.
- [x] **VERIFIED OWNER EXAMPLE** — `gold + gold + rails` is stored as an accepted craft example and retrieved for exact/related recipes. Runtime checks preserve the warm gold-metal palette and rail-inspired geometry description across restart; exact similarity 150, related moved-layout similarity 20. Prompt policy requires a new composition and forbids copied sprites, pasted ingredient icons and collages.
- [ ] The long-term target is millions of craft examples. Do not claim a million-example dataset or model training until data, training pipeline/run, model/version and evaluation actually exist.
- [ ] Separate retrieval from model training. Record dataset provenance, license/privacy, version and evaluation. Current retrieval is per-player, bounded to accepted item and block crafts, and has no training/evaluation run.



#### Package I — accepted block examples, visual provenance and gold+gold+rails owner scenario (2026-12-25)

- [x] **BLOCK RETRIEVAL VERIFIED** — accepted generated block results are now recorded as `outputKind=BLOCK` only after the crafting table successfully arms/accepts the result; their visual plan is saved in AICraft provenance.
- [x] **BLOCK PROMPT VERIFIED** — player-scoped accepted block examples are retrievable with nine-slot recipe evidence and are serialized into the local block visual/judge prompt as untrusted appearance-only context, never mechanic evidence. Original composition is required; sprite copying/collage is forbidden.
- [x] **SAVE/RELOAD VERIFIED** — `BLOCK_CRAFT_EXAMPLE_CREATE_PASS` and `BLOCK_CRAFT_EXAMPLE_RELOAD_PASS` both pass on a real NeoForge server across two distinct server processes; output kind, template, nine slots and visual description survive reload.
- [x] **OWNER GOLD+GOLD+RAILS EXAMPLE VERIFIED** — warm gold-metal palette and rail-like line geometry are retained; exact/moved-layout scoring is tested; output is not a hard-coded exception and no sprite copy is used.
- Exact-head evidence at `4516f9b5910574d8c5dd8ccd6152702f5704f2d6`: Build [51810281074](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51810281074) PASS; real NeoForge runtime smoke [51810281055](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51810281055) PASS; full Minecraft 1.21.1 / NeoForge 21.1.268 install + standalone-server boot [51810281031](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51810281031) PASS.
- Still OPEN: million-example corpus, cross-player/global dataset, licensing/privacy/provenance catalogue, training, model/version/evaluation, real model responses and visual-quality evaluation, GUI retrieval cards, legacy proxy retrieval extensions. Package I remains PARTIAL / VERIFIED, not complete.

### J. Same-concept variations

- [ ] **OPEN / VERIFY** — when the same or very similar recipe is repeated, offer several variations of the same intended item, not unrelated suggestions.
- [ ] Preserve concept identity and all required mechanics; vary composition, silhouette details, palette accents and decorations only where appropriate.
- [ ] Save variation ID/seed and the relationship to the original recipe/design.

### K. Provenance and persistence

- [~] **PARTIAL** — recipe snapshots, selected template/adapter and field-level transfer outcomes are retained in the implemented server paths; full audit provenance for every future provider/model/profile/craft example is not complete.
- [x] Generated output records stable ID/name, selected template/adapter, Visual Architect reason/dimensions/texture ID/SHA-256 and energy/Elytra source/result state for the accepted feature packages. Secrets are not written.
- [~] World save/load, restart and second-process reload are verified for energy, 16/24/32 texture outputs and native Elytra; login texture packet synchronization is verified. Inventory moves, reconnect, multiplayer and the full set of future provider/craft-example provenance remain open.

### L. Full debug suite

- [ ] **PARTIAL / VERIFY** — retain existing commands; all admin diagnostics are permission-gated (operator/permission level 2 or equivalent).
- [ ] Cover status, grid, pattern, catalogue stats/refresh/search/pagination, template inspection, adapter list/inspection, analysis trace, quality passes/model/pages/budget, output/provenance, state/energy, enchantments/durability/attributes/components/CustomData, texture dimensions/hash/pipeline/sync, variations, persistence/network, self-test and parity audit.
- [ ] Explain RED/UNKNOWN/GREEN precisely. Never expose API keys, auth headers or secrets.
- [ ] Separate command compilation, command execution in a world, and actual multiplayer/server verification.

## 3. First coding sequence on the implementation branch

Do not start by rewriting large systems. Each step is a small, reviewable change with branch-specific work-log and exact-SHA tests.

1. Re-read the current implementation HEAD, original JAR audit and relevant source files. Post a CLAIM to Issue #5 for exact files.
2. Resolve `BUG-20261224-001` first with a minimal, backward-compatible adaptive item-texture change: default 16×16, justified 24×24/32×32 supported, old provider responses still default to 16×16. Do not touch block texture pipeline in this patch.
3. Add deterministic image fixtures proving 16×16 default and 24×24/32×32 preservation; run compile/verification/build and report exact CI SHA. Live render/sync/save/reload remain separate runtime gates.
4. Then audit the actual recipe-context → intent/pattern → template → fresh-output path and write exact source findings before making further changes.
5. Close one work package at a time: patterns, fresh output adapters, mechanic validation, state transfer, provenance, variations and craft-example retrieval. Do not mix unrelated refactors.
6. Run the Stage 1 acceptance matrix only after all required work packages have code and tests.

## 4. Stage 1 acceptance gate

Stage 1 is accepted only when all are true:
- The original AICraftingTable 2.0.0 user experience has parity evidence and regression tests.
- Every ordinary craft creates a new AICraft item/block, never a returned vanilla/mod template.
- Context, naming and supported recipe patterns are accurately classified with positive and negative tests.
- Full loaded registry discovery is queryable through bounded search/pagination.
- All advertised mechanics are real and server-verified on the same output; RED/UNKNOWN/ordinary statuses are correct.
- Compatible actual stack state, especially battery charge and existing enchantments, is applied and persists.
- Chosen visual size survives the complete item texture pipeline; 16×16 remains the default.
- Recipe/design provenance and same-concept variation data persist and synchronize.
- Debug commands and deterministic tests cover the supported system.
- Exact-head CI is green and client, dedicated-server, multiplayer and save/reload runtime gates have evidence.
- Owner reviews and explicitly accepts Stage 1.

Only after this gate may Stage 2 work begin. Stage 3 must not be invented.

## 5. Evidence and status discipline

Every completed item must link to the exact code commit, test command/output, workflow run, and runtime evidence where relevant. Use:
- `PASS` — executed and passed on the stated SHA.
- `FAIL` — executed and failed; record exact output.
- `NOT TESTED` — not executed.
- `SOURCE CONFIRMED` — verified by code inspection only.
- `REQUIREMENT` / `PLAN` — owner intent or proposed work, not an implemented feature.

Never mark a feature complete because a design document describes it, a build passes, or an AI says it worked.

## Current execution ledger — 2026-12-25

### Package H — BUG-20261224-001 Visual Architect adaptive item resolution
- Status: IMPLEMENTED IN SOURCE / EXACT-HEAD CI PENDING at recorded HEAD 9bcbbe2a13b078d173fe9047c1244625009a573a.
- 16x16 remains the default; reasoned 24x24 and 32x32 are supported. Legacy provider/callers remain 16x16.
- Resolution now flows through planner → image prompt → pixelizer → sprite pipeline → texture storage → AICraft CustomData.
- Deterministic fixtures cover all supported sizes, fallback processing, repeated normalization and legacy response defaults.
- CI runs: 51747327698 (push), 51747330385 (pull request), both for the exact recorded SHA when started. Check completion before marking build/verification PASS.
- Minecraft renderer/client, dedicated server, save/reload, reconnect, sync and modpack runtime are NOT TESTED.
- This package does not close any other Stage 1 work package.

Next coding packages must continue in the existing original-mod integration branch and must preserve the above dimension contract.

### Addendum — Package H exact-HEAD CI result (2026-12-25)

- Code-bearing SHA 9bcbbe2a13b078d173fe9047c1244625009a573a: PASS on push run 51747327698 and PR run 51747330385.
- Gradle build, configured verification tasks, untouched original reference inclusion and artifact upload all completed successfully.
- Artifact 17833281790; built JAR SHA-256 413ceef2007963955c1d383d7faa3f7dd7372fe6b8d649a025a0ed1a8558218b.
- This is a compilation/automated-check PASS only. Minecraft runtime, networking, visual review, save/reload/reconnect and modpack tests remain NOT TESTED.
- Current implementation branch tip may advance for documentation-only updates. Keep code-bearing SHA separate from the newest branch/PR tip and refresh checks for any newer head.
- Package H is not a Stage 1 completion gate by itself.

### Package I — Fresh AICraft armor equipment adapter (2026-12-25)

- Status: SOURCE IMPLEMENTED; exact-head CI and runtime checks PENDING.
- Adds dedicated AICraft ArmorItem bases for all four equipment slots.
- Resolves a registered ArmorItem template to the matching fresh AICraft output; validates recipe pattern, template slot and output slot.
- Copies effective attribute modifiers and max durability; copies actual damage/dye/trim only when the exact selected armor ItemStack is an actual ingredient. Records default-template vs actual-stack source.
- Worn texture uses the first registered template armor layer. Multi-layer template overlays remain partial and are explicitly marked in provenance.
- Uses 1.21.1 Equipable, not the later EQUIPPABLE component.
- /aicraft debug selftest now runs a live registry ItemStack test for all four slots plus a mismatch case; not yet executed in a live world.
- Root item tag packaging was fixed by adding root data/ into processResources under JAR /data/. Verify exact JAR entries after latest CI.
- First exact-head build failure at a08eee5 was missing import AICraftArmorItem in GeneratedItem.java. Fixed at a15e279; both build workflows succeeded on a15e279. A further data-resource packaging patch produced b9b2ebf; latest workflows are the authoritative status for that HEAD.
- Still NOT TESTED: actual game equip/render, multi-layer custom armor, repair/enchantment behavior, save/reload, reconnect, resource reload and multiplayer. Package I does not close Stage 1 as a whole.

### Package I — exact build and artifact verification update (2026-12-25)

- Code SHA 094ff0d9654fa873d5566a640090da46c92a7555: push Build run 51753899833 PASS.
- Artifact 17836226103 downloaded and inspected. JAR SHA-256 e5bdb090eb2229f971c254cb133d16181b65f6e480e6c43ed9653d39aef0fe59; 700,681 bytes; 384 entries.
- Manual JAR inspection confirms all four armor models, four slot tags, four slot-specific enchantable tags, durability, dyeable, and trimmable_armor tags are packaged.
- Original reference included in artifact with exact canonical SHA-256.
- PR Build run 51753902677 still IN_PROGRESS at note time. Client/server runtime and live debug selftest remain NOT TESTED. Multi-layer armor texture support remains partial.

## Package J — structured nine-slot recipe provenance v2 (2026-12-25)

- Status: SOURCE + exact-head Build/Verification PASS at b8292d50dd99c26c1f4680abe9cc0732c6ade9ba.
- Push run 51756084181 PASS; PR run 51756091214 PASS.
- Artifact 17836283966; ZIP SHA-256 959125977dec939a90faab0a508e8b97cdce486f18615741fb5f677f58db86a8.
- Mod JAR 706,426 bytes; 384 entries; SHA-256 46f20577db23c1f59d870d28a08693ad7c7f431f07903d1bb0c8ac2ed1abb037.
- All 9 slots, exact IDs/classes/counts/damage, roles, structured active/stored enchantments, attribute summaries, bounded components/CustomData provenance and per-stack energy state are persisted.
- /aicraft debug provenance reads stored snapshot from held output.
- Fix recorded: SHA 2aad9cec failed because snapshotText helper had been dropped; restored in b8292d5, exact-head push and PR both pass.
- Runtime command/selftest, save/reload, reconnect, network sync and multiplayer remain NOT TESTED.
- Next package: common transfer outcome records APPLIED / PRESERVED_NOT_APPLIED / MISSING / UNKNOWN with exact source slot/ID/reason.

## AUDIT-20261225-001 — actual implementation status (2026-12-25)

The complete point-by-point audit is in docs/ENGINEERING_NOTEBOOK.md under AUDIT-20261225-001. Overall conclusion: Stage 1 is NOT complete.

- RED/MISSING display: implemented path, but intent/adapter coverage incomplete; UNKNOWN remains yellow and must not be green.
- Fresh AICraft outputs: implemented for ordinary item/block paths; special-book modifier intentionally edits an existing AICraft target only.
- Template index: all loaded registered Items/Blocks are indexed locally; AI prompt is capped to 80 item + 48 block candidates and has no search/pagination/cursor flow.
- Pattern matching: pickaxe/axe/shovel/hoe + four armor patterns, mixed pickaxe. No staff/rod pattern or generic learned pattern coverage.
- Adapters: dynamic item/tools, food, brush, armor slots and dynamic block. Broad mod-specific/staff adapters not implemented.
- Recipe context and snapshot v2: foundation present, but unified per-field transfer ledger and complete provenance are missing.
- Energy/enchantments: implementation paths exist; foreign energy APIs and in-game persistence/sync remain unverified. Normal pre-enchanted pickaxe transfer lacks a dedicated live fixture.
- Visual Architect 16/24/32: source and CI pass; live rendering not tested; craft-example input/retrieval not implemented.
- Million-example dataset/training: NOT IMPLEMENTED.
- Same-concept repeat variations: NOT IMPLEMENTED.
- Full debug suite: PARTIAL; no search pagination, quality/model/budget trace, variation, complete transfer outcome or network/persistence diagnostics.
- Full original binary behavior parity, client/dedicated server, multiplayer, save/reload and modpack runtime: NOT TESTED.
- Latest audited branch tip e17753e3baead1d55d702a5e2459e48f57882bd7 is documentation-only after code-bearing Package J SHA b8292d50dd99c26c1f4680abe9cc0732c6ade9ba. Latest tip CI push 51756522784 and PR 51756528895: SUCCESS. main remains untouched; PR #14 remains draft.


## Package K — field-level transfer outcome ledger (2026-12-25)

- Source implementation added on `chief/restart-2.0.0-from-original`; latest implementation/test commit `b4f4f1bdefedd046ef9db8cb774238e6524b4483`.
- `aicraft.transferOutcomes` schema v1: field, APPLIED / PRESERVED_NOT_APPLIED / MISSING / UNKNOWN, source slot, source registry ID, source/output summaries, reason, adapter ID.
- Ledger capped at 128 entries with explicit truncation marker.
- Durability ratio mapping recorded; CustomData and generic attributes are explicitly provenance-only, not applied.
- Ambiguous multi-source state is UNKNOWN; old first-stateful-ingredient fallback removed.
- Energy capacity and actual ingredient charge are separate outcomes; template-only empty capability is not reported as transferred charge.
- Per-enchantment outcomes added; special stored enchantments are explicitly not applied unless routed through the special-book path.
- `/aicraft debug provenance` now prints field outcomes and source details.
- VerificationSuite source-contract tests added; exact-head push run 51758240963 and PR run 51758249318 were IN_PROGRESS at note time. Refresh before marking PASS.
- Runtime battery/enchantment/durability transfer, save/reload, reconnect, sync, client/server and multiplayer: NOT TESTED.
- **Stage 1 remains NOT COMPLETE.** Do not issue final gameplay-test build.

## Package L — catalogue-driven planner and BrushItem output (2026-12-25)

- [x] Bounded deterministic search pages for complete loaded registered item/block catalogue.
- [x] AI discovery protocol for up to three additional 20-entry catalogue pages; rejects repeated pages and exact-ID invention.
- [x] Search vocabulary expansion for Russian terms such as посох, жезл, кисточка, кирка, лопата.
- [x] Each of the nine prompt slots carries exact position, source stack description, semantic role and evidence origin.
- [x] DiggerItem template requires matching Pickaxe/Axe/Shovel/Hoe recipe shape and corresponding native subtype before verification.
- [x] Unadapted specialized subclasses are not silently green as generic AICraft items.
- [x] Special/turquoise modifier book requires exact registration and valid special-book + existing AICraft target pair.
- [x] Brush pattern maps bristle, core material and handle roles; AI prompt gets this exact pattern.
- [x] BrushItem candidates get ranking priority for a Brush recipe.
- [x] New AICraft MainBrushItem output is checked for inherited archaeology brushing behavior.
- [x] Debug lists trusted inspection adapters separately from fresh AICraft output factories.
- [ ] Current exact-head Package L Build: push run 51761745115 pending at time of this record. Do not mark PASS until completed.
- [ ] Run `/aicraft debug selftest` in a launched game, including the generated BrushItem fixture.
- [ ] Confirm actual brush use on archaeology blocks in client/server.
- [ ] Implement real example dataset, similarity retrieval, model training and evaluation; no million-example corpus exists yet.
- [ ] Persist same-concept variation IDs/seeds and expose repeat-craft variation selector.
- [ ] Add trusted output/mechanic adapters for supported modded staff/wands/rods and unique mod items.
- [ ] Universal CustomData/attribute semantics and foreign energy integrations.
- [ ] Battery charge, durability, active enchantments, save/reload, reconnect, sync and multiplayer tests.
- [ ] Full original 2.0.0 binary parity and client/dedicated-server/modpack acceptance.
- **Stage 1 remains incomplete; do not send a final gameplay-test build.**

## Package M — trusted AICraft output contract (2026-12-25)

- [x] Explicit compiled template-output adapter contract from exact registered source Item to new output.
- [x] AI must select exact listed `output_adapter_id` when the selected template offers one; unknown/incompatible IDs fail closed.
- [x] Reject output adapters that return an unrelated Item not implementing `AICraftGeneratedOutput`.
- [x] Generated output identity callback writes/validates ID/name after recipe and transfer provenance.
- [x] Remove stale nested AICraft metadata from a fresh adapter output while retaining other mod CustomData.
- [x] Shared red mechanic-name state applies to MainItem, brush and armor outputs.
- [x] Exact final generated output can be checked by separate trusted mechanic inspector.
- [x] Late mechanic adapter registration refreshes cached registry index.
- [x] Server selftest exercises full GeneratedItem.makeItem through temporary template adapter, identity/name/status and invalid outputs.
- [x] Documented third-party adapter integration contract in `docs/TRUSTED_ITEM_ADAPTERS.md`.
- [ ] Exact-head push Build 51766087108 and PR Build 51766092873: pending at this update.
- [ ] Real modded staff/wand/rod integrations and actual per-mod mechanics are still absent until mod authors register/test them.
- [ ] Actual launched Minecraft brush/staff interaction, output identity/name rendering, battery/enchantment save/reload, client sync, reconnect, dedicated server, multiplayer and modpack tests.
- [ ] Million-example corpus/retrieval/training/evaluation; repeat-concept variation IDs/seeds.
- [ ] Broad custom-data, attribute and foreign-energy transfer; original binary parity.
- **Stage 1 remains incomplete; no final gameplay-test build yet.**


## Full owner-list audit — 2026-12-25

The complete item-by-item matrix and evidence boundaries are recorded in docs/ENGINEERING_NOTEBOOK.md under FULL OWNER REQUIREMENTS AUDIT — STAGE 1. Overall status: **~50%; Stage 1 NOT COMPLETE**.

Package M correction: stale brush test expected fixed adapter ID; changed to actual BrushItem output behavior. Push 51766864913 and PR 51766869078 both PASS on PR head 079cbcb486dc53e52233e78f7785f685fb0be62c. No in-game runtime acceptance has yet been done.

Audit execution rule: do not stop at inspection. While checking code, compare to this list and implement the next safe missing checklist item; add tests, update BRANCH_STATUS, archive and Issue #5.


## Package N — staff/wand recognition (2026-12-25)

- [x] Separate 9-cell Staff pattern: crystal/gem focus at 0; staff shaft handles at 4 and 8.
- [x] Separate 9-cell Wand pattern: crystal/gem focus at 1; wand handle at 4.
- [x] Reject ordinary plank/tool/food/handle as staff/wand focus; accept registered gem/crystal/metal and supported magical ingredients.
- [x] Pass STAFF_FOCUS / STAFF_SHAFT / WAND_FOCUS / WAND_HANDLE semantic roles to the AI prompt.
- [x] Request-aware matcher prevents staff/wand silhouette misclassification as shovel or each other.
- [x] Require trusted mechanic inspection on exact output for staff use/wand casting; no inspector -> UNKNOWN/RED.
- [x] Add runtime ItemStack selftest and VerificationSuite positive/negative/Russian-name fixtures.
- [x] Fix C-focus result material recording in both matcher overloads.
- [x] Exact-head Push 51768360283 PASS / PR 51768367645 PASS.
- [ ] User in-game checkpoint: run /aicraft debug selftest; test brush, Staff pattern and Wand pattern in backup world.
- [ ] Actual per-mod staff/wand output + mechanic adapters.
- [ ] Million craft dataset/training/retrieval; persisted repeat-concept variations.
- [ ] Energy/enchantment and other field transfer runtime persistence/sync; full parity/client/server/modpack acceptance.
- **Overall owner-list estimate ~51%; Stage 1 remains incomplete.**


Latest Package N branch-head confirmation: BRANCH_STATUS-only commit `a3e353b23d88c441752201c5242695b0104323b3`; exact-head Push 51768698071 PASS and PR 51768703824 PASS. Refreshed artifact 17841028404, JAR SHA `300b4c8e8e147f4fb9ccb3d18e5a481611284951b0ec06718d8f0b8bd6989177`. Package is the current owner gameplay-test checkpoint.


## Package O — ITEM/BLOCK separation and 2.0.0 legacy response compatibility

- [x] Exclude all BlockItem wrappers from generation-allowed ITEM candidates while retaining the exact registered Block in the BLOCK catalogue.
- [x] Restore original safe legacy normalization when original provider responses omit newer implementation ID fields.
- [x] Keep explicitly supplied unknown legacy implementation IDs rejected.
- [x] Include concrete server validation reason and ITEM/BLOCK selection correction in the retry prompt.
- [x] Add BlockItem/Block catalogue and old standard/food fallback fixtures to `/aicraft debug selftest`.
- [x] Add VerificationSuite source-contract checks for both reported errors.
- [ ] Exact-head Push and PR Build must both pass before a new owner retest package is offered.
- [ ] Owner must retest the reported block/item and legacy-provider cases in game; retain `latest.log` if either recurs.

The two fixes do not establish full original parity or close Stage 1. Overall owner-list estimate remains ~51%; Stage 1 NOT COMPLETE; PR #14 Draft; main untouched.


## Package O — final build verification

- [x] Fix missing `MainItem` import found by first exact-head compile.
- [x] Exact code head `1aea68f543d23d6b8d76686ed4959177b31debe2`: Push Build 51770387174 PASS.
- [x] Same exact code head: PR Build 51770393168 PASS.
- [x] `verifyModLogic`: `BlockItem catalogue separation and original legacy fallback: PASS`; all focused regression checks passed.
- [x] Package artifact 17843135088 downloaded and inspected; JAR/ZIP checksums and unchanged original reference JAR checksum verified.
- [ ] Owner gameplay retest in Minecraft: block concepts route through BLOCK and create fresh AICraft blocks; `/aicraft debug selftest`; original legacy provider format succeeds without an unregistered-legacy error.
- [ ] Record actual owner runtime results/latest.log before claiming the screenshot issue is fully resolved.

Stage 1 remains incomplete; overall owner-list estimate ~51%; PR #14 Draft; main untouched.

## Package P — repeat-concept variation continuity (2026-12-25)

- [x] Persistent SavedData history keyed by player/concept/exact 9-slot positional recipe fingerprint.
- [x] Bounded history: 512 global records and up to 8 retained variants per concept/player/grid.
- [x] Monotonic variant index derived from max saved index after history trimming.
- [x] Store output ID, name, exact template registry ID, output item ID, visual summary, variation index, seed and timestamp.
- [x] Feed previous designs and variation seed to local GPT planner; explicitly preserve same concept and mechanics.
- [x] Prompt uses normalized base concept, not the suffixed result ID.
- [x] Repeated normal craft creates separate `-vN-playerKey` output and visible `(Вариант N)` label.
- [x] History committed only after crafting table accepts/arms the output.
- [x] Special book modifier and identity-preserving manual regeneration stay excluded.
- [x] Add `/aicraft debug variations`, fingerprint selftest and VerificationSuite continuity contract.
- [x] Exact-head Push Build 51770387174 PASS; PR Build 51770393168 PASS (code SHA `1aea68f543d23d6b8d76686ed4959177b31debe2`).
- [ ] Owner runs `/aicraft debug selftest` in a live NeoForge 1.21.1 world.
- [ ] Owner crafts same concept/grid three times and confirms distinct IDs/names/history #1/#2/#3.
- [ ] Owner restarts server and verifies history survives.
- [ ] Owner tests two players with same concept/grid do not overwrite variant identities.
- [ ] Owner confirms old special-book and manual regeneration behavior unchanged.
- [ ] Add a UI selector for several variation choices simultaneously (current implementation auto-generates the next variant on repeat).
- [ ] Pass previous variants to legacy remote proxy, only if its API can be extended without breaking old 2.0.0 compatibility.
- [ ] Millions-example corpus/retrieval/training/evaluation and all other Stage 1 gaps remain open.

Owner-test artifact: `17843135088`. Mod JAR SHA `5ab53e4a5c4c3a89eea2afc93f072e8854e598aff0ae9c95f98566a03164c4c9`; ZIP SHA `9df2d74702aade8178a2c2ae326382b66580170f4216d0005e015fbfad30cab4`. Overall owner-list estimate ~52%; Stage 1 NOT COMPLETE.


## Owner clarification + Package R — exact block-template implementation and real NeoForge testing (2026-12-25)

**Owner's explicit requirements (must persist across all future handoffs):**
1. Preserve and restore ALL original AICraftingTable 2.0.0 behavior: original table/menu/UI, 3x3 recipe flow, three ideas, selection/result slot, vanilla/modded item/food/brush/block outputs, recipe/remainder behavior, generated textures/resources, saved data, networking, synchronization, persistence, commands, and provider compatibility. Do not call the restart complete while any original feature is missing or unverified. Do not replace the original design with a generic recipe picker.
2. For every selected BLOCK template, pass and preserve its exact namespaced `Block` registry ID, not the corresponding `BlockItem`. Resolve the exact selected Block from the complete loaded BLOCK catalogue. Do not guess an arbitrary first catalogue entry or silently switch to another template.
3. Generate a fresh AICraft block output (`AIBlockItem` backed by a registered AICraft `AIPlacedBlock`), never return/copy the original vanilla/mod BlockItem or a template stack.
4. The selected template must materially control every supported aspect of the generated block: structural family/shape (cube, plant/cross, slab, stairs, fence, wall), texture treatment, and source-evidenced supported native properties (mineable tool, hardness, light, sound, flammability and applicable transparency). Template class/property facts must override invented AI guesses where the adapter supports them.
5. Required base placement must be checked on the exact fresh output before GREEN. Candidate/idea inspection before generation must stay UNKNOWN, not green. GREEN only when all requested/supported mechanics are proven on the same fresh output. Unsupported BlockEntity, storage, machine, automation, interactive or other specialized behavior remains MISSING/UNKNOWN/RED; never fake it based on the template name.
6. Exact whole-word intent detection is required: `Блок высокой травы` is a block request; `Блокнот` is not. Explicit BLOCK requests must bypass stale cached ordinary-item results. Ordinary item requests must retain their original path.
7. Keep the original remote provider request/response contract intact. Do not invent an API endpoint. If its legacy result only contains one image, document that it cannot provide the richer three-face plan; use a constrained fallback without claiming local-planner parity.
8. The user explicitly asked to reach at least 60% of the full Stage 1 owner checklist, but do not inflate percentage: advance from ~52% only after verifiable source/test/runtime evidence and keep all unfinished gates visible.
9. The user requires an interactive full Stage 1 list showing EVERY owner requirement, each with `✓` (verified), `~` (partial/unverified), or `—` (not implemented), preferably in a grid/table with editable checkboxes and persistent user marks. The list must not treat CI as live acceptance.
10. User explicitly requested an isolated testing/archive branch named `start testing`. Git branch naming cannot contain a space, so the actual branch is `start-testing`. Keep PR #14 Draft and never merge or modify `main` without owner permission.
11. User requested a real stress/runtime test using Minecraft 1.21.1 + NeoForge. Do all feasible automated, dedicated-server, GameTest and integration/runtime execution. Explicitly report any client GUI/auth limitation; do not claim a full client stress test unless a client was actually launched and exercised.
12. Every clarification, observed error/screenshot, root cause, unsuccessful attempt, corrective edit, exact commit, CI result, artifact hash, test boundary and remaining limitation must be recorded in this project memory, the implementation status, and Control Room Issue #5. The owner explicitly corrected that updates must go into PROJECT MEMORY, not only assistant memory.

### Reported block-crafting failure history
- Earlier error: `A BlockItem is a block template, not an item output. Select its exact BLOCK registry entry.` Root cause: BlockItem wrappers were allowed into the ITEM candidates. Fix: reject BlockItem as ITEM candidate while retaining its paired Block in BLOCK catalogue.
- Earlier error: `AI selected an unregistered legacy implementation`. Root cause: old 2.0.0 provider's legacy `item_class` was copied into strict newer `implementation_id`, bypassing legacy standard/food normalization. Fix: preserve safe old fallback while rejecting explicitly unknown IDs.
- Owner then reported a block UI tooltip: `AICraft: MISSING ... UNKNOWN is not verified. Block placement: MISSING — The selected implementation does not expose the required behavior.` Root cause investigation: ideas used ITEM-only `ItemMechanicValidator.inspectIdea` for block candidates, so exact Block registry identity was not being selected/passed. Legacy remote provider routing was item-only and could create `MainItem`; explicit block requests need the distinct block generator.
- Additional discovered risks: old cached ordinary-item result could bypass block generation; `Блокнот` could match substring `блок`; weak plant-image grid detection could reject otherwise usable legacy image; block classes such as slab/stairs/fence/wall/bush must not be silently forced into cube; non-occlusion must not be equated with transparent pixels; a candidate's compatibility is not proof that the new output actually implements it.

### Package R — implementation state at current head
**Current code HEAD:** `414edc4973b874e7d3a3400ae47ab8c91d59d5ae`.
**Testing branch:** `start-testing`, currently points to the same HEAD. **Implementation source branch:** `chief/restart-2.0.0-from-original`.
**PR #14:** OPEN / DRAFT, base `main`. `main` untouched.
**CI/runtime status for Package R:** NOT YET VERIFIED at current HEAD. Prior Package Q CI PASS (`8d070efe77c5b27666798ffa61caf6d6be5df957`, Push `51775206865`, PR `51775214362`) does NOT validate the subsequent Package R code.

### Source changes currently present but not yet exact-HEAD verified
- `ItemIdeas` uses BLOCK-specific inspection for block concepts instead of the ITEM-only scanner and stores the candidate implementation ID.
- `BlockOutputIntent` resolves a selected exact BLOCK ID first, with controlled concept/recipe matching; preserves native supported shape families and can map actual source BlockState properties (tool, destroy speed, light, sound, flammability, selected transparency treatment) into a new GeneratedBlock.
- Structural-family enforcement maps a selected slab/stairs/fence/wall/bush template to supported AICraft slab/stairs/fence/wall/CROSS output families; specialized unsupported subclasses and BlockEntity templates remain MISSING/UNKNOWN.
- Local `GPTBlockGenerator` is instructed to use the selected template shape and the exact source native properties after the model texture plan, rather than letting AI override trusted facts.
- Legacy remote block route still uses the original `ItemRequest(craftingGrid,id,name)` and returned image; it must be checked that the common selected-template adapter is actually applied in that route.
- `AIBlockInstaller` checks the exact new AICraft `AIBlockItem`/`AIPlacedBlock`, records base placement, compares supported template properties against output, and does not let UNKNOWN hide a known MISSING property. Tooltips can show verified placement while other required mechanics remain missing.
- Added source/runtime VerificationSuite assertions for block idea routing, selected template identity, property mapping, placement gate and fail-red mismatch behavior. These tests still require exact-head execution.
- Transparency logic was corrected so non-occluding structural shapes do not automatically become transparent pixel textures.

### Immediate next actions (do not stop at the audit)
1. Run the full Gradle build and `verifyModLogic` on exact current HEAD, fix all compile/test failures before packaging.
2. Confirm block selection flows from idea -> candidateImplementationIds -> exact BLOCK descriptor -> GeneratedBlock.templateRegistryId -> generated BlockItem -> installer validation. Cover vanilla and arbitrary registered mod Block IDs.
3. Ensure both local and legacy provider routes apply the same trusted exact-template property adapter. If the legacy image path cannot realize the selected structural model, keep the affected mechanic red and explain the exact missing support instead of pretending parity.
4. Add/execute live fixtures for stone, tall grass, slab, stairs, fence, wall, glass, a representative BlockEntity chest and a modded Block. Assert native supported properties match; specialized mechanics stay red; actual output is fresh and placeable.
5. Strengthen installer selftest to prove both correct output -> VERIFIED and mismatched selected-template properties -> RED/MISSING on the exact output. Ensure the test's template metadata key and tooltip descriptions match current runtime code.
6. Compare original 2.0.0 classes/resources/recipes/UI/packets/runtime feature behavior against the immutable reference JAR, classify every regression and restore missing behavior surgically.
7. Create the complete interactive Stage 1 requirements matrix from the canonical owner checklist/spec; retain `✓ / ~ / —` semantics and a separate runtime evidence column.
8. Run exact-head Push and PR CI, download and inspect the artifact, verify both JAR checksums and unchanged original reference JAR.
9. Attempt NeoForge 1.21.1 server/GameTest runtime stress in the available Java 21 environment. Record environment, command, run logs, test counts, durations, crashes, tick/heap metrics if measurable. Do not claim a graphical client test if unavailable.
10. Update all canonical memory/status files and Issue #5 after every meaningful change. Target 60% only by closing evidence-backed Stage 1 items; overall progress stays ~52% until additional acceptance work is actually verified.

### Required status vocabulary
- `✓` = implementation plus relevant automated/source checks verified; use an additional separate `LIVE PASS` only when real Minecraft behavior has been executed.
- `~` = partial implementation, source-only, automated-only where runtime is required, or compatibility is not yet complete.
- `—` = no implementation/evidence yet.
- Keep CI PASS, source confirmed, server runtime, client runtime, save/reload, multiplayer and owner acceptance as distinct evidence levels.


## Owner test-environment requirement — 2026-12-25

- [~] Maintain a dedicated `start-testing` branch and port every candidate code/JAR to it for each test cycle. The branch exists and has a server smoke workflow; exact-head build/runtime results must be verified every time.
- [—] Download and launch a complete Minecraft 1.21.1 + NeoForge 21.1.244+ client in a real graphical environment. Local container is blocked by unavailable network DNS and missing GPU device; no client run claimed.
- [~] Launch the actual NeoForge dedicated server in CI and retain startup/latest logs. Workflow added; awaiting observed pass.
- [—] Drive in-game commands/GameTests against the running world for table open, 3x3 input, idea generation/selection, item/food/brush/block output, block placement and mechanic inspection.
- [—] Original 2.0.0 behavior parity under real runtime: recipe/ghost recipe/remainders, save/load, networking/client sync, commands/config/provider fallback.
- [—] Stress tests: repeated crafting, many generated blocks, save/reload, reconnect/multiple players and error recovery.
- [~] Every meaningful issue/fix/result recorded in archive memory and Control Room Issue #5.


## Owner-provided Minecraft test instance packaging — 2026-12-25

- [✓] Inspect both uploaded minecraft.zip and minecraft.rar; confirm matching world/config/options contents (only difference is empty ZIP downloads/log.json).
- [✓] Confirm supplied profile is Minecraft 1.21.1 / NeoForge 21.1.268 and original logs show its mods folder was empty.
- [✓] Build a candidate AICraft JAR on the start-testing code line; build run 51781337304 PASS. Verify the JAR metadata accepts NeoForge >= 21.1.244 and Minecraft 1.21.1.
- [~] Prepare a clean downloadable instance archive with only top-level minecraft/, put AICraft JAR into minecraft/mods/, keep supplied config/options/world and one concise README; exclude source, Gradle, archive duplicates, reference JAR, stale logs/caches.
- [~] Run real dedicated-server commands against a disposable copy of supplied world (workflow was updated; await its result). Verify AICraft debug fixtures, template catalogue, table BlockEntity and persistence.
- [—] Launch the supplied graphical client and interact with AI crafting table GUI with a real player and 3x3 recipe; obtain ideas from provider, select block, inspect generated output and place it. This remains unverified and is not substituted by server/console checks.


## Runtime harness follow-up — 2026-12-25

- [✓] Replace unreliable runServer stdin/FIFO command delivery with a system-property-gated harness dispatched from NeoForge ServerStartedEvent.
- [~] Execute live server audit, 3x3 table inventory/generation authorization, fresh stone-template AICraft block install, FakePlayer useOn placement, metadata checks, and save/reload verification. Harness implemented; exact-head CI still needs to pass.
- [—] Actual graphical player GUI/network interaction and external AI provider idea/image response remain untested. The deterministic block texture fixture is not an AI-generated image.
- [—] Do not increase Stage 1 feature completion based on a test-harness change alone.


### DEC-20261225-013 correction — live selftest constructed unregistered Item after registry freeze (2026-12-25)

The first in-server harness runtime run on HEAD a3d32d2d266aed18f953cae4f5f708eaa3cabc2e successfully started the supplied world testing and reached the actual /aicraft debug audit command. The audit failed immediately in AICraftDebugCommand.runSelfTests at the arbitraryMaterials fixture: three calls to new Item(new Item.Properties()) attempted to allocate intrusive holders after BuiltInRegistries had frozen, throwing IllegalStateException: Registry is already frozen. Exact stack: RuntimeSmokeTest.runCommand -> AICraftDebugCommand.runFullAudit -> runSelfTests line 885 -> Item.<init> -> MappedRegistry.createIntrusiveHolder.

This was a real in-game debug-test defect, not a NeoForge startup or generated-block failure. Replaced the three unregistered runtime Item constructors with three distinct registered vanilla Item identities (Items.PAPER, Items.CLAY_BALL, Items.FEATHER), preserving the tested contract that three distinct untagged non-tool identities are accepted in the pickaxe head slots. The test still checks distinct registered Item identity and the actual recipe matcher. Patched both chief/restart-2.0.0-from-original and start-testing; test branch commit 6b0e4fe837402aaf3846f46e956f2693798c1557, implementation branch commit 86d75778e310fbcff6181609989f65048833209b.

Exact new Build and runtime run results must be checked before claim. This fix corrects the actual server debug selftest; it does not yet prove player GUI/AI-provider responses.


### DEC-20261225-014 — distinguish normal enchanted-book transfer from special AICraft book modification (2026-12-25)

The 6b0e4fe runtime harness passed the registry-backed material fixture and proceeded into the real /aicraft debug audit, then failed at the existing enchanted-book transfer fixture. Exact stack: RuntimeSmokeTest.runCommand -> AICraftDebugCommand.runFullAudit -> runSelfTests line 1017 -> GeneratedItem.makeItem line 178. The recipe uses a normal vanilla EnchantedBookItem with stored enchantments plus a vanilla Diamond Pickaxe target. ItemStackArray.hasBookModifierWithTarget() correctly recognizes this as a normal enchanted-book ingredient, but GeneratedItem.makeItem had a second unconditional target-preservation check that required the output stack itself to be exactly the existing target and already MainItem. This wrongly applied the special-book identity rule to normal enchantment transfer and threw before the transfer assertions.

Fixed by applying the exact target identity check only when specialBookModifier is true (the special book path that intentionally modifies an existing generated AICraft target). Ordinary enchanted books now continue through the fresh output adapter and transfer their stored enchantments to the new item. The existing live debug fixture checks Efficiency III, Unbreaking II and preserved Mending I. Patched both implementation and test branches: implementation e3903a6f80693cd21d116624cce66abfefa8b664, start-testing 11cd50f9f85547a8d1574a67072d3e4af63990ba. New Build and runtime smoke workflow runs are pending. Do not claim enchant transfer or full runtime pass until exact-head CI succeeds.


### DEC-20261225-015 — remaining RuntimeImplementationCatalog adapter fixtures also constructed late Items (2026-12-25)

The 11cd50f runtime run successfully passed the ordinary enchanted-book transfer fix far enough to execute the full debug audit, then failed at RuntimeImplementationCatalog.selfTestAdapterDispatch line 818: it created a new unregistered Item after BuiltInRegistries was frozen. Inspection found a second same defect in selfTestOutputMechanicAdapterBridge line 881. Both tests only need a stable exact Item identity to test adapter dispatch, not a bespoke intrusive Item instance.

Replaced the adapter-dispatch fixture with registered Items.PAPER and the exact-output bridge fixture with registered Items.CLAY_BALL. The fixture adapters still compare by object identity and receive an exact ItemStack, so the trusted-adapter binding assertions remain meaningful while the tests no longer mutate frozen registries. No gameplay adapter behaviour was loosened. Patched implementation branch at c8e78429f89587e11d6eec5a99f6e6b113bda2ec and start-testing branch at 256844e64b0f25de108731f3ee7a73472cfdbf8e. New exact-head Build/runtime runs must pass; prior server boot succeeded and all previous checks up to this point were reached, but block crafting/place/save/reload still has not run.


### DEC-20261225-017 — Minecraft test profile readiness audit (2026-12-25)

Owner asked whether the `start-testing` Minecraft instance is ready. Verified current branch HEAD `be115953a6e137e316032fcd5727fc0bebfe8379`; its 231 `src/**` blob hashes are identical to source candidate `256844e64b0f25de108731f3ee7a73472cfdbf8e`. The last completed Build on that source passed (run `51784277588`), but its real NeoForge server runtime smoke failed (run `51784277624`). The dedicated server itself started and loaded supplied save `testing` (server log `Done`), resource audit 47/47 passed, runtime catalogue 1,347 item and 1,067 block entries passed. However the live `aicraft debug audit` failed six checks:
1. Accept three arbitrary untagged distinct material Item identities.
2. Live catalog separates BlockItem from BLOCK templates, preserves legacy fallback and rejects TNT.
3. Real efficiency enchantment transfers from an enchanted book to a compatible pickaxe.
4. Verified Elytra flight capability is described in item Lore.
5. Live staff/wand patterns require a real focus and preserve separate shaft/handle roles.
6. AI-selected trusted template output adapter creates a fresh AICraft stack and rejects unknown IDs.
Because audit fails, integration harness stops before the controlled 3x3 recipe result, fresh AICraft block placement and save/reload. Those are NOT verified. Current newer Build run `51784576863` and runtime run `51784576890` on docs/cleanup-only HEAD `be115953...` were still in progress at last check; source blobs unchanged so they do not represent a new code candidate.

The `minecraft/` supplied world exists (`minecraft/saves/testing/level.dat` present) and duplicate upload archives have been removed, but tree inspection confirmed there is no `minecraft/mods/` directory and no AICraft JAR installed. Therefore the profile is NOT ready as a downloadable modded instance or owner gameplay test package. The real server boot under Gradle runServer is proven, but no graphical client launch/player GUI or live external AI provider call has been performed. Next: diagnose/fix each failed audit check, rerun CREATE and VERIFY until both pass, then put the exact passing JAR into `minecraft/mods/` and prepare a clean ZIP with only top-level `minecraft/`.


## M. Full Minecraft client + dedicated-server runtime acceptance (owner clarification, 2026-12-25)

This section separates installation evidence from actual client/server runtime evidence. Never collapse these into one PASS.

- [x] **PASS — full vanilla client file installation:** Minecraft 1.21.1 client JAR, metadata, libraries, asset index and 3,890 asset objects verified on the ephemeral CI runner.
- [x] **PASS — NeoForge client profile installation:** official NeoForge 21.1.268 installer checksum verified and client profile installed.
- [x] **PASS — exact AICraft JAR staged for client/server tests:** JAR placed in ephemeral client and dedicated-server `mods/` folders; this is staging only, not client-side loading proof.
- [x] **PASS — standalone dedicated-server runtime:** official NeoForge 21.1.268 server booted with AICraft and the disposable copy of `testing`; `online-mode=true`; reached `Done`; accepted `stop`; saved world dimensions. Evidence: workflow 51788154528.
- [ ] **NOT TESTED — actual graphical Minecraft client launch:** current workflow explicitly did not attempt authentication or interactive GUI launch.
- [ ] **NOT TESTED — client main menu, client-side mod discovery, texture/resource rendering and GUI loading.**
- [ ] **NOT TESTED — client player joins the dedicated server, loads the test world and exercises the original table/menu/3x3/ideas/result interactions.**
- [ ] **NOT TESTED — actual client/server packets, player reconnect, multiplayer and client-side persistence behavior.**
- [ ] **NOT TESTED — actual external AI provider response from the in-game client.**
- [ ] **NOT VERIFIED — controlled generated-block craft, fresh output, placement and save/reload:** current live audit aborts before the harness reaches these stages.

Evidence and exact current runs:
- Full installation + standalone-server workflow: [51788154528](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51788154528), SUCCESS.
- AICraft live runtime audit: [51788154524](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51788154524), FAILED at 34/40 because six named live assertions fail. Do not treat 34/40 as the overall Stage 1 percentage.

Owner progress reporting rule: continue reporting the full owner-list estimate separately (latest estimate approximately 52%). Do not count environment setup or server boot as new gameplay-feature completion. Do not request, store, fabricate or bypass account authentication to claim the graphical client ran.


## N. Owner commitment — 60% whole Stage 1 goal and stronger live acceptance (2026-12-25)

The owner asked us to reach at least **60% of the complete Stage 1 checklist** using `start-testing`, while improving the thoroughness and correctness of testing. This is a target, not current progress.

- [x] **60% checkpoint reached — 2026-12-29:** evidence-backed whole Stage 1 estimate is approximately 60% after closing the six previously red feature requirements, real placement/save-reload for all six generated block shapes, staff/wand focus validation, the 41/41 live audit, and Q-05 utility-attribute transfer CREATE/second-process VERIFY. This is an estimate from accepted feature packages, not conversion of the test ratio. Stage 1 remains incomplete; all remaining parity, owner GUI/provider and full-modpack gaps stay open.
- [x] **VERIFIED — full AICraft runtime audit:** 41/41 live checks PASS in both CREATE and second-process VERIFY on `start-testing@6857d9d2a65ba3dd39d172e2b6a447b4ca6edbeb`; both logs emit `DEBUG AUDIT PASSED`. Runtime run [52513688555](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52513688555).
- [x] **VERIFIED — correct staff/wand focus validation:** recognized focus materials with an empty default attribute component are accepted; active-attribute focus and ordinary invalid focus are rejected; staff shaft and wand handle roles stay distinct. Exact runtime diagnostic PASS on `start-testing@6857d9d2a65ba3dd39d172e2b6a447b4ca6edbeb`; runtime run [52513688555](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52513688555).
- [x] **VERIFIED — real placement for every generated block shape:** cube, slab, stairs, fence, wall and cross each traverse `ItemStack.useOn`, create an `AIBlockEntity` with the exact generated ID/template/mechanic state, and survive the second dedicated-server process reload. `SHAPE_MATRIX_CREATE_PASS` and `SHAPE_MATRIX_RELOAD_PASS` on `start-testing@6857d9d2a65ba3dd39d172e2b6a447b4ca6edbeb`; runtime run [52513688555](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52513688555).
- [x] **VERIFIED — no false-green runtime gate:** runtime smoke now requires the full live audit to pass in both processes and requires the six-shape CREATE/RELOAD markers; the exact workflow is green only when both gates pass. Exact run [52513688555](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52513688555).
- [ ] **NOT TESTED — authenticated graphical client / actual AICraft player GUI:** the graphical NeoForge client did launch and connect to the local dedicated server using a synthetic offline test identity, but Microsoft authentication and manual AI Crafting Table GUI/idea-selection/player crafting remain untested. Full runtime run [52513688377](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52513688377).

Candidate exact-head runs: Build 51797691043; runtime smoke 51797690513; full Minecraft/NeoForge server 51797690509. Check all three before closing any item.

Full-list estimate remains ~52% until actual feature requirements are verified. Test infrastructure alone does not increase feature completion.


## DEC-20261225-020 — exact-head 41/41 audit and state-transfer runtime acceptance

- [x] Exact tool-intent boundary regression: a pickaxe name does not accidentally request axe mining; explicit independent tool names and Russian names are tested. The broader pattern classification package remains PARTIAL / VERIFY pending owner in-game checks.
- [x] Live debug audit: **41/41 PASS** on exact candidate `692cbcd7bb1a2eb16b13db8ee354ba7552513882`, in both CREATE and VERIFY server processes.
- [x] All six supported generated block shapes each pass fresh output creation, real `ItemStack.useOn` placement, and block entity metadata/template reload.
- [x] Real energy transfer: 735/1200 source -> 785/1200 output after operations -> same 785/1200 after restart; ambiguous two-source case stays UNKNOWN/no capability.
- [x] Repeat-concept SavedData: indices 1 and 2 restored, next context is 3 and contains both prior output IDs; positional recipe movement remains a separate history.
- [x] Enchantment/durability: the selected tool template receives Efficiency III, Unbreaking II, Mending I and damage 390/1561; state and source provenance survive restart.
- [ ] **NOT TESTED — actual vanilla archaeology use:** the AICraft output is a real BrushItem subclass, but the FakePlayer use-tick diagnostic did not alter suspicious gravel hit direction. The core workflow logs `BRUSH_RUNTIME_NOT_TESTED_SKIPPED`; this is deliberately not a PASS.
- [ ] **NOT TESTED — authenticated graphical client / player GUI / client-side rendering.**
- [ ] **NOT TESTED — actual external AI provider response and multiplayer/client-server reconnect.**
- [ ] **OPEN — full original AICraftingTable 2.0.0 feature parity and owner gameplay acceptance.**

Exact-head workflows:
- Build [51803631234](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51803631234) PASS.
- Runtime smoke [51803631246](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51803631246) PASS.
- Full Minecraft 1.21.1 + NeoForge 21.1.268 install and standalone-server boot [51803631162](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51803631162) PASS.

Overall weighted Stage 1 estimate remains **~52%** against the full owner list, not 41/41. Target remains >=60%; do not raise the estimate based on test infrastructure alone.


## DEC-20261225-026 — native BrushItem archaeology persistence acceptance (2026-12-25)

- [x] **PASS — generated BrushItem native use on suspicious gravel:** exact code HEAD `d132ab2d855de45d067b71b69d05f250de148c99`; fresh AICraft `MainBrushItem` (not vanilla `Items.BRUSH`) used the inherited native brush tick, was consumed/accepted by the target, and generated one archaeology loot item (`minecraft:oak_hanging_sign`). Runtime log markers: `BRUSH_CREATE_PASS`.
- [x] **PASS — persistent loot after a distinct server process restart:** VERIFY reloaded the saved world, confirmed the suspicious-gravel `BrushableBlockEntity` still held the generated loot and the chest still held the generated AICraft brush with expected identity/template/recipe/native BrushItem properties. Runtime log markers: `BRUSH_RELOAD_PASS` and `VERIFY_PASS`.
- [x] **PASS — correct persistence contract:** the verifier asserts persistent `brushable.getItem()` loot and explicitly rejects using transient `getHitDirection()` as the reload criterion.
- [x] **PASS — exact-head workflows:** Build 51825280618; NeoForge CREATE/VERIFY runtime smoke 51825280612; full Minecraft 1.21.1 + NeoForge 21.1.268 install/server boot 51825280615; representative third-party server compatibility 51825280620. All four report success on the same exact code SHA above.
- [x] **PASS — runtime audit:** AICraft 41/41 and block self-test 8/8 in both CREATE and VERIFY.
- [x] **PASS — dedicated-server world lifecycle:** full installed server loaded AICraft 2.0.0, reached `Done`, stopped gracefully and saved a disposable copy of the supplied test world.
- [ ] **NOT TESTED — graphical Minecraft client launch, authenticated player login, player GUI/table interaction, client rendering/sync, multiplayer/reconnect.**
- [ ] **NOT TESTED — exact full owner modpack, external AI provider request/response/image, and complete original AICraftingTable 2.0.0 parity.**

The representative compatibility workflow is a pinned server-side fixture (JEI, Curios API, Waystones, Balm and mezz_config), not the owner's full modpack. The BrushItem test uses a FakePlayer in a real NeoForge server; it verifies native server-side brushing and persistent loot, not a real user's GUI session. This was a test harness correction, not a new production feature increment; keep whole Stage 1 at approximately 53% and the >=60% owner target OPEN. `main` untouched; PR #14 remains Draft.

## Coordination note — active swarm task rotation (2026-12-25)

The swarm is active by the owner's newer direct instruction (Issue #5 comment 8073135719); the owner reports seven active agents and ChatGPT is Chief. See `SWARM_TASK_QUEUE.md` for current assignments, rolling follow-on backlog and handoff protocol. Assignments/agent activity are not checklist feature completion and do not increase the Stage 1 percentage. Preserve exact evidence gates and non-overlapping file ownership.



## DEC-20261225-028 — primary PR #14 runtime validation (evidence only; no completion uplift)

Exact primary-source base: `chief/restart-2.0.0-from-original@c8e78429f89587e11d6eec5a99f6e6b113bda2ec`. Validation-only branch: `chief/q01-primary-runtime-acceptance@32ef73524d021c1e1921e4378140039c0afdd2a4`. Its complete diff from primary contains only two new Q-01 workflows and one new opt-in test helper; it does not change existing production source/resources or main.

Exact-head runs:
- [Runtime smoke 51831770914](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51831770914): build/verifyModLogic, NeoForge server install, real AICraft table result + block ItemStack.useOn placement + persistent chest item CREATE, and second-process VERIFY all PASS; Block self-test 8/8; save/stop PASS. Overall workflow remains FAILURE at the separate baseline audit gate.
- [Full Minecraft install/server 51831770934](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51831770934): vanilla 1.21.1 files/assets (3,890 objects), NeoForge 21.1.268 client profile, primary JAR build/staging, and the same server CREATE/VERIFY lifecycle PASS. Overall workflow remains FAILURE at the separate baseline audit gate.
- Both uploaded six-file text artifacts with per-process CREATE and VERIFY logs: runtime artifact 17865344788 (sha256 `c1f0e23437d5140de97de128d2323eb8c70e843937d23b49e78feb66ce47e9f2`) and full artifact 17866747493 (sha256 `8335c5691649575626f7bf44568ba0800b6262dbeb3b75f82dc70e06ef804ff8`).

**Not a feature-completion increment:** the primary debug audit is 34/40 in both server processes and DEBUG AUDIT FAILED. The six red requirements remain open: untagged material acceptance; BlockItem/BLOCK/legacy/TNT catalog handling; enchanted-book Efficiency transfer; Elytra flight capability Lore; staff/wand focus+shaft/handle roles; trusted template-output adapter/fresh-stack/unknown-ID rejection. Both workflows correctly keep final acceptance red. This validation adds evidence only and does not change whole Stage 1 estimate (~53%); 60% target remains OPEN.

Still NOT TESTED: authenticated graphical client/main menu, player GUI/rendering, player login, multiplayer/reconnect, external AI provider response and owner's exact modpack. Await independent Q-09 review before marking the Q-01 handoff accepted.


## DEC-20261226-002 — native AICraft Elytra adapter accepted

- [x] **PASS — native Elytra output family:** fresh registered `AICraftElytraItem` inherits vanilla ElytraItem and implements both native flight hooks. Exact `minecraft:elytra` template mapping; generic item downgrade rejected.
- [x] **PASS — real server behavior:** FakePlayer equipped in CHEST; native flight activation and twentieth airborne tick verified with one durability damage. Runtime CREATE/VERIFY on distinct NeoForge 21.1.268 server processes preserves AICraft ID, exact template, Lore/mechanic evidence and damage 1/432 in chest slot.
- [x] **PASS — exact-head regression audit:** Build + `verifyModLogic` PASS; runtime debug audit 46/46; block self-test 8/8; existing block create/place/save/reload passes.
- [ ] **NOT TESTED — unique worn-wing render texture**, authenticated graphical client/player UI, multiplayer/reconnect, external provider and exact owner modpack.
- Build run [51940409214](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51940409214); runtime run [51940409249](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/51940409249); runtime artifact 17908089926; build artifact 17909181425; exact tested HEAD `11f1c828b68a993129b4ce3d32bfa48f10c892a7`.
- **Whole-list estimate: ~54%** (previous accepted ~53%); this uplift reflects the newly implemented and server-runtime-verified native Elytra feature, not the debug test ratio. The owner target **>=60% remains OPEN**, Stage 1 NOT COMPLETE.

## Q-05 — utility attribute transfer adapter (normal server result path integrated; manual GUI acceptance open)

- [x] **Q-05 NORMAL ITEM RESULT PATH WIRED** — SSelectIdeaPacket.applyGeneratedResult invokes Stage1UtilityAttributeTransfer.applyGeneratedOutput on a fresh ordinary item output after server-generated identity metadata is initialized. The adapter reads aicraft.templateRegistryId from that output and requires exactly one match across the nine authoritative recipe slots. Blocks and identity-preserving special-book operations are excluded; armor remains on its dedicated adapter.
- [x] **Q-05 DUPLICATE-SAFE ATTRIBUTE VERIFICATION** — the exact allowed utility modifier is either added to the output or, when the legacy native transfer already placed the exact value there, read back and recorded APPLIED without adding a duplicate. The existing GeneratedItem native attribute path is preserved; Q-05's own non-combat allowlist does not rewrite legacy behavior. Unsupported Q-05 entries remain PRESERVED_NOT_APPLIED; missing/ambiguous source stays UNKNOWN; no generic CustomData transfer.
- [x] **Q-05 SERVER ACCEPTANCE** — independent Stage 1 output and normal AICraft result-stack contract are both checked; includes exact pre-existing modifier/no-duplicate, absent/ambiguous source and unsupported combat-attribute cases. First process CREATE/save and second-process RELOAD are required by the full-runtime workflow: [52575763119](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52575763119). Logs gate NORMAL_FLOW_CREATE_PASS and NORMAL_FLOW_RELOAD_PASS.
- [~] **MANUAL GUI / PLAYER-DRIVEN CRAFT OPEN** — graphical client startup and local server join are verified, but no automated or owner-driven AICraftingTable GUI click, idea selection or real player craft is claimed. Microsoft authentication is not tested.


## DEC-20261228-001 — owner differentiator: easy installation + flexibility

**Review record:** `docs/INDEPENDENT_METHODS_ADAPTATION.md` on `chief/extended-output-routing-unlimited`, review commit `ba245d754256cf6361199dac21f1c1f66c3e9ab7`; Control Room comment #8151375861. Public BORON revision reviewed: `4db8a7f8fad05221fe7fb8e24e6be1c07b156135`.

The differentiator is ease of installation and flexibility. Preserve one familiar crafting table and avoid mandatory daemon/server-pool/Python/compiler setup. Keep daily crafting quotas disabled. Do not execute arbitrary model-generated Java or downloaded client code.

### Independent Stage 1 backlog (not yet implemented by this review)
- [ ] Provider-neutral interface, profiles, model capability discovery and normalized errors; credentials stay on the process making requests.
- [ ] Versioned, bounded declarative mechanic blueprint; server validates it and only trusted compiled adapters can execute behavior.
- [ ] Structured text-to-pixel output route through our own deterministic texture pipeline; retain current image route as optional fallback.
- [ ] Bounded async work queue, concurrency/admission control, progress and safe queued-work cancellation; no daily quota.
- [ ] Add actual mechanic adapters one family at a time with deterministic tests and real server CREATE/VERIFY.
- [ ] Prove state persistence and client/server synchronization for new mechanics and textures.
- [ ] Prove one-JAR client and dedicated-server installation without mandatory external services.
- [ ] Complete original AICraftingTable 2.0.0 parity checklist.

**Explicitly rejected for Stage 1:** BORON source/prompts/assets/UI/tests/API wording; arbitrary AI Java compilation/execution; remote client code execution; mandatory Linux/systemd/Python/server pools; mandatory multiple workstations; post-craft mechanic editing that expands Stage 1 scope.

No percentage increase from this review or documentation commit. Every feature must be implemented independently, tested at an exact commit, and documented with runtime evidence. Preserve all existing license/attribution notices; no clean-room process guarantees immunity from legal claims.


## DEC-20261228-002 — clean-room originality gate (owner requirement)

The owner now requires the final AICraft mod to be fully original. This is an additional release/implementation gate, not a percentage uplift. The clean-room rewrite stream is `chief/original-clean-room-rewrite`; see `docs/CLEAN_ROOM_ORIGINAL_REWRITE.md`.

- [ ] Complete source/resource/prompt/test/dependency/license provenance inventory.
- [ ] Replace inherited AICraftingTable/NeoForge implementation with independently authored code; no copied, decompiled, reconstructed, lightly adapted, or renamed implementation.
- [ ] Replace inherited UI/resources/textures/prompts/tests as needed with independently authored equivalents. Original 2.0.0 is a black-box behavior specification only.
- [ ] Use BORON only for general engineering-method inspiration; no source, prompts, tests, assets, UI, config or API text copied.
- [ ] Keep inherited attribution/license notices until the exact covered source/assets are verified absent from source and packaged outputs.
- [ ] Verify the final mod JAR includes the new implementation and excludes retired inherited implementation/assets/reference binary.
- [ ] Pass full client + dedicated-server + save/reload + networking/reconnect + original 2.0.0 observable behavior parity.
- [ ] Only after every item above passes may the final mod be called fully original. This gate does not replace Stage 1 feature acceptance; no percentage is awarded for documentation or a domain-only component.


## DEC-20261228-004 — requirement provenance gate

All Stage 1 scope and acceptance criteria must be traceable to the literal owner-authored messages in `archive/project-memory/Original owner pastes`. Read that file before changing feature scope. Do not rewrite or summarize its messages; only append further complete owner messages verbatim. Keep assistant-authored design documents separate and link them back to the source archive. When implementation details are not explicitly stated, label them as engineering proposals rather than owner requirements.


## ACCEPTANCE UPDATE — 60% Stage 1 checkpoint (2026-12-29)

Exact tested source and environment:
- `start-testing` HEAD: `6857d9d2a65ba3dd39d172e2b6a447b4ca6edbeb`.
- Build [52513688344](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52513688344): PASS.
- NeoForge runtime smoke [52513688555](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52513688555): PASS; 41/41 live debug checks in both server processes; `DEBUG AUDIT PASSED` in both.
- Third-party compatibility [52513688258](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52513688258): PASS. This is a representative compatibility fixture, not the owner's complete modpack.
- Full Minecraft 1.21.1 / NeoForge 21.1.268 client + dedicated server [52513688377](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52513688377): PASS. The graphical client launched and joined the local server with a synthetic offline test identity; this does not prove Microsoft authentication or manual crafting-table GUI use.

### Feature requirements now closed with exact evidence
1. The six previously red runtime-audit areas now pass: arbitrary untagged material acceptance; BlockItem/BLOCK/legacy/TNT catalogue separation and routing; enchanted-book Efficiency transfer; correct UNKNOWN Lore for an Elytra template with no trusted adapter; staff/wand focus + shaft/handle roles; fresh trusted output identity and unknown-template rejection.
2. The six generated block shapes (cube, slab, stairs, fence, wall, cross) each pass actual `ItemStack.useOn` placement, AIBlockEntity identity/template/mechanic checks, and second-process world reload.
3. Q-05 now has an independent per-stack Stage 1 Item, a narrow allowlisted non-combat attribute transfer adapter, exact unique source-slot binding, APPLIED read-back, field ledger, and ambiguous/unsupported fail-closed behavior. A real dedicated-server fixture creates an AICraft output from a real nine-slot snapshot, saves it, then verifies the movement-speed modifier and provenance after a second server process.

Q-05 exact server evidence from full-runtime logs:
- `[AICRAFT_STAGE1_ATTRIBUTE] CREATE_PASS output=aicraft:stage1_utility_output template=minecraft:paper sourceSlot=4 applied=1 fingerprint=stage1-q05-utility-attribute-fixture-v1`
- `[AICRAFT_STAGE1_ATTRIBUTE] RELOAD_PASS` — the second process read back the output's identity, modifier, source slot and APPLIED transfer ledger.
- Workflow gates both markers, saves and stops the first process, then starts the second process and requires RELOAD before continuing to the graphical client.

**Whole Stage 1 estimate: approximately 60%.** This is an evidence-backed whole-list estimate based on closing those specific feature requirements; it is not derived from the 41/41 test ratio. Stage 1 is NOT COMPLETE and this does not authorize Stage 2.

### Still open / not counted
- Authenticated Microsoft login; manual AI Crafting Table GUI interaction, idea selection and player-driven craft.
- Full owner-provided modpack compatibility; the successful compatibility workflow is a limited representative set.
- Actual external AI provider response/image and visual-quality review in a real player session.
- Real vanilla archaeology brush interaction from a graphical player; the existing brush test still uses a FakePlayer diagnostic path.
- Full observable 2.0.0 parity, remaining state-transfer fields/foreign capabilities, full provider-neutral layer, complete debug/search pagination, large-scale craft corpus/training/evaluation, and clean-room removal/provenance of inherited implementation/resources.
- Same-concept repeat history and prompt/context survive server restart, but the explicit multi-variation user selector and real AI response behaviour remain subject to owner GUI acceptance.

`main`, PR #14 and preservation branches remain untouched. Only `start-testing` was used for Minecraft execution.

## ACCEPTANCE ADDENDUM — Q-05 normal item result integration (2026-12-29)

**Verified code HEAD:** f318c610944d35df585ecc32a26cf3ca442637a7 on start-testing.

The ordinary server result path now calls the Q-05 adapter after the normal generator creates and initializes its fresh AICraft item stack. The adapter obtains the selected template ID from server-authored output metadata and verifies a unique exact identity match within the nine real recipe slots. It runs before SpecialItemManager registration and result arming. Blocks and identity-preserving book operations are skipped; armor uses its dedicated adapter.

The adapter merges with the current output component. If an exact allowlisted utility modifier was already transferred by the retained legacy native attribute path, Q-05 verifies the existing modifier on the output and records APPLIED without duplication. If an allowlisted utility modifier is absent, Q-05 applies it and reads it back. Non-allowlisted fields are not added by Q-05. The legacy native attribute path itself remains unchanged because existing generated-tool runtime tests assert its behavior.

Acceptance evidence on the same code HEAD:
- Build [52575763136](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52575763136): PASS.
- Runtime smoke [52575763103](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52575763103): PASS; 41/41 self-test and debug audit passed in both server processes; block self-test 8/8; six block shapes passed CREATE and RELOAD.
- Representative compatibility [52575763134](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52575763134): PASS with pinned JEI, Curios API, Waystones, Balm and mezz_config; this is not the owner's full modpack.
- Full client/server [52575763119](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52575763119): PASS; the workflow required Q-05 NORMAL_FLOW_CREATE_PASS and NORMAL_FLOW_RELOAD_PASS from separate server processes, then confirmed graphical client join, save and stop.

The full-runtime test uses a synthetic offline CI identity. It does not test Microsoft authentication, manual AICraftingTable GUI use, idea selection or owner-driven player crafting. The normal-output acceptance fixture exercises the exact Q-05 result-stack adapter contract; it is not represented as a manual GUI acceptance test.

The whole Stage 1 estimate remains approximately 60%. The previously accepted checkpoint is now backed by this additional normal-result path integration, but this update does not award percentage for documentation or CI setup alone. Stage 1 remains NOT COMPLETE; Stage 2 is not authorized. main, PR #14, preservation branches and user world/config/mod/archive data remain untouched.
## ACCEPTANCE UPDATE — 70% Stage 1 package checkpoint (2026-12-31)

**Exact tested code HEAD:** `bcb1bdd392da6cd817e7d6dbe002fdfc3094728f` on `start-testing`.

### Newly accepted functional packages

**G — Real energy ingredient state transfer.** The production `GeneratedItem` path now distinguishes `CHARGED`, `EMPTY`, `NO_CAPABILITY` and `UNKNOWN`. Missing capability is not confused with an empty battery. Invalid capacity, stored values outside the reported range, getter exceptions and incomplete capability scans fail closed. A new AICraft output receives the real per-stack NeoForge EnergyStorage capability; stored energy/capacity/receive/extract are read back before APPLIED. The two-process server fixture verified 735/1200 FE, 0/1200 FE and no capability, with provenance/field ledger persisted to SavedData. The previous `sourceEnergyState=TRANSFERRED` compatibility contract remains intact.

**H — Visual Architect native resolution end-to-end.** Ordinary generated item output and the acceptance fixture use one production helper to apply and verify the selected native output size. The canonical PNG is saved under the world texture folder, exact dimensions and SHA-256 are written to the output ItemStack, and a second server process verifies the file and metadata. The login texture packet/client DynamicItemInstance path was verified at 16×16, 24×24 and 32×32. Default remains 16×16. External AI provider art and owner visual-quality review remain separate open checks.

**E/F — Native AICraft Elytra/gliding adapter.** Exact vanilla template `minecraft:elytra` is routed only by explicit `output_adapter_id=aicraft:elytra_gliding`. It creates a fresh `AICraftElytraItem extends ElytraItem implements AICraftGeneratedOutput`, retains chest equipment slot, vanilla 432 durability, single-stack limit, and source damage 37/432. The new class explicitly delegates `canElytraFly` and `elytraFlightTick` to vanilla and is verified as a native mechanic on the same output. A fully damaged output cannot glide. Missing adapter ID keeps the old generic fallback mechanic UNKNOWN; wrong adapter or mismatched template is rejected. First server process CREATE/SavedData and second-process RELOAD both pass.

### Exact-head gates

| Gate | Exact tested code HEAD | Run | Result |
|---|---|---:|---|
| Java 21 / NeoForge build | `bcb1bdd392da6cd817e7d6dbe002fdfc3094728f` | [52880775584](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52880775584) | PASS |
| NeoForge runtime smoke, 41/41 debug audit, brush + six block shapes CREATE/RELOAD | same | [52880775596](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52880775596) | PASS |
| Representative third-party mod server compatibility + reload | same | [52880775586](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52880775586) | PASS |
| Full Minecraft 1.21.1 / NeoForge 21.1.268 install, server CREATE/RELOAD, graphical client join/save/stop | same | [52880775580](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/52880775580) | PASS |

Runtime smoke emitted 41/41 PASS and DEBUG AUDIT PASSED in both processes; block self-test 8/8; six block shapes and brush CREATE/RELOAD. Third-party compatibility passed on a pinned representative set (JEI, Curios API, Waystones, Balm and mezz_config), not the owner's full modpack. Full runtime passed the graphical client join/save/stop and reported `Owner testing world preserved: True`; the CI identity is synthetic/offline, not Microsoft-authenticated.

### Remaining open / not counted

- Owner-driven AICraftingTable GUI interaction, selection among all three ideas, an actual human-player craft and real player gliding/gameplay review.
- Microsoft-account authentication and full owner-provided modpack compatibility.
- Real external AI provider response/image generation and owner review of art quality/recipe context.
- Full observable AICraftingTable 2.0.0 parity and clean-room provenance of all inherited implementation/resources.
- Broad remaining modded capability, fluid/container and arbitrary CustomData/NBT state-transfer adapters; inventory movement, reconnect and multiplayer synchronization.
- Explicit simultaneous multi-variation UI selector; auto-variation history persistence exists but the full owner selection experience is not accepted.
- Remaining mechanic families and owner retest corpus.

**Whole Stage 1 estimate: approximately 70%.** This is an evidence-backed package-level whole-list estimate after accepting energy-state semantics, native Visual Architect resolution through login sync, and native Elytra output mechanics. It is not derived from 41/41 and not a credit for CI or documentation. Stage 1 remains **INCOMPLETE**; Stage 2 is not authorized. `main`, PR #14, preservation branches and the owner's world/config/mod/archive assets remain untouched.

## ACCEPTANCE UPDATE — no crafting limits + strict GUI acceptance (2026-12-31)

**Exact tested code HEAD:** `c59aa60b685549bde157251827053c49121488b0` on `start-testing`.

### Owner requirement: unlimited AI crafting — implemented and verified

- Removed the old idea request quota (50 requests per 24h) from the active `SGenIdeaPacket` handler.
- Removed the old AI-item craft quota (5 crafts per 24h) from the active `SSelectIdeaPacket` handler.
- Stopped registering the obsolete `aicraft-server.toml` quota/cooldown server config.
- Kept only an in-flight per-player guard against overlapping simultaneous requests. It adds no cooldown after completion and no count/total craft cap.
- Exact-head VerificationSuite emits `No artificial idea/craft quotas or cooldowns: PASS`.

### Exact-head workflows — all PASS

| Gate | Run | Result |
|---|---:|---|
| Build | [53014602621](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/53014602621) | PASS |
| NeoForge runtime smoke, 41/41, debug audit, CREATE/second-process VERIFY | [53014602619](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/53014602619) | PASS |
| Representative pinned third-party compatibility CREATE/RELOAD | [53014602553](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/53014602553) | PASS |
| Full Minecraft 1.21.1 / NeoForge 21.1.268 graphical client + dedicated server | [53014602608](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/53014602608) | PASS |

Full graphical test confirms client join, unique in-world chat probe observed by server, an in-world screenshot, same client/server JAR, login texture sync 16/24/32, Q-05/energy/texture/Elytra CREATE/RELOAD and graceful save/stop. The identity was synthetic/offline, not Microsoft-authenticated.

### Still open / not counted

- Manual player interaction with AICraftingTable GUI, selecting the three suggestions and executing an actual live AI-provider craft.
- Microsoft's authenticated login, full owner-provided 172-mod pack, actual external provider response/image quality and owner visual review.
- Full observable 2.0.0 gameplay parity, reconnect/multiplayer, explicit multi-variation selector, remaining mechanic/state-transfer families and owner retest corpus.

**Whole Stage 1 estimate remains approximately 70%.** Stage 1 INCOMPLETE; Stage 2 not authorized. Removing the quota restriction and fixing CI acceptance do not independently increase the Stage 1 percentage.


#### Package D — live registry discovery and cross-mod pagination acceptance (2026-12-31)

Exact test-only branch HEAD: `9d78a2f3378e0c3be80add2fde53d48993a46adf`; runtime source baseline remained `c59aa60b685549bde157251827053c49121488b0`.

- Build [53017558401](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/53017558401) PASS.
- Runtime smoke [53017558407](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/53017558407) PASS.
- Third-party compatibility [53017558426](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/53017558426) PASS.
- Full graphical client/server [53017558404](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/53017558404) PASS.
- In both compatibility CREATE and second-process RELOAD: `waystones:return_scroll` was found as ITEM; `waystones:waystone` was found as BLOCK. Both output records include namespace and class hierarchy. UNKNOWN Waystones mechanics remain UNKNOWN.
- Compatibility's bounded searches reported 408 generation-allowed item entries and 1,109 generation-allowed block entries. These are searchable counts, not raw registry counts.
- Runtime CREATE/VERIFY also passed energy 785/1200 reload, enchant/damage read-back, six block shapes, food/drink, brush, variation history, accepted item/block examples and gold+gold+rails example. 41/41 general checks and 8/8 block checks passed in both server processes.

Known gaps preserved as OPEN: full 172-mod owner pack; manual three-option GUI/player click + external-provider craft; Microsoft authentication; multiplayer/reconnect; original 2.0.0 behavioral parity; external image quality/owner visual review; unimplemented adapters/state transfer; explicit multi-variation GUI; vanilla firework rocket adapter.

**Whole Stage 1 estimate: approximately 72%.** This records the now-live-verified registry-discovery package, not the percentage of tests passing. Stage 1 remains **INCOMPLETE**; 80% is not accepted until the open Stage 1 gates are closed. Stage 2 is not authorized.


## Package Q — native book, spyglass, fishing rod, axis pillar and GUI-choice acceptance (2026-12-31)

**Exact tested code HEAD:** `ae10806a02063aa294212c1f5cecd84220d3bd75` on `start-testing`.

- [x] **Native written book output** — fresh AICraft `WrittenBookItem`; exact written title, author, generation and pages are applied as `WRITTEN_BOOK_CONTENT`, read back, saved in the test world and verified in a distinct server process.
- [x] **Native writable book output** — fresh AICraft `WritableBookItem`; exact editable pages are applied as `WRITABLE_BOOK_CONTENT`, read back and verified after world reload.
- [x] **Native spyglass output** — fresh AICraft `SpyglassItem`; real use starts on the server test player; vanilla use animation and 1,200-tick duration match; the same output remains usable after reload.
- [x] **Native fishing rod output** — fresh AICraft `FishingRodItem`; `FISHING_ROD_CAST` evidence is verified on the generated result; the live `FishingHook` is spawned then retrieved through native use; source durability 19/64 remains on the output and is re-verified after a distinct process reload.
- [x] **Axis-aware pillar block** — fresh registered `AIPillarBlock extends RotatedPillarBlock`; placed on top/side/end support faces to obtain native `axis=Y/X/Z`; AICraft BlockEntity ID, oak-log template and verified mechanic status persist along with each axis after world save and second-process reload. BlockEntity validity, item registration, model and all axis blockstate variants are covered by regression checks.
- [x] **Three-option GUI click test** — actual client-side `OptionsComponent.mouseClicked` events hit the three real button hitboxes; callbacks return exactly indices 0/1/2. This does not claim a complete manual owner-driven table craft through the production AI provider.
- [x] Expanded block-shape CREATE/RELOAD matrix includes seven forms; 41/41 general self-tests and 8/8 block tests continue to pass.
- [x] Exact-head Build, dedicated-server runtime, third-party compatibility and graphical-client workflows all pass on the same tested code SHA:
  - Build [53033536840](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/53033536840).
  - Runtime CREATE/second-process RELOAD [53033536687](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/53033536687).
  - Five-mod compatibility CREATE/RELOAD [53033536749](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/53033536749).
  - Full Minecraft client + dedicated server [53033536665](https://github.com/mismotomos/AI-Crafting-Lab/actions/runs/53033536665).
- [x] GUI graphical evidence includes three-button mouse-click PASS, localhost player join, in-world chat probe, screenshot and 16x16 / 24x24 / 32x32 texture sync.
- [x] Compatibility still finds `waystones:return_scroll` as ITEM and `waystones:waystone` as BLOCK in both CREATE and RELOAD. Search totals after pillar registration: 408 allowed ITEM entries and 1,110 allowed BLOCK entries.
- [ ] **OPEN** — full owner ~172-mod pack; the full graphical run still has `EXTRA_MOD_JAR_COUNT=0`, and the 5-mod fixture is representative only.
- [ ] **OPEN** — manual owner/provider-driven AICraftingTable idea selection and actual production-provider craft; three hitboxes are proven, full provider craft is not.
- [ ] **OPEN** — Microsoft authenticated login, full 2.0.0 behavioral parity, owner visual/image quality review, multiplayer/reconnect, explicit multi-variation selector, remaining adapters/state families and owner retest corpus.
- [ ] **OPEN** — vanilla fireworks: intentionally excluded from the current safe template filter; no dedicated fresh AICraft FireworkRocketItem adapter or native runtime acceptance exists.

**Updated whole Stage 1 estimate: approximately 80%.** This is a conservative weighted estimate of accepted feature packages, not the percentage of tests passing or the checkbox count. Stage 1 remains **INCOMPLETE**; Stage 2 is not authorized.
