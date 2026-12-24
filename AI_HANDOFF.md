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
10. **Minecraft creative scope.** Any abstract in-game Minecraft item/block category is allowed, including fantasy weapons and game explosives, using only registered Minecraft/mod mechanics. Never add real-world construction, materials, dimensions, procedures, or operational instructions.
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

## Verified corrective work — Build 746 (2026-12-23)

This section supersedes earlier notes which described item templates but did not yet correctly route construction concepts or guarantee a fallback sprite.

### Construction and recipe intent
- Added CraftIntentClassifier to route placed-object concepts and recognized block recipe shapes into the new AICraft generated-block pipeline. A BlockItem is never treated as an ordinary item template.
- Ordinary item templates exclude registered BlockItem sources. Existing vanilla/mod blocks remain property/reference data; the output is a new AICraft block stack installed by AIBlockInstaller.
- Added 3x3 patterns for door, trapdoor, fence, fence gate, chest, slab, stairs, sign, ladder and generic block in addition to pre-existing safe tool/armor patterns. Each pattern is exactly nine cells; W means a registered wood/plank ingredient, S a stick/rod and I a consistent material.
- RecipeNameResolver normalizes supported construction names as well as item/armor names.
- A generic generated block is placeable and may be VERIFIED for placement-only concepts. The current generic block does not implement a two-block door/gate open/close state machine. Door-like concepts therefore remain red for that requested interaction.
- A stake/post concept is routed to a new AICraft block, but its current basic shape adapter is still cube-based. Dedicated post geometry remains outstanding.

### Live recipe knowledge (not model training)
- Added CraftingKnowledgeBase, which reads the active world's RecipeManager for RecipeType.CRAFTING. It counts currently loaded vanilla/mod/datapack recipes and returns up to eight exact output examples for the supplied ordered 3x3 grid (bounded to 4,000 characters).
- The same live recipe evidence is added to idea-name, item-result and generated-block prompts. The model is told that these are reference examples only: it must never copy the existing recipe output ItemStack/ID/class; every result remains newly generated by AICraft.
- /aicraft debug craftknowledge reports the number of loaded recipes and, while the player has the AICraftingTable open, exact recipe matches for its current grid.
- This is live retrieval/context grounding from the installed modpack. Qwen3 has not been fine-tuned on millions of crafting examples and its model weights are not updated by this feature. Any future fine-tuning must be a separate documented pipeline with curated data, licensing review, training/evaluation splits and a new model package.

### Textures and client delivery
- Replaced the previous universal circle/line fallback with MinecraftPixelItemArt: distinct native pixel silhouettes for basic tools, brush, book, armor and building tokens; material palettes derive from the real namespaced ingredient IDs. Output is 16x16 by default and optionally 24x24/32x32 using nearest-neighbour scaling.
- With the built-in Qwen text provider, this is deterministic local pixel-art generation, not neural image generation. A configured external visual provider still runs through the separate image stage and is pixelized before storage.
- Every dynamic generated item that requires its own sprite now gets a local pixel-art fallback when the visual stage returns no image, except book modifiers that preserve an existing saved target texture.
- The result stack records the per-result textureId; TextureManager persists the unique texture by generated ID. CAddTexturePacket now enqueues client renderer updates on the client work queue and lazily initializes the shared renderer before inserting received textures.
- Added pixel-art self-tests for distinct category silhouettes, non-empty pixel content, and 16x16/32x32 output sizes.

### Mechanic verification
- Vanilla BrushItem behavior can be verified as brush behavior. A generic class overriding use/useOn is not proof of archaeology semantics.
- Staff concepts require a trusted compiled adapter that proves the specific requested staff action; a generic use override alone remains unverified.
- Any abstract Minecraft game category is selectable as a creative item/block, including fantasy weapons and game explosives. Do not add real-world construction, materials, dimensions, procedures, or operational instructions.

