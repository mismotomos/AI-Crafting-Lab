# Extensible AI item implementation registry

The AI no longer has a hardcoded three-option switch. It receives the current list of implementations registered in `GeneratedItemClassRegistry` immediately before every idea-generation request.

## Built-in implementations

| ID | Minecraft implementation |
|---|---|
| `standard` | `MainItem` |
| `food` | `MainFoodItem` |
| `brush` | `MainBrushItem extends BrushItem` |

## Register any other implementation

Any mod can register another factory during its mod initialization, as long as the factory creates an `ItemStack` using an item that has already been registered in Minecraft.

Example:

```java
GeneratedItemClassRegistry.register(
    "example:winged_item",
    "A custom item class for a wearable glider with controlled flight.",
    result -> new ItemStack(ExampleItems.WINGED_ITEM.get())
);
```

The example is illustrative: `ExampleItems.WINGED_ITEM` must be a real registered item supplied by that mod.

The registration API accepts a `Function<ItemResult, ItemStack>`, so the factory may use the AI's parsed result to configure its stack. Namespaced IDs such as `example:winged_item` are supported.

After registration:
1. The ID and description appear automatically in the AI prompt.
2. The AI can return that exact ID in JSON field `item_class`.
3. `GeneratedItemClassRegistry` creates the stack with the registered factory.
4. The generated item receives its persistent `aicraft.id`, `aicraft.name`, and `aicraft.itemClass` metadata.
5. The common identity/recipe persistence code recognizes generated items through that metadata, even if the implementation does not extend `MainItem`.

## Rules and boundaries

- Register during mod startup, before players use the AI table.
- Each ID must be unique and match `[a-z0-9_.-]+(:[a-z0-9_.-]+)?`.
- Factories must return a non-empty stack of a registered item.
- Do not load Java class names or bytecode supplied by the AI. The AI chooses a factory registered by trusted mod code.
- A custom implementation keeps its own behavior. For custom rendering, animations, or special client interactions, its class should provide the appropriate client extension/rendering implementation.
- Unregistered AI IDs fall back to the standard or food implementation rather than being loaded dynamically.

This is an extensible implementation registry, not unrestricted runtime Java class loading.
