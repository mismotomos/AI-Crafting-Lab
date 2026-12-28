# Stage 1 — end-to-end implementation blueprint

**Date:** 2026-12-28  
**Branch:** chief/original-clean-room-rewrite  
**Goal:** advance quickly without losing AICraftingTable's identity, functionality, or the owner's one-stage design rule.

This is the implementation design for the clean-room rewrite. It is an independently authored architecture specification, not a port of the old source. The original 2.0.0 JAR remains a black-box acceptance reference only.

## 1. The central pipeline

Every craft request goes through one authoritative pipeline:

`nine-slot snapshot → intent analysis → eligible template catalogue → one-template decision → fresh AICraft output → state composition → mechanic verification → provenance + variation history → result authorization`

The UI, command test, provider response and regeneration path must all call this same pipeline. Do not maintain one classifier for normal crafting, another for debug commands and a third for tests; divergent paths are how bugs escape.

Each stage receives an immutable versioned input and emits an immutable result with evidence and failure reasons. A stage may return VERIFIED, MISSING, UNKNOWN or AMBIGUOUS. A later stage may not upgrade earlier UNKNOWN evidence merely because the model guessed confidently.

## 2. Recipe snapshot — capture facts before asking AI

Create an immutable `RecipeSnapshot` from all nine actual ItemStacks:
- exact slot index, item registry ID, count and empty state;
- actual class lineage: superclass and implemented interfaces;
- item/block tags and registry membership;
- all known DataComponent keys and relevant values;
- durability/damage, enchantments, custom name, food properties and container contents where present;
- item/block attributes and tool actions;
- registered capabilities, including energy storage and actual stored/max values;
- material facts from registry tags and explicitly registered material descriptors;
- exact 3x3 arrangement and remainder expectations.

Never infer item identity from its picture. Never use a display name as proof of a class or mechanic. Never collapse missing state into zero. If a capability cannot be read in a given context, mark that field UNKNOWN.

Hash a canonical normalized representation with an explicit schema version. Preserve slot order and all relevant state; two batteries with different charge must not silently get the same fingerprint. A schema upgrade must be versioned and migration-tested.

## 3. Intent resolver — understand what the player is trying to craft

Use two separate evidence streams:

**A. Deterministic recipe facts.** Exact grid positions, occupied slots, ingredient class/tags/material properties, component state and supported recipe patterns.

**B. Semantic craft intent.** The player's requested concept, language, material words, operation/function words and surrounding recipe context. The AI may propose a structured intent, but it does not get to overwrite deterministic facts.

The resolver returns:
- one output family;
- exact requested concept/name;
- per-slot semantic roles;
- required mechanics;
- required state transfers;
- pattern name and confidence;
- contradictory facts and unresolved questions.

### Pattern families to implement and test independently

- Tool patterns: pickaxe, shovel and hoe are different silhouettes with different material/head/handle slot roles. A metal + two sticks is not automatically a pickaxe; the shape, slots, actual material evidence and intended object must agree.
- Armor patterns: helmet, chestplate, leggings and boots each have their own occupied-slot pattern and material roles. Never classify every protective-looking recipe as the same armor type.
- Brush pattern: bristles + core + handle; the resulting AICraft output must actually perform brush behavior.
- Block patterns: block-capable materials + intended geometry; output needs a new placeable AICraft block and its registered item representation.
- Anvil pattern: three upper block materials plus four ingot/material positions. Keep the top/base role distinct from the metal roles. For a netherite variant, infer netherite material from the actual ingots and carry it into the new AICraft block; do not return vanilla's existing anvil.
- Book patterns: base book material, enchanted source, and requested book operation are distinct facts. A turquoise book intended to open/seal/store a function is not green merely because its name and texture look correct.
- Food, Elytra, and other supported families have separate patterns and output checks.
- General item fallback is allowed only when no specialized family is supported by the evidence.

If two families match equally, or the requested name contradicts the slot pattern, return AMBIGUOUS and do not silently choose a tool/armor/block. The user must not receive a plausible-looking but functionless object.