### Build 746 evidence
- Exact code head: e326b842ea8142456e03c7e53623c02dfab7275f.
- CI Build #746 passed: compileJava, compileVerificationJava, verifyModLogic, check, build; log: All focused regression checks passed.
- JAR: aicraft-2.0.0.jar, 758,203 bytes, SHA-256 6634b773099b077a3a3ca0a2dd5ec651e34ac74e3954b83ead1a7a014656b202.
- JAR ZIP integrity passed and the archive contains CraftingKnowledgeBase, CraftIntentClassifier, MinecraftPixelItemArt, TemplateItemRuntime, GeneratedItemEnergyStorage, the texture packet class, armor models and English/Russian localizations.
- CI is not a live game test. Real client/server startup, render sync, modded template interactions, exact loaded-world recipe matching, save/reload, book modifiers and target-modpack compatibility remain to be tested in Minecraft.

## Position-aware grid and mechanic false-positive regression — 2026-12-23

- The idea stage now receives the exact occupied-cell mask in row-major order, in addition to the complete nine ItemStack records. The debug output prints the mask as three rows and a flat nine-character string.
- Standard tool/armor ideas are retained as AI-generated choices, but if no exact supported silhouette matches, the choice is marked MISSING/red with an explicit recipe-layout reason. The server does not silently rename a player's creative idea into a different item. The generated stack is also prevented from claiming the unmatched category is mechanically verified.
- The reported five-log arrangement at slots 0, 2, 6, 7, 8 must produce mask 101 / 000 / 111 (101000111) and must not match a Pickaxe/Shovel. Item names/materials never override slot geometry.
- Mechanic intent is reconciled before validation. An Oak Shovel must be checked for shovel mining; model prose that unexpectedly adds Energy Storage is discarded unless the name requests power or the input contains an actual energy-bearing ingredient. Explicit unsupported special effects remain UNKNOWN/red; they are not made green by a generic class hook.
- The output invariant remains unchanged: an external registry entry is a behavior template only; the final result is still a new AICraft item/block with its own generated identity and texture.
- Added /aicraft debug grid mask diagnostics and four self-test regressions for the exact five-log layout, Oak Shovel/Energy Storage false-positive, red idea-list status, and red final generated-stack status when the shape is unsupported.
- This is not a million-recipe fine-tune. Live RecipeManager retrieval and bounded preference memory are grounding/memory mechanisms. Actual neural fine-tuning still requires a curated, licensed dataset and a separately packaged trained model.

## Unlimited generation, prompt field, and AI agent memory — 2026-12-23

- AI idea requests and generated-item/block crafts have no per-player quota or cooldown. The legacy rate-limit facade remains for compatibility and returns unlimited capacity. One in-flight AI inference per player is serialized to protect model memory; this is not a total, daily, or per-session generation limit.
- The AICraftingTable GUI contains an optional short prompt (512 characters). It is sent through the idea request and carried to the selected item/block design stage. It is an untrusted creative preference only and cannot override ordered ingredient positions, real ItemStack state, AICraft output identity, template rules, mechanic verification, or required JSON schema.
- The three custom idea buttons receive click priority before the recipe-book component; the prompt EditBox is also handled before the recipe-book widget so it can be focused and edited.
- The configured AI provider remains the original repo AI path: BUILTIN text planning calls the bundled Qwen3 model using the OpenAI-compatible chat client. Block planning must also call this configured neural model; only sprite drawing remains local pixel-art generation.
- `/aicraft debug ai` runs a real in-game smoke request using a mixed-material pickaxe recipe and prints the three model suggestions plus mechanic status. This must be run inside Minecraft to verify neural inference; CI cannot execute the model.
- The full loaded-mod item and block registries remain discoverable as behavior/property templates. No existing source ItemStack/BlockItem is handed to the player. The player receives a new AICraft output identity with generated texture/state.
- Agent start-up rules are in `AGENT_PROMPT.md`; persistent user requirements are in `AGENT_TASKS.md`; `scripts/agent_tasks.py --check` verifies the prompt's owner-approved Git blob SHA. `.github/CODEOWNERS` requests owner review of these files and the guard workflow. Actual enforcement also depends on GitHub branch settings requiring code-owner approval.
- The player prompt field, network forwarding and quota removal are implemented in source. Live GUI clicking, prompt entry, repeated unlimited crafting, real Qwen3 inference, third-party mod mechanics, texture persistence and dedicated-server behavior still require game testing.
- No million-example neural fine-tuning has been performed. RecipeManager retrieval and adaptive local preference memory are not model training; true fine-tuning requires a curated, licensed dataset and separately trained/packageable weights.


