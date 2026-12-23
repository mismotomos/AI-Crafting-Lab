# AI Crafting Lab — AI handoff / design invariants

Updated: 2026-12-23  
Target: Minecraft 1.21.1 · NeoForge >= 21.1.244 · Java 21  
Active implementation branch: `feat/offline-ai-mod-compat-book`  
Integration PR: https://github.com/mismotomos/AI-Crafting-Lab/pull/13

This file is the durable design brief for future AI agents and contributors. Read it before changing crafting, item generation, naming, mechanic validation, texture generation, or template selection.

## Product idea — do not replace it

AICraft is an AI-powered **new item and block generator**. The player supplies an ordered 3×3 recipe and a concept. The mod must design and create a new AICraft item/block, its unique identity, name, properties, persistent state and Minecraft-style texture.

A registered item/class from another mod is a **behavior template only**. It is not the crafted result and must never be handed to the player as the output. The template supplies a source class, supported gameplay behavior, attributes and evidence. AICraft creates its own item stack and stores the exact source template registry ID.

The same applies to blocks: a third-party block can be inspected as a property/behavior reference, but the result is a new AICraft-generated block using the AICraft block adapter and generated faces. Never substitute a source BlockItem as the crafted block.

## Mandatory architecture rules

1. **One crafting design stage.** The current mod generates the base item/block and its first functional behavior. Do not silently add an unrelated upgrade/economy/progression system or extra development phase.
2. **Template != output.** A model item selection must be `implementation_type=template` with an exact external `template_id`. The output must be an AICraft registered base such as `aicraft:meta_item`, `aicraft:meta_food_item`, `aicraft:meta_brush_item`, or the slot-specific `aicraft:meta_helmet_item`, `meta_chestplate_item`, `meta_leggings_item`, `meta_boots_item`. Do not return an existing mod ItemStack.
3. **No direct existing item output.** `implementation_type=item` must stay rejected server-side. Legacy factories are only AICraft-owned dynamic bases (standard, food, brush), never a way to output an existing third-party item.
4. **New blocks only.** An existing mod block is template evidence; new block output must use `implementation_type=block` and `implementation_id=aicraft:ai_block`. AICraft builds its own shape and textures.
5. **Exact identity.** Keep full namespace IDs. Never strip namespaces when resolving templates. Never trust a model-supplied Java class name or load model-generated code.
6. **Same candidate AND.** All mandatory mechanics for a single result must be verified on the same exact template/output. Never combine flight on one item with energy on another and call the result green.
7. **UNKNOWN is not VERIFIED.** Missing, inaccessible, untrusted or ambiguous evidence cannot be treated as proof.
8. **State comes from actual ItemStacks.** Do not infer charge, enchantments, durability, attributes, contents, fluid, custom data or other state from a display name or picture. Use actual input data and preserve compatible state on output.
9. **Keep the original mod's idea.** Preserve the original recipe-driven AI item/block design, image/pixel-art pipeline, options GUI, inventory/texture persistence, book modifier workflow, networking and existing safe behaviors. Extend rather than replace them.
10. **Safety filters stay in place.** Do not remove the current filters for dangerous weapon/explosive item classes or IDs. Do not add a weapons/nuclear/explosive output path.
11. **Every meaningful change is documented.** Update this file and `PORTING_STATUS.md` in the same branch. Explain which user requirement the change addresses, what changed, what remains incomplete and what was actually tested.
12. **Do not claim runtime success from CI alone.** A green build proves compilation and configured checks; it does not prove a Minecraft client/server session or compatibility with every mod.

## Current output pipeline

- `RuntimeImplementationCatalog` indexes all loaded vanilla/mod ITEM and BLOCK registries after registration.
- The complete server catalogue is retained for exact lookup and mechanic validation. The model prompt is bounded and relevance-ranked to stay inside the local neural model context window. A bounded prompt is not a whitelist: do not make manual mod-ID allowlists or delete entries from the server-side index just to reduce tokens.
- The model selects a template ID, not an output item ID.
- `GeneratedItemClassRegistry.resolve` resolves that exact source and instantiates a new AICraft base ItemStack. Direct item output is rejected. Block output is only `aicraft:ai_block`.
- `GeneratedItem` writes its own generated ID/name and persists `templateId` / template class separately from the AICraft output Item identity.
- `TemplateItemRuntime` delegates supported methods from the selected source class to the generated stack. Current methods include use/useOn, tool actions, mining, attributes, stack-use timing, release, inventory tick, flight and equipment hooks where the source overrides them.
- Third-party private APIs, callbacks, event-based behavior, source-item identity checks and arbitrary mod internals may not be generically delegable. These require explicit trusted compiled adapters or a safe template-specific bridge. Do not claim universal compatibility from class/name matching alone.
- Energy state for generated stacks is persisted in their AICraft custom data and exposed by the AICraft energy capability. Do not claim every arbitrary foreign capability (e.g. complex fluid/container handlers) is fully cloned unless its exact runtime transfer path is implemented and tested.

## Recipe understanding and names

- Inspect the real ordered 3×3 ItemStacks, not screenshots or display text alone.
- Detect supported tool/armor silhouettes separately: pickaxe, axe, shovel, hoe, helmet, chestplate, leggings, boots. Do not classify every pattern as a generic tool.
- For mixed-material pickaxe recipes, the top row must contain three distinct registered Item identities; the middle and bottom handle positions accept registered stick/rod/shaft/handle-like items. Use full namespaced Item identity.
- If a supported pattern is detected, the final result name must retain that category. Example: a pickaxe-shaped recipe cannot be renamed into a scythe or shovel simply because the model proposed it. The model can add a variation adjective; the server normalizes the base category and material label.
- If no supported pattern is detected, use a short concept name that fits the actual recipe and does not invent a tool/armor category.
- Repeating the same recipe may produce different safe name/texture variations, but it must not change the required functional category or lie about mechanics.

