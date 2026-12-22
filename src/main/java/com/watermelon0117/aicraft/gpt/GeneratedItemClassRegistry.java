package com.watermelon0117.aicraft.gpt;

import com.watermelon0117.aicraft.init.ItemInit;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;

/**
 * Allow-list of item implementation classes the crafting AI may select.
 *
 * The model returns a logical class key, never a Java class name. This avoids
 * loading arbitrary classes from AI output and keeps item behavior reviewable.
 */
public final class GeneratedItemClassRegistry {
    public static final String STANDARD = "standard";
    public static final String FOOD = "food";
    public static final String BRUSH = "brush";

    private GeneratedItemClassRegistry() {
    }

    public static String normalize(String requestedClass, boolean edible) {
        String key = requestedClass == null
                ? ""
                : requestedClass.trim().toLowerCase(Locale.ROOT);

        return switch (key) {
            case "brush", "brush_item", "minecraft:brush" -> BRUSH;
            case "food", "food_item" -> FOOD;
            case "standard", "item", "main_item", "tool" -> edible ? FOOD : STANDARD;
            default -> edible ? FOOD : STANDARD;
        };
    }

    public static ItemStack createStack(String requestedClass, boolean edible) {
        return switch (normalize(requestedClass, edible)) {
            case BRUSH -> new ItemStack(ItemInit.MAIN_BRUSH_ITEM.get());
            case FOOD -> new ItemStack(ItemInit.MAIN_FOOD_ITEM.get());
            default -> new ItemStack(ItemInit.MAIN_ITEM.get());
        };
    }

    public static String promptDescription() {
        return """
                item_class (choose exactly one registered implementation):
                - standard: general generated item; may use the existing tool fields below.
                - food: generated edible or drinkable item.
                - brush: a real Minecraft brush item that keeps the vanilla archaeology/brushing interaction.
                Do not return Java class names or unregistered class names. If no special class is appropriate, use standard.
                """;
    }
}
