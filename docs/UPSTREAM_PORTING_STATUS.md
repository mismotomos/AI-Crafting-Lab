# AICraftingTable porting status

## Target

- Minecraft: **1.21.1**
- Loader: **NeoForge 21.1.244** (minimum target; newer compatible 21.1 builds may be used)
- Java: **21**
- Mod ID: **`aicraft`** (must not change)
- Source package: `com.watermelon0117.aicraft`

The port must preserve the original behavior. Broken systems are to be migrated, not removed or replaced with empty stubs.

## Baseline (before porting)

- [x] Source and resource inventory completed.
- [x] Baseline `gradlew.bat build` attempted.
- [x] Baseline wrapper failure captured before migration.

The checked-in root build is an intermediate Forge 1.20.1 setup (ForgeGradle 6, Forge 47.4.10, Java 17), although the supplied project originated on Forge 1.19.2. The root Gradle wrapper is incomplete: `gradle/wrapper/gradle-wrapper.jar` and `gradle-wrapper.properties` are missing. The initial build therefore stops before Gradle starts with `ClassNotFoundException: org.gradle.wrapper.GradleWrapperMain`.

An unpacked NeoForge 1.21.1 MDK reference is present in `MDK-1.21.1-NeoGradle/`. It uses NeoGradle and Java 21, but its NeoForge version is 21.1.235. The root project was initially ported to 21.1.243 and is now pinned to the release minimum NeoForge 21.1.244 target.

## Systems to port

### Build, metadata, and resources

- [x] Restore the root Gradle wrapper from the NeoForge MDK layout.
- [x] Replace ForgeGradle with NeoGradle userdev and update settings/repositories.
- [x] Pin Minecraft 1.21.1, NeoForge 21.1.244, and the Java 21 toolchain.
- [x] Replace `META-INF/mods.toml` with `META-INF/neoforge.mods.toml` while keeping mod ID `aicraft`.
- [x] Update resource/data pack formats for Minecraft 1.21.1.
- [x] Update renamed 1.21 data directories and JSON formats (`recipe`, `loot_table`, singular tag directories).
- [x] Verify blockstates, block/item models, textures, language entries, particle JSON, recipe, loot table, and mining-tag files are present and packaged.
- [x] Verify the produced JAR contains expanded NeoForge metadata and registers `aicraft`.
- [x] Register a separate global `aicraft-server.toml` SERVER config with per-cooldown idea/craft limits and validated `s`/`m`/`h`/`d` duration syntax; keep the API key out of the synced SERVER config.

### Mod entrypoint and registries

- [x] Port `AICraftingTable` entrypoint and config registration to NeoForge constructor injection (`IEventBus` / `ModContainer`).
- [x] Port deferred registration for blocks and block items.
- [x] Preserve the custom AI crafting table registration.
- [x] Port the intentional vanilla crafting-table replacement/override without creating a duplicate-registry crash.
- [x] Port items (`meta_item`, `meta_food_item`).
- [x] Port block entity type.
- [x] Port menu types and network-aware menu factories.
- [x] Port custom particle type/provider.
- [x] Port command argument type.
- [x] Port creative-mode tab.
- [x] Review currently empty entity, recipe-serializer, and fluid registries while preserving their extension points.

### Blocks, block entity, and inventory

- [x] Port `AICraftingTableBlock` interaction/menu opening and block-entity creation.
- [x] Port `MyCraftingTableBlock` behavior used for the vanilla crafting-table integration.
- [x] Port `AICraftingTableBlockEntity` inventory persistence and menu provider behavior.
- [x] Replace legacy Forge capability exposure (`ForgeCapabilities`, `LazyOptional`) with the NeoForge 1.21.1 capability API.
- [x] Port `ItemStackHandler`, `SlotItemHandler`, crafting slots, and result-slot crafting hooks.
- [x] Restrict the exposed item capability to the nine input slots so automation cannot extract the generated result without consuming ingredients.
- [x] Match the block's placement/break/step sounds to the vanilla crafting table with `SoundType.WOOD`.

### Menus, crafting, and recipe-book UI

- [x] Port `AICraftingTableMenu` and its 3x3 grid/result/inventory slot synchronization.
- [x] Port `MyCraftingMenu`, vanilla recipe matching, remainder handling, and placement behavior.
- [x] Port `AICraftingTableScreen` and `MyCraftingScreen` rendering/input APIs.
- [x] Port custom recipe-book component, page, buttons, options, and ghost-recipe renderer.
- [x] Prevent the AI table from resolving vanilla or previously registered recipes automatically; output is now authorized only by the AI selection flow.
- [x] Keep the compromise workflow: one selected/generated AI result can be taken once and consumes one ingredient from every occupied recipe slot.
- [x] Add full-text vanilla tooltips to all three generated choices and prevent the regenerate hitbox from overlapping the third choice.
- [x] Add `ru_ru` UI localization (`ИИ Верстак`, `Генерация`, `Ошибка`) and translatable English fallback keys.
- [x] Enforce the aggregate per-player AI-item craft quota in both the AI table and the modified vanilla table, including pickup, shift-click loops, swap/throw paths, and creative clone blocking.
- [ ] Preserve recipe selection, shift placement, clearing/refilling the grid, and result pickup behavior.

