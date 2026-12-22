package com.watermelon0117.aicraft.gpt;

import com.watermelon0117.aicraft.items.MainItem;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Conservative runtime check for real item behavior. A model-provided string
 * is never considered proof. We look at the actual stack's components,
 * capabilities, ItemAbilities and gameplay hooks on registered implementations.
 */
public final class ItemMechanicValidator {
    private static final int MAX_EVIDENCE_PER_MECHANIC = 3;

    private ItemMechanicValidator() {
    }

    public static Inspection inspect(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return new Inspection(false, List.of(), "Empty result");
        }

        List<String> features = new ArrayList<>();
        Item item = stack.getItem();

        if (item instanceof BlockItem) {
            features.add("Can be placed as a block");
        }

        try {
            IEnergyStorage energy = stack.getCapability(Capabilities.EnergyStorage.ITEM);
            if (energy != null) {
                int stored = Math.max(0, energy.getEnergyStored());
                int capacity = Math.max(0, energy.getMaxEnergyStored());
                if (capacity > 0) {
                    features.add("Has real energy storage (" + stored + "/" + capacity + ")");
                } else {
                    features.add("Has an energy capability with zero capacity");
                }
                if (stored > 0) {
                    features.add("Has stored energy (>0)");
                }
            }
        } catch (RuntimeException error) {
            features.add("Energy capability is UNKNOWN in this context");
        }

        if (hasComponent(stack, "FOOD") || hasComponent(stack, "CONSUMABLE")) {
            features.add("Has real food/consumption behavior");
        }
        if (hasComponent(stack, "TOOL")) {
            features.add("Has Minecraft tool rules");
        }
        if (hasComponent(stack, "EQUIPPABLE")) {
            features.add("Can be equipped");
        }
        if (hasComponent(stack, "ATTRIBUTE_MODIFIERS")) {
            features.add("Has gameplay attribute modifiers");
        }
        if (hasComponent(stack, "CONTAINER") || hasComponent(stack, "BUNDLE_CONTENTS")) {
            features.add("Stores item contents");
        }

        if (MainItem.isMainItem(stack)) {
            CompoundTag data = MainItem.getAICraftData(stack);
            if (data.getBoolean("isPickaxe")) {
                features.add("Can mine with pickaxe rules");
            }
            if (data.getBoolean("isAxe")) {
                features.add("Can mine with axe rules");
                features.add("Can use axe block transformations");
            }
            if (data.getBoolean("isShovel")) {
                features.add("Can mine with shovel rules");
                features.add("Can use shovel block transformations");
            }
            if (data.getBoolean("isHoe")) {
                features.add("Can mine with hoe rules");
                features.add("Can till hoe-compatible blocks");
            }
            if (data.getBoolean("isFood") || data.getBoolean("isDrink")) {
                features.add("Can be consumed as generated food/drink");
            }
        }

