# AI Crafting Lab

> **ATTRIBUTION REQUIRED FOR FORKS** — Forks and redistributions containing original contributions owned by mismotomos must visibly credit **AI Crafting Lab by mismotomos**, link to [the original repository](https://github.com/mismotomos/AI-Crafting-Lab), and identify the fork as unofficial. See [LICENSE-MISMOTOMOS](LICENSE-MISMOTOMOS) and [ATTRIBUTION.md](ATTRIBUTION.md). Existing upstream and other-contributor licenses remain in force.

Editable Minecraft mod workspace targeting **Minecraft 1.21.1 + NeoForge**.

**Current owner roadmap:** [staged item development](docs/ROADMAP_PHASES.md). Stage 1 is an improvement of the original AICraftingTable 2.0.0 craft-time creation system, not a replacement; Stage 2 begins after it is complete and handles refinement/balancing, settings for Stage 3, and may add particles or a 3D model. Stage 3 remains unspecified. **Just** is the weakest AI analysis-quality setting, separate from the development stages.

**Engineering journal:** read [the append-only bug/decision notebook](docs/ENGINEERING_NOTEBOOK.md) before editing; the detailed implementation journal is linked from that page. Every finding needs exact trigger/evidence/root cause/tests/status.\n\n**Latest owner requirements:** [battery state preservation and adaptive Visual Architect](docs/OWNER_CLARIFICATION_2026-12-24.md). Read the [implementation blueprint](docs/IMPLEMENTATION_BLUEPRINT.md) and [AI swarm continuity guide](docs/AI_SWARM_CONTINUITY.md) before resuming work.

## Current implementation

- Minecraft 1.21.1
- NeoForge 21.1.241
- Java 21
- Mod ID: `aicraft`
- Imported editable source baseline: upstream NeoForge port 1.2.0

## Live implementation catalogue

The local OpenAI generation provider builds a live catalogue from the Minecraft item and block registries when generating a result. It includes all registered entries from vanilla and currently loaded mods, without manually listing mod IDs.

The AI receives exact registry IDs, Java implementation classes, stack data, and relevant implementation evidence. Registered vanilla/mod items and blocks are templates/evidence only; the ordinary crafting result must be a new AICraft item/block built through a trusted adapter, not the registered source `BlockItem`.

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

AICraft-AI is the intended primary reasoning service, but its endpoint/protocol is not yet confirmed in the repository. Do not invent its URL or claim it is integrated. Preserve the original AICraftingTable 2.0.0 provider flow as an interim fallback where available; all providers must still pass through server-side template, mechanic, output-identity and state validation.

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


## Licensing and attribution

The supplemental [LICENSE-MISMOTOMOS](LICENSE-MISMOTOMOS) applies only to original contributions owned by mismotomos. It does not replace the existing [LICENSE](LICENSE) for contributions by Peacefull02 (AKA softboundless), the upstream [MIT license notice](LICENSE-UPSTREAM), or any third-party license. Every fork must retain applicable notices and visibly identify the original project and author as described in [ATTRIBUTION.md](ATTRIBUTION.md). The mismotomos license is a custom attribution license and is not OSI-approved.
