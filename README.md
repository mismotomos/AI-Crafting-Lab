> **Branch dashboard:** [Purpose, completed work and next tasks](https://github.com/mismotomos/AI-Crafting-Lab/blob/feat/offline-ai-mod-compat-book/BRANCH_STATUS.md) · [Central AI memory archive](https://github.com/mismotomos/AI-Crafting-Lab/tree/archive/project-memory) · [All branches](https://github.com/mismotomos/AI-Crafting-Lab/blob/archive/project-memory/BRANCH_INDEX.md).

# AI Crafting Lab

> **ATTRIBUTION REQUIRED FOR FORKS** — Forks and redistributions containing original contributions owned by mismotomos must visibly credit **AI Crafting Lab by mismotomos**, link to [the original repository](https://github.com/mismotomos/AI-Crafting-Lab), and identify the fork as unofficial. See [LICENSE-MISMOTOMOS](LICENSE-MISMOTOMOS) and [ATTRIBUTION.md](ATTRIBUTION.md). Existing upstream and other-contributor licenses remain in force.

Editable Minecraft mod workspace targeting **Minecraft 1.21.1 + NeoForge**.

## Current implementation

- Minecraft 1.21.1
- NeoForge 21.1.244 or newer
- Java 21
- Mod ID: `aicraft`
- Imported editable source baseline: upstream NeoForge port 1.2.0

## Live implementation catalogue

The live catalogue indexes registered item and block implementations from vanilla and every loaded mod; no manual mod-ID list is required. The server retains the full index for exact resolution and validation, while each model request receives a bounded relevance-ranked subset (32 item templates and 6 block property templates in the current prompt) to stay within the context window. **These entries are templates, not ready-made crafting outputs.** For item results, the model must select an exact `template_id` using `implementation_type=template`. The server then creates a new AICraft meta item and stores the source template ID separately. Direct existing-item output is rejected. For blocks, existing mod blocks are property references only; a new placed result uses `implementation_type=block` and `aicraft:ai_block`, then AICraft generates the block shape and faces. All registered vanilla/mod item and block implementations can be discovered as templates, including Minecraft game combat/defense categories. They are never handed to the player as output stacks: AICraft creates the new result. All effects remain abstract Minecraft gameplay mechanics; the mod does not provide real-world construction instructions. IDs and Java class names locate candidates; only actual runtime evidence or a trusted adapter can verify a mechanic.

## State-aware crafting

The crafting prompt includes data from the actual input `ItemStack`: registry ID, implementation class, count, durability, the component snapshot, effective stack attribute modifiers, default attributes, active and stored enchantments, block properties, custom NBT, and live NeoForge energy capability values. Energy state is separately identified as CHARGED, EMPTY, NO_ENERGY_CAPABILITY, or UNKNOWN. This is text data; the model is instructed not to infer state from pictures.

The output is always a new AICraft item. When a matching template ingredient is present, the mod copies compatible state into the new stack: serialized components/custom data, damage and stack limits, attributes, enchantments, and EnergyStorage values when exposed. The chosen `templateId` remains the source of delegated behavior. A book modifier keeps the exact target template and original generated texture; compatible stored enchantments can be merged without replacing the generated output identity. This is not a universal clone of every proprietary capability: fluid/item-handler or private mod state must be explicitly serialized/transferred and tested before it can be claimed as preserved.

Mixed-material pickaxe recipes use the actual 3x3 ItemStacks: the top row must contain three different registered Item identities, and the center and bottom-center slots must contain stick/rod/shaft/handle-like items. Material recognition does not depend on an item display name or a mod namespace; eligible untagged modded items can be used. The idea list guarantees at least one pickaxe suggestion for this detected shape.

## Mechanic verification and status

An AI-provided description or picture is not proof. A mechanic is verified only when runtime inspection of the exact selected template and generated AICraft stack confirms the required Minecraft actions/components/capabilities, or a trusted compiled adapter reports VERIFIED evidence. A generic `use` method or matching registry name does not prove arbitrary semantics.

- All required mechanics verified on the same template: the generated item's name is green and lore lists the verified capabilities.
- Required mechanic missing or unsupported: the generated item's name is red and lore explains which capability is missing; it is a placeholder for that requested function.
- Unreadable or ambiguous evidence is UNKNOWN, never green. It is displayed conservatively as unverified.
- A basic item with no special mechanic request is not marked missing simply because it has no special behavior.
- A class with no detected behavior is not promoted as a working tool just because its name or generated picture looks like one.
- Suggested ideas are checked too: any wings idea requires real flight behavior; decorative wings are not exempt from that requirement. Unsupported flight wings, energy items without a matching energy capability, and tool names without the relevant registered action are shown in red. Hover the suggestion for the verification result.
- A charged requirement uses the real input ItemStack. An item without a matching recipe stack or with an unreadable EnergyStorage capability remains UNKNOWN and is never reported as verified.
- Book-plus-item recipes create another new AICraft output while preserving the exact target template, its compatible state and base texture. Normal enchanted books transfer compatible stored enchantments. Turquoise open/seal operations require an exact registered modifier/target and reuse the original texture with only a tiny state mark.

This check is conservative. For arbitrary mod classes, detecting an overridden hook proves that the class implements a custom interaction, but cannot mathematically prove every semantic claim made by a third-party mod. The debug commands expose the class and components for inspection.

## Bundled offline neural AI

The default provider is `BUILTIN`, backed by the **pretrained Qwen3-4B Q4_K_M GGUF neural language model**. It is run locally by the bundled llama.cpp server; it does not call OpenAI, require an API key, or require the player to install a separate model.

The complete Windows x64 test package contains:
- `mods/aicraft-2.0.0.jar`
- `aicraft-ai/models/Qwen3-4B-Q4_K_M.gguf`
- bundled llama.cpp CPU and CUDA 12.4 runtimes
- model/runtime license files and a first-start guide

Extract the package directly into the Minecraft instance directory (the directory containing `mods`). The mod detects the bundled files, starts the local server automatically, tries CUDA first and falls back to CPU if the CUDA runtime cannot start. The inference server listens only on `127.0.0.1`; its output is written to `logs/aicraft-neural-ai.log`. No provider selection, API key, model download, or external server setup is required.

Model source: [Qwen3-4B-GGUF](https://huggingface.co/ggml-org/Qwen3-4B-GGUF). The bundled Q4_K_M file is approximately 2.5 GB and is distributed under Apache-2.0. The inference engine is [llama.cpp](https://github.com/ggml-org/llama.cpp), distributed under MIT. This is a pretrained general-purpose language model; it has not been fine-tuned specifically on this mod's recipes. The mod supplies Minecraft-specific prompts and validates all selected implementations against its live registry and mechanic evidence.

Qwen3-4B is a text model. The current item/block sprite pipeline remains local pixel-art rendering; it is not generated by the language model. Adaptive local preference memory remains a separate preference mechanism and does not modify the neural model weights.

The first packaged runtime targets **Windows x64**. Remote `OPENAI` and `CUSTOM_OPENAI_COMPATIBLE` providers remain available as optional alternatives. The common config still exposes provider/model options, but ordinary installation of the bundled package does not require the player to edit them.

Use `/aicraft debug localai` to inspect the selected provider, local model availability, runtime readiness and adapter counts.

## Turquoise modifier book

The real turquoise modifier book is identified by its exact item registry ID, not its colour or display name. Hold the modifier book and run `/aicraft debug specialbook register`. Hold the book/item being modified and run `/aicraft debug specialbook target-register`. The registrations persist in `config/aicraft-special-books.json`.

With exactly one registered modifier and one registered target, the built-in planner offers `Open`, `Seal` and `Preserve` only when the target is a generated book with an existing saved sprite. Open/seal derives a tiny page crease or seal mark from the original texture; it does not regenerate the image or replace the target implementation. For a normal enchanted book, the target item and its components are preserved and compatible stored enchantments are merged.

## Compatibility with other mods

The runtime catalogue automatically indexes every registered item and block from vanilla and all currently loaded mods, including registry ID, Java class hierarchy, components, attributes, common tool actions and block properties. Item snapshots include energy, portable item-handler inventory and fluid-handler tank state. Standard NeoForge capabilities provide compatibility with many mods without a per-mod list.

Catalogue construction is lazy and begins on the first runtime query, not during early common setup. This allows optional mod APIs to finish initialization before third-party blocks are inspected. Description translation keys are derived from exact registry IDs rather than by calling overridable third-party description methods during discovery.

For mechanics implemented only through a mod's private API, that mod can provide a compiled `TrustedItemMechanicAdapter` or `TrustedBlockMechanicAdapter` using Java `ServiceLoader`, or register one directly through the public extension API. Provider files use:

- `META-INF/services/com.watermelon0117.aicraft.gpt.TrustedItemMechanicAdapter`
- `META-INF/services/com.watermelon0117.aicraft.gpt.TrustedBlockMechanicAdapter`

After installation, run `/aicraft debug catalogrefresh` to rebuild the cached catalogue. The AI never compiles or loads code returned by a model. An unknown private mechanic remains UNKNOWN until a trusted adapter provides evidence; the mod will not claim universal compatibility without that proof.




## Generated block mechanic status

Generated block items persist their selected block properties in their block-entity data. The held block item displays an under-name lore line describing its confirmed shape, tool requirement, hardness, light, sound, flammability and transparency. When the requested name explicitly asks for a supported property that the selected block does not have, its name is red and the missing property is listed. Requests for storage/inventory, automation/redstone, energy, flight or teleportation remain missing because the current generated-block adapter does not implement those systems. The lore is reconstructed from saved block-entity data after the block is placed and broken.

## Debug commands

Requires permission level 2 (operator/cheats):

- `/aicraft debug held` — inspect the main-hand item ID, Java class, components, durability, and detected behavior.
- `/aicraft debug grid` — inspect all nine input stacks and the detected recipe shape while the AI Crafting Table is open.
- `/aicraft debug registry` — print counts for loaded items, placeable blocks, and factory implementations.
- `/aicraft debug implementation <namespace:id>` — inspect one exact registered item/block implementation, its class, attributes, mechanics, and whether it is an allowed generation candidate.
- `/aicraft debug templates [query]` — list/filter external mod Item templates across the loaded registry; shows exact ID, mod, class and detected behavior evidence.
- `/aicraft debug templateheld [concept]` — inspect a generated AICraft output in the main hand, its stored source template ID/class, delegated hooks, saved state and optional requested mechanic status.
- `/aicraft debug specialbook` — show the held item's exact registry ID and both special-book registration statuses.
- `/aicraft debug specialbook register` / `unregister` — register or remove the exact held item ID as a turquoise modifier book.
- `/aicraft debug specialbook target-register` / `target-unregister` — register or remove the exact held item ID as a modded book target.
- `/aicraft debug specialbook targets` — list locally registered target IDs; `list` shows both marker and target IDs.
- Registrations are stored in `config/aicraft-special-books.json` on the server installation; IDs are never inferred from colour or display name.
- `/aicraft debug audit` — run the item/mechanic suite, generated-block fixture suite, packaged-resource audit, and loaded safe catalogue check. This is a server-side smoke audit of the full loaded implementation catalogue, not a substitute for client/server integration testing.
- `/aicraft debug selftest` — check mixed-material pickaxe recipes, handle positions and registered handle classes, decorative/functional wings, multi-mechanic validation, real attributes, ItemStack snapshots, safe catalogue filtering, empty enchanted-book rejection, compatible enchantment upgrades with existing enchantment preservation, red-name/Lore validation, and item sprite round-trip encoding.
- `/aicraft debug resourceaudit` — verify that required blockstates, models, loot tables, book tags, and license notices are present inside the mod JAR.
- `/aicraft debug placedblock` — while standing on a generated block, inspect its registered block ID, implementation class, state and saved block-entity data.
- `/aicraft debug concept <name>` — test whether an idea name has a matching registered mechanic (for example a flight-capable wing or an energy-storage item).

## Pixel-art generation

Generated AICraft item art targets the native Minecraft modded-item look. The default canvas is 16×16; 24×24 or 32×32 is used only when extra detail is needed. The output is pixel art, not a photorealistic/soft-gradient image. The language model supplies text planning only; the local pixel-art renderer produces the sprite. A book target with an open/seal modifier keeps its original texture and receives only a tiny page/seal mark when the operation is verified.

The image endpoint supplies a larger source image, so the visual result still needs client testing. Visual appearance is never used as evidence that an item has working mechanics.

### Special turquoise book

A special modifier book is identified only by its exact registered item ID, never by turquoise colour, texture, display name, or a guessed ID. You can add its actual ID to the datapack tag `aicraft:special_book_modifiers` or hold it and run `/aicraft debug specialbook register`. For a modded target book, hold that exact item and run `/aicraft debug specialbook target-register` (or use the `aicraft:special_book_targets` datapack tag). These server-local registrations are stored in `config/aicraft-special-books.json`; `list` and `targets` show the saved IDs, and the matching `unregister` command removes the held item. No display name or texture inference is used. To inspect the exact ID and current status, use `/aicraft debug specialbook` or `/aicraft debug held`.

```json
{
  "replace": false,
  "values": ["yourmod:your_turquoise_book"]
}
```

With a tagged modifier book and exactly one target, the target's exact registered Item implementation and original generated texture ID are preserved. The AI must explicitly choose `preserve`, `open_book`, or `seal_book`; opening/sealing is accepted only when the target is a registered book-like `MainItem` and its saved texture file exists. Other targets can use `preserve` only. The selected operation is serialized as `aicraft.specialBookOperation` and `aicraft.bookState`, and shown in the item's lore. For `open_book` and `seal_book`, the mod derives a tiny visual variant from the original sprite: a narrow page crease or a 2×2 seal mark. The canvas size and original silhouette remain unchanged, the original texture is stored as `baseTextureId`, and repeated state changes always derive from that original rather than stacking marks. Ordinary books, writable books, written books, and empty enchanted books do not activate modifier mode. The special book remains inactive until a real registry ID is added to the marker tag.



### Special book target tag

The default target tag is also empty. A modded book target can be added either by exact registry ID to `data/aicraft/tags/item/special_book_targets.json` or by holding it and using `/aicraft debug specialbook target-register`. An open/seal visual state is accepted only for a target implemented by the dynamic `MainItem` renderer with an existing saved texture; other registered books can still be preserved as targets but use the `preserve` operation:

```json
{
  "replace": false,
  "values": ["yourmod:your_book_item"]
}
```

## Build

Requirements: JDK 21.

Windows: `gradlew.bat build`  
Linux/macOS: `./gradlew build`

GitHub Actions also builds the project and uploads the resulting JAR as a workflow artifact.

## Source version and attribution

This repository starts from the public, unofficial NeoForge port of AICraftingTable by **softboundless**, based on the original project by **AlexLee1235 / Watermelon0117**.

The separately supplied JAR identifies itself as **AICraftingTable 2.0.0** and requires NeoForge 21.1.244 or newer. This repository's editable source baseline is the port version 1.2.0 / NeoForge 21.1.241; it is not represented as an exact source reconstruction of the 2.0.0 JAR.

See:
- `docs/GENERATED_ITEM_CLASSES.md`
- `docs/EXTENDING_ITEM_CLASSES.md`
- `docs/SOURCE_PROVENANCE.md`

Retained license notices: `LICENSE` and `LICENSE-UPSTREAM`.

## Attribution and redistribution

You may create, modify, publish, and redistribute unofficial forks, including compiled JARs and modpacks, provided that you keep all license notices and visibly identify the original project and author. The mandatory wording and where it must appear are defined in [ATTRIBUTION.md](ATTRIBUTION.md). Do not claim that copied portions are entirely your own work or imply that your fork is official. The custom `LICENSE-MISMOTOMOS` applies only to original contributions owned by mismotomos; the upstream AICraftingTable code retains its MIT notice and other contributors' code retains its own terms. This custom attribution license is not OSI-approved.


## Licensing and attribution

The supplemental [LICENSE-MISMOTOMOS](LICENSE-MISMOTOMOS) applies only to original contributions owned by mismotomos. It does not replace the existing [LICENSE](LICENSE) for contributions by Peacefull02 (AKA softboundless), the upstream [MIT license notice](LICENSE-UPSTREAM), or any third-party license. Every fork must retain applicable notices and visibly identify the original project and author as described in [ATTRIBUTION.md](ATTRIBUTION.md). The mismotomos license is a custom attribution license and is not OSI-approved.


## Behavior template architecture — important

A template is never a crafted output item. For example, when a recipe asks for a real brush-like function, AICraft can select a registered brush class as a template, then create a new `aicraft:meta_brush_item` with its own generated name, ID, texture and saved recipe state. The same principle applies to tool, staff, food and armor templates. Armor output uses AICraft-owned slot-specific bases, so the resulting stack remains AICraft-generated while exposing the correct equipment slot.

Supported source hooks are delegated from the generated stack where the source implementation permits it (use/useOn, tool actions, mining, attributes, use duration/ticks, release, inventory tick, flight and equipment hooks). Some mods check the identity of the original ItemStack or rely on private APIs/events. Those cases need a compiled `TrustedItemMechanicAdapter` or a template-specific bridge; they are not automatically universal. If the behavior cannot be proven, its status stays unverified/red rather than pretending it works.

The adaptive local memory is a bounded preference map of successful recipe-to-template selections. Qwen3 is a pretrained general-purpose model; it has **not** been fine-tuned on a million crafting recipes and the preference map does not modify its weights. See [AI_HANDOFF.md](AI_HANDOFF.md) for the full invariants and release gate.

## Recipe-aware generated blocks and pixel-art fallback

Construction recipes (doors, trapdoors, fences, fence gates, chests, slabs, stairs, signs, ladders and generic block patterns) are classified separately from held items. A registered mod BlockItem is reference data only: placed results go through AICraft's own generated-block installer and get their own generated ID and faces. The current generic block adapter supports placement and block properties; it does not yet implement functional door/gate opening and closing, so those requested interactions remain marked missing/red.

The active world's RecipeManager is queried for exact matching crafting recipes across vanilla, loaded mods and datapacks. Up to eight matching outputs are supplied to the idea/item/block planner as context, never as outputs to copy. This is live recipe retrieval, not Qwen fine-tuning and does not change model weights.

The built-in text-only Qwen provider uses a local category-specific pixel-art renderer for generated item fallback textures. It draws Minecraft-style silhouettes at 16x16 by default, optionally 24x24 or 32x32, with palettes derived from ingredient registry IDs. Configured external image generation remains a separate visual stage. Dynamic texture packets are applied on the client work queue and the shared renderer is initialized lazily.

Debug command: /aicraft debug craftknowledge shows the loaded crafting-recipe count and exact matches for the current AICraftingTable grid. Earlier CI builds passed; the current branch changes require a fresh exact-head build. Live Minecraft client/server rendering, mod-specific behavior, book modifiers and save/reload still require game testing. See AI_HANDOFF.md for all invariants and limits.
## Unlimited crafting and player prompt

AI idea generation and AI item/block crafting have no per-player quota or cooldown. The server still serializes concurrent inference requests from one player to protect model memory, but completed crafts are unlimited.

The AICraftingTable screen includes a short optional prompt field (up to 512 characters). Its contents are supplied to both the idea-name stage and selected item/block design stage as a creative preference. It cannot override the actual 3x3 ingredient layout, ItemStack state, new-AICraft-output rule, template validation, mechanic verification or response schema.

Use `/aicraft debug ai` to send a real mixed-material pickaxe recipe through the configured AI provider and print three returned ideas. With `AI Provider=BUILTIN`, this calls the bundled Qwen3 text model; block planning also uses the configured chat model. Generated sprites continue to use the local pixel-art renderer. Run this command inside Minecraft to verify model inference.


## Coding-agent workflow

All coding agents must read `AGENT_PROMPT.md`, `AGENTS.md`, `AI_HANDOFF.md`, `PORTING_STATUS.md`, and `AGENT_TASKS.md` before changing the project. The owner task list can be printed with:

```bash
python scripts/agent_tasks.py --list
```

The protected prompt is checked by Git blob SHA in GitHub Actions:

```bash
python scripts/agent_tasks.py --check
```

Prompt, guard and CODEOWNERS changes request review from `@mismotomos`. GitHub branch settings must require code-owner approval for this to be an enforced merge gate.
