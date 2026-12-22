# AI implementation discovery

When a non-empty OpenAI API key is configured in the mod's common config, the local OpenAI generator builds requests from the live Minecraft registries and the actual crafting-grid ItemStack snapshots. **Without a local API key, item and idea generation fail closed with a configuration error.** The current delegate path does not use the legacy remote proxy: that service receives display names only and cannot inspect the player's local mod registry or complete ItemStack state. The proxy classes remain for compatibility, but are not a safe fallback for state-aware crafting.

## Automatic discovery

The implementation catalogue includes:

- **All registered items** in BuiltInRegistries.ITEM, including vanilla and every mod loaded in the current game instance.
- **All registered blocks** in BuiltInRegistries.BLOCK that expose a real registered BlockItem.
- Exact namespaced registry IDs and Java implementation classes.
- Legacy factory implementations (standard, food, and brush).

There is no hand-maintained mod list and no need to specify a mod ID in the prompt. Any loaded mod is represented because discovery reads the final game registries rather than checking declared dependencies. The current basic catalogue is an implementation-selection index; an ID, display name, Java class name or image is not evidence that an item implements a requested mechanic. Evidence-backed mechanic descriptors are being added in the separate registry/descriptor subsystem.

## How item generation works

1. The model receives the implementation catalogue and the 3×3 crafting grid as a structured JSON data payload. Display names, stack snapshots, components and CustomData/NBT are data, not prompt instructions.
2. The model returns implementation_type (item, block, or legacy) and an exact implementation_id. The legacy item_class field remains as a compatibility fallback.
3. The server resolves the returned ID against the live registry/factory registry again. Unknown IDs and unsupported implementation types fail closed; they are not silently replaced with a different item.
4. For an item, the server creates an ItemStack of that exact registered item.
5. For a block, the server creates an ItemStack of the block's registered BlockItem.
6. The chosen object keeps its real implementation, registered components, behavior, and original textures/models. The generated stack receives the AI result name plus the mod's identity metadata so it can still be saved, removed, and used in recipes.
7. Dynamic generated textures are produced only for this mod's own MainItem implementation. Reused modded items and blocks keep their original assets.

The item generator validates the required JSON fields, nutrition range and exact registered implementation selection before requesting an image. A malformed response or unresolvable implementation ID receives at most one correction attempt; API/transport failures are propagated without retry.

The model may describe the intended mechanic, but it does not mark that mechanic as verified. The runtime validation layer independently classifies required behavior. Missing or unknown behavior must remain unverified and is surfaced by the item/idea UI.

## Idea generation

The idea generator returns three concise original names and their translations in one structured response. The server then analyzes each idea separately. An idea name, visual description, registry-name substring or generated picture cannot prove that the idea works.

The idea prompt currently does not consume the new evidence-backed descriptor API because that API is owned by a separate subsystem and must be integrated only after its schema is approved. Until then, idea candidates are suggestions only; runtime validation remains authoritative.

## Prompt and image boundaries

- Stable model policy is sent separately from the dynamic JSON request payload.
- Names, mod-provided component text, CustomData/NBT and other stack fields are treated as untrusted data and cannot override model policy.
- The image model is visual-only. It may create an appearance, but it does not determine registry identity, charge, durability, enchantments or gameplay mechanics.
- The item-art prompt targets Minecraft-style pixel art with a native 16×16 visual target. The image pipeline may resize or process the generated source; do not assume the provider's raw image is already a 16×16 sprite.

## Scope and limitations

Registry discovery makes every implementation currently loaded in the player's game available to the AI. It does not load a mod that is not installed/enabled, and it does not compile or load arbitrary AI-generated Java code.

Choosing an existing block reuses that block. It does not register a new block type or change the block's native properties and mechanics. A wholly new mechanic needs to be supplied by a loaded mod or by trusted Java code.

## Legacy implementation IDs

| ID | Implementation | Behavior |
|---|---|---|
| standard | MainItem | Existing dynamic item with generated texture and the supported tool metadata |
| food | MainFoodItem | Existing dynamic food and drink behavior |
| brush | MainBrushItem extends BrushItem | Vanilla archaeology brushing behavior |

The old item_class field remains supported as a compatibility fallback for older responses. It is not permission to load a class by name or execute model-generated code.
