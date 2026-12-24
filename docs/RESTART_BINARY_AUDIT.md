# Clean Restart — Binary and Source Audit

Audit date: 2026-12-24
Original reference: AICraftingTable-1.21.1-2.0.0 (1).jar
Original SHA-256: 6f7a31e119c04e46c694a18af91b38e21a78c1ccdd4489a95921432310e78971
Original archive: 299 entries; 183 .class entries; 47 asset files; 17 data files.
Metadata: Minecraft 1.21.1, AICraftingTable 2.0.0, NeoForge minimum [21.1.244,).

## Candidate used only as a porting source

- PR #11 snapshot: chief/generated-blocks-neoforge
- Exact candidate HEAD: 13fe733c5c9e427af4fb241760b259ba5d699880
- Candidate Build workflow: 51137176380 — SUCCESS on that exact HEAD.
- Artifact ID: 17580507137
- Candidate built JAR SHA-256: fd580cde79b112ff3843610e0ea354e26914bf31d414db3625113d759eb0a686
- Candidate JAR: 360 entries; 235 class files; 48 asset files; 23 data files.

The candidate snapshot is imported into this restart branch as a source-restoration candidate because it has the generated-block subsystem and a successful Java 21 build. It is NOT accepted as a working release. The previous PR and its branch remain untouched. Every item below is still subject to further review and runtime testing.

## Class inventory comparison

Comparing the exact original JAR to the downloaded CI candidate JAR:

- Original class entries: 183.
- Same raw binary class paths in both JARs: 154.
- 24 original class paths are relocated from gpt/openai to gpt/opanai.
- 2 original network payload classes are replaced by a newer payload flow:
  - CGenerationFailedPacket -> failure state carried by CGenIdeaPacket.
  - CSendBlockTexturesPacket -> bounded texture updates via CAddBlockTexturePacket.
- 3 original inner/synthetic class files are not present under the original binary names:
  - ClientBlockModelEvents$GameBus.class: the enclosing class remains and public model/atlas entry points are present; current source uses a differently named event subscriber. Client event behavior remains NOT TESTED.
  - ResultSlotItemHandler$RemainingItems.class: the enclosing class no longer has the original private callRecipeManager() helper. Its crafting-remainder handling is therefore changed and needs an explicit compatibility fix/test before release.
  - DynFoodParticle$1.class: particle code was structurally rewritten; the candidate class extends Particle and has a custom render method instead of the original SingleQuadParticle path. Visual particle parity remains NOT TESTED.

The earlier class parity map counts source-file mappings (including inner classes mapped to their enclosing source file); those mappings must not be presented as bytecode identity or behavioral parity.

## Resource path comparison

All original asset and data file paths exist in the candidate JAR: zero missing paths.

| Resource group | Original files | Candidate files | Missing | Added | Existing paths with different bytes |
|---|---:|---:|---:|---:|---:|
| assets | 47 | 48 | 0 | 1 | 12 |
| data | 17 | 23 | 0 | 6 | 5 |

The candidate adds:
- assets/aicraft/models/item/meta_brush_item.json
- data/aicraft/tags/item/special_book_modifiers.json
- data/aicraft/tags/item/special_book_targets.json
- data/minecraft/tags/block/mineable/{axe,hoe,pickaxe,shovel}.json

Byte differences among existing paths (not automatically failures; inspect intended changes and runtime impact):

Assets:
- assets/aicraft/blockstates/ai_crafting_table.json
- assets/aicraft/lang/en_us.json
- assets/aicraft/lang/ru_ru.json
- assets/aicraft/lang/zh_tw.json
- assets/aicraft/models/block/ai_crafting_table.json
- assets/aicraft/models/item/ai_crafting_table.json
- assets/aicraft/models/item/meta_food_item.json
- assets/aicraft/models/item/meta_item.json
- assets/aicraft/models/item/my_crafting_table.json
- assets/aicraft/textures/block/ai_crafting_table_bottom.png
- assets/aicraft/textures/block/ai_crafting_table_side.png
- assets/aicraft/textures/block/ai_crafting_table_top.png

Data:
- data/aicraft/loot_table/blocks/ai_crafting_table.json
- data/aicraft/loot_table/blocks/ai_slab.json
- data/aicraft/recipe/ai_crafting_table.json
- data/minecraft/tags/block/needs_diamond_tool.json
- data/minecraft/tags/block/needs_iron_tool.json

## Confirmed functional blockers in the candidate source