## 4. Full template discovery, safe selection

After all mods have registered, build a complete deterministic catalogue of eligible loaded ITEM and BLOCK registry entries. Store exact namespaced IDs, class lineage/interfaces, tags, components, attributes, tool actions, capabilities, block properties and adapter evidence. Expose stable paged search with a clear end-of-catalogue signal; never truncate silently or imply a partial page is the full catalogue.

The AI receives compact evidence-backed descriptors and selects an exact registry ID. It never receives permission to name an arbitrary Java class for reflection, load bytecode, generate code, or execute scripts.

Important Java/runtime boundary: discovering a mod class does not make its behavior generically cloneable. A mod item may rely on constructor-injected services, private state, event listeners, registries, capabilities, block entities or mod-specific lifecycle hooks. There is no safe universal operation that turns any arbitrary loaded Item subclass into a new independent behaving class just by copying fields.

Therefore use a first-party adapter registry:
- a source template descriptor describes the real class and verified native behavior;
- a first-party AICraft output adapter constructs a new output class;
- the adapter maps the supported native behavior onto that new class;
- a trusted inspector tests the new output itself;
- unsupported mod-specific features remain visible in diagnostics but unavailable/UNKNOWN until a real integration adapter exists.

This preserves broad discovery without lying that every arbitrary mod class has already been reproduced. The catalogue can see more classes than the output system can currently implement; the AI must distinguish "discovered" from "supported".

## 5. Template decision — exactly one base behavior source

The ranker compares candidates against:
1. requested family and exact intent;
2. recipe pattern and semantic slot roles;
3. real class/interface/tag/component evidence;
4. verified native behavior on the candidate;
5. a first-party fresh-output adapter that supports this exact candidate;
6. required transfer routes;
7. material compatibility and state preservation support.

Ingredient role/material similarity affects ranking only. It cannot prove a mechanic.

Select one exact candidate. All required base mechanics must be backed by that candidate and its chosen adapter. Do not combine a movement mechanic from one class, storage from another and armor from a third into a fabricated proof. Other recipe ingredients may contribute only explicitly supported properties/state through separately tested transfer adapters.

## 6. Fresh AICraft output families

Every successful craft creates a new AICraft-owned output with a new generated identity and the requested name. The source template is never returned, consumed as the final result, or mutated.

First-party output families:
- dynamic ordinary item;
- placeable block + block-item pair;
- food/consumable;
- mining tool families with distinct behavior configuration;
- armor pieces by slot;
- brush;
- Elytra;
- book with supported book operations;
- explicitly implemented first-party specialized classes where the feature exists and has tests.

Blocks are not just item stacks with a "block" label. A block output needs registration, a valid BlockItem, shape/state, model/texture, placement behavior, drops/loot and persistence. The anvil is a specific block-family acceptance case.

A specialized output class should be implemented as a small vertical slice with a contract, adapter and runtime verification. Avoid one giant class full of loosely related booleans. A small number of typed families can share common generated-identity/provenance services.

## 7. Ingredient composition and state-transfer ledger

Only after a base template is selected, process the other ingredient facts as property contributions.

For every possible transfer store:
- source slot and exact source registry ID;
- property/component/capability key;
- source value or a privacy/size-bounded canonical representation;
- target property and output adapter;
- result: APPLIED, PRESERVED_NOT_APPLIED, MISSING or UNKNOWN;
- reason and read-back verification.

Examples:
- battery: preserve real charge and capacity when the source capability exposes them and the output adapter supports storage; never replace unreadable charge with zero;
- enchanted mining tool: transfer supported enchantments from the exact stack;
- durability: transfer supported damage/durability state, not just the material name;
- book: preserve supported stored enchantment/book state and distinguish it from the requested operation;
- containers: preserve contained items only through an explicit bounded adapter.

Never copy arbitrary CustomData/NBT wholesale. Never transfer unsupported or ambiguous state and then label it APPLIED. Read the resulting property back from the new output before committing APPLIED.

