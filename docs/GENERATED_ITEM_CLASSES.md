# AI implementation discovery

When an OpenAI API key is configured in the mod's common config, the local OpenAI item generator scans the live Minecraft registries when building each generation prompt. Without that key, the legacy remote proxy is used; its server-side prompt is outside this mod's control and cannot be guaranteed to use the live catalogue.

## Automatic discovery

The catalogue includes:

- **All registered items** in `BuiltInRegistries.ITEM`, including vanilla and every mod loaded in the current game instance.
- **All registered blocks** in `BuiltInRegistries.BLOCK` that expose a real registered `BlockItem`.
- The exact namespaced registry ID and Java implementation class for each entry.
- Legacy factory implementations (`standard`, `food`, and `brush`).

There is no hand-maintained mod list and no need to specify a mod ID in the prompt. Any loaded mod is included because discovery reads the final game registries rather than checking declared dependencies.

## How generation works

1. The AI receives the full item/block catalogue along with the crafting recipe and selected result concept.
2. It returns `implementation_type` (`item`, `block`, or `legacy`) and `implementation_id`.
3. The server validates the ID against the live registry.
4. For an item, the server creates an `ItemStack` of that exact registered item.
5. For a block, the server creates an `ItemStack` of the block's registered `BlockItem`.
6. The chosen object keeps its real implementation, registered components, behavior, and original textures/models. The generated stack receives the AI result name plus the mod's identity metadata so it can still be saved, removed, and used in recipes.
7. Dynamic generated textures are produced only for this mod's own `MainItem` implementation. Reused modded items and blocks keep their original assets.

Invalid or missing selections safely fall back to the legacy dynamic implementation.

## Scope and limitations

Registry discovery makes every implementation currently loaded in the player's game available to the AI. It does not load a mod that is not installed/enabled, and it does not compile or load arbitrary AI-generated Java code.

Choosing an existing block reuses that block. It does not register a new block type or change the block's native properties and mechanics. A wholly new mechanic needs to be supplied by a loaded mod or by trusted Java code.

## Legacy implementation IDs

| ID | Implementation | Behavior |
|---|---|---|
| `standard` | `MainItem` | Existing dynamic item with generated texture and tool metadata |
| `food` | `MainFoodItem` | Existing dynamic food and drink behavior |
| `brush` | `MainBrushItem extends BrushItem` | Vanilla archaeology brushing behavior |

The old `item_class` field remains supported as a compatibility fallback for older responses.