1. **Fixed on restart commit 8773985:** GeneratedItemClassRegistry now treats registered item/block IDs as template provenance and returns a fresh AICraft output adapter for item templates; all block template selections route through GPTBlockGenerator. GeneratedItem no longer replaces a fresh result with a same-identity ingredient stack. The explicit special-book exception is limited to an already-generated AICraft target. This is build-pending and requires client/server gameplay verification.
2. Mixed-material pickaxe is rejected. RecipeShapeMatcher.tryMatch(...) stores the first material identity and rejects any later top-row material whose identity differs. This is the opposite of the required three-distinct-material top row.
3. No complete armor output adapter. The current generated item registry exposes standard/food/brush legacy factories; a registered ArmorItem is not a new AICraft armor result. The restart needs its own slot-aware armor adapter and must not emit the original template stack. If adapter/slot behavior is not available, mark the idea red/UNKNOWN.
4. Stack state does not yet have a general verified transfer contract. The candidate reads energy on actual recipe stacks, but no verified end-to-end output EnergyStorage implementation/registration has been demonstrated for the generated dynamic item. Unknown capability state must stay UNKNOWN; do not imply that copying an ItemStack preserves a foreign capability.
5. Pattern semantics remain too narrow. Tool silhouettes need slot-accurate tests and material/handle-role recognition across arbitrary mod namespaces/classes. Armor patterns must be distinguished from tools and ordinary decorative recipes. Names/images alone are not evidence.
6. Block-template provenance is now carried from the selected registry ID into BlockJudge and the GeneratedBlock/AIBlockItem save path. A selected BlockEntity template is marked MISSING because the dynamic AICraft block does not implement its custom block-entity behavior.
7. Texture constraint is not yet strict. Candidate docs describe 16–32 px output; owner requires native 16×16 inventory texture by default, with a transparent 16×16 canvas and pixel art that fills the icon consistently.
8. Variation provenance is incomplete. Three idea choices exist, but the selected variation/template/evidence and exact slot-state snapshot still need a durable, auditable record tied to the generated ID.
9. Debug surface is incomplete for the owner request. Existing commands are a starting point, not yet full stack/energy/evidence/block/recipe/texture/persistence/network/parity diagnostics.

## What passed and what did not

- PASS: the candidate source compiled and built via GitHub Actions on exact candidate HEAD 13fe733c5c9e427af4fb241760b259ba5d699880 (run 51137176380).
- PASS: original asset/data paths exist in the candidate JAR.
- NOT VERIFIED: binary behavior equivalence for changed assets/data/classes.
- NOT TESTED: Minecraft client, dedicated server, full target modpack, client particle rendering, generated block placement/render/save/reload, network/reconnect, recipe remainders, charge transfer, armor equip, and end-to-end item generation.
- NOT READY: new-template output architecture, mixed-material tool patterns, armor, stack-state adapter, strict 16×16 pipeline, variation persistence, full debug commands.

A successful build does not close any of the NOT TESTED/NOT READY items.


## Historical regression analysis — why the crafting table changed behavior (2026-12-24)

The original JAR was inspected from bytecode, not inferred from the current source tree:

- In original `GeneratedItem.makeItem`, the result was always created as a new `ItemStack(ItemInit.MAIN_FOOD_ITEM)` when edible or `ItemStack(ItemInit.MAIN_ITEM)` otherwise. The server then wrote the generated ID/name and behavior flags into AICraft data. It did not return a registered vanilla/mod item as the result.
- Original `GPTItemGenerator` instructed the model: “It is a new item: imagine its look from its name”; it sent the requested name and nine grid positions to the model, generated an image, and ran the sprite pipeline.
- Original `ItemGenerator` retained a `ProxyItemGenerator` path when `useOpenAI=false`. The current source's early-return failure when no local OpenAI key is configured is a separate compatibility regression.
- The original JAR class inventory contains no `GeneratedItemClassRegistry`; that registry belongs to later source changes, not to the 2.0.0 binary baseline.

### First semantic drift and first actual output regression

