# AI Crafting Lab

Editable Minecraft mod workspace targeting **Minecraft 1.21.1 + NeoForge**.

**Current owner roadmap:** [staged item development](docs/ROADMAP_PHASES.md). Stage 1 is initial craft-time creation; Stage 2 begins after it is complete and handles refinement/balancing, settings for Stage 3, and may add particles or a 3D model. Stage 3 remains unspecified. **Just** is the weakest AI analysis-quality setting, separate from the development stages.

**Latest owner requirements:** [battery state preservation and adaptive Visual Architect](docs/OWNER_CLARIFICATION_2026-12-24.md).

## Current implementation

- Minecraft 1.21.1
- NeoForge 21.1.241
- Java 21
- Mod ID: `aicraft`
- Imported editable source baseline: upstream NeoForge port 1.2.0

## Live implementation catalogue

The local OpenAI generation provider builds a live catalogue from the Minecraft item and block registries when generating a result. It includes all registered entries from vanilla and currently loaded mods, without manually listing mod IDs.

The AI receives the exact registry ID, Java implementation class, and default item-component information. Selected blocks are returned as their registered `BlockItem`, so they remain placeable and retain their real behavior.

## State-aware crafting

The crafting prompt includes data from the actual input `ItemStack`: registry ID, implementation class, count, durability, item components, and custom NBT. This is text data; the model is instructed not to infer state from pictures.

Ordinary crafting creates a new AICraft output, not a copy of an external ingredient/template item. Compatible stack state—including a battery's actual stored charge/capacity, durability, enchantments, attributes, components and CustomData/NBT—must be explicitly transferred from the real source ItemStack through a trusted adapter. A charged battery must not silently become a zero-charge output; missing/unreadable capability is not zero. Enchanted books can transfer compatible enchantments to the new output.

Mixed-material pickaxe recipes are recognized when the top row contains three material-like items and the two handle slots contain stick/rod/shaft/handle-like items. The idea list guarantees at least one pickaxe suggestion for this detected shape.

## Mechanic verification and status

An AI-provided description is not accepted as proof of functionality. A required mechanic is considered present only when runtime inspection finds a real placeable block, relevant Minecraft data components, functional MainItem tool flags, or an overridden gameplay hook on the selected item class.

- Required mechanic found: the item receives a tooltip line listing the verified capabilities.
- Required mechanic not found: the item's custom name is red and its tooltip explains that the capability could not be verified.
- A class with no detected behavior is not promoted as a working tool just because its name or generated picture looks like one.

This check is conservative. For arbitrary mod classes, detecting an overridden hook proves that the class implements a custom interaction, but cannot mathematically prove every semantic claim made by a third-party mod. The debug commands expose the class and components for inspection.

## AI provider requirement

The state-aware features require an OpenAI API key in the mod's common config. The legacy remote proxy only receives ingredient display names and cannot inspect the local registry or live ItemStack data. To avoid silently guessing, AI suggestion and item generation requests return a clear error when no local key is configured.

## Debug commands

Requires permission level 2 (operator/cheats):

- `/aicraft debug held` — inspect the main-hand item ID, Java class, components, durability, and detected behavior.
- `/aicraft debug grid` — inspect all nine input stacks and the detected recipe shape while the AI Crafting Table is open.
- `/aicraft debug registry` — print counts for loaded items, placeable blocks, and factory implementations.
- `/aicraft debug selftest` — run deterministic mixed-material pickaxe shape checks.

## Pixel-art generation

Generated dynamic item art uses transparent Minecraft-style pixel art and crisp clusters. 16×16 is the default, not a hard limit: a strict Visual Architect may choose 24×24 or another justified size, and the selected dimensions must survive the full rendering/resource/synchronization pipeline. The architect uses the exact craft and prior craft examples to choose a harmonious palette, silhouette and visual motifs. Stage 2 may later add particles and a 3D item model after Stage 1 is complete.

The image endpoint returns a larger source image; the mod's existing image post-processing converts it into the dynamic item texture used in-game. Visual appearance is never used as evidence that an item has working mechanics.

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