## 8. Red/green correctness and generated names

The color is a contract, not decoration:
- GREEN: all mechanics required by the chosen intent are independently VERIFIED on the exact new output, and required state transfers passed their acceptance checks.
- RED: a required mechanic is MISSING or UNKNOWN, the output adapter is absent, the requested family/name conflicts with the actual output, or a required state transfer failed.
- AMBIGUOUS: recipe shape and requested meaning conflict or multiple interpretations remain plausible. Do not publish a misleading result as green.

The generated name must correspond to both the request and actual output behavior. Name generation occurs after intent and adapter resolution, not before. An item called "Netherite Anvil" must really be an AICraft placeable anvil block with netherite-derived material properties. A turquoise book must perform the named book operation if the name implies one. Visual quality cannot override failed mechanic verification.

## 9. Repeat crafts and Visual Architect

Use the versioned recipe fingerprint + intent + selected template + adapter + output family as the variation-history key. Repeating the same recipe should offer controlled variants of the same concept. Changing one ingredient or its state should change the fingerprint only when that difference is relevant. Store the selected variation and all inputs so it can be reproduced after restart.

Visual Architect:
- default 16x16, because the item should fit the existing Minecraft pixel-art language;
- may select 24x24 or another justified native size when the silhouette/detail needs it;
- reason from ingredient identities, exact slots, material families, recipe shape, output concept and prior craft examples;
- maintain palette/silhouette continuity for related variants, e.g. a turquoise book should remain recognizably the same book concept when its function variant changes;
- generated texture is not evidence that the underlying mechanic exists.

A dataset of millions of crafts is a longer-term learning objective, not a claim that current registry enumeration is model training. Count actual licensed/permission-checked examples, version the dataset, use held-out validation and publish measured metrics. Until these exist, report the real count and say "not trained on a million examples yet".

## 10. The shared runtime service

Normal crafting, regeneration, debug inspection and batch testing all call the same service:

`CraftingDesignService.design(snapshot, userIntent, providerContext)`

It returns a typed result:
- decision ID and schema version;
- intent and evidence;
- selected exact template ID;
- adapter ID;
- new AICraft output plan;
- state-transfer ledger;
- mechanic-inspection results;
- name/color decision;
- recipe provenance and variation ID;
- status and failure diagnostics.

The service cannot publish/authorize output until output creation and final inspection succeed. The crafting menu only displays/selects/authorizes the returned result; it is not allowed to invent a second generation path.

## 11. /degcrafting 10 — automated random recipe gauntlet

The command is a permission-gated developer diagnostic, not a quota and not a production player limit.

Invocation: `/degcrafting 10`.

1. On the server, enumerate loaded recipes of the actual Minecraft crafting RecipeType.
2. Select ten unique, sampleable recipe IDs with a recorded random seed. Build independent 3x3 ItemStack copies from actual Ingredient alternatives.
3. Validate each sample with the exact source recipe's matches check. If fewer than ten unique sampleable recipes exist, report the shortfall; never duplicate recipes or pretend ten were tested.
4. Calculate the source recipe's assembled result as an **oracle/expected family**, not as AICraft's output. Do not put that existing stack into the generated result slot.
5. Call the same CraftingDesignService as normal crafting.
6. Verify fresh AICraft identity, correct family/name, exact selected template, trusted adapter, all required mechanics on the new output, state-transfer ledger, block placeability where relevant, complete provenance and variation persistence.
7. Save a reproducible report with seed, recipe IDs, input IDs/slots, expected/actual family, template/adapter IDs, evidence, transfer statuses and failure reasons.
8. Keep tests isolated: do not touch player inventories, world blocks or real recipe data. Clean up temporary outputs after inspection.
9. If the provider/runtime/adapter is not connected, report NOT_INTEGRATED or INCONCLUSIVE. Never fabricate PASS from a non-empty stack.

