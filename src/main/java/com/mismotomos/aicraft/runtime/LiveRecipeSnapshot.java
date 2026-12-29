package com.mismotomos.aicraft.runtime;

import com.mismotomos.aicraft.composition.CraftIntentAnalyzer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * Immutable snapshot of the exact live nine-slot crafting grid.
 *
 * The source ItemStacks are copied before analysis. Display names and images
 * are never used as proof of class, component, capability or energy state.
 * Unknown capability reads remain UNKNOWN rather than being converted to zero.
 */
public record LiveRecipeSnapshot(
        int schemaVersion,
        List<SlotSnapshot> slots,
        CraftIntentAnalyzer.Grid intentGrid,
        String requestedName,
        String fingerprint
) {
    public static final int CURRENT_SCHEMA = 1;

    public LiveRecipeSnapshot {
        if (schemaVersion != CURRENT_SCHEMA) {
            throw new IllegalArgumentException("Unsupported live recipe snapshot schema: " + schemaVersion);
        }
        if (slots == null || slots.size() != 9) {
            throw new IllegalArgumentException("A live recipe snapshot must contain exactly nine slots.");
        }
        slots = List.copyOf(slots);
        Objects.requireNonNull(intentGrid, "intentGrid");
        requestedName = requestedName == null ? "" : requestedName.trim();
        if (fingerprint == null || !fingerprint.matches("[0-9a-f]{64}")) {
            throw new IllegalArgumentException("Recipe snapshot fingerprint must be a SHA-256 hex digest.");
        }
    }

    /**
     * Captures all nine slots, including explicit empty slots, from the actual
     * stack instances on the server. An invalid array is rejected, never padded.
     */
    public static LiveRecipeSnapshot capture(
            ServerLevel level, ItemStack[] actualGrid, String requestedName) {
        Objects.requireNonNull(level, "level");
        if (actualGrid == null || actualGrid.length != 9) {
            throw new IllegalArgumentException("The live crafting grid must contain exactly nine ItemStacks.");
        }

        List<SlotSnapshot> captured = new ArrayList<>(9);
        List<CraftIntentAnalyzer.SlotFact> facts = new ArrayList<>(9);
        for (int slot = 0; slot < 9; slot++) {
            ItemStack source = actualGrid[slot] == null ? ItemStack.EMPTY : actualGrid[slot].copy();
            SlotSnapshot snapshot = captureSlot(level, slot, source);
            captured.add(snapshot);
            facts.add(snapshot.intentFact());
        }

        CraftIntentAnalyzer.Grid grid = new CraftIntentAnalyzer.Grid(facts, requestedName);
        return new LiveRecipeSnapshot(CURRENT_SCHEMA, captured, grid,
                requestedName, fingerprint(captured, requestedName));
    }

    public SlotSnapshot slot(int index) {
        if (index < 0 || index > 8) throw new IndexOutOfBoundsException("Crafting slot must be 0..8.");
        return slots.get(index);
    }

    /** Returns defensive copies in the exact row-major 0..8 order. */
    public ItemStack[] copyStacks() {
        ItemStack[] result = new ItemStack[9];
        for (int i = 0; i < result.length; i++) result[i] = slots.get(i).stack();
        return result;
    }

    public List<String> unknownFacts() {
        return slots.stream().flatMap(value -> value.unknownFacts().stream()).distinct().sorted().toList();
    }

    private static SlotSnapshot captureSlot(ServerLevel level, int slot, ItemStack stack) {
        if (stack.isEmpty()) {
            CraftIntentAnalyzer.SlotFact empty = new CraftIntentAnalyzer.SlotFact(
                    slot, "", 0, Set.of(), Set.of(), Set.of(), false,
                    false, false, "", 0);
            return new SlotSnapshot(slot, stack, empty, 0, 0,
                    EnergyState.NOT_APPLICABLE, "empty", List.of());
        }

        ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (key == null) {
            throw new IllegalStateException("Craft ingredient in slot " + slot
                    + " is not registered in the live ITEM registry.");
        }

        Set<String> tags = stack.getTags().map(TagKey::location)
                .map(ResourceLocation::toString)
                .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new));
        Set<String> classes = classLineage(stack.getItem().getClass());
        Set<String> componentKeys = componentKeys(stack);
        EnergySnapshot energy = energySnapshot(stack);
        boolean enchanted = stack.isEnchanted()
                || stack.has(DataComponents.ENCHANTMENTS)
                || stack.has(DataComponents.STORED_ENCHANTMENTS);
        boolean placeable = stack.getItem() instanceof BlockItem blockItem
                && blockItem.getBlock() != null
                && blockItem.getBlock() != net.minecraft.world.level.block.Blocks.AIR;

        String material = materialKey(key, tags);
        int tier = materialTier(material);
        CraftIntentAnalyzer.SlotFact fact = new CraftIntentAnalyzer.SlotFact(
                slot, key.toString(), stack.getCount(), tags, classes, componentKeys,
                placeable, energy.state() == EnergyState.CHARGED || energy.state() == EnergyState.EMPTY,
                enchanted, material, tier);

        List<String> unknown = new ArrayList<>();
        if (energy.state() == EnergyState.UNKNOWN) {
            unknown.add("slot " + slot + ": energy capability exists but its state could not be read");
        }
        return new SlotSnapshot(slot, stack, fact, energy.stored(), energy.capacity(),
                energy.state(), safeComponentSummary(stack), unknown);
    }

    private static EnergySnapshot energySnapshot(ItemStack stack) {
        try {
            IEnergyStorage storage = stack.getCapability(Capabilities.EnergyStorage.ITEM);
            if (storage == null) {
                return new EnergySnapshot(0, 0, EnergyState.NO_CAPABILITY);
            }
            int stored = storage.getEnergyStored();
            int capacity = storage.getMaxEnergyStored();
            if (stored < 0 || capacity < 0 || stored > capacity) {
                return new EnergySnapshot(0, 0, EnergyState.UNKNOWN);
            }
            return new EnergySnapshot(stored, capacity,
                    stored == 0 ? EnergyState.EMPTY : EnergyState.CHARGED);
        } catch (RuntimeException error) {
            return new EnergySnapshot(0, 0, EnergyState.UNKNOWN);
        }
    }

    private static Set<String> componentKeys(ItemStack stack) {
        Set<String> keys = new LinkedHashSet<>();
        addIfPresent(keys, stack, DataComponents.DAMAGE, "minecraft:damage");
        addIfPresent(keys, stack, DataComponents.MAX_DAMAGE, "minecraft:max_damage");
        addIfPresent(keys, stack, DataComponents.MAX_STACK_SIZE, "minecraft:max_stack_size");
        addIfPresent(keys, stack, DataComponents.CUSTOM_NAME, "minecraft:custom_name");
        addIfPresent(keys, stack, DataComponents.CUSTOM_DATA, "minecraft:custom_data");
        addIfPresent(keys, stack, DataComponents.ENCHANTMENTS, "minecraft:enchantments");
        addIfPresent(keys, stack, DataComponents.STORED_ENCHANTMENTS, "minecraft:stored_enchantments");
        addIfPresent(keys, stack, DataComponents.ATTRIBUTE_MODIFIERS, "minecraft:attribute_modifiers");
        addIfPresent(keys, stack, DataComponents.FOOD, "minecraft:food");
        addIfPresent(keys, stack, DataComponents.CONTAINER, "minecraft:container");
        return Set.copyOf(keys);
    }

    private static <T> void addIfPresent(Set<String> result, ItemStack stack,
                                        net.minecraft.core.component.DataComponentType<T> type,
                                        String id) {
        if (stack.has(type)) result.add(id);
    }

    private static String safeComponentSummary(ItemStack stack) {
        try {
            // Keep the summary limited to behavior/state-bearing fields rather
            // than relying on an unordered dump of the entire component map.
            List<String> values = new ArrayList<>();
            values.add("damage=" + stack.getDamageValue());
            values.add("max_damage=" + stack.getMaxDamage());
            if (stack.has(DataComponents.CUSTOM_DATA)) values.add("custom_data=" + stack.get(DataComponents.CUSTOM_DATA));
            if (stack.has(DataComponents.ENCHANTMENTS)) values.add("enchantments=" + stack.get(DataComponents.ENCHANTMENTS));
            if (stack.has(DataComponents.STORED_ENCHANTMENTS)) values.add("stored_enchantments=" + stack.get(DataComponents.STORED_ENCHANTMENTS));
            if (stack.has(DataComponents.ATTRIBUTE_MODIFIERS)) values.add("attributes=" + stack.get(DataComponents.ATTRIBUTE_MODIFIERS));
            if (stack.has(DataComponents.FOOD)) values.add("food=" + stack.get(DataComponents.FOOD));
            if (stack.has(DataComponents.CONTAINER)) values.add("container=" + stack.get(DataComponents.CONTAINER));
            values.sort(Comparator.naturalOrder());
            return String.join("|", values);
        } catch (RuntimeException error) {
            return "UNKNOWN:" + error.getClass().getSimpleName();
        }
    }

    private static Set<String> classLineage(Class<?> concrete) {
        LinkedHashSet<String> names = new LinkedHashSet<>();
        names.add("exact:" + concrete.getName());
        Set<Class<?>> visited = new HashSet<>();
        appendType(concrete, names, visited);
        return Set.copyOf(names);
    }

    private static void appendType(Class<?> type, Set<String> names, Set<Class<?>> visited) {
        if (type == null || !visited.add(type)) return;
        names.add(type.getName());
        for (Class<?> iface : type.getInterfaces()) appendType(iface, names, visited);
        appendType(type.getSuperclass(), names, visited);
    }

    private static String materialKey(ResourceLocation id, Set<String> tags) {
        for (String tag : tags.stream().sorted().toList()) {
            String lower = tag.toLowerCase(Locale.ROOT);
            int ingot = lower.indexOf("ingots/");
            if (ingot >= 0) return lower.substring(ingot + "ingots/".length());
            int gem = lower.indexOf("gems/");
            if (gem >= 0) return lower.substring(gem + "gems/".length());
            int block = lower.indexOf("storage_blocks/");
            if (block >= 0) return lower.substring(block + "storage_blocks/".length());
        }
        String path = id.getPath().toLowerCase(Locale.ROOT);
        for (String material : List.of("netherite", "diamond", "emerald", "gold", "iron",
                "copper", "amethyst", "lapis", "redstone", "quartz", "stone", "wood")) {
            if (path.contains(material)) return material;
        }
        return "";
    }

    private static int materialTier(String material) {
        return switch (material) {
            case "wood" -> 1;
            case "stone", "copper" -> 2;
            case "iron", "gold" -> 3;
            case "diamond" -> 4;
            case "netherite" -> 5;
            default -> 0;
        };
    }

    private static String fingerprint(List<SlotSnapshot> slots, String requestedName) {
        StringBuilder canonical = new StringBuilder(2048).append("schema=").append(CURRENT_SCHEMA)
                .append("|name=").append(requestedName == null ? "" : requestedName.trim());
        for (SlotSnapshot slot : slots) {
            CraftIntentAnalyzer.SlotFact fact = slot.intentFact();
            canonical.append("|slot=").append(slot.slot())
                    .append(";id=").append(fact.registryId())
                    .append(";count=").append(fact.count())
                    .append(";tags=").append(fact.tags().stream().sorted().toList())
                    .append(";classes=").append(fact.classNames().stream().sorted().toList())
                    .append(";components=").append(fact.componentKeys().stream().sorted().toList())
                    .append(";state=").append(slot.componentSummary())
                    .append(";energy=").append(slot.energyState())
                    .append(':').append(slot.energyStored()).append('/').append(slot.energyCapacity());
        }
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(canonical.toString().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("The Java runtime does not provide SHA-256.", impossible);
        }
    }

    public enum EnergyState {
        NOT_APPLICABLE,
        CHARGED,
        EMPTY,
        NO_CAPABILITY,
        UNKNOWN
    }

    private record EnergySnapshot(int stored, int capacity, EnergyState state) {
    }

    /** Defensive, serializable facts for one exact slot. */
    public record SlotSnapshot(
            int slot,
            ItemStack stack,
            CraftIntentAnalyzer.SlotFact intentFact,
            int energyStored,
            int energyCapacity,
            EnergyState energyState,
            String componentSummary,
            List<String> unknownFacts
    ) {
        public SlotSnapshot {
            if (slot < 0 || slot > 8) throw new IllegalArgumentException("Slot index must be 0..8.");
            stack = stack == null ? ItemStack.EMPTY : stack.copy();
            Objects.requireNonNull(intentFact, "intentFact");
            Objects.requireNonNull(energyState, "energyState");
            componentSummary = componentSummary == null ? "" : componentSummary;
            unknownFacts = List.copyOf(unknownFacts == null ? List.of() : unknownFacts);
        }

        @Override
        public ItemStack stack() {
            return stack.copy();
        }
    }
}
