# Extending the legacy factory registry

Automatic discovery already exposes every registered vanilla/modded item and block to the OpenAI generator. Other mods do not need to register their ordinary items or blocks manually.

This optional API remains available when a mod wants to expose a custom `ItemStack` factory that cannot be represented by selecting one registry entry directly:

```java
GeneratedItemClassRegistry.register(
    "example:winged_item",
    "A custom item stack factory that configures a wearable glider.",
    result -> new ItemStack(ExampleItems.WINGED_ITEM.get())
);
```

The example is illustrative: `ExampleItems.WINGED_ITEM` must be a real registered item supplied by that mod.

## Rules

- Register during mod startup, before players use the AI table.
- Each ID must be unique and match `[a-z0-9_.-]+(:[a-z0-9_.-]+)?`.
- Factories must return a non-empty stack of a registered item.
- The model selects only an ID advertised in the prompt.
- Do not load Java class names or bytecode supplied by the AI.

The factory API is an optional extension point. Normal item and block discovery is automatic and does not rely on this API.
