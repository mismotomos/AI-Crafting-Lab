# Template discovery and new AICraft output architecture

**Binding design reference:** [Phase 1 Owner Specification](PHASE1_OWNER_SPEC.md)  
**Baseline:** original AICraftingTable 2.0.0 JAR.  
**Status:** this document describes the intended contract; do not treat every adapter or runtime behavior as complete until tests prove it.

## Core rule

The AI selects an implementation **template**, not the final item. The server must create a new AICraft item or block with its own stable ID, display name, data, texture, recipe, and provenance.

Never use `new ItemStack(templateItem)`, `new ItemStack(block.asItem())`, or a source ingredient as the ordinary crafting result. This was the semantic regression that moved the project away from the original mod's idea: original 2.0.0 created a new AICraft dynamic item/food item and stored the generated behavior/name on that result.

## Three separate concepts

1. **Template descriptor** — an automatically discovered vanilla/mod registry entry, class hierarchy, interfaces, tags, components, attributes, and mechanic evidence.
2. **Mechanic/output adapter** — trusted compiled AICraft code that transfers supported base behavior/state to a new AICraft output and verifies that output.
3. **AICraft output** — the new item/block the player receives.

A template may be fully discovered yet have no compatible output adapter. In that case, keep it in the full catalog, display the unsupported/unknown evidence, and do not mark the requested mechanic green.

## Automatic full discovery

The runtime index is built from:
- every registered `BuiltInRegistries.ITEM` entry;
- every registered `BuiltInRegistries.BLOCK` entry;
- vanilla and all mods loaded in the current game instance;
- registry IDs, namespace/mod IDs, Java classes, superclass/interface information, relevant components/tags, attributes and supported behavior evidence.

There must be no hardcoded short whitelist of vanilla templates and no manual mod-ID list. The local index is the full universe; per-request AI context may use relevant search results/pages, but the AI must be able to request more pages and discover every relevant entry. Disallowed, unsupported, or unknown entries remain visible in diagnostics with reasons.

## How Phase 1 should work

1. Capture the exact 3×3 recipe and actual ItemStack state at each slot.
2. Interpret the requested result name together with slot positions, ingredient roles, classes, tags, and state.
3. Search the complete template index and compare evidence-backed candidates.
4. Choose one suitable AICraft output adapter for the requested base mechanics.
5. Extract only compatible state from the real source stacks and configure a fresh AICraft item/block.
6. Generate a Minecraft-native texture at the Visual Architect-selected resolution (16×16 by default; justified 24×24 or other sizes are allowed) and a context-correct name.
7. Verify the mechanics on the new AICraft output.
8. Save recipe, template, adapter, state-transfer, variation, texture, and mechanic provenance.

The current implementation target is Stage 1: base design while crafting. After Stage 1 is complete, Stage 2 will refine/balance the created item and may add particles or a 3D model while preparing settings for Stage 3. Stage 3 remains undefined. Analysis quality profiles (Just, FAST, STANDARD, HIGH, MAXIMUM) are separate from development stages. See `ROADMAP_PHASES.md`.

## Existing original factories

The original AICraft dynamic implementations remain important output bases:
- `standard` / `MainItem` — ordinary dynamic item and supported tool behaviors;
- `food` / `MainFoodItem` — actual eating/drinking behavior;
- `brush` / `MainBrushItem` — actual brush behavior;
- AICraft generated block types — new AICraft block outputs.

These IDs identify AICraft output factories, not external template items. Extend these factories where appropriate rather than replacing the original dynamic-item system.

## State transfer

Use the actual ingredient stack, not a default template probe, for dynamic state. Transfer only state supported by the output adapter:
- EnergyStorage values/capacity/receive/extract semantics;
- durability;
- compatible enchantments;
- attributes and components;
- CustomData/NBT and other mod state only through a trusted integration.

Missing capability is not zero charge. Unreadable state is UNKNOWN. A template's capability is not automatically inherited by a new output. The new AICraft result must actually expose and persist the configured behavior.

## Mechanic status

- RED: requested base mechanic is missing, unsupported, not transferred, or cannot be verified on the new AICraft output. Show the exact reason.
- GREEN: every required requested mechanic works on the new AICraft output and is verified server-side.
- ORDINARY name color: no special mechanic was requested; the result is a normal base AICraft item/block.
- UNKNOWN must never be treated as verified or green.

The AI cannot set final status. Runtime validation owns it.

## AICraft-AI and provider boundary

AICraft-AI is the intended primary intelligence. The repository currently does not establish a confirmed AICraft-AI endpoint/protocol/model contract. Do not invent one. Define a versioned client interface once the real service endpoint/auth contract is available. Preserve the original provider path as an interim compatibility fallback; it must still pass through local validation and must not claim unsupported behavior.

Do not claim million-example training until an actual dataset/training run/metrics exist. A large prompt or the full live catalog is not training.

## Extension API

Use the existing trusted adapter extension points in `RuntimeImplementationCatalog`. New adapters must be compiled code, namespaced, versioned, and tested. Never load AI-supplied Java classes or bytecode.

See [MECHANIC_DESCRIPTOR_API.md](MECHANIC_DESCRIPTOR_API.md) for evidence scopes and adapter contracts, and [EXTENDING_ITEM_CLASSES.md](EXTENDING_ITEM_CLASSES.md) for safe extension guidance.


## Latest owner clarification — charged state + adaptive visual architecture (2026-12-24)

This section is binding and is further specified in [OWNER_CLARIFICATION_2026-12-24.md](OWNER_CLARIFICATION_2026-12-24.md). It supersedes older strict-16×16 wording.

- **Real state transfer:** a charged battery ingredient must produce a new AICraft output that starts with the compatible transferred charge and capacity semantics, not an item reset to zero. Read the actual source ItemStack/capability. Distinguish EMPTY, CHARGED, NO_CAPABILITY, and UNKNOWN; never treat missing/unreadable capability as zero. Apply state to a real output capability, record APPLIED/PRESERVED_NOT_APPLIED/MISSING/UNKNOWN, and verify save/load/network/stack movement.
- **Visual Architect:** a separate strict visual-architecture role chooses composition *and final resolution*. 16×16 is the default, not a hard ceiling. It may choose 24×24 or another justified size when the item's silhouette/detail needs it. Preserve transparent Minecraft pixel art and do not force a valid non-16 result back to 16×16.
- **Craft-learning for visuals:** the architect must reason from actual crafting examples—ingredient identities, exact slots, materials, recipe shape, output concept and resulting art. For example, gold + gold + rails should teach reusable golden/metallic and rail-like visual associations for similar recipes, not literal sprite collage or a hardcoded gold/rail rule. Build a traceable dataset/retrieval/training path; never claim model training until a real dataset, run, model and evaluation exist.
- All of this remains inside the **single craft-time Phase 1**. No item evolution or later progression stage.
- Record these requirements in the canonical addendum and update the handoff for future agents. Requirements are not proof that the features are already implemented.