### Dynamic items and gameplay behavior

- [x] Port `MainItem` dynamic identity/name/lore/rarity/stack size and tool behavior.
- [x] Port dynamic attributes, armor material, equippable behavior, and item renderer hooks to 1.21 data components/item APIs.
- [x] Port axe/shovel/hoe interactions and NeoForge item ability checks.
- [x] Port `MainFoodItem` dynamic food properties/effects and eating behavior to 1.21 data components.
- [x] Port `ClientCreativeTabRefresher` so synchronized generated items appear correctly.

### Generated recipes and persistent data

- [x] Port `RecipeManager` shaped/shapeless matching and client cache.
- [x] Port `RecipeSavedData` to the 1.21.1 `SavedData.Factory`, registry-aware NBT serialization, and data storage API.
- [x] Port `SpecialItemManager` server/client caches and persistent generated-item storage.
- [x] Preserve ItemStack identity/count/component comparisons and serialization after the NBT-to-data-components changes.
- [x] Preserve deduplication, removal, dirty marking, login synchronization, and world reload code paths.
- [x] Make recipe insertion idempotent for an existing generated-item ID and equivalent normalized grid.
- [x] Persist rolling idea-request and AI-craft timestamps per player UUID in overworld `SavedData` (`aicraft_rate_limits.dat`), including offline elapsed time and protection against clock rollback.

### Networking

- [x] Replace the Forge `SimpleChannel`/numeric message registration with NeoForge 1.21.1 custom payload registration.
- [x] Define stable payload IDs, stream codecs, directions, and main-thread handlers for all nine messages:
  - `SSelectIdeaPacket`
  - `SGenIdeaPacket`
  - `CGenIdeaPacket`
  - `SPlaceRecipePacket`
  - `CPlaceGhostRecipePacket`
  - `CSyncSpecialItemsPacket`
  - `CSendAllTexturePacket`
  - `CAddTexturePacket`
  - `CSyncRecipesPacket`
- [x] Port send-to-server, send-to-player, and broadcast helpers.
- [x] Validate generation/selection/placement packets against the player's active menu, exact block entity, server-owned grid snapshot, offered choices, and registered recipes.
- [x] Serialize one active idea request per player and reject stale asynchronous callbacks or grid changes.
- [x] Charge accepted idea requests server-side before the external call (including later failures), reject exhausted quotas with localized retry times, and preserve already-generated choices after a craft-limit rejection.
- [x] Bump the custom-payload protocol to `3` for the typed error payload and bounded chunked synchronization format.
- [x] Split recipe and special-generated-item synchronization into ordered chunks of at most 32 entries, with replace/append semantics on the client and a 900 KiB encoded-payload guard.
- [x] Replace the login-wide generated-texture map with independently bounded per-texture packets (512 KiB maximum each); validate texture IDs and payload lengths on encode/decode.
- [ ] Bound or chunk the legacy bulk-texture payload and full recipe/item synchronization packets.

### Events, commands, and lifecycle

- [x] Port mod-bus common/client lifecycle subscribers.
- [x] Port game-bus server start, command registration, entity join, login, and command events.
- [x] Register `/aicraft removeItem` and its custom `MyItemArgument` with the 1.21 command build context.
- [x] Initialize SavedData managers and configure generation clients at server startup.
- [x] Synchronize items, recipes, and textures when players log in.

### Particles, rendering, and dynamic textures

- [x] Port `DynFoodParticleOption` codec/network serialization.
- [x] Port `DynFoodParticle` render type, camera-facing vertices, light/color/alpha behavior, and provider registration.
- [x] Port `MyBlockEntityWithoutLevelRenderer` and client item-extension hooks.
- [x] Port runtime texture creation/registration and resource-location construction.
- [ ] Verify the generated item and food item models still resolve their runtime textures.

### GPT/proxy integration and image processing

- [x] Preserve common config and selection between proxy and direct OpenAI generation.
- [x] Preserve asynchronous idea/item/image generation and user/language propagation.
- [x] Preserve JSON parsing, recipe-shape matching, generated item metadata, and base64 image handling.
- [x] Preserve file layout and asynchronous loading for generated textures.
- [x] Preserve Canny edge detection and grid/image post-processing utilities.
- [ ] Review network/HTTP error propagation without changing service behavior.

## Verification log