1. Commit `34492b89f59fb664355da0a63a987479f45731fb` (“Let AI choose from live item and block registries”) changed the model contract to choose a “REAL registered implementation”, use exact ITEM/BLOCK registry IDs, and use legacy dynamic factories only when no existing implementation is a better fit. This was the prompt-level drift from “design a new AICraft item” to “select an existing game item”. At this point the response fields were introduced, but the output path was not yet switched to consume them.
2. **Commit `cbb2805aacfd41ac516bb42e96c16da4f8c5e610` (“Create output stacks from selected registry implementations”) is the first confirmed runtime break.** It replaced `GeneratedItemClassRegistry.normalize(json.item_class, ...)` + `createStack(...)` (whose built-in factories create new AICraft MainItem/MainFoodItem/MainBrushItem stacks) with `resolve(json).stack()`. The resolver returns `new ItemStack(item)` for ITEM selections and `new ItemStack(block.asItem())` for BLOCK selections. From that commit onward the crafted result is the selected existing registered item/block-item, merely tagged and renamed, rather than a new AICraft-generated item.
3. Commit `098413013e867a6fc49c80b0f4117c1de9473fe3` (“Handle AI textures only for dynamic generated items”) then stopped requesting generated textures for non-MainItem implementations. That removed the original custom sprite pipeline for the newly reused vanilla/mod outputs.
4. Commit `b716229414d36f1b10fb832373af3698371d5d17` (“Keep existing textures for reused modded blocks and items”) further codified keeping the source item's visual instead of generating the new output's visual.
5. Commit `92496aff57194839a7bc0e99bc691b5a96f677f0` broadened `MainItem.isMainItem` to treat any stack bearing AICraft ID/itemClass metadata as a generated item. This is downstream accommodation for putting AICraft metadata on reused external item instances; it does not make them new item implementations.

### Other independent behavior regressions

- **No-key fallback removed:** commit `40e6b1889cc081e2302ec17a5cf645dc2d9b1baa` removed the `ProxyItemGenerator` fallback from `delegate/ItemGenerator` and made generation fail when no local OpenAI key is present. The original 2.0.0 JAR explicitly branches to `ProxyItemGenerator` when `useOpenAI=false`. This alone can make the table appear completely dead in installations using the original no-key mode.
- **Tool intent inferred from shape alone:** commit `40e6...` began reading a Pickaxe shape directly from ingredient names; commit `83e5ee422c9a83f05eb47b0387126d3147b2eee9` expanded automatic shape-derived required-tool checks to pickaxe/axe/shovel/hoe. Those checks did not first confirm that the selected result name actually requested that tool. Commit `d5bcd514bc0d0c8e5797839e2634e2537f881d52` adds result-name gating; retain it and add more positive/negative fixtures.
- **Wrong source baseline:** the repository README and SOURCE_PROVENANCE explicitly say the editable source imported at `faf1edaa652146a35ff928033458c8ca9ac0a4ee` is upstream port **1.2.0 / NeoForge 21.1.241**, whereas the supplied JAR is **2.0.0 / NeoForge >=21.1.244**. Commit `87834285bddaf95ada9cb04135850da28e98d97b` added the 2.0.0 binary as a file only; it did not replace or synchronize the source. Therefore the pre-restart `main` branch was never an exact editable source reconstruction of the reference JAR.

### Restart corrections already made

The restart branch's current implementation work reverses the central `cbb2805` mistake: external registry IDs are treated as behavior-template provenance, and outputs are made from AICraft adapters; block templates route to the AICraft dynamic-block generator. This is still WIP: armor and functional EnergyStorage output adapters are not finished, the original proxy fallback is not yet restored, and full client/dedicated-server/modpack tests are NOT TESTED. Do not mark the restart complete until these are resolved.

### Latest test correction

The helmet test had an invalid grid: it placed the center ingredient in slot 4. A vanilla helmet pattern uses occupied slots 0,1,2,3,5. The fixture has been corrected; this was a verification-test setup error, not evidence that the game runtime had crashed.


## Compatibility restoration slice — original provider fallback (2026-12-24)

The original 2.0.0 bytecode contains `ProxyIdeaGenerator` and `ProxyItemGenerator`, and the original delegate chooses them when local OpenAI use is disabled. A later source change replaced that with an immediate API-key error, which made the crafting table unusable in the original no-key mode. This restart restores that fallback while running local mechanic inspection on the actual ItemStack recipe and resolving any evidence-backed template through the same server-side AICraft output path. Older provider JSON without `implementation_type` is mapped to the legacy AICraft output factories, never to an external registered ItemStack. Remote-provider mechanics remain subject to local validation; the proxy cannot turn an unknown mechanic green.

The CI artifact packaging step now copies the original JAR from its actual tracked path under `reference/`; the earlier workflow build itself succeeded, but artifact packaging failed because it attempted to copy from the repository root.


## Registry prompt scalability correction — 2026-12-24

