# Generated item implementation classes

The AI Crafting Table prompt now asks the model to select a registered item implementation with the JSON field `item_class`.

Supported implementation keys:

| Key | Implementation | Behavior |
|---|---|---|
| `standard` | `MainItem` | Existing generated item, including existing tool/food metadata |
| `food` | `MainFoodItem` | Existing dynamic food and drink behavior |
| `brush` | `MainBrushItem extends BrushItem` | Keeps Minecraft's real brushing/archaeology interaction |

## How selection works

1. `GPTItemGenerator` advertises the allow-listed keys in its prompt.
2. The response is parsed into `ItemResult.item_class`.
3. `GeneratedItemClassRegistry` normalizes the model's answer and resolves it only against registered implementations.
4. `GeneratedItem` creates the selected item stack and stores the normalized class key in `aicraft.itemClass`.
5. `MainItem.isMainItem` also recognizes the generated brush so the existing generated-item identity, texture, recipe and persistence systems can handle it.

Unknown or unregistered values safely fall back to `food` (when the old edible flag is true) or `standard`.

## Adding another implementation later

Do not use AI output as a Java class name or load model-provided classes with reflection. To add a new implementation, write and review a normal Java class, register it in `ItemInit`, add a stable key to `GeneratedItemClassRegistry`, and route the key in `createStack`. Then update the prompt with the new key and its actual behavior.

The class selector is an allow-list, not arbitrary runtime Java compilation. New classes must be added to the mod's reviewed source code.