## Mechanics, colors and descriptions

- A mechanic is a functional claim, not a visual theme. Examples: a tool mines blocks, brush performs brushing, a staff performs its actual action, armor can equip in its correct slot, wings provide real flight, a battery has a functioning charge store.
- Green name: every requested/required mechanic on the selected single template is VERIFIED for the generated output.
- Red name: a required mechanic is MISSING or not actually supported. This result is a decorative/empty placeholder relative to that request.
- UNKNOWN must not be green. If the UI has a distinct UNKNOWN status, explain it; otherwise display conservatively as unverified/red rather than pretending success.
- A generated item with no special mechanic request does not need to be red solely because it is a basic item. Ordinary base items/blocks are valid outputs.
- Add a concise lore line under the name describing verified functionality. Red/unknown results must explain which requested behavior is missing/unverified.
- Decorative wings are not flight. A class method called `use` is not proof of arbitrary semantics. A brush-like name is not proof of brush behavior. Verify exact hooks, components/capabilities, or a trusted adapter.
- Use Minecraft 1.21.1-native APIs. In this environment `DataComponents.EQUIPPABLE` is not available in the NeoForge 21.1.244 compile API; armor should be checked using the real `Equipable` contract and correct equipment-slot registration instead.

## Preserving recipe state

Read and carry compatible data from actual ingredients:
- full namespaced item ID and source template identity;
- charge/capacity/receive/extract state when an EnergyStorage capability exists;
- damage, max durability and stack size;
- existing enchantments and compatible enchantments from a book modifier;
- effective/default attributes;
- relevant data components, CustomData/NBT and other serialized mod state;
- inventory/fluid state only when the corresponding capability serialization/transfer is explicitly supported.

When a pre-existing generated AICraft item is used as the next recipe ingredient, preserve its original source `templateId` and state. A book modifier changes the target's state but must not silently change its output template. Special turquoise modifier operations require the actual registered item ID/tag and a saved target texture. For open/seal variants, reuse the existing texture and make a minimal page/seal mark; do not generate a completely new design.

## Art direction

- Item textures must look native to Minecraft modded item art: default target 16×16, optionally 24×24 or 32×32 only where detail requires it.
- Avoid photorealistic/AI-glossy art, smooth gradients and giant canvases that look unrelated to Minecraft inventory icons.
- Use the existing pixel-art renderer and exact palette derived from recipe materials. A text model does not itself generate PNG artwork.
- For turquoise/open/sealed book variations, preserve the original silhouette and almost all pixels. Reuse the base texture ID and only add the tiny requested mark/page crease when the operation is verified.
- Textures are not evidence of mechanics.

## Learning: be honest about scope

- The bundled Qwen3-4B model is a pretrained general-purpose text model, not a million-craft fine-tuned model.
- Do not claim that it has been trained on millions of Minecraft recipes.
- The current adaptive memory is a bounded local preference table of successful recipe-to-template choices; it does not update Qwen weights. Keep it bounded, safe, versioned and free of private/unsafe ingredient data.
- Real fine-tuning would require a curated dataset, training pipeline, validation split, model licence review and a separate model package. Do not fabricate such training.

## Debug and release expectations

Keep commands for:
- listing/filtering every registered template;
- inspecting a held generated output and its exact source template/class;
- inspecting all 9 crafting slots, recipe shape, components, attributes, charge and state;
- showing exact per-mechanic VERIFIED/MISSING/UNKNOWN evidence and adapter provenance;
- testing a generated item to prove its output Item ID is AICraft-owned, not the source template ID;
- testing each supported tool/armor pattern and name normalizer;
- checking energy/enchanted-book/special-book state preservation;
- testing 16×16 pixel-art output and texture reuse;
- reporting model/runtime readiness and bounded prompt size;
- refreshing the registry catalogue and reporting scanned item/block counts.

Before calling the mod ready:
1. Run the full GitHub Actions `build` and all configured verification tasks on the exact final commit.
2. Inspect the built JAR and ensure the new source files/classes/resources are packaged.
3. Run a real client session and dedicated server session; test new item/blocks, crafting, use/useOn, save/reload, reconnect, texture sync and book modifiers.
4. Test with actual modded templates from the target modpack, not only synthetic IDs. Test at least one brush/staff/armor or tool class and record which methods/abilities were proven.
5. Confirm red/green names and lore match mechanic validation.
6. Keep the PR draft until runtime validation is complete. Do not merge to `main` without the project owner's explicit approval.

## Current implementation caveats to close

- Generic hook delegation cannot transparently reproduce every mod's private API or methods that insist on the original source Item identity. Add trusted adapters or explicit bridges for these cases; fail closed as MISSING/UNKNOWN.
- State transfer of EnergyStorage and serialized components is implemented at source level, but fluid handlers, inventory handlers and exotic mod-specific capabilities need dedicated exact persistence/transfer validation before advertising that they are preserved.
- Client rendering, dedicated server, full target modpack compatibility, real Qwen inference and save/reload/reconnect need actual game testing after a successful CI build.
