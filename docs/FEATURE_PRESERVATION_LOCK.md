# Feature Preservation Lock — no-regression migration contract

**Owner requirement:** preserve the complete observable functionality of AICraftingTable 2.0.0 while delivering a fully independently authored AICraft implementation.  
**Applies to:** the clean-room rewrite and all migration/cutover work.  
**Current state:** preservation contract established; exhaustive feature inventory and runtime parity remain open.

This file is a control system against accidental feature loss. It does not claim that every feature has already been implemented, tested or accepted.

## 1. Non-negotiable rule

A feature is not replaced because a new class compiles, a menu opens, or an output ItemStack is non-empty.

A legacy behavior is considered replaced only when:
1. Its observable contract is written down from the owner's requirements and black-box behavior of the original 2.0.0 JAR.
2. An independently authored replacement exists in the clean-room namespace.
3. Its deterministic regression tests pass.
4. The relevant NeoForge dedicated-server behavior passes.
5. The relevant graphical-client/player interaction passes.
6. Required persistence, restart and networking cases pass.
7. The result is compared against the behavior contract and accepted.

Until then, it stays OPEN. Never delete or disable a behavior in the preservation stream just because a replacement has started. The clean-room release cannot rely on the inherited implementation: it must reach parity first, and only then remove the inherited code/assets from its final build.

## 2. Feature states

Each feature has exactly one current state:

- DISCOVERED — existence observed; exact behavior still needs specification.
- SPECIFIED — observable inputs, outputs, errors, persistence and networking are defined.
- IMPLEMENTED — independent clean-room code exists; no acceptance implied.
- LOGIC_TESTED — deterministic regression tests pass.
- SERVER_VERIFIED — real dedicated-server CREATE/VERIFY or GameTest proves runtime behavior.
- CLIENT_VERIFIED — graphical client/player interaction, rendering and synchronization pass where relevant.
- PARITY_ACCEPTED — every applicable gate above passes against the behavior contract.

A feature cannot skip a gate. A feature with no client-facing behavior may mark client testing N/A only with a written reason. A feature that persists data must include second-process restart verification. A feature that synchronizes packets must include client/server payload and reconnect checks.

## 3. Change-control lock

Every implementation commit or PR must state:
- Feature IDs it implements or changes.
- Feature IDs it depends on.
- Existing features that might be affected.
- New regression tests.
- Exact build/test/runtime evidence.
- Any intentional behavior difference and its owner approval.

A change may add behavior, but it must not silently change a completed contract. A behavior change is not automatically a bug fix: it requires a revised contract and explicit owner acceptance.

Before removing or replacing a component, find every feature ID that depends on it. If even one dependent feature is still DISCOVERED, SPECIFIED, IMPLEMENTED or LOGIC_TESTED only, its replacement cannot be removed or declared accepted.

## 4. Initial feature ledger

This is the initial functional inventory, not proof that the original JAR contains only these features. CR-001 must expand it by inspecting every original-JAR behavior surface, resource, command, config, saved-data type, network payload and observable UI path.