### Follow-up correction — 2026-12-23

- The first exact-head build caught that GPTItemGenerator's public overload accepted the player prompt but its private `generateInternal` signature did not. The internal method now receives the same bounded prompt from both legacy and modern overloads; prompt forwarding is no longer dropped at the final item-planning call.


## Texture sizing, null safety, and stricter category routing — 2026-12-23

- Runtime log evidence from the user's modpack showed that item texture round-trips succeeded but some images had only 5×5 visible pixels inside a 16×16 canvas. The recovered pixel grid is now fitted to a centered transparent 16×16 inventory icon with a 12–14 px alpha-bound using nearest-neighbor sampling. It preserves aspect ratio, exact palette clusters, transparency and the Minecraft pixel-art edge style.
- Built-in Qwen texture rendering now receives the real ordered nine-slot ItemStack snapshot for both item and block sprites. The remote image stage also receives row-major slot snapshots, including material IDs and state, rather than only the concept string. Board/plank fallback art has an explicit wood-board silhouette and restrained grain.
- A placeable board/plank concept is now classified as a block before item-template selection. It must use the new AICraft block adapter (implementation_type=block, aicraft:ai_block); a BlockItem such as minecraft:oak_planks is never an item behavior template or a direct output.
- If the model selects a BlockItem as an item template, server validation now returns an explicit reason. The one correction attempt receives that failure text and the rule to select the AICraft block adapter for placeable boards/planks.
- Tool/armor recipe detection is stricter. Arbitrary stackable items and food are no longer accepted as untagged tool-head materials merely because their positions match a silhouette. Unknown mod materials must be supported by material tags, block mining tags, or material identity/class tokens. Food, tools, wearables and containers stay excluded.
- Model shape metadata now explicitly distinguishes mining tools, farming tools, armor, placeable blocks and ordinary items. Armor verification requires an Equipable template in the exact native equipment slot; a helmet template cannot pass a chestplate recipe. Unsupported pattern-bound shapes stay red/MISSING.
- Null guards now cover missing ItemStackArray objects, backing arrays, individual ingredient slots, registry IDs, malformed image base64/PNG, null images and invalid texture IDs. A corrupt remote image is replaced with the recipe-aware local pixel-art renderer instead of allowing a null texture to continue.
- Regression fixtures were added for valid/invalid axe materials, exact helmet/chestplate/boots silhouettes, board block routing/name preservation, 5×5-to-16×16 icon sizing, null slot snapshots and invalid texture inputs. Exact-head Gradle/CI execution and actual modpack retest are still pending at this source snapshot.
- The pasted log contained no explicit NullPointerException stack trace. These null guards address identified unsafe code paths; they should not be described as a confirmed null stack trace from the log.
- Live client rendering, Qwen3 inference, the Oak Board block result, all third-party tool/armor templates, save/reload and dedicated-server behavior still require an in-game test.


## Stable generated identifiers — 2026-12-24

- Keep the player's visible display name separate from the internal generated ID. For example, the visible name may be `Oak Board`, while the persisted item/block/texture key is `oak_board`.
- `RecipeNameResolver.normalizeIdeas` must always convert idea IDs to lowercase filesystem-safe ASCII slugs before they reach `AIBlockInstaller`, `TextureManager`, `SpecialItemManager`, or recipe persistence.
- Russian IDs are transliterated; unsupported scripts fall back to a deterministic hash-backed slug. The display name remains localized and unchanged.
- Never pass a display name directly to `AIBlockInstaller.install`: that installer intentionally accepts only `[a-z0-9_]{1,64}`.
