# Owner clarification — state preservation and adaptive visual architecture

**Date:** 2026-12-24  
**Authority:** explicit owner clarification in the project coordination chat.  
**Scope:** binding Stage 1 requirements. The project continues into Stage 2 after Stage 1 is complete; see [ROADMAP_PHASES.md](ROADMAP_PHASES.md). This document supersedes older wording that both treats 16×16 as the only permitted final texture size and claims there are no later development stages.

## 1. Preserve real ingredient state — a charged battery must not become empty

The word *characteristics* includes the live state of the actual ingredient ItemStack, not merely its item type, class, tooltip, or default properties.

When a charged battery or energy-bearing item is used as an ingredient, the new AICraft output must start with the compatible charge transferred from that actual stack. It must not silently start at zero simply because the output item was newly created.

For an energy-bearing source, inspect and record at least:
- exact source slot and registry ID;
- capability/API and evidence source;
- stored energy and maximum capacity;
- receive/extract permissions and other supported semantics;
- whether the source is EMPTY, CHARGED, NO_CAPABILITY, or UNKNOWN.

The adapter must configure a real energy capability on the **new AICraft output**. Where compatible, preserve the source's stored charge and capacity semantics so that a battery holding charge produces a crafted item that is already charged. If the destination implementation has different capacity semantics, use an explicit, documented conversion rule and record both source and resulting values. Do not silently clamp, discard, reset, or invent energy. Do not sum several sources unless the recipe/adapter defines that operation.

Missing capability is not zero. An unreadable capability is UNKNOWN. A genuinely empty readable battery is EMPTY. Record each transfer result as APPLIED, PRESERVED_NOT_APPLIED, MISSING, or UNKNOWN, with a reason. Any requested state that is not transferred or verified must not be presented as successfully preserved.

Verify the resulting AICraft output itself, including its initial charge, capacity, receive/extract behavior, serialization, save/load, reconnect, stack movement, and server/client synchronization. A source battery's capability does not automatically become the output's capability.

The same actual-stack rule applies to compatible durability, enchantments, attributes, components, CustomData/NBT, fluid/container state, and trusted mod-specific state. Never substitute a default/empty probe for the real ingredient stack.

## 2. A strict Visual Architect chooses the final texture resolution

Texture generation is governed by a dedicated **Visual Architect** role. It is responsible for both the visual composition and the final resolution decision. The model/image generator may propose artwork, but it does not get to bypass the architect's constraints.

- **16×16 is the default**, because it is the normal Minecraft inventory-pixel-art baseline.
- 16×16 is **not a hard maximum or mandatory final size**. The Visual Architect may select another resolution when the specific object's silhouette, structure, or necessary visual detail genuinely benefits from it. For example, it may choose **24×24** for an item that would become unclear or cramped at 16×16.
- The architect must choose the smallest resolution that keeps the whole item readable, centered, recognizable, and stylistically consistent with Minecraft. It must justify non-default dimensions; do not upscale merely to make an image larger.
- Preserve transparent background, crisp pixel clusters, coherent palette, complete silhouette, and the original AICraftingTable visual direction. The result must remain a Minecraft-style item icon, not a photorealistic picture or a miniature scene.
- The chosen dimensions are part of the output contract and provenance. The resource pipeline, texture storage, model/atlas registration, synchronization, rendering, reload, and validation must preserve the selected width and height. Never force-normalize a valid 24×24 result back to 16×16.
- Perform one deliberate pixel-art recovery/normalization process at the architect-selected dimensions. Do not repeatedly pixelize or resize an already finished sprite.

The architect must consider the actual crafted concept and ingredients together: requested purpose/name, recipe pattern, exact occupied slots, material identity, ingredient colors/textures, relevant class/mechanic evidence, and visual balance. The result should look like a coherent item made from those materials—not a random picture and not a literal collage of the ingredients.

## 3. Learn visual relationships from crafting examples

The crafting-example knowledge base must teach the system how recipes, ingredient placement, material identity, and output appearance relate to one another.

For each usable example, retain where available:
- all nine ingredient slots and their exact registry IDs/counts;
- material families, tags, mod namespaces, classes, and relevant mechanics;
- recipe shape and the role of each ingredient;
- requested/output name and category;
- resulting visual plan, palette, silhouette, motifs, and final chosen resolution;
- provenance and whether the example is vanilla/mod data, owner-approved data, opt-in player craft data, or synthetic data.