| ID | Behavior family | Required acceptance evidence | Initial state |
|---|---|---|---|
| F-001 | Crafting table block, block entity, 3x3 input and output slots | Place/open/close, input changes, server validation, save/reload | DISCOVERED |
| F-002 | Three AI result ideas and explicit user selection | All three can be selected; chosen output is the one generated | DISCOVERED |
| F-003 | Crafting request lifecycle, progress, cancel and stale-result rejection | Start/cancel/restart; old async results cannot overwrite a newer recipe | DISCOVERED |
| F-004 | Fresh generated item identity, name, data and texture | New AICraft identity; not the source template or an existing item stack | SPECIFIED |
| F-005 | Fresh generated block identity and placement | New registered AICraft block + placeable item pair; placement/removal/save/reload | DISCOVERED |
| F-006 | Block geometry families (cube, cross, slab, stairs, wall, fence and applicable shapes) | Correct shape, placement state, collision, drops, model and reload | DISCOVERED |
| F-007 | Semantic recipe intent and ingredient slot roles | Separate item/block/tool/armor/brush/book/food intents; pattern/name conflict stays ambiguous | SPECIFIED |
| F-008 | Full loaded ITEM/BLOCK template catalogue | All eligible loaded registry entries searchable/paged to actual exhaustion | SPECIFIED |
| F-009 | Single-template behavior selection and trusted fresh-output adapter | One exact template supplies the base behavior; adapter creates a new AICraft output | SPECIFIED |
| F-010 | Mechanic verification and red/green naming status | Green only when required behavior is VERIFIED on the exact new output; absent/unknown behavior stays red | SPECIFIED |
| F-011 | State transfer from exact recipe ingredients | Component/capability values such as energy state, enchantments and durability survive when supported | SPECIFIED |
| F-012 | Recipe provenance and reproducible identity | All nine slots, components, roles, chosen template/adapter and transfer outcomes saved | SPECIFIED |
| F-013 | Repeated-recipe variants | Same recipe fingerprint offers controlled variants without changing the intended family/function | DISCOVERED |
| F-014 | Visual Architect and texture pipeline | 16x16 default; justified adaptive size; coherent Minecraft pixel-art style; input-aware palette/silhouette | DISCOVERED |
| F-015 | Repair and special-item operations | Tool repair, book operations and other special crafting behavior are preserved and tested | DISCOVERED |
| F-016 | Energy/capability behavior | Fresh output exposes the intended capability; stored state and capacity survive save/reload | DISCOVERED |
| F-017 | Food/consumable behavior | Correct use, effects/data, consumption and persistence | DISCOVERED |
| F-018 | Brush behavior | Actual brush-specific interaction works on the new AICraft output | DISCOVERED |
| F-019 | Armor and Elytra families | Correct output family, equip behavior, attributes/durability, rendering and reload | DISCOVERED |
| F-020 | GUI recipe book, ghost recipes and input placement | Browse/select/place recipes without breaking ordinary slots or output flow | DISCOVERED |
| F-021 | Remainders, container items and shift-click | Exact remainder and item movement behavior across all slots | DISCOVERED |
| F-022 | Client/server synchronization and network validation | Same result and state on both sides; invalid/stale payloads rejected; reconnect works | DISCOVERED |
| F-023 | Persistent history, saved data and variations | World restart restores IDs, data, textures, history and capabilities | DISCOVERED |
| F-024 | Commands and full diagnostic surface | Every debug command has clear output, permissions, deterministic fixtures and failure reasons | DISCOVERED |
| F-025 | Configuration and permissions | Defaults, client/common/server settings and permission gates behave as specified | DISCOVERED |
| F-026 | Creative tab, registration, assets, models, loot and translations | All generated content is registered and visible/usable after reload | DISCOVERED |
| F-027 | Particles, fluids, entities and other original registered systems | Each discovered original subsystem gets an independent parity case or explicit owner decision | DISCOVERED |
| F-028 | Provider setup, error handling and secrets boundary | Provider-neutral behavior; credentials server-side; missing provider reported honestly | DISCOVERED |
| F-029 | Installation and compatibility | One required AICraft JAR; target 1.21.1 / NeoForge 21.1.244+ / Java 21; dedicated server and client start | SPECIFIED |
| F-030 | Full parity and clean-room artifact | Original behavior matrix passes; final JAR excludes retired inherited implementations/assets/reference binary | DISCOVERED |

The first full audit must add or split feature IDs rather than compress distinct behaviors into a vague "miscellaneous" item. The ID is permanent; state and evidence can evolve.

## 5. Acceptance evidence attached to each feature

Every accepted feature stores:
- exact branch and commit SHA;
- source paths in the new namespace;
- deterministic test names/results;
- dedicated-server run and log excerpt;
- client test result or justified N/A;
- save/reload and network result where applicable;
- known limitations;
- black-box parity case against original 2.0.0;
- reviewer/owner acceptance status.

A successful CI build, static source search, debug-test ratio or documentation change is not runtime acceptance by itself.

## 6. Branch boundary and originality

- The original JAR is an observable black-box behavior reference, not a source to copy or reconstruct.
- The preservation branch is for safe comparison/old builds. Do not copy its Java implementation into the clean-room branch.
- The clean-room branch must independently author bootstrap, table/menu, networking, registry discovery, templates, adapters, state transfer, visuals and persistence.
- No BORON code/prompts/tests/assets/UI/config/API text or lightly adapted implementation.
- No copied/decompiled/reconstructed/renamed AICraftingTable implementation.
- Keep applicable license and attribution notices while covered inherited material remains in source or packaged output. Remove/revise notices only after provenance and artifact inspection proves the covered material is gone.
- Minecraft/NeoForge public API usage is a platform dependency, not permission to copy another mod's implementation.

## 7. Definition of "no feature lost"

The final package can be called parity-complete only when:
- every relevant ledger entry is PARITY_ACCEPTED or explicitly marked N/A with owner-approved rationale;
- no required original behavior is silently omitted;
- the full JAR contains only the intended first-party AICraft implementation/resources and permitted third-party/platform components;
- client, dedicated server, persistence, synchronization and modpack acceptance gates pass;
- all known differences are disclosed and accepted.

No Stage 1 completion percentage is awarded for this document, a branch setup, or a domain-only implementation.


## Canonical requirement source

Feature IDs and acceptance contracts in this document must remain traceable to the literal owner-authored messages in `archive/project-memory/Original owner pastes`. This document is an engineering index, not a replacement for the owner's words. If an interpretation conflicts with the exact source message, the source message controls and this specification must be corrected separately. Never edit owner messages in the source archive.