        if (!(item instanceof MainItem)) {
            if (stack.canPerformAction(ItemAbilities.PICKAXE_DIG)) {
                features.add("Can mine with pickaxe rules");
            }
            if (stack.canPerformAction(ItemAbilities.AXE_DIG)) {
                features.add("Can mine with axe rules");
            }
            if (stack.canPerformAction(ItemAbilities.SHOVEL_DIG)) {
                features.add("Can mine with shovel rules");
            }
            if (stack.canPerformAction(ItemAbilities.HOE_DIG)) {
                features.add("Can mine with hoe rules");
            }
            if (stack.canPerformAction(ItemAbilities.HOE_TILL)) {
                features.add("Can till hoe-compatible blocks");
            }

            Class<?> type = item.getClass();
            if (overrides(type, "useOn", net.minecraft.world.item.context.UseOnContext.class)) {
                features.add("Has a custom block-use interaction");
            }
            if (overrides(type, "use", net.minecraft.world.level.Level.class,
                    net.minecraft.world.entity.player.Player.class, net.minecraft.world.InteractionHand.class)) {
                features.add("Has a custom use interaction");
            }
            if (overrides(type, "finishUsingItem", ItemStack.class,
                    net.minecraft.world.level.Level.class, net.minecraft.world.entity.LivingEntity.class)) {
                features.add("Has a custom use-finish interaction");
            }
            if (overrides(type, "inventoryTick", ItemStack.class,
                    net.minecraft.world.level.Level.class, net.minecraft.world.entity.Entity.class,
                    int.class, boolean.class)) {
                features.add("Has custom inventory-tick behavior");
            }
            if (overrides(type, "mineBlock", ItemStack.class,
                    net.minecraft.world.level.Level.class, net.minecraft.world.level.block.state.BlockState.class,
                    net.minecraft.core.BlockPos.class, net.minecraft.world.entity.LivingEntity.class)) {
                features.add("Has custom block-mining behavior");
            }
            if (overrides(type, "canElytraFly", ItemStack.class,
                    net.minecraft.world.entity.LivingEntity.class)) {
                features.add("Can activate elytra flight (canElytraFly hook override)");
            } else if (overrides(type, "elytraFlightTick", ItemStack.class,
                    net.minecraft.world.entity.LivingEntity.class, int.class)) {
                features.add("Has an elytra flight tick hook; activation is UNKNOWN");
            }
        }

