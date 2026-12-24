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
