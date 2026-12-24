> **Branch dashboard:** [Purpose, completed work and next tasks](https://github.com/mismotomos/AI-Crafting-Lab/blob/chief/mechanics-and-debug-fixes/BRANCH_STATUS.md) · [Central AI memory archive](https://github.com/mismotomos/AI-Crafting-Lab/tree/archive/project-memory) · [All branches](https://github.com/mismotomos/AI-Crafting-Lab/blob/archive/project-memory/BRANCH_INDEX.md).  
> This README may describe the branch's original implementation state; use `BRANCH_STATUS.md` and the archive for current status and owner requirements.

# AI Crafting Lab

Editable Minecraft mod workspace targeting **Minecraft 1.21.1 + NeoForge**.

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

The crafting prompt includes data from the actual input `ItemStack`: registry ID, implementation class, count, durability, item components, default attributes, block properties, custom NBT, and live NeoForge energy capability values (stored charge/capacity). This is text data; the model is instructed not to infer state from pictures.

When the result reuses an ingredient's exact registered item, its complete stack is copied first. That preserves mod-specific components and stored state such as charge, battery data, durability, custom data, and existing enchantments. Enchanted books can transfer their stored enchantments onto compatible enchantable results.

Mixed-material pickaxe recipes are recognized when the top row contains three material-like items and the two handle slots contain stick/rod/shaft/handle-like items. The idea list guarantees at least one pickaxe suggestion for this detected shape.

## Mechanic verification and status

An AI-provided description is not accepted as proof of functionality. A required mechanic is considered present only when runtime inspection finds a real placeable block, relevant Minecraft data components, functional MainItem tool flags, or an overridden gameplay hook on the selected item class.

- Required mechanic found: the item receives a tooltip line listing the verified capabilities.
- Required mechanic not found: the item's custom name is red and its tooltip explains that the capability could not be verified.
- A class with no detected behavior is not promoted as a working tool just because its name or generated picture looks like one.
- Suggested ideas are checked too: unsupported flight wings, energy items without a matching energy capability, and tool names without the relevant registered action are shown in red. Hover the suggestion for the verification result.
- Book-plus-item recipes keep the exact original generated texture ID when the chosen output reuses that item implementation; compatible stored book enchantments merge with the existing enchantments without replacing the item’s other components.

This check is conservative. For arbitrary mod classes, detecting an overridden hook proves that the class implements a custom interaction, but cannot mathematically prove every semantic claim made by a third-party mod. The debug commands expose the class and components for inspection.

## AI provider requirement

The state-aware features require an OpenAI API key in the mod's common config. The legacy remote proxy only receives ingredient display names and cannot inspect the local registry or live ItemStack data. To avoid silently guessing, AI suggestion and item generation requests return a clear error when no local key is configured.

## Debug commands

Requires permission level 2 (operator/cheats):

- `/aicraft debug held` — inspect the main-hand item ID, Java class, components, durability, and detected behavior.
- `/aicraft debug grid` — inspect all nine input stacks and the detected recipe shape while the AI Crafting Table is open.
- `/aicraft debug registry` — print counts for loaded items, placeable blocks, and factory implementations.
- `/aicraft debug selftest` — run deterministic mixed-material pickaxe shape checks, including arbitrary modded material names.
- `/aicraft debug concept <name>` — test whether an idea name has a matching registered mechanic (for example a flight-capable wing or an energy-storage item).

## Pixel-art generation

Generated dynamic item art is requested as a Minecraft-style pixel sprite with a 16x16 target grid, transparent background, crisp pixel clusters, and preservation of the source silhouette/palette when a book or state modifier changes an existing concept.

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
