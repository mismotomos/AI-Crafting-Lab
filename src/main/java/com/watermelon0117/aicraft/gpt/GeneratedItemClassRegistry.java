package com.watermelon0117.aicraft.gpt;

import com.watermelon0117.aicraft.gpt.opanai.ItemResult;
import com.watermelon0117.aicraft.init.ItemInit;
import com.watermelon0117.aicraft.items.MainItem;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * Discovers every registered Item and Block implementation after all mods have
 * completed registration. The AI selects registry IDs, never Java bytecode.
 *
 * The small factory registry remains for backwards compatibility and for
 * optional integrations which want to expose a custom ItemStack factory.
 */
public final class GeneratedItemClassRegistry {
    public static final String STANDARD = "standard";
    public static final String FOOD = "food";
    public static final String BRUSH = "brush";

    private static final Map<String, Implementation> IMPLEMENTATIONS = new LinkedHashMap<>();

    static {
        register(STANDARD,
                "General generated item. Uses the mod's dynamic item implementation and generated texture.",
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

    /** Register an optional implementation supplied by trusted mod code. */
    public static synchronized void register(
            String id,
            String description,
            Function<ItemResult, ItemStack> factory
    ) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(description, "description");
        Objects.requireNonNull(factory, "factory");

        String key = id.trim().toLowerCase(Locale.ROOT);
        if (!key.matches("[a-z0-9_.-]+(:[a-z0-9_.-]+)?")) {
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
        return createLegacyStack(requestedClass, result);
    }

    /**
     * Resolve the AI selection against the live Minecraft registries.
     * Invalid IDs safely fall back to the legacy generated implementation.
     */
    public static ResolvedImplementation resolve(ItemResult result) {
        String requestedType = result == null ? "" : normalizeKey(result.implementation_type);
        String requestedId = result == null || result.implementation_id == null
                ? "" : result.implementation_id.trim();

        if ("item".equals(requestedType)) {
            ResourceLocation id = ResourceLocation.tryParse(requestedId);
            if (id != null) {
                Item item = BuiltInRegistries.ITEM.getOptional(id).orElse(null);
                if (item != null && item != Items.AIR) {
                    return new ResolvedImplementation("item", id.toString(),
                            new ItemStack(item), item.getClass().getName());
                }
            }
        } else if ("block".equals(requestedType)) {
            ResourceLocation id = ResourceLocation.tryParse(requestedId);
            if (id != null) {
                Block block = BuiltInRegistries.BLOCK.getOptional(id).orElse(null);
                if (block != null && block != Blocks.AIR) {
                    Item blockItem = block.asItem();
                    if (blockItem instanceof BlockItem && blockItem != Items.AIR) {
                        return new ResolvedImplementation("block", id.toString(),
                                new ItemStack(blockItem), block.getClass().getName());
                    }
                }
            }
        }

        String legacyRequest = result == null ? null : result.item_class;
        if ("legacy".equals(requestedType) && !requestedId.isBlank()) {
            legacyRequest = requestedId;
        }
        String legacyId = normalize(legacyRequest, result != null && result.is_edible);
        Implementation implementation;
        synchronized (GeneratedItemClassRegistry.class) {
            implementation = IMPLEMENTATIONS.get(legacyId);
        }
        ItemStack stack = implementation.factory().apply(result);
        if (stack == null || stack.isEmpty()) {
            throw new IllegalStateException("Generated item implementation returned an empty stack: " + legacyId);
        }
        return new ResolvedImplementation("legacy", legacyId, stack,
                stack.getItem().getClass().getName());
    }

    public static boolean usesGeneratedTexture(ItemResult result) {
        return resolve(result).stack().getItem() instanceof MainItem;
    }

    /**
     * The complete catalogue is built on demand after mod loading. Every
     * registered entry is included, regardless of which mods the AI prompt
     * explicitly names or which mods are declared as dependencies.
     */
    public static String promptDescription() {
        StringBuilder prompt = new StringBuilder(32_768);
        prompt.append("IMPLEMENTATION CATALOGUE (live Minecraft registries; exact IDs only):\n");
        prompt.append("Every loaded mod and the vanilla game are already represented below.\n");
        prompt.append("ITEMS (select implementation_type=\"item\"): \n");

        for (Map.Entry<ResourceLocation, Item> entry : BuiltInRegistries.ITEM.entrySet()) {
            Item item = entry.getValue();
            if (item == Items.AIR) {
                continue;
            }
            prompt.append("ITEM ").append(entry.getKey())
                    .append(" | class=").append(item.getClass().getName())
                    .append(" | name_key=").append(item.getDescriptionId())
                    .append('\n');
        }

        prompt.append("BLOCKS (select implementation_type=\"block\"; use the block ID, not its item ID):\n");
        for (Map.Entry<ResourceLocation, Block> entry : BuiltInRegistries.BLOCK.entrySet()) {
            Block block = entry.getValue();
            if (block == Blocks.AIR) {
                continue;
            }
            Item blockItem = block.asItem();
            if (!(blockItem instanceof BlockItem) || blockItem == Items.AIR) {
                continue;
            }
            prompt.append("BLOCK ").append(entry.getKey())
                    .append(" | class=").append(block.getClass().getName())
                    .append(" | block_item=").append(BuiltInRegistries.ITEM.getKey(blockItem))
                    .append(" | name_key=").append(block.getDescriptionId())
                    .append('\n');
        }

        prompt.append("ADDITIONAL FACTORY IMPLEMENTATIONS (select implementation_type=\"legacy\"): \n");
        for (Implementation implementation : getImplementations()) {
            prompt.append("LEGACY ").append(implementation.id())
                    .append(" | ").append(implementation.description().replace('\n', ' '))
                    .append('\n');
        }

        prompt.append("\nSelection rules:\n")
                .append("- Choose the single best existing implementation by actual gameplay behavior, not just by name or appearance.\n")
                .append("- Prefer a BLOCK when the requested result is a placeable structure/block; otherwise choose an ITEM.\n")
                .append("- Use the exact registry ID copied from this catalogue, including its namespace.\n")
                .append("- Do not invent IDs, class names, or implementations.\n")
                .append("- For a block, return its BLOCK ID; the mod will create its registered BlockItem.\n")
                .append("- Use LEGACY standard/food/brush when a new dynamic item is a better fit than reusing an existing game item.\n")
                .append("- Return implementation_type and implementation_id in the JSON.");
        return prompt.toString();
    }

    private static ItemStack createLegacyStack(String requestedClass, ItemResult result) {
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

    private static String normalizeKey(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    public record Implementation(
            String id,
            String description,
            Function<ItemResult, ItemStack> factory
    ) {
    }

    public record ResolvedImplementation(
            String type,
            String id,
            ItemStack stack,
            String javaClass
    ) {
    }
}
