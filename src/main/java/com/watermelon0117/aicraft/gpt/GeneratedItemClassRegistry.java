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
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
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

        for (Item item : BuiltInRegistries.ITEM) {
            if (item == Items.AIR) {
                continue;
            }
            ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(item);
            prompt.append("ITEM ").append(itemId)
                    .append(" | class=").append(item.getClass().getName())
                    .append(" | name_key=").append(item.getDescriptionId())
                    .append('\n');
        }

        prompt.append("BLOCKS (select implementation_type=\"block\"; use the block ID, not its item ID):\n");
        for (Block block : BuiltInRegistries.BLOCK) {
            if (block == Blocks.AIR) {
                continue;
            }
            ResourceLocation blockId = BuiltInRegistries.BLOCK.getKey(block);
            Item blockItem = block.asItem();
            if (!(blockItem instanceof BlockItem) || blockItem == Items.AIR) {
                continue;
            }
            prompt.append("BLOCK ").append(blockId)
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


    /**
     * Produces a data-only snapshot of an ingredient. The image is intentionally
     * not part of this method: registry identity, implementation class, current
     * data components, and attributes are the evidence used by the AI.
     */
    public static String describeStack(ItemStack stack, int slot) {
        if (stack == null || stack.isEmpty()) {
            return "SLOT " + (slot + 1) + ": EMPTY";
        }

        Item item = stack.getItem();
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        StringBuilder out = new StringBuilder(512);
        out.append("SLOT ").append(slot + 1)
                .append(": id=").append(id)
                .append(" | display_name=").append(stack.getHoverName().getString())
                .append(" | class=").append(item.getClass().getName())
                .append(" | count=").append(stack.getCount())
                .append(" | max_stack=").append(item.getMaxStackSize(stack))
                .append(" | damage=").append(stack.getDamageValue())
                .append('/').append(stack.getMaxDamage())
                .append(" | components=").append(stack.getComponents());

        try {
            out.append(" | default_attributes=").append(item.getDefaultAttributeModifiers(stack));
        } catch (Throwable ignored) {
            out.append(" | default_attributes=<unavailable>");
        }

        if (item instanceof BlockItem blockItem) {
            Block block = blockItem.getBlock();
            out.append(" | block_class=").append(block.getClass().getName())
                    .append(" | block_properties=").append(block.defaultBlockState().getProperties());
        }

        try {
            IEnergyStorage energy = stack.getCapability(Capabilities.EnergyStorage.ITEM);
            if (energy != null) {
                out.append(" | energy_stored=").append(energy.getEnergyStored())
                        .append(" | energy_capacity=").append(energy.getMaxEnergyStored())
                        .append(" | energy_can_receive=").append(energy.canReceive())
                        .append(" | energy_can_extract=").append(energy.canExtract());
            } else {
                out.append(" | energy_capability=none");
            }
        } catch (Throwable error) {
            out.append(" | energy_capability=unavailable(")
                    .append(error.getClass().getSimpleName()).append(')');
        }
        out.append(" | capability_provider_class=").append(item.getClass().getName());
        return out.toString();
    }

    /**
     * Conservative preflight used for the red/normal idea labels. A name is
     * greenlit only when a registered object has evidence for the requested
     * mechanic; matching an icon/name alone is not considered implementation.
     */
    public static MechanicCheck checkConceptMechanic(String concept) {
        String normalized = concept == null ? "" : concept.toLowerCase(Locale.ROOT);
        String compact = normalized.replaceAll("[^a-zа-я0-9]", "");

        boolean decorative = containsAny(compact,
                "decor", "decoration", "ornamental", "ornament", "statue", "display",
                "декор", "украш", "статуэт", "макет");
        if (decorative) {
            return new MechanicCheck(false,
                    "Название указывает на декоративный объект; активная механика для него не подтверждена.");
        }

        boolean asksFlight = containsAny(compact, "wing", "wings", "elytra", "flight", "fly", "крыл", "полёт", "полет");
        boolean asksBattery = containsAny(compact, "battery", "batteries", "charger", "energy", "аккумулятор", "батар", "заряд");
        boolean asksEnchant = containsAny(compact, "enchanted", "enchantment", "enchanting", "зачар", "чарован");

        if (asksFlight) {
            for (Item candidate : BuiltInRegistries.ITEM) {
                if (candidate == Items.AIR) continue;
                String path = BuiltInRegistries.ITEM.getKey(candidate).getPath().toLowerCase(Locale.ROOT);
                String className = candidate.getClass().getName().toLowerCase(Locale.ROOT);
                boolean matchingIdentity = containsAny(path + className, "wing", "elytra", "flight", "крыл");
                boolean realFlight = candidate instanceof net.minecraft.world.item.ElytraItem
                        || declaresMethod(candidate.getClass(), "elytraFlightTick")
                        || declaresMethod(candidate.getClass(), "canElytraFly");
                if (matchingIdentity && realFlight) {
                    return new MechanicCheck(true, "Реализация полёта найдена: "
                            + BuiltInRegistries.ITEM.getKey(candidate));
                }
            }
            return new MechanicCheck(false,
                    "Для предмета-крыльев не найдена совпадающая реализация активного полёта; декоративная текстура не считается механикой.");
        }

        if (asksBattery) {
            for (Item candidate : BuiltInRegistries.ITEM) {
                if (candidate == Items.AIR) continue;
                String path = BuiltInRegistries.ITEM.getKey(candidate).getPath().toLowerCase(Locale.ROOT);
                String className = candidate.getClass().getName().toLowerCase(Locale.ROOT);
                if (!containsAny(path + className, "battery", "energy", "powercell", "capacitor", "аккумулятор", "батар")) {
                    continue;
                }
                try {
                    IEnergyStorage energy = new ItemStack(candidate).getCapability(Capabilities.EnergyStorage.ITEM);
                    if (energy != null) {
                        return new MechanicCheck(true, "Реальная energy-capability найдена: "
                                + BuiltInRegistries.ITEM.getKey(candidate)
                                + "; заряд считывается из текущего стека.");
                    }
                } catch (Throwable ignored) {
                }
            }
            return new MechanicCheck(false, "У подходящего предмета не найдена реальная энергетическая capability.");
        }

        if (asksEnchant) {
            boolean supportedTarget = containsAny(compact,
                    "pickaxe", "shovel", "hoe", "кирк", "лопат", "мотыг");
            return supportedTarget
                    ? new MechanicCheck(true,
                        "Для кирок, лопат и мотыг поддерживается слияние STORED_ENCHANTMENTS с существующими ENCHANTMENTS; исходные компоненты сохраняются.")
                    : new MechanicCheck(false,
                        "Перенос зачарований реализован только для совместимых кирок, лопат и мотыг; для этого предмета механика не подтверждена.");
        }

        // For ordinary concepts, require an exact/near-exact registered key
        // and a real action/state/attribute signal. A decorative icon alone fails.
        for (Item candidate : BuiltInRegistries.ITEM) {
            if (candidate == Items.AIR) continue;
            String path = BuiltInRegistries.ITEM.getKey(candidate).getPath().toLowerCase(Locale.ROOT)
                    .replaceAll("[^a-zа-я0-9]", "");
            if (path.isBlank() || !(compact.contains(path) || path.contains(compact))) continue;
            boolean behavior = declaresMethod(candidate.getClass(), "use")
                    || declaresMethod(candidate.getClass(), "useOn")
                    || declaresMethod(candidate.getClass(), "inventoryTick")
                    || declaresMethod(candidate.getClass(), "canPerformAction")
                    || declaresMethod(candidate.getClass(), "elytraFlightTick")
                    || declaresMethod(candidate.getClass(), "onUseTick");
            if (behavior || candidate instanceof BlockItem) {
                return new MechanicCheck(true, "Зарегистрированная реализация найдена: "
                        + BuiltInRegistries.ITEM.getKey(candidate) + " (" + candidate.getClass().getSimpleName() + ").");
            }
        }
        return new MechanicCheck(false, "Подтверждённая механика для этого названия не найдена. Идея помечена красным.");
    }

    private static boolean declaresMethod(Class<?> type, String methodName) {
        for (Class<?> current = type; current != null && current != Item.class; current = current.getSuperclass()) {
            for (java.lang.reflect.Method method : current.getDeclaredMethods()) {
                if (method.getName().equals(methodName)) return true;
            }
        }
        return false;
    }

    private static boolean containsAny(String text, String... tokens) {
        for (String token : tokens) {
            if (text.contains(token)) return true;
        }
        return false;
    }

    public record MechanicCheck(boolean available, String description) {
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
