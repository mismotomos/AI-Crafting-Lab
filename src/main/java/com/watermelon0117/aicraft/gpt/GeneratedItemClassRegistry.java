package com.watermelon0117.aicraft.gpt;

import com.watermelon0117.aicraft.gpt.opanai.ItemResult;
import com.watermelon0117.aicraft.init.ItemInit;
import com.watermelon0117.aicraft.items.MainItem;
import com.watermelon0117.aicraft.items.MainFoodItem;
import com.watermelon0117.aicraft.items.MainBrushItem;
import net.minecraft.world.item.BrushItem;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.entity.EquipmentSlot;
import com.watermelon0117.aicraft.items.MainEquipmentItem;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.ItemAbilities;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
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
    private static final Set<String> DISALLOWED_CLASS_NAMES = Set.of(
            "sworditem", "bowitem", "crossbowitem", "tridentitem", "maceitem",
            "shielditem", "fireworkrocketitem", "tntminecart", "projectileweaponitem",
            "rangedweaponitem", "gunitem", "rifleitem", "pistolitem", "ammoitem",
            "nuclearbombitem", "nukeitem", "warheaditem", "missileitem", "launcheritem"
    );
    private static final String[] DISALLOWED_ID_PARTS = {
            "_sword", "_bow", "_crossbow", "_trident", "_mace", "_shield",
            "_gun", "_rifle", "_pistol", "_ammo", "_bullet", "_projectile",
            "weapon", "tnt", "explosive", "dynamite", "grenade", "rocket",
            "nuclear", "nuke", "warhead", "missile", "launcher"
    };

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


    /**
     * Only non-combat implementations may be generated as outputs. The
     * complete registry is still available to the game, but the AI catalogue
     * and resolver reject known combat/explosive item classes and IDs.
     */
    public static boolean isAllowedItemImplementation(Item item) {
        if (item == null || item == Items.AIR) return false;
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        if (id == null || containsDisallowedIdPart(id.getPath())) return false;
        try {
            if (new ItemStack(item).canPerformAction(ItemAbilities.SWORD_SWEEP)) return false;
        } catch (RuntimeException ignored) {
            // Unknown action state is not admitted as a generation candidate.
            return false;
        }

        for (Class<?> type = item.getClass(); type != null && type != Item.class;
             type = type.getSuperclass()) {
            String simpleName = type.getSimpleName().toLowerCase(Locale.ROOT);
            if (DISALLOWED_CLASS_NAMES.contains(simpleName)
                    || simpleName.contains("explosive")
                    || simpleName.contains("dynamite")
                    || simpleName.contains("grenade")
                    || simpleName.contains("bomb")
                    || simpleName.contains("weapon")
                    || simpleName.contains("projectile")
                    || simpleName.contains("firearm")
                    || simpleName.contains("gun")
                    || simpleName.contains("rifle")
                    || simpleName.contains("pistol")
                    || simpleName.contains("ammo")
                    || simpleName.contains("bullet")
                    || simpleName.contains("nuke")
                    || simpleName.contains("warhead")
                    || simpleName.contains("missile")
                    || simpleName.contains("launcher")) {
                return false;
            }
        }
        return true;
    }

    /** Rejects known explosive block adapters while retaining ordinary building blocks. */
    public static boolean isAllowedBlockImplementation(Block block) {
        if (block == null || block == Blocks.AIR) return false;
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        if (id == null || containsDisallowedIdPart(id.getPath())) return false;
        String simpleName = block.getClass().getSimpleName().toLowerCase(Locale.ROOT);
        return !simpleName.contains("tnt")
                && !simpleName.contains("explosive")
                && !simpleName.contains("dynamite")
                && !simpleName.contains("grenade")
                && !simpleName.contains("bomb")
                && !simpleName.contains("weapon")
                && !simpleName.contains("projectile")
                && !simpleName.contains("nuke")
                && !simpleName.contains("warhead")
                && !simpleName.contains("missile")
                && !simpleName.contains("launcher");
    }

    private static boolean containsDisallowedIdPart(String path) {
        String normalized = path.toLowerCase(Locale.ROOT);
        for (String part : DISALLOWED_ID_PARTS) {
            if (normalized.contains(part)) return true;
        }
        return false;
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
     * Resolve the exact AI selection against live Minecraft registries.
     * Unknown IDs are errors: silently substituting another implementation
     * would create a result whose behavior does not match the request.
     */
    public static ResolvedImplementation resolve(ItemResult result) {
        if (result == null) {
            throw new IllegalArgumentException("AI returned no implementation selection.");
        }

        String requestedType = normalizeKey(result.implementation_type);
        String requestedId = result.implementation_id == null ? "" : result.implementation_id.trim();

        if ("template".equals(requestedType)) {
            ResourceLocation templateId = ResourceLocation.tryParse(requestedId);
            Item template = templateId == null
                    ? null : BuiltInRegistries.ITEM.getOptional(templateId).orElse(null);
            if (template == null || template == Items.AIR) {
                throw new IllegalArgumentException("AI selected an unknown item template: " + requestedId);
            }
            if (!isAllowedItemImplementation(template) || template instanceof MainItem
                    || template instanceof BlockItem
                    || "aicraft".equals(templateId.getNamespace())) {
                throw new IllegalArgumentException("Selected item template is not an allowed external implementation: " + requestedId);
            }

            // Always create a new AICraft item stack. The registered template is
            // stored only as a behavior reference; its ItemStack is never output.
            Item generatedBase;
            if (result.is_edible) {
                generatedBase = ItemInit.MAIN_FOOD_ITEM.get();
            } else if (template instanceof BrushItem) {
                generatedBase = ItemInit.MAIN_BRUSH_ITEM.get();
            } else if (template instanceof Equipable equipable) {
                EquipmentSlot slot = equipable.getEquipmentSlot();
                generatedBase = switch (slot) {
                    case HEAD -> ItemInit.MAIN_HELMET_ITEM.get();
                    case CHEST -> ItemInit.MAIN_CHESTPLATE_ITEM.get();
                    case LEGS -> ItemInit.MAIN_LEGGINGS_ITEM.get();
                    case FEET -> ItemInit.MAIN_BOOTS_ITEM.get();
                    default -> ItemInit.MAIN_ITEM.get();
                };
            } else {
                generatedBase = ItemInit.MAIN_ITEM.get();
            }
            return new ResolvedImplementation("template", templateId.toString(),
                    new ItemStack(generatedBase), template.getClass().getName());
        }

        if ("item".equals(requestedType)) {
            throw new IllegalArgumentException(
                    "Direct existing-item output is disabled. Select implementation_type=template so AICraft creates a new item.");
        }

        if ("block".equals(requestedType)) {
            if (!"aicraft:ai_block".equals(requestedId)) {
                throw new IllegalArgumentException(
                        "Existing blocks are templates only. Generated block output must use aicraft:ai_block.");
            }
            ResourceLocation id = ResourceLocation.tryParse(requestedId);
            Block block = id == null ? null : BuiltInRegistries.BLOCK.getOptional(id).orElse(null);
            if (block == null || block == Blocks.AIR) {
                throw new IllegalArgumentException("AI selected an unknown block implementation: " + requestedId);
            }
            if (!isAllowedBlockImplementation(block)) {
                throw new IllegalArgumentException("Selected block is outside the safe generation catalogue: " + requestedId);
            }
            Item blockItem = block.asItem();
            if (!(blockItem instanceof BlockItem) || blockItem == Items.AIR) {
                throw new IllegalArgumentException("Selected block has no registered placeable BlockItem: " + requestedId);
            }
            return new ResolvedImplementation("block", id.toString(),
                    new ItemStack(blockItem), block.getClass().getName());
        }

        if (!"legacy".equals(requestedType)) {
            throw new IllegalArgumentException("AI must select implementation_type=template, block, or legacy; received: " + requestedType);
        }

        String legacyId = normalizeKey(requestedId.isBlank() ? result.item_class : requestedId);
        if ("brush_item".equals(legacyId) || "minecraft:brush".equals(legacyId)) legacyId = BRUSH;
        if ("food_item".equals(legacyId)) legacyId = FOOD;
        if ("item".equals(legacyId) || "main_item".equals(legacyId) || "tool".equals(legacyId)) legacyId = STANDARD;

        Implementation implementation;
        synchronized (GeneratedItemClassRegistry.class) {
            implementation = IMPLEMENTATIONS.get(legacyId);
        }
        if (implementation == null) {
            throw new IllegalArgumentException("AI selected an unregistered legacy implementation: " + legacyId);
        }

        ItemStack stack = implementation.factory().apply(result);
        if (stack == null || stack.isEmpty()) {
            throw new IllegalStateException("Generated item implementation returned an empty stack: " + legacyId);
        }
        return new ResolvedImplementation("legacy", legacyId, stack,
                stack.getItem().getClass().getName());
    }

    /** True only for this mod's trusted AI-generated block adapter. */
    public static boolean isGeneratedBlockAdapter(ItemResult result) {
        if (result == null || !"block".equalsIgnoreCase(result.implementation_type)) return false;
        String id = result.implementation_id == null ? "" : result.implementation_id.trim();
        return "aicraft:ai_block".equals(id);
    }

    /** Resolve a source item class used only as a runtime behavior template. */
    public static Item getTemplateItem(String fullRegistryId) {
        ResourceLocation id = ResourceLocation.tryParse(fullRegistryId == null ? "" : fullRegistryId.trim());
        if (id == null) return null;
        Item item = BuiltInRegistries.ITEM.getOptional(id).orElse(null);
        if (item == null || item == Items.AIR || item instanceof MainItem || item instanceof BlockItem
                || "aicraft".equals(id.getNamespace()) || !isAllowedItemImplementation(item)) {
            return null;
        }
        return item;
    }

    /** Resolve the behavior template stored on an already-generated stack. */
    public static String getTemplateId(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return "";
        String id = MainItem.getAICraftData(stack).getString("templateId");
        if (id.isBlank()) {
            // Compatibility with early generated stacks created before templateId existed.
            CompoundTag data = MainItem.getAICraftData(stack);
            if ("item".equals(data.getString("implementationType"))) id = data.getString("implementationId");
        }
        return getTemplateItem(id) == null ? "" : id;
    }

    public static boolean usesGeneratedTexture(ItemResult result) {
        Item output = resolve(result).stack().getItem();
        return output instanceof MainItem || output instanceof MainBrushItem;
    }

    /**
     * The complete catalogue is built on demand after mod loading. Every
     * registered entry is included, regardless of which mods the AI prompt
     * explicitly names or which mods are declared as dependencies.
     */
    public static String promptDescription() {
        return RuntimeImplementationCatalog.promptDescription(getImplementations());
    }

    /** Relevance-ranked subset retrieved from the complete loaded-mod catalogue. */
    public static String promptDescription(String focus) {
        return RuntimeImplementationCatalog.promptDescription(getImplementations(), focus);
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
