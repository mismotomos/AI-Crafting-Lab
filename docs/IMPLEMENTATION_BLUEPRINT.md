# Implementation Blueprint — Improved AICraftingTable 2.0.0

**Owner authority:** mismotomos  
**Updated:** 2026-12-24  
**Active implementation branch:** `chief/restart-2.0.0-from-original`  
**Draft integration PR:** [#14](https://github.com/mismotomos/AI-Crafting-Lab/pull/14)  
**Original binary foundation:** [AICraftingTable 2.0.0 JAR](https://github.com/mismotomos/AI-Crafting-Lab/blob/main/AICraftingTable-1.21.1-2.0.0%20(1).jar)  
**Detailed requirements:** [PHASE1_OWNER_SPEC.md](PHASE1_OWNER_SPEC.md), [OWNER_CLARIFICATION_2026-12-24.md](OWNER_CLARIFICATION_2026-12-24.md), [ROADMAP_PHASES.md](ROADMAP_PHASES.md)

---

## 0. The central decision

We are building an **improved version of the original AICraftingTable 2.0.0 system**. We are not replacing it with a new crafting mod, a new table UI, or an unrelated generator.

The original 2.0.0 JAR is the behavioral foundation and preservation target. Its working crafting flow, menu, idea-generation experience, result selection, item/food/brush/block generation, texture pipeline, saved recipes, persistence, network synchronization, and other original systems must be retained wherever they exist. New intelligence and validation are added around and inside that flow through small integrations.

The repository's editable source baseline is not an exact source reconstruction of the separately supplied 2.0.0 JAR. Therefore:
1. keep the supplied JAR untouched as the immutable reference;
2. use the binary audit/parity matrix to identify actual classes, assets, data, and behavior;
3. restore missing original behavior before calling the foundation complete;
4. prefer additive adapters, bridges, wrappers, validators, and data fields;
5. do not discard working original behavior to make a new architecture look cleaner.

A build passing does not prove original parity or in-game behavior.

## 1. Product roadmap: stages are not AI quality settings

### Stage 1 — improved creation system

Stage 1 improves the original 2.0.0 creation system. The player still works through the familiar original crafting-table experience. The improvement is that the system understands more context, discovers more implementation templates, transfers real ingredient state, produces a genuinely new AICraft item, and creates a more coherent visual identity.

Stage 1 must be completed and verified before Stage 2 begins.

### Stage 2 — post-creation refinement

Stage 2 acts on an item that already exists from Stage 1. It balances/tunes its properties and behavior, provides additional settings, prepares settings for Stage 3, and may add new capabilities such as particles and a 3D item model. It must not be mixed into Stage 1's initial crafting operation.

### Stage 3 — future specification

Stage 3 is not yet defined by the owner. Do not invent its content or implement guesses. Stage 2 may prepare configuration slots/schema for it, but Stage 3 remains blocked until its requirements are approved.

### Quality profiles

AI analysis quality is independent of development stages. `Just` is the weakest/lowest analysis setting. A higher quality profile does not mean a later development stage and must not unlock Stage 2/3 features. Every profile, including Just, must retain mandatory server-side checks for safe schemas, output identity, mechanics, and state application.

## 2. Stage 1 architecture — extend the original flow

Keep the original table/menu and its result-generation sequence. Insert the following capabilities into that flow rather than replacing it:

### 2.1 Input snapshot

When the player asks for ideas or selects a result, snapshot the actual nine recipe slots in row-major order:
- slot indices 0 through 8, including empty slots;
- exact registry IDs, namespaces, counts, item/block implementation class;
- tags, class/interface hierarchy and relevant data components;
- durability, active/stored enchantments, attributes and CustomData/NBT;
- live capability information such as energy, fluid, or other supported state;
- the role the ingredient may play in the recipe.

Never substitute an empty/default probe for the actual stack. A snapshot should be immutable for the request and tied to the table/menu/recipe state so stale responses cannot craft against a changed grid.

### 2.2 Full implementation catalogue

After registries and loaded mods are ready, build a local index of every registered Item and Block. Record registry ID, mod namespace, runtime class, parent classes/interfaces, components, attributes, tags, placeability, capabilities, block properties, and observed mechanics.

The full index is the source of truth. AI prompts may receive relevant bounded pages, but the AI must be able to request more pages. Do not make the first 80 or 100 candidates the entire universe. No fixed vanilla-only list and no manually curated mod-ID list.

Be honest about discovery limits: registered item/block classes and their visible hierarchy can be indexed; this does not prove that every private helper class buried in every third-party JAR is discoverable or safe to reuse. Private/undocumented behavior needs a trusted adapter or documented integration.

### 2.3 Intent and recipe-shape reasoning

AICraft-AI should determine what the player is trying to create from the requested name and complete slot arrangement together. Name, shape, materials, tags, class evidence, and requested behavior cross-check each other.

Examples:
- a pickaxe pattern may use slots 0/1/2 for mixed head materials and slots 4/7 for handle parts;
- axes, shovels, hoes, each armor slot, brushes, food, blocks, and ordinary items need their own patterns and negative examples;
- a pattern must not override a contradictory requested result (for example, a turquoise book should not become a pickaxe merely because the grid looks tool-shaped);
- boards and decorative objects must not become tools because of superficial shape similarity.

Return matched pattern, confidence, roles, accepted/rejected slots, and reasons. Unknown or conflicting cases must not be guessed into a supported mechanic.

### 2.4 Three strictly separate concepts

Do not merge these three layers:

1. **Template descriptor:** a vanilla/mod registry entry used as a source of evidence about implementation and supported behavior.
2. **Trusted mechanic/output adapter:** compiled AICraft code that knows how to construct, configure, persist, and verify a particular behavior on a new AICraft result.
3. **AICraft output:** the new item/block the player receives.

A registry template is never an ordinary crafting output. Do not return `new ItemStack(templateItem)`, `new ItemStack(block.asItem())`, or a source ingredient as the generated result. The new output receives its own stable AICraft identity, name, data, texture, recipe and provenance.

Use the original AICraft dynamic output factories/classes where they already provide the right foundation. Extend them with adapters. Do not create a separate parallel item system unless parity work proves it necessary.

The AI must never generate Java source/bytecode for runtime execution or load arbitrary classes. New behavior requires trusted compiled adapter code.

### 2.5 Actual state transfer

State transfer means preserving compatible values from the actual stack, not copying a display name or default class properties.

Battery example:
- read stored energy and capacity from the real source stack/capability;
- preserve compatible charge so the new AICraft battery begins charged;
- configure a real energy capability on the new output;
- distinguish EMPTY, CHARGED, NO_CAPABILITY, and UNKNOWN;
- missing capability is not zero; unreadable state is UNKNOWN;
- do not silently clamp, reset, discard, or arbitrarily sum batteries;
- record source and output values, transfer status, adapter, and reason.

Apply the same approach to compatible durability, enchantments, attributes, components, CustomData/NBT, fluid/container state and trusted mod-specific state. Use explicit outcomes: APPLIED, PRESERVED_NOT_APPLIED, MISSING, UNKNOWN.

Verify the new output itself. A source battery having energy does not prove the new AICraft item can store/use/persist it.

### 2.6 Server-authoritative mechanic validation

The AI proposes a plan; the Minecraft server decides whether the result works.

- **Green name:** every requested base mechanic is actually implemented and verified on the new AICraft output.
- **Red name:** a requested mechanic is missing, unsupported, not transferred, or UNKNOWN/unverifiable. Explain which part is missing.
- **Ordinary name color:** a basic item was requested and no special mechanic is being promised.

A picture, item name, class name, tooltip, or model claim is not proof of behavior. UNKNOWN must never turn green. One selected output plan must satisfy all required mechanics; do not combine unrelated partial proofs from different templates.

### 2.7 Strict Visual Architect

The Visual Architect is responsible for a coherent Minecraft-style image and for choosing its final resolution.

- 16×16 is the default, not a hard maximum.
- 24×24 or another justified size is allowed when the object's silhouette or details would be cramped or unclear at 16×16.
- Choose the smallest resolution that makes the complete object readable and harmonious.
- Consider requested purpose/name, actual ingredient materials and colors, exact slot positions, recipe form, and relevant previous craft examples.
- Keep transparent backgrounds, clear silhouettes, crisp pixel clusters, coherent palette, and consistency with the original 2.0.0 visual direction.
- The selected dimensions must survive image handling, texture storage, model/resource/atlas registration, synchronization, reload, and rendering. Never force a valid 24×24 image back to 16×16.
- Do not repeatedly pixelize or shrink a sprite that is already complete.

The architect should not create a literal collage of the ingredients. It should design a new item whose appearance makes sense for the result and the materials used.

### 2.8 Learn from crafting examples

Build an example store/retrieval path that ties together exact recipe slots, ingredient IDs, counts, tags, materials, roles, recipe shape, output concept, and the final visual design.

Owner illustration: a craft context with gold, gold and rails can teach the visual system to use fitting golden/metallic colors and rail-like structural motifs for similar later recipes. It should not copy the rail sprite, paste ingredients together, or hardcode a special case.

Store provenance and label the data:
- vanilla/mod examples;
- owner-approved examples;
- player examples only with appropriate opt-in;
- synthetic examples, clearly marked as synthetic.

Do not claim custom training or millions of examples until a real dataset, training run, model/version and evaluation results exist. Retrieval from examples is useful, but it is not the same as model training. The AICraft-AI endpoint/training backend has not been established by repository evidence; do not invent one.

### 2.9 Quality profile behavior

The quality profile controls reasoning effort within whichever development stage is active.

Suggested ordering:
1. **Just** — weakest: one minimal bounded analysis pass; no optional retries or multi-candidate debate. Mandatory local validation still runs.
2. **FAST** — quick bounded plan plus normal required checks.
3. **STANDARD** — intent classification, relevant template search, plan and self-check.
4. **HIGH** — broader search, candidate comparison, mechanic critique and revised plan.
5. **MAXIMUM** — independent candidate plans, additional catalogue pages, deeper state/pattern/mechanic critique, and bounded visual review.

The owner has explicitly fixed Just as the weakest setting; tune the exact budgets/implementation with measured cost and latency. Never let a weak profile disable correctness/security validators. If a stronger model is not actually available, report the downgrade honestly.

### 2.10 Provenance and persistence

For each item save:
- AICraft ID, exact display name, item/block kind and base implementation;
- all nine source slots with exact registry ID/count/role and compatible stack-state snapshots;
- recipe shape and intent;
- selected template(s), adapter ID/version, evidence, and validation status;
- every state-transfer value/status/reason, especially source/output charge and capacity;
- visual plan, Visual Architect decision, chosen width/height and rationale;
- craft-example IDs/versions used in the design;
- texture ID, dimensions, content hash and processing steps;
- quality profile, actual model/provider, bounded analysis trace and schema/generator version.

Persist across world save/load, server restart, transfers, player reconnect and client/server synchronization. The original recipe/saved-data/texture/network flow remains the preferred foundation.

## 3. Stage 2 architecture — do not implement before Stage 1 sign-off

Stage 2 works on an existing Stage 1 AICraft item.

Proposed responsibilities:
- balance/tune base properties and mechanics without losing the Stage 1 identity;
- refine behavior and configurable properties;
- define settings/configuration needed by Stage 3;
- add particles where the item design benefits from them;
- provide a 3D item model where it benefits the item and can be registered/rendered correctly;
- persist refinements as traceable revisions, with compatibility/migration and rollback.

Particles and 3D models are examples of Stage 2 work, not universal requirements for every item. The owner must approve the balancing dimensions, settings schema, and exact feature choices. Do not invent a numeric balance formula. Preserve the Stage 1 source data and provenance unless a deliberate, recorded change is made.

## 4. Stage 3

Stage 3 is currently undefined. Stage 2 may prepare settings for it, but no agent may invent Stage 3 behavior or implement it without an owner-approved specification.

## 5. Implementation order and gates

### Gate 0 — original system parity
- Verify the original JAR and preserve it unchanged.
- Complete class/resource/data parity mapping against the editable source.
- Prove key original crafting, ideas, result selection, output, texture, saved recipe, persistence and synchronization flows.
- Record PASS / FAIL / NOT VERIFIED for each behavior.
- Do not call Stage 1 complete while essential original 2.0.0 behavior remains missing.

### Gate 1 — reliable context
- Add exact immutable 3×3 ItemStack snapshots.
- Build the complete live registry catalogue.
- Add catalogue search/pagination and stale-grid protection.
- Test mixed materials and negative pattern cases.

### Gate 2 — fresh outputs and real mechanics
- Keep original dynamic item/output factories and extend them.
- Implement trusted adapters by mechanic family.
- Ensure all ordinary results are new AICraft outputs.
- Add server-side mechanic validation and red/green/ordinary state.

### Gate 3 — state transfer
- Test charged/full/empty batteries, missing and unreadable capabilities.
- Transfer compatible values to new outputs.
- Test durability, enchantments, attributes, components and CustomData/NBT.
- Prove persistence, reconnect, stack movement and sync.

### Gate 4 — visual design
- Add the Visual Architect decision contract.
- Support selected dimensions beyond 16×16 through the complete client/resource pipeline.
- Add craft-example indexing/retrieval and provenance.
- Validate that visual associations improve coherence without making collages or incorrect items.

### Gate 5 — Stage 1 release gate
- Original parity checks complete for required flows.
- Unit/fixture tests and relevant GameTests pass.
- Client + dedicated server creation, display, save/reload and multiplayer synchronization tested where possible.
- Report unsupported adapters and unknown state honestly.
- Owner accepts Stage 1 before Stage 2 begins.

### Stage 2 gate
Only after Stage 1 acceptance: design balance settings, revision semantics, particle support, 3D model registration/rendering, persistence and client sync. Stage 3 stays blocked.

## 6. Failure behavior

Never silently return a fake placeholder as a working special item. Never silently drop charge or other state. Never return an external template stack as the new output. Never convert UNKNOWN into zero or VERIFIED. Never force a Visual Architect-selected valid texture size back to 16×16. Never accept arbitrary model-provided code or unvalidated IDs.

On an error, keep the original safe fallback behavior if appropriate, explain the exact missing capability or failure, and preserve the original crafting flow.

## 7. Implementation status is separate from specification

This blueprint is the owner's intended architecture. It is not proof that every feature has been implemented. Current work must be checked at the exact branch HEAD and by exact-SHA CI. Texture dimensions, Visual Architect, learned craft examples, charged-state persistence, full 2.0.0 parity, client/server behavior and modpack capability coverage each require their own verification.