The complete live registry remains indexed and available locally for all loaded mods. The previous request builder serialized every registered item and block into every GPT prompt, which could exceed model context limits on modpacks and prevent any idea from being generated. The new builder ranks candidates over the complete local registry using the requested result name, exact grid ingredient IDs/classes/tags, detected pattern, class hierarchy, components, attributes, and static evidence. It sends a bounded set (80 item templates + 48 block templates), always retaining an evidence-backed required candidate. The model sees totals and is told that the candidate subset is ranked; the server still resolves selections against the full live registry. This preserves discovery across mods without forcing the entire registry dump into each request.


## Operational EnergyStorage adapter — WIP implementation (2026-12-24)

Added a real per-ItemStack `AICraftEnergyStorage` implementation backed by saved AICraft CustomData. It is registered through NeoForge `RegisterCapabilitiesEvent.registerItem` for the generated AICraft item, food and brush output types. The provider returns a capability only when that particular generated stack has `energyEnabled=true`; ordinary items remain without energy capability. The transfer path now prefers the exact selected template ingredient, otherwise accepts one unambiguous energy-bearing ingredient, otherwise reads only the selected template's empty default stack. It copies exact `capacity`, `stored`, `canReceive`, and `canExtract` values to the new AICraft result. Multiple unrelated energy sources or read exceptions become UNKNOWN instead of being summed/guessed. `/aicraft debug energytest` checks capability registration, receive/extract simulation, live mutation, and copied-stack persistence; `/aicraft debug selftest` includes the same check. This change is awaiting a fresh CI build and in-game charging/modpack validation.


## Build correction — 1.21.1 enchantment API (2026-12-24)

The first EnergyStorage commit did not compile because it referenced `DataComponents.ENCHANTABLE`, which is not present in the target Minecraft 1.21.1 API. That component was removed. The restart now uses the native 1.21.1 rule: only a damageable, single-stack tool can store enchantments, and compatibility is determined by the vanilla `minecraft:enchantable/*` item tags. `aicraft:meta_item` is added only to mining, mining_loot, and durability groups. Unsupported source enchantments are retained in AICraft provenance with `PRESERVED_NOT_APPLIED` instead of being silently dropped or incorrectly activated. The debug test now configures a real generated pickaxe and also checks transfer from an already-enchanted ingredient into a fresh output. This correction is pending CI.


## Original recipe-remainder behavior restored for AICraft outputs (2026-12-24)

Binary inspection of the original `ResultSlotItemHandler` showed that it called `RecipeManager.getRemainingItemsFor` on a `TransientCraftingContainer`, then mapped the compact shaped input's `left`/`top` offsets back to the player's 3x3 grid. The current source had only used each input item's own `getCraftingRemainingItem()`, losing recipe-specific remainder behavior. The restart now restores the original recipe-aware remainder lookup and position mapping **while keeping the crafted output exclusively as a new AICraft result**. If the current grid has no vanilla recipe match (the normal case for saved AI recipes), per-item remainders remain the fallback. Added `ResultSlotItemHandler.selfTestRemainingItemMapping()` and included it in `/aicraft debug selftest`. Standard existing vanilla items are not made outputs by this change; the AICraft-only result authorization remains intact.
## Later restart follow-up — status correction (2026-12-24)

The restart paragraph above describing the proxy fallback as "not yet restored" was accurate only at its earlier audit point. It is superseded by the later compatibility-restoration entry in archive/project-memory/AI_SWARM_RESTART_HANDOFF.md: the original no-local-key ProxyIdeaGenerator/ProxyItemGenerator fallback has since been restored in the primary restart work. Do not repeat the older sentence as current status.

At primary branch HEAD 9949f4ef616340afa999f47cd5e1303129d15b1f (PR #14 open/draft):
- per-stack AICraft EnergyStorage and transfer logic are present in source, but exact-HEAD CI and in-game charging/persistence/network/modpack validation remain pending;
- the Minecraft 1.21.1 enchantment path uses native enchantable tags after removal of the invalid DataComponents.ENCHANTABLE reference; exact-HEAD verification remains pending;
- recipe-aware remainder lookup and shaped-grid offset mapping have been restored with a self-test, which still needs execution on current HEAD;
- armor/equipment adapters remain incomplete;
- adaptive item resolution, full AI-facing template pagination, craft-example retrieval/evaluation, variation persistence and complete debug coverage remain open or unverified;
- client, dedicated-server, multiplayer, save/load, reconnect and third-party modpack runtime tests are NOT TESTED.

The earlier binary comparison still applies only to its explicitly named candidate HEAD and artifact. It is not a fresh build/parity result for HEAD 9949f4ef. Recheck exact-HEAD CI and rebuild the current artifact before making release claims.
