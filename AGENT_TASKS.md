undefined
# Owner-requested development tasks

This file is the persistent checklist of the owner's requirements. Update statuses only when source changes and evidence support the change. Do not mark an in-game test complete from compilation alone.

## Preserve the original AI Crafting Table 2.0.0

- [x] Keep the original ordered 3x3 → three suggestions → choose one → generate result workflow.
- [x] Keep newly generated AICraft identities; existing mod/vanilla entries are behavior/property templates only.
- [x] Keep the original recipe persistence, item/block texture flow, and recipe-book integration in the project.
- [ ] Verify the complete 2.0.0 behavior against the supplied JAR in a live Minecraft 1.21.1 + NeoForge session.
- [ ] Verify generated blocks, block textures, drops, save/reload and recipe reuse in game.

## AI, ideas and player prompt
- [x] Allow any abstract Minecraft item/block category; do not reintroduce manual weapon/defense/game-explosive category blocks.

- [x] Use the repository's configured AI pipeline. BUILTIN text planning must call the bundled Qwen3 model, not silently replace it with a deterministic idea list.
- [x] Add an optional short prompt field in the AICraftingTable GUI.
- [x] Pass the prompt through idea-name generation and the selected item/block generation stage.
- [x] Carry the prompt through the inner item-generation method so it reaches the structured JSON planner.
- [x] Treat the player prompt as untrusted creative preference; system rules and actual stack data remain authoritative.
- [x] Add `/aicraft debug ai` for a real configured-provider smoke test that runs ideas, selected-result creation and texture/block output in memory without modifying the world.
- [ ] Run `/aicraft debug ai` in Minecraft with the bundled Qwen3 package installed and verify three returned ideas.
- [ ] Verify prompt editing, typing, cursor/focus, persistence through resize, and click selection in the actual GUI.

## No artificial generation limits

- [x] Disable per-player AI idea quotas, AI craft quotas and cooldown restrictions.
- [x] Keep only one in-flight request per player to avoid concurrent model-load/inference collisions.
- [ ] Verify repeated generation and crafting after many completed outputs without any quota/cooldown message.
- [ ] Verify behaviour on a dedicated server and single-player integrated server.

## Recipe understanding and state

- [x] Pass all nine grid positions in row-major order; positions must affect idea generation and result design.
- [x] Send real ItemStack registry IDs, classes, components, attributes, enchantments, durability, custom data and energy state; never judge state from images.
- [ ] Expand pattern coverage for tools, armor, food, utility objects, decorative items, doors, storage and mod-specific shapes without treating every recipe as a tool.
- [ ] Verify that existing charge, enchantments, durability, attributes and compatible custom data survive crafting on the new AICraft stack.
- [ ] Verify that a repeated input can produce useful variations without losing the source state.
- [ ] Verify turquoise-book open/seal/preserve operations keep the same generated identity and base texture.

## Implementation templates and real mechanics

- [x] Discover item/block registry entries from all loaded mods automatically.
- [x] Allow every registered non-AICraft item/block to be considered as an in-game behavior/property template; do not output source stacks.
- [x] Require exact template identity and server-side mechanic validation; UNKNOWN must never be green.
- [ ] Improve template evidence for mod-specific use/useOn, charge, storage, brush, staff/wand, equipment and attributes.
- [ ] Add trusted adapters only for APIs whose behavior cannot be safely inferred from public ItemStack/BlockState evidence.
- [ ] Verify a generated custom brush/staff/tool works through its selected template in a live modpack.
- [ ] When a concept has no matching mechanic/template, keep the generated option red and explain the missing behavior; do not fabricate functionality.

## Names, textures and output quality

- [x] Separate visible generated names from stable lowercase internal IDs; transliterate Russian IDs and keep IDs safe for block registration, texture filenames and persistence.
- [x] Normalize tiny recovered model textures to a readable centered 16x16 pixel-art icon without smoothing or changing aspect ratio.
- [x] Pass ordered crafting ingredient state into local and remote image generation.
- [x] Route placeable boards/planks to a new AICraft block and reject BlockItem as an item behavior template.
- [x] Reject arbitrary food/decorative stackables as tool-head materials unless supported by registered material identity/tags.
- [x] Verify armor template equipment slot matches the recipe category; otherwise mark MISSING/red.
- [x] Add null guards for crafting arrays/slots, registry IDs, image payloads, PNG conversion and texture IDs.
- [x] Add regressions for valid/invalid tool shapes, armor patterns, board routing, icon sizing and null inputs.
- [ ] Run exact-head build and focused regression checks for these new changes.
- [ ] Test textures, Oak Board, tools and armor in the actual target modpack.
- [x] Preserve the default Minecraft-style 16x16 pixel-art target and a bounded higher resolution only when the shape requires it.
- [ ] Check that generated icons look native beside vanilla/mod items, not like smooth AI paintings.
- [ ] Ensure generated item names match the detected craft intent and material roles.
- [ ] Confirm decorative/nonfunctional items are not falsely presented as functional tools.
- [ ] Check repeated-item/book variations do not redesign the source silhouette unnecessarily.

## Debugging, agents and training

- [x] Keep full debug commands for grid, registry, templates, mechanics, local AI and audit.
- [x] Add a real configured-AI smoke test command.
- [x] Add this owner-task checklist and a prompt-lock verification script.
- [ ] Add regression tests for every new bug before calling a build ready.
- [ ] Validate client, dedicated server and the real target modpack; CI alone is not a runtime test.
- [ ] Do not claim a million crafting examples were used for neural fine-tuning unless a licensed dataset, training run, measured result and packaged weights exist. Current recipe retrieval/adaptive memory is not model training.

## Release gate

- [ ] Exact-head Gradle build and all verification tests pass.
- [ ] No runtime errors in client/server logs.
- [ ] Three idea buttons work; prompt is forwarded to both AI stages.
- [ ] Unlimited generation verified after repeated crafts.
- [ ] New AICraft item/block identity, texture, recipe and state persist after save/reload.
- [ ] PR remains draft until the owner approves the release.
