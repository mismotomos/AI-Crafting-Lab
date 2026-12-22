package com.watermelon0117.aicraft.gpt;

import com.watermelon0117.aicraft.gpt.opanai.ItemResult;
import com.watermelon0117.aicraft.init.ItemInit;
import com.watermelon0117.aicraft.items.MainBrushItem;
import com.watermelon0117.aicraft.items.MainFoodItem;
import com.watermelon0117.aicraft.items.MainItem;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * Extensible registry of item implementations selectable by the crafting AI.
 *
 * Any mod can register a reviewed factory for an already registered Minecraft
 * Item implementation. The model only returns an identifier from this registry;
 * it never supplies a Java class name, reflection target, or executable code.
 */
public final class GeneratedItemClassRegistry {
    public static final String STANDARD = "standard";
    public static final String FOOD = "food";
    public static final String BRUSH = "brush";

    private static final Map<String, Implementation> IMPLEMENTATIONS = new LinkedHashMap<>();

    static {
        register(STANDARD,
                "General generated item. Uses the mod's dynamic item implementation.",
                result -> new ItemStack(ItemInit.MAIN_ITEM.get()));

        register(FOOD,
                "Generated food or drink. Uses the mod's dynamic food implementation.",
                result -> new ItemStack(ItemInit.MAIN_FOOD_ITEM.get()));

        register(BRUSH,
                "A genuine brush item. Preserves Minecraft archaeology brushing behavior.",
                result -> new ItemStack(ItemInit.MAIN_BRUSH_ITEM.get()));
    }

    private GeneratedItemClassRegistry() {
    }

    /**
     * Register a selectable implementation.
     *
     * Call this during mod initialization, before players use the AI table.
     * The factory must return an ItemStack of an item that is already registered
     * in Minecraft's item registry.
     */
    public static synchronized void register(
            String id,
            String description,
            Function<ItemResult, ItemStack> factory
    ) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(description, "description");
        Objects.requireNonNull(factory, "factory");

        String key = id.trim().toLowerCase(Locale.ROOT);
        if (!key.matches("[a-z0-9_.-]+")) {
            throw new IllegalArgumentException("Invalid generated item class id: " + id);
        }
        if (description.isBlank()) {
            throw new IllegalArgumentException("Generated item class description cannot be blank");
        }

        Implementation implementation = new Implementation(key, description.trim(), factory);
        if (IMPLEMENTATIONS.putIfAbsent(key, implementation) != null) {
            throw new IllegalStateException("Generated item class already registered: " + key);
        }
    }

    public static synchronized boolean isRegistered(String id) {
        return id != null && IMPLEMENTATIONS.containsKey(normalizeKey(id));
    }

    public static synchronized List<Implementation> getImplementations() {
        return Collections.unmodifiableList(new ArrayList<>(IMPLEMENTATIONS.values()));
    }

    public static synchronized String normalize(String requestedClass, boolean edible) {
        String key = requestedClass == null ? "" : normalizeKey(requestedClass);

        if ("brush_item".equals(key) || "minecraft:brush".equals(key)) {
            key = BRUSH;
        } else if ("food_item".equals(key)) {
            key = FOOD;
        } else if ("item".equals(key) || "main_item".equals(key) || "tool".equals(key)) {
            key = STANDARD;
        }

        if (IMPLEMENTATIONS.containsKey(key)) {
            return key;
        }

        String fallback = edible ? FOOD : STANDARD;
        return IMPLEMENTATIONS.containsKey(fallback) ? fallback : IMPLEMENTATIONS.keySet().stream()
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No generated item implementations registered"));
    }

    public static ItemStack createStack(String requestedClass, ItemResult result) {
        boolean edible = result != null && result.is_edible;
        String key = normalize(requestedClass, edible);
        Implementation implementation;

        synchronized (GeneratedItemClassRegistry.class) {
            implementation = IMPLEMENTATIONS.get(key);
        }

        ItemStack stack = implementation.factory().apply(result);
        if (stack == null || stack.isEmpty()) {
            throw new IllegalStateException("Generated item implementation returned an empty stack: " + key);
        }
        return stack;
    }

    public static String promptDescription() {
        StringBuilder prompt = new StringBuilder();
        prompt.append("item_class (choose exactly one ID from the registered implementations):\\n");

        for (Implementation implementation : getImplementations()) {
            prompt.append("- ")
                    .append(implementation.id())
                    .append(": ")
                    .append(implementation.description().replace('\\n', ' '))
                    .append('\\n');
        }

        prompt.append("Do not invent IDs, Java class names, or unregistered classes.\\n");
        prompt.append("If no special implementation fits, choose ")
                .append(IMPLEMENTATIONS.containsKey(STANDARD) ? STANDARD : getImplementations().get(0).id())
                .append('.');
        return prompt.toString();
    }

    private static String normalizeKey(String value) {
        return value.trim().toLowerCase(Locale.ROOT);
    }

    public record Implementation(
            String id,
            String description,
            Function<ItemResult, ItemStack> factory
    ) {
    }
}
