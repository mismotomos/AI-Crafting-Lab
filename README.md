# AI Crafting Lab

Editable Minecraft mod workspace targeting **Minecraft 1.21.1 + NeoForge**.

## Imported source baseline

This repository starts from the public, unofficial NeoForge port of AICraftingTable by **softboundless**, based on the original project by **AlexLee1235 / Watermelon0117**.

- Minecraft: 1.21.1
- NeoForge: 21.1.241
- Java: 21
- Mod ID: `aicraft`
- Imported source baseline: upstream NeoForge port **1.2.0**

## AI implementation discovery

When an OpenAI API key is configured in the mod's common config, the local OpenAI generation provider builds a live catalogue from Minecraft's registered item and block registries when generating a result. The same key enables OpenAI-backed idea generation; without it, the legacy remote proxy remains in use and its server-side model does not receive this local live catalogue.

- Every registered item from vanilla Minecraft and every currently loaded mod is included automatically.
- Every registered block that has a real `BlockItem` is included automatically.
- The catalogue includes the exact namespaced registry ID and Java implementation class.
- No mod needs to be named in a configuration, prompt, or dependency list for its entries to appear.
- The AI selects an exact item or block registry ID. The result stack uses that already-registered object, preserving its actual class behavior, components, block placement behavior, and original assets.
- Blocks are delivered as their real `BlockItem`, so the player can place them normally.
- The legacy `standard`, `food`, and `brush` factories remain available for dynamic generated items.

This reuses implementations that are actually present in the running game. It does **not** create a brand-new Java class or register a brand-new block at runtime, and it does not fabricate mechanics that the selected implementation does not have. A brand-new mechanic still needs to exist in a loaded mod or in reviewed mod code.

See [Registry discovery and selection](docs/GENERATED_ITEM_CLASSES.md) and [Extending the factory registry](docs/EXTENDING_ITEM_CLASSES.md).

## Important version distinction

The separately supplied JAR identifies itself as **AICraftingTable 2.0.0** and declares a dependency on NeoForge **21.1.244 or newer**. The imported editable source baseline here is version **1.2.0 / NeoForge 21.1.241**. It is not represented as an exact source reconstruction of the 2.0.0 JAR.

## Build

Requirements: JDK 21.

Windows: `gradlew.bat build`  
Linux/macOS: `./gradlew build`

GitHub Actions also builds the project and uploads the resulting JAR as a workflow artifact.

## Project layout

- `src/main/java` — Java sources.
- `src/main/resources` — mod metadata, models, textures, language files, recipes and loot tables.
- `docs/` — upstream documentation and source provenance.
- `gradle/`, `gradlew*`, `build.gradle` — Gradle/NeoGradle build.

## Attribution and licensing

This repository retains both upstream notices:
- `LICENSE-UPSTREAM` — original AICraftingTable MIT license.
- `LICENSE` — terms for the NeoForge port's modifications.

Read both licenses before redistributing this project. The original authorship and port attribution are preserved.