A case is PASS only when all required assertions pass. MISSING/UNKNOWN, wrong family/name, source stack reused as output, no fresh adapter, unverified mechanic, failed supported transfer, invalid block-item pair or missing provenance is FAIL. A property the harness genuinely cannot inspect is INCONCLUSIVE and stays visible.

The requested random count is separate from mandatory deterministic fixtures. Always run the fixed suite for:
- fresh placeable block creation;
- anvil pattern with netherite material contribution;
- three-material mining-tool pattern vs conflicting non-tool request;
- distinct armor-piece patterns;
- brush behavior;
- turquoise book intent and operation;
- enchantment and energy transfer;
- repeated-recipe variant continuity;
- world save/reload and second-process verification.

## 12. Delivery sequence: shortest reliable path

Do not build all feature families in parallel. Build one end-to-end route and widen it without changing its contracts.

### M0 — Lock requirements and test infrastructure
- Expand Feature Preservation Lock from every original observable subsystem.
- Add deterministic contract fixtures and exact-head CI.
- Build a baseline manifest from the user's original JAR; no source reconstruction.
**Exit:** every known original behavior has an ID, black-box case and state.

### M1 — New runtime foundation + recipe facts
- New first-party entrypoint, lifecycle, registrations and one-JAR build.
- Immutable nine-slot snapshot, versioned fingerprint, registry descriptors.
- New debug/report types and safe command registration.
**Exit:** clean-room client and dedicated server boot; snapshot exactness tests.

### M2 — First complete item vertical slice
- One normal 3x3 recipe, intent, full catalogue search, one template decision, fresh generic AICraft item, correct name, green/red inspection and provenance.
- Then repeat the same recipe and verify controlled variants.
**Exit:** actual player crafts and output pickup; save/reload; no output source-template reuse.

### M3 — Block vertical slice (must not be postponed)
- New registered AICraft block + BlockItem with placement, model/texture, loot, drops and persistent identity.
- Add cube and anvil-material path, then slab/stairs/wall/fence/cross variants as independent adapters.
**Exit:** place, interact as applicable, break, drop, save/reload and client render pass. This closes the class of bug where a block result is generated internally but rejected by a generic item-only result slot.

### M4 — Correct intent and family adapters
- mining tools; armor pieces; brush; food; books; Elytra; other supported families.
- Every adapter has deterministic and real server behavior tests.
**Exit:** no family can silently fall back to a generic inert item.

### M5 — State composition and variation
- battery/energy; enchantments; durability; containers; supported attributes.
- field-by-field ledger with read-back and persistence tests.
- stable variants and visual architect/texture consistency.
**Exit:** two-process restart preserves all APPLIED values and variation identity.

### M6 — Full registry and modpack coverage
- Complete all-mod catalogue indexing/pagination, per-mod behavior adapter integrations and exact unsupported reasons.
- Run /degcrafting batches and deterministic acceptance suite under representative modpacks.
**Exit:** no silent truncation, no guessed mechanics, reproducible diagnostic reports.

### M7 — Final parity and originality cutover
- Every Feature Preservation Lock entry reaches PARITY_ACCEPTED or explicitly owner-approved N/A.
- Replace inherited source/resources only when new parity gate passes.
- Scan source tree and final JAR for retired inherited classes/assets and reference binaries.
- Resolve license/attribution scope only after provenance confirms covered content is gone.
**Exit:** one-JAR fully independent mod, client+server+reload+network acceptance, exact tested artifact delivered.

## 13. Honest progress policy

A milestone does not count as complete because documentation or a class was added. The branch status must separate:
- authored code;
- deterministic logic tests;
- compile/build;
- real server behavior;
- graphical client behavior;
- persistence/network behavior;
- black-box parity;
- clean-room provenance.

No progress percentage is increased by a design document, domain-only helper, failed/cancelled build, or unconnected debug command.


## Requirement provenance

This is an assistant-authored implementation proposal. The authoritative wording of owner requirements lives in `archive/project-memory/Original owner pastes`. Read it before changing the scope described here. Distinguish proposals from stated requirements; the source archive must never be paraphrased or altered.