        boolean functional = !features.isEmpty();
        String description = functional
                ? String.join(" · ", features)
                : "No verifiable gameplay behavior was found";
        return new Inspection(functional, List.copyOf(features), description);
    }

    /**
     * Checks every required mechanic independently against every registered
     * item implementation. Registry names and class names are never evidence.
     * All requested mechanics must be found (logical AND).
     */
    public static IdeaInspection inspectIdea(String concept) {
        String normalized = normalizeConcept(concept);
        if (normalized.isBlank()) {
            return new IdeaInspection(false, true, "No mechanic requested.");
        }

        Set<Mechanic> requirements = detectRequirements(normalized);
        if (requirements.isEmpty()) {
            return new IdeaInspection(false, true,
                    "No explicit active mechanic requested; this idea is not marked as missing a mechanic.");
        }

        Map<Mechanic, List<String>> evidence = new EnumMap<>(Mechanic.class);
        Map<Mechanic, Integer> unknownCounts = new EnumMap<>(Mechanic.class);
        for (Mechanic mechanic : requirements) {
            evidence.put(mechanic, new ArrayList<>());
            unknownCounts.put(mechanic, 0);
        }

        // Scan all loaded item implementations. Do not filter by registry ID,
        // display name, Java class name, or the mod namespace.
        for (Item candidate : BuiltInRegistries.ITEM) {
            if (candidate == null || candidate == net.minecraft.world.item.Items.AIR) {
                continue;
            }

            String registryId = String.valueOf(BuiltInRegistries.ITEM.getKey(candidate));
            Inspection inspection;
            try {
                inspection = inspect(new ItemStack(candidate));
            } catch (RuntimeException error) {
                for (Mechanic mechanic : requirements) {
                    unknownCounts.put(mechanic, unknownCounts.get(mechanic) + 1);
                }
                continue;
            }

            for (Mechanic mechanic : requirements) {
                if (supports(mechanic, inspection)) {
                    List<String> found = evidence.get(mechanic);
                    if (found.size() < MAX_EVIDENCE_PER_MECHANIC) {
                        found.add(registryId + " [" + evidenceFor(mechanic, inspection) + "]");
                    }
                } else if (isUnknown(mechanic, inspection)) {
                    unknownCounts.put(mechanic, unknownCounts.get(mechanic) + 1);
                }
            }
        }

        boolean allVerified = true;
        List<String> results = new ArrayList<>();
        for (Mechanic mechanic : requirements) {
            List<String> found = evidence.get(mechanic);
            if (!found.isEmpty()) {
                results.add(mechanic.label + ": VERIFIED — " + String.join(", ", found));
            } else {
                allVerified = false;
                int unknown = unknownCounts.get(mechanic);
                if (unknown > 0) {
                    results.add(mechanic.label + ": UNKNOWN — no implementation was verified; "
                            + unknown + " item implementation(s) could not be inspected reliably.");
                } else {
                    results.add(mechanic.label + ": MISSING — no registered item exposes the required behavior.");
                }
            }
        }

        String summary = allVerified
                ? "All required mechanics were independently verified."
                : "One or more required mechanics are missing or unknown. UNKNOWN is not verified.";
        return new IdeaInspection(true, allVerified, summary + " " + String.join(" | ", results));
    }

    /**
     * Verifies the requested mechanics on the exact output stack selected by
     * the generator. This prevents a different item in the registry from
     * making an unsupported selected output appear valid.
     */
    public static IdeaInspection inspectIdeaOnStack(String concept, ItemStack stack) {
        String normalized = normalizeConcept(concept);
        if (normalized.isBlank()) {
            return new IdeaInspection(false, true, "No mechanic requested.");
        }

        Set<Mechanic> requirements = detectRequirements(normalized);
        if (requirements.isEmpty()) {
            return new IdeaInspection(false, true,
                    "No explicit active mechanic requested; this idea is not marked as missing a mechanic.");
        }

        Inspection inspection;
        try {
            inspection = inspect(stack);
        } catch (RuntimeException error) {
            return new IdeaInspection(true, false,
                    "Required mechanics are UNKNOWN because the selected output could not be inspected: "
                            + error.getClass().getSimpleName());
        }

        String registryId = stack == null || stack.isEmpty()
                ? "<empty>"
                : String.valueOf(BuiltInRegistries.ITEM.getKey(stack.getItem()));
        boolean allVerified = true;
        List<String> results = new ArrayList<>();
        for (Mechanic mechanic : requirements) {
            if (supports(mechanic, inspection)) {
                results.add(mechanic.label + ": VERIFIED — " + registryId
                        + " [" + evidenceFor(mechanic, inspection) + "]");
            } else {
                allVerified = false;
                if (isUnknown(mechanic, inspection)) {
                    results.add(mechanic.label + ": UNKNOWN — the selected output could not be inspected reliably.");
                } else {
                    results.add(mechanic.label + ": MISSING — the selected output does not expose the required behavior.");
                }
            }
        }

        String summary = allVerified
                ? "The selected output satisfies every required mechanic."
                : "The selected output does not satisfy every required mechanic. UNKNOWN is not verified.";
        return new IdeaInspection(true, allVerified, summary + " " + String.join(" | ", results));
    }

    private static Set<Mechanic> detectRequirements(String concept) {
        Set<Mechanic> requirements = new LinkedHashSet<>();

        boolean decorative = containsAny(concept,
                "decorative", "decoration", "ornamental", "cosmetic",
                "декоратив", "декор", "украш", "орнамент");
        boolean flightNegated = containsAny(concept,
                "noflight", "withoutflight", "flightless", "nonflying", "notflying", "notfly",
                "безполет", "безполета", "нелетает", "неумеетлетать");
        boolean energyNegated = containsAny(concept,
                "noenergy", "withoutenergy", "unpowered", "nopower", "withoutpower",
                "безэнерг", "беззаряд", "безпитания", "неработаетотэнергии");

        String positiveConcept = removeNegatedMechanicPhrases(concept);
        boolean explicitFlightFunction = containsAny(positiveConcept,
                "flight", "flying", "fly", "canfly", "powered", "functional",
                "функцион", "работающ", "полет", "летать", "летающ");
        boolean explicitEnergyFunction = containsAny(positiveConcept,
                "powered", "power", "energy", "charger", "powercell", "storesenergy",
                "charged", "charging", "заряж", "энерг", "питает", "функцион", "работающ");
        boolean explicitOtherFunction = containsAny(positiveConcept,
                "functional", "functioning", "storage", "container", "inventory",
                "placeable", "equip", "armor", "armour",
                "функцион", "работающ", "хранилищ", "контейнер", "инвентар",
                "размест", "экип", "брон");
        if (decorative && !explicitFlightFunction && !explicitEnergyFunction && !explicitOtherFunction) {
            return requirements;
        }

        boolean flightRequested = !flightNegated && containsAny(concept,
                "wing", "wings", "elytra", "glider", "flight", "flying", "fly",
                "крыл", "полет", "летать", "летящ", "летающ", "планер");
        if (decorative && !explicitFlightFunction) {
            flightRequested = false;
        }
        if (flightRequested) {
            requirements.add(Mechanic.FLIGHT);
        }

        boolean energyRequested = !energyNegated && containsAny(concept,
                "battery", "batteries", "charger", "energy", "powercell", "capacitor",
                "powered", "power", "аккумулятор", "батар", "заряд", "энерг",
                "электрическ", "энергопитан", "источникпитания");
        if (decorative && !explicitEnergyFunction) {
            energyRequested = false;
        }
        if (energyRequested) {
            requirements.add(Mechanic.ENERGY_STORAGE);
        }
        if (!energyNegated && containsAny(positiveConcept,
                "charged", "fullycharged", "заряж", "полностьюзаряж")) {
            requirements.add(Mechanic.ENERGY_CHARGED);
        }

        if (containsAny(concept, "pickaxe", "кирк")) {
            requirements.add(Mechanic.PICKAXE_MINING);
        }
        if (containsAny(concept, "shovel", "лопат")) {
            requirements.add(Mechanic.SHOVEL_MINING);
        }
        if (containsAny(concept, "axe", "топор")) {
            requirements.add(Mechanic.AXE_MINING);
        }
        if (containsAny(concept, "hoe", "мотыг")) {
            requirements.add(Mechanic.HOE_TILLING);
        }
        if (containsAny(concept,
                "storage", "container", "inventory", "backpack",
                "хранилищ", "контейнер", "инвентар", "рюкзак")) {
            requirements.add(Mechanic.STORAGE);
        }
        if (containsAny(concept,
                "food", "edible", "consumable", "eat", "drink",
                "еда", "пищ", "съедоб", "есть", "куш", "пить")) {
            requirements.add(Mechanic.CONSUMABLE);
        }
        if (containsAny(concept,
                "armor", "armour", "equipment", "equip", "wear",
                "брон", "экип", "надет", "снаряж")) {
            requirements.add(Mechanic.EQUIPMENT);
        }
        if (containsAny(concept,
                "placeable", "placeblock", "place", "block", "structure",
                "ставить", "размест", "блок")) {
            requirements.add(Mechanic.PLACEABLE);
        }

        return requirements;
    }

    private static String removeNegatedMechanicPhrases(String concept) {
        return concept
                .replace("withoutflight", "")
                .replace("noflight", "")
                .replace("flightless", "")
                .replace("nonflying", "")
                .replace("notflying", "")
                .replace("notfly", "")
                .replace("безполета", "")
                .replace("безполет", "")
                .replace("нелетает", "")
                .replace("неумеетлетать", "")
                .replace("withoutenergy", "")
                .replace("noenergy", "")
                .replace("unpowered", "")
                .replace("nopower", "")
                .replace("withoutpower", "")
                .replace("безэнергии", "")
                .replace("безэнерг", "")
                .replace("беззаряд", "")
                .replace("безпитания", "")
                .replace("неработаетотэнергии", "");
    }

    private static boolean supports(Mechanic mechanic, Inspection inspection) {
        List<String> features = inspection.features();
        return switch (mechanic) {
            case FLIGHT -> features.contains(
                    "Can activate elytra flight (canElytraFly hook override)");
            case ENERGY_STORAGE -> features.stream()
                    .anyMatch(feature -> feature.startsWith("Has real energy storage ("));
            case ENERGY_CHARGED -> features.contains("Has stored energy (>0)");
            case PICKAXE_MINING -> features.contains("Can mine with pickaxe rules");
            case SHOVEL_MINING -> features.contains("Can mine with shovel rules");
            case AXE_MINING -> features.contains("Can mine with axe rules");
            case HOE_TILLING -> features.contains("Can till hoe-compatible blocks");
            case STORAGE -> features.contains("Stores item contents");
            case CONSUMABLE -> features.stream()
                    .anyMatch(feature -> feature.startsWith("Has real food/consumption behavior")
                            || feature.startsWith("Can be consumed as generated food/drink"));
            case EQUIPMENT -> features.contains("Can be equipped");
            case PLACEABLE -> features.contains("Can be placed as a block");
        };
    }

    private static boolean isUnknown(Mechanic mechanic, Inspection inspection) {
        if (mechanic == Mechanic.FLIGHT) {
            return inspection.features().contains("Has an elytra flight tick hook; activation is UNKNOWN");
        }
        if (mechanic == Mechanic.ENERGY_STORAGE || mechanic == Mechanic.ENERGY_CHARGED) {
            return inspection.features().contains("Energy capability is UNKNOWN in this context");
        }
        return false;
    }

    private static String evidenceFor(Mechanic mechanic, Inspection inspection) {
        return inspection.features().stream()
                .filter(feature -> switch (mechanic) {
                    case FLIGHT -> feature.contains("elytra flight");
                    case ENERGY_STORAGE -> feature.startsWith("Has real energy storage (");
                    case ENERGY_CHARGED -> feature.equals("Has stored energy (>0)");
                    case PICKAXE_MINING -> feature.equals("Can mine with pickaxe rules");
                    case SHOVEL_MINING -> feature.equals("Can mine with shovel rules");
                    case AXE_MINING -> feature.equals("Can mine with axe rules");
                    case HOE_TILLING -> feature.equals("Can till hoe-compatible blocks");
                    case STORAGE -> feature.equals("Stores item contents");
                    case CONSUMABLE -> feature.startsWith("Has real food/consumption behavior")
                            || feature.startsWith("Can be consumed as generated food/drink");
                    case EQUIPMENT -> feature.equals("Can be equipped");
                    case PLACEABLE -> feature.equals("Can be placed as a block");
                })
                .findFirst()
                .orElse("runtime behavior");
    }

    private static String normalizeConcept(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }

        String normalized = Normalizer.normalize(value, Normalizer.Form.NFKC)
                .toLowerCase(Locale.ROOT)
                .replace('ё', 'е');

        StringBuilder compact = new StringBuilder(normalized.length());
        for (int i = 0; i < normalized.length(); i++) {
            char character = normalized.charAt(i);
            if (Character.isLetterOrDigit(character)) {
                compact.append(character);
            }
        }
        return compact.toString();
    }

    private static boolean containsAny(String text, String... tokens) {
        for (String token : tokens) {
            if (text.contains(token)) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasComponent(ItemStack stack, String name) {
        try {
            Field field = DataComponents.class.getField(name);
            Object value = field.get(null);
            return value instanceof DataComponentType<?> type && stack.has(type);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return false;
        }
    }

    private static boolean overrides(Class<?> implementation, String methodName, Class<?>... parameters) {
        for (Class<?> type = implementation; type != null && type != Item.class; type = type.getSuperclass()) {
            try {
                Method ignored = type.getDeclaredMethod(methodName, parameters);
                return true;
            } catch (NoSuchMethodException ignored) {
                // Check the next class in the hierarchy.
            } catch (SecurityException ignored) {
                return false;
            }
        }
        return false;
    }

    private enum Mechanic {
        FLIGHT("Flight"),
        ENERGY_STORAGE("Energy storage"),
        ENERGY_CHARGED("Stored energy"),
        PICKAXE_MINING("Pickaxe mining"),
        SHOVEL_MINING("Shovel mining"),
        AXE_MINING("Axe mining"),
        HOE_TILLING("Hoe tilling"),
        STORAGE("Storage"),
        CONSUMABLE("Consumption"),
        EQUIPMENT("Equipment"),
        PLACEABLE("Block placement");

        private final String label;

        Mechanic(String label) {
            this.label = label;
        }
    }

    public record IdeaInspection(boolean mechanicRequired, boolean mechanicVerified, String description) {
    }

    public record Inspection(boolean hasMechanics, List<String> features, String description) {
    }
}