- [x] Initial `gradlew.bat build`: failed before Gradle startup because the root wrapper files are missing.
- [x] First post-wrapper compile reached NeoForge 21.1.243 and exposed the legacy Forge API surface.
- [x] First combined port build reached `compileJava`; seven remaining API errors were fixed from compiler output.
- [x] NeoGradle configuration resolves with Gradle 9.2.1 and Java 21.0.11.
- [x] Java compilation succeeds (two intentional 1.21.1 deprecation warnings remain for client extension hooks).
- [x] Resource processing succeeds.
- [x] Full `gradlew.bat build --console=plain` succeeds (2026-07-29; 28 tasks).
- [x] `runData` succeeds and the NeoForge mod list reports `AI Crafting Table 1.2.0 (aicraft)`.
- [x] NeoForge creates `FMLModContainer` for `com.watermelon0117.aicraft.AICraftingTable`, tracks `aicraft-common.toml`, and registers the mod/game event subscribers.
- [x] Dedicated `runServer` reaches `Done` with `aicraft` loaded and no client-only class crash; the verification process was then stopped by timeout.
- [x] `build/libs/aicraft-1.2.0.jar` contains the entrypoint, expanded `neoforge.mods.toml`, recipe, and loot table.
- [x] Real Modrinth client logs identified an early `IllegalStateException: Rendersystem called from wrong thread` in the dynamic item renderer.
- [x] Dynamic textures now populate a `NativeImage` before using the thread-safe `DynamicTexture(NativeImage)` path, which defers GPU work to the render thread.
- [x] Two subsequent `runClient` smoke tests pass the former crash point, load `mod/aicraft`, start the sound engine, and build all texture atlases without `ERROR`/`FATAL` entries.
- [x] Removed block-face texture references were redirected to `ai_crafting_table_side`; the final client smoke test reports no missing `aicraft` model textures.
- [x] Three full `gradlew.bat build --console=plain --no-daemon` runs succeed after the anti-duplication, localization, sound, tooltip, and client progress synchronization changes (2026-07-30; 28 tasks each).
- [x] Four staged `gradlew.bat build --console=plain --no-daemon` runs succeed while adding the SERVER config, persistent rate limits, all craft paths, protocol update, and UI recovery (2026-07-30; 28 tasks each).
- [x] A dedicated `runServer` smoke test loads `aicraft-server.toml` from the global `run/server/config` directory and reaches `Done` without an AICraft error; the process was then stopped by timeout.
- [x] The final rate-limit JAR contains the config/parser, `RateLimitSavedData`, `RateLimitManager`, protocol `2`, both language files, and `neoforge.mods.toml`; SHA-256: `C718644C9A1919F6833AE4B2E2130FC2B13632640DEFA17FFDCA929FF0155AE7`.
- [x] The project was retargeted from NeoForge 21.1.243 to 21.1.241; Gradle selected `net.neoforged:neoforge:21.1.241`, and the full 28-task build succeeds without source-level API changes (2026-07-31). The resulting `aicraft-1.2.0.jar` has SHA-256 `E893B1999EA499085D1C485196A751C8BC79B8714B69856233F6EEB56CDF5E20`.
- [x] Added a root `.gitignore` for Gradle/NeoGradle outputs, Minecraft run data, local generated images, IDE metadata, secrets, crash dumps, diagnostics, and the unpacked MDK reference before publishing as `AICraftingTable-NeoForge` (2026-08-05).
- [x] Added the repository MIT license with original and NeoForge-port copyright notices, and expanded the public README with compatibility, installation, configuration, privacy, commands, build instructions, status, credits, and licensing information (2026-08-05). The build was intentionally not repeated because this change touched documentation only, at the repository owner's request.

## Unresolved issues

- In-world gameplay still needs an interactive regression test for the anti-duplication flow: vanilla recipe input must keep the output empty; AI result pickup/shift-pickup must consume inputs once; hopper access, two-player access, regeneration, and slow/error responses should be exercised.
- The rate limiter still needs an interactive low-limit regression test for normal pickup, repeated shift-click, persisted cooldowns across restart, rejected requests, and the `30s`/`30m`/`24h`/`30d` config forms.
- The vanilla crafting-table integration opens `MyCraftingMenu` from `PlayerInteractEvent.RightClickBlock` without duplicate `minecraft` registry entries; its interaction ordering still needs an in-game client/server test.
- Login texture synchronization sends one bounded texture per packet; recipe and special-item caches are sent as ordered bounded chunks. The legacy bulk-texture packet remains registered for compatibility. These new paths still require dedicated client/server tests with large real-world caches.
- Existing 1.19.x save data has not been tested against 1.21.1's component-based `ItemStack` codec; a fixture-based legacy-world migration test remains unresolved.
- Direct OpenAI/proxy calls were not exercised because they require live external credentials/services; compilation and lifecycle wiring are verified only.
- `FluidType#initializeClient` and `Item#initializeClient` are deprecated in 1.21.1 but are still invoked by NeoForge 21.1.241 and retained to preserve the original renderer/extension behavior for this exact target.
- CurseForge project creation, first release upload, and broader in-game regression testing remain pending.