**Illustrative owner example:** a recipe/context involving gold, gold, and rails should teach a visual relationship: a similar later craft can inherit a harmonious golden/metallic palette and rail-like structural or geometric cues when those cues fit the requested result. It should not blindly copy the original rail sprite or simply paste ingredient icons onto the output. The new item's purpose and full recipe context remain decisive.

The Visual Architect should retrieve and reason from relevant crafting examples, compare similar ingredient/material patterns, and combine their learned visual relationships with the current exact grid. This is intended to become a trained crafting-visual knowledge system, not a hardcoded special case for gold or rails.

Do not claim that a model has already been trained on these examples, or on millions of crafts, without a real dataset, training run, resulting model/version, and evaluation evidence. Until that exists, implement honest example retrieval and a traceable dataset-building path. Label synthetic examples as synthetic; player-contributed data requires appropriate opt-in and provenance. Do not invent an AICraft-AI endpoint or training backend.

## 4. Stage 1 is the initial craft-time stage

All of the requirements in this clarification belong to Stage 1 while the player creates the item in the crafting table. Stage 1 establishes the base item, preserves compatible ingredient state, designs its base mechanics, and produces its initial visual identity. After Stage 1 is completed and validated, Stage 2 refines and balances that created item, adds/configures settings for Stage 3, and may add particles or a 3D item model. Stage 3 has not yet been specified. Quality settings are independent of these development stages.

The output remains a **new AICraft item or block** with its own identity, state, texture, and provenance. Vanilla/mod items remain implementation templates and crafting evidence, not ordinary output stacks.

## 5. Provenance and diagnostics

Persist at least:
- source stack snapshots and exact source slots;
- source and resulting charge/capacity plus transfer status/reason;
- chosen Visual Architect resolution and its rationale;
- image/texture ID, dimensions, hash, and processing steps;
- relevant crafting-example IDs/versions and the visual relationships used;
- visual plan, palette/material rationale, and output variation ID;
- model/profile, quality trace, dataset/retrieval version when available;
- AICraft output ID and implementation/adapter versions.

Debug output must make it possible to answer: which ingredient supplied the charge, what the source and output charge values were, why a resolution was chosen, which craft examples influenced the visual plan, and which processing steps were applied.

## 6. Required regression tests

At minimum, add tests/fixtures for:
1. a partially charged battery producing a new AICraft item that starts with the transferred charge;
2. a full battery preserving its supported charge/capacity semantics;
3. a genuinely empty battery staying empty without being confused with missing capability;
4. no capability and unreadable capability being reported separately from zero;
5. transferred charge surviving save/load, reconnect, and stack movement;
6. an incompatible/unavailable state being explicitly reported rather than silently discarded;
7. a normal item selecting 16×16 by default when appropriate;
8. a detail-dense item selecting 24×24 when the Visual Architect justifies it;
9. non-default dimensions surviving resource registration, synchronization, reload, and rendering without forced 16×16 downscaling;
10. visually related crafting examples informing palette/material/motif choices while the generated result remains a new, purpose-correct AICraft design.

## 7. Current implementation boundary

These are binding requirements, not claims of completion. The restart branch currently has a standard NeoForge energy-storage foundation and a texture pipeline that was previously normalized to 16×16. Treat adaptive resolution, the dedicated Visual Architect decision contract, craft-example retrieval/training, and end-to-end charged-state persistence as work to implement and test. Do not mark them complete merely because this specification exists.

Read this document together with [PHASE1_OWNER_SPEC.md](PHASE1_OWNER_SPEC.md) and [AI_SWARM_RESTART_HANDOFF.md](../AI_SWARM_RESTART_HANDOFF.md).


## 8. Owner clarification — staged roadmap and Just profile

The owner subsequently clarified that development continues after Stage 1. See [ROADMAP_PHASES.md](ROADMAP_PHASES.md) for the binding sequence. Stage 2 is post-creation refinement/balancing of the Stage 1 item, including settings for Stage 3 and possible particle/3D-model capabilities. Stage 3 remains undefined until the owner specifies it. The analysis profile **Just** is the weakest setting; it does not activate a later development stage. Requirements remain unimplemented until code and tests prove otherwise.
