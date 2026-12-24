# AI Crafting Lab

> **ATTRIBUTION REQUIRED FOR FORKS** — Forks and redistributions containing original contributions owned by mismotomos must visibly credit **AI Crafting Lab by mismotomos**, link to [the original repository](https://github.com/mismotomos/AI-Crafting-Lab), and identify the fork as unofficial. See [LICENSE-MISMOTOMOS](LICENSE-MISMOTOMOS) and [ATTRIBUTION.md](ATTRIBUTION.md). Existing upstream and other-contributor licenses remain in force.

Editable Minecraft mod workspace targeting **Minecraft 1.21.1 + NeoForge**.

## Owner specification

Read [docs/ENGINEERING_NOTEBOOK.md](docs/ENGINEERING_NOTEBOOK.md) for the append-only bug/decision journal before editing; then read [docs/PHASE1_OWNER_SPEC.md](docs/PHASE1_OWNER_SPEC.md), the [latest owner clarification](docs/OWNER_CLARIFICATION_2026-12-24.md), the [staged development roadmap](docs/ROADMAP_PHASES.md), and the [implementation blueprint](docs/IMPLEMENTATION_BLUEPRINT.md) before changing architecture or generation behavior. For AI handoff protocol, read [AI_SWARM_CONTINUITY.md](docs/AI_SWARM_CONTINUITY.md). The original AICraftingTable 2.0.0 JAR is the foundation. Extend its existing generation, texture, recipe, item/block, and persistence systems with focused changes; do not rewrite working subsystems without a demonstrated defect and parity plan. Stage 1 is the current implementation milestone: improve the original AICraftingTable 2.0.0 creation system. Stage 2 begins only after Stage 1 is complete; Stage 3 remains undefined. See `docs/ROADMAP_PHASES.md`.

## Restart status

The active restart branch and forensic root-cause analysis are tracked in [PR #14](https://github.com/mismotomos/AI-Crafting-Lab/pull/14) and `docs/RESTART_BINARY_AUDIT.md`. The original 2.0.0 JAR is the functional reference; the imported source baseline is 1.2.0 and is not an exact source match.

## Current implementation

- Minecraft 1.21.1
- NeoForge 21.1.244 or newer
- Java 21
- Mod ID: `aicraft`
- Imported editable source baseline: upstream NeoForge port 1.2.0

## Live implementation catalogue

The local OpenAI generation provider builds a live catalogue from the Minecraft item and block registries when generating a result. It automatically discovers registered entries from vanilla and currently loaded mods, without manually listing mod IDs. The catalogue scans the live registries from vanilla and all currently loaded mods automatically, without a curated mod-ID list. Every discovered entry remains in the full index and is searchable for diagnostics. Per-request candidate ranking is based on recipe relevance and mechanic evidence; entries that cannot safely produce a new AICraft output remain visible with an explicit unsupported/blocked/unknown status rather than disappearing from discovery. Each selectable item entry carries its exact registry ID, Java class, default components, default attributes, and detectable behavior evidence. Block entries include state properties, mining/tool tags, fluid, sound, hardness, render shape, light emission, block-entity status, and whether a registered placeable BlockItem exists. The AI may select an existing block only when `placeable=true`; a technical block without a BlockItem cannot be used as a placed crafting result. IDs and class names locate candidates; they are not treated as mechanic proof.

## State-aware crafting

The crafting prompt includes data from the actual input `ItemStack`: registry ID, implementation class, count, durability, the component snapshot, effective stack attribute modifiers, default attributes, active and stored enchantments, block properties, custom NBT, and live NeoForge energy capability values. Energy state is separately identified as CHARGED, EMPTY, NO_ENERGY_CAPABILITY, or UNKNOWN. This is text data; the model is instructed not to infer state from pictures.

Ordinary crafting always produces a fresh AICraft output; an external vanilla/mod template is never returned as the result. Compatible state is extracted from actual ingredient stacks and applied through the selected trusted AICraft output adapter. Compatible enchantments can be transferred to a new AICraft output. The narrow original special-book modifier flow may use an existing AICraft item as its modification target, but it still records a new result identity and provenance.

Mixed-material pickaxe recipes use the actual 3x3 ItemStacks: the top row must contain three different registered Item identities, and the center and bottom-center slots must contain stick/rod/shaft/handle-like items. Material recognition does not depend on an item display name or a mod namespace; eligible untagged modded items can be used. The idea list guarantees at least one pickaxe suggestion for this detected shape.

## Mechanic verification and status

An AI-provided description is not accepted as proof of functionality. A required mechanic is considered present only when runtime inspection finds a real placeable block, relevant Minecraft data components, functional MainItem tool flags, or an overridden gameplay hook on the selected item class.

- Required mechanic found: the item receives a visible lore line directly under its name listing verified capabilities.
- Required mechanic not found: the item's custom name and lore line are red and explain which capability is missing.
- Unreadable runtime evidence is shown as UNKNOWN in yellow and is never counted as verified.
- A class with no detected behavior is not promoted as a working tool just because its name or generated picture looks like one.
- Suggested ideas are checked too: any wings idea requires real flight behavior; decorative wings are not exempt from that requirement. Unsupported flight wings, energy items without a matching energy capability, and tool names without the relevant registered action are shown in red. Hover the suggestion for the verification result.
- A charged requirement uses the real input ItemStack. An item without a matching recipe stack or with an unreadable EnergyStorage capability remains UNKNOWN and is never reported as verified.
- Book-plus-item recipes keep the exact original generated texture ID when the chosen output reuses that item implementation; compatible stored book enchantments merge with the existing enchantments without replacing the item’s other components.

This check is conservative. For arbitrary mod classes, detecting an overridden hook proves that the class implements a custom interaction, but cannot mathematically prove every semantic claim made by a third-party mod. The debug commands expose the class and components for inspection.

## AI provider requirement

AICraft-AI is the intended primary reasoning service for the full-catalog, context-aware design workflow. The repository does not yet establish a confirmed AICraft-AI endpoint/protocol/model contract; do not assume one or claim it is integrated. Preserve the original AICraftingTable 2.0.0 provider flow as an interim compatibility fallback. Regardless of provider, server-side template, mechanic, output-identity, and state validation remain mandatory. Quality settings are intended to deepen Phase 1 analysis (FAST/STANDARD/HIGH/MAXIMUM), not create later item-development stages.



## Generated block mechanic status

Generated block items persist their selected block properties in their block-entity data. The held block item displays an under-name lore line describing its confirmed shape, tool requirement, hardness, light, sound, flammability and transparency. When the requested name explicitly asks for a supported property that the selected block does not have, its name is red and the missing property is listed. Requests for storage/inventory, automation/redstone, energy, flight or teleportation remain missing because the current generated-block adapter does not implement those systems. The lore is reconstructed from saved block-entity data after the block is placed and broken.

## Debug commands

Requires permission level 2 (operator/cheats):

- `/aicraft debug held` — inspect the main-hand item ID, Java class, components, durability, and detected behavior.
- `/aicraft debug grid` — inspect all nine input stacks and the detected recipe shape while the AI Crafting Table is open.
- `/aicraft debug registry` — print counts for loaded items, placeable blocks, and factory implementations.
- `/aicraft debug implementation <namespace:id>` — inspect one exact registered item/block implementation, its class, attributes, mechanics, and whether it is an allowed generation candidate.
- `/aicraft debug specialbook` — show the held item's exact registry ID and both special-book registration statuses.
- `/aicraft debug specialbook register` / `unregister` — register or remove the exact held item ID as a turquoise modifier book.
- `/aicraft debug specialbook target-register` / `target-unregister` — register or remove the exact held item ID as a modded book target.
- `/aicraft debug specialbook targets` — list locally registered target IDs; `list` shows both marker and target IDs.
- Registrations are stored in `config/aicraft-special-books.json` on the server installation; IDs are never inferred from colour or display name.
- `/aicraft debug audit` — run the item/mechanic suite, generated-block fixture suite, packaged-resource audit, and loaded safe catalogue check. This is a server-side smoke audit, not a substitute for client/server integration testing.
- `/aicraft debug selftest` — check mixed-material pickaxe recipes, handle positions and registered handle classes, decorative/functional wings, multi-mechanic validation, real attributes, ItemStack snapshots, safe catalogue filtering, empty enchanted-book rejection, compatible enchantment upgrades with existing enchantment preservation, red-name/Lore validation, and item sprite round-trip encoding.
- `/aicraft debug resourceaudit` — verify that required blockstates, models, loot tables, book tags, and license notices are present inside the mod JAR.
- `/aicraft debug placedblock` — while standing on a generated block, inspect its registered block ID, implementation class, state and saved block-entity data.
- `/aicraft debug concept <name>` — test whether an idea name has a matching registered mechanic (for example a flight-capable wing or an energy-storage item).

## Pixel-art generation

Generated dynamic item art uses transparent Minecraft-style pixel art. 16×16 is the default, but the strict Visual Architect may choose 24×24 or another justified resolution when the item's silhouette or detail needs it. The selected dimensions must survive texture storage, resource/model/atlas registration, synchronization, reload, and rendering; a valid 24×24 sprite must not be forced back to 16×16. Use one deliberate pixel-art recovery/normalization pass and do not pixelize an already processed sprite again. The current implementation still has a 16×16 normalization baseline, so adaptive dimensions remain a requirement to implement and test, not a completed feature.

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


## Latest owner clarification — charged state + adaptive visual architecture (2026-12-24)

This section is binding and is further specified in [OWNER_CLARIFICATION_2026-12-24.md](docs/OWNER_CLARIFICATION_2026-12-24.md). It supersedes older strict-16×16 wording.

- **Real state transfer:** a charged battery ingredient must produce a new AICraft output that starts with the compatible transferred charge and capacity semantics, not an item reset to zero. Read the actual source ItemStack/capability. Distinguish EMPTY, CHARGED, NO_CAPABILITY, and UNKNOWN; never treat missing/unreadable capability as zero. Apply state to a real output capability, record APPLIED/PRESERVED_NOT_APPLIED/MISSING/UNKNOWN, and verify save/load/network/stack movement.
- **Visual Architect:** a separate strict visual-architecture role chooses composition *and final resolution*. 16×16 is the default, not a hard ceiling. It may choose 24×24 or another justified size when the item's silhouette/detail needs it. Preserve transparent Minecraft pixel art and do not force a valid non-16 result back to 16×16.
- **Craft-learning for visuals:** the architect must reason from actual crafting examples—ingredient identities, exact slots, materials, recipe shape, output concept and resulting art. For example, gold + gold + rails should teach reusable golden/metallic and rail-like visual associations for similar recipes, not literal sprite collage or a hardcoded gold/rail rule. Build a traceable dataset/retrieval/training path; never claim model training until a real dataset, run, model and evaluation exist.
- These are Stage 1 requirements. Stage 2 and Stage 3 are separate later development stages described in `ROADMAP_PHASES.md`; Stage 3 is not yet specified.
- Record these requirements in the canonical addendum and update the handoff for future agents. Requirements are not proof that the features are already implemented.


## Development stages

The current target is Stage 1: improve the original AICraftingTable 2.0.0 creation system while preserving its existing crafting-table, ideas, result, texture, persistence and synchronization flow. Extend it to create a new AICraft item during crafting with verified base mechanics, transferred compatible ingredient state, and its initial visual identity. Stage 2 starts only after Stage 1 is complete; it refines/balances the item, prepares settings for Stage 3, and may add particles or a 3D item model. Stage 3 is not yet specified. The AI analysis profile **Just** is the weakest setting and is separate from the development-stage roadmap. See [ROADMAP_PHASES.md](docs/ROADMAP_PHASES.md).


**Engineering memory:** read [docs/ENGINEERING_NOTEBOOK.md](docs/ENGINEERING_NOTEBOOK.md) before changing code. It contains the append-only bug/decision journal, exact trigger conditions, root-cause evidence, fixes, tests and next actions.
