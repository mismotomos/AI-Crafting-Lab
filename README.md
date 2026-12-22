# AI Crafting Lab

Editable Minecraft mod workspace targeting **Minecraft 1.21.1 + NeoForge**.

## Imported source baseline

This repository starts from the public, unofficial NeoForge port of AICraftingTable by **softboundless**, based on the original project by **AlexLee1235 / Watermelon0117**.

- Minecraft: 1.21.1
- NeoForge: 21.1.241
- Java: 21
- Mod ID: `aicraft`
- Imported source baseline: upstream NeoForge port **1.2.0**

## Important version distinction

The separately supplied JAR identifies itself as **AICraftingTable 2.0.0** and declares a dependency on NeoForge **21.1.244 or newer**. The imported editable source baseline here is version **1.2.0 / NeoForge 21.1.241**. It is not represented as an exact source reconstruction of the 2.0.0 JAR. We will compare and reconcile that binary separately before claiming source parity.

## AI-selected item classes

The AI item generator now selects a registered implementation through the `item_class` field:
- `standard` — existing generated item.
- `food` — existing dynamic food/drink item.
- `brush` — generated `BrushItem` that preserves vanilla archaeology brushing behavior.

See [Generated item implementation classes](docs/GENERATED_ITEM_CLASSES.md) before adding another type. Model-provided Java class names are not loaded dynamically; new implementations are added as reviewed Java classes and registered in the allow-list.

## Build

Requirements: JDK 21.

Windows: `gradlew.bat build`  
Linux/macOS: `./gradlew build`

## Project layout

- `src/main/java` — Java sources.
- `src/main/resources` — mod metadata, models, textures, language files, recipes and loot tables.
- `docs/` — upstream documentation and source provenance.
- `gradle/`, `gradlew*`, `build.gradle` — Gradle/NeoGradle build.

## Attribution and licensing

This repository retains both upstream notices:
- `LICENSE-UPSTREAM` — original AICraftingTable MIT license.
- `LICENSE` — terms for the NeoForge port's modifications.

Read both license files before redistributing this project. The original authorship and port attribution are preserved.
