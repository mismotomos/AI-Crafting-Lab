package com.watermelon0117.aicraft.gpt;

import com.watermelon0117.aicraft.items.MainItem;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

import java.util.Locale;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Conservative runtime check for real item behavior. A model-provided string
 * is never considered proof. We look at the item stack's functional data
 * components and at overriden Minecraft gameplay hooks on the registered
 * implementation class hierarchy.
 */
public final class ItemMechanicValidator {
    private ItemMechanicValidator() {}

    public static Inspection inspect(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return new Inspection(false, List.of(), "Empty result");

        List<String> features = new ArrayList<>();
        Item item = stack.getItem();

        if (item instanceof BlockItem) features.add("Can be placed as a block");

        try {
            IEnergyStorage energy = stack.getCapability(Capabilities.EnergyStorage.ITEM);
            if (energy != null) {
                features.add("Has real energy storage (" + energy.getEnergyStored()
                        + "/" + energy.getMaxEnergyStored() + ")");
            }
        } catch (RuntimeException ignored) {
            // Some mod capabilities are unavailable outside their owning level.
        }

        if (hasComponent(stack, "FOOD") || hasComponent(stack, "CONSUMABLE")) {
            features.add("Has real food/consumption behavior");
        }
        if (hasComponent(stack, "TOOL")) features.add("Has Minecraft tool rules");
        if (hasComponent(stack, "EQUIPPABLE")) features.add("Can be equipped");
        if (hasComponent(stack, "ATTRIBUTE_MODIFIERS")) features.add("Has gameplay attribute modifiers");
        if (hasComponent(stack, "CONTAINER") || hasComponent(stack, "BUNDLE_CONTENTS")) {
            features.add("Stores item contents");
        }

        if (MainItem.isMainItem(stack)) {
            CompoundTag data = MainItem.getAICraftData(stack);
            if (data.getBoolean("isPickaxe")) features.add("Can mine with pickaxe rules");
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
            if (stack.canPerformAction(ItemAbilities.PICKAXE_DIG)) features.add("Can mine with pickaxe rules");
            if (stack.canPerformAction(ItemAbilities.AXE_DIG)) features.add("Can mine with axe rules");
            if (stack.canPerformAction(ItemAbilities.SHOVEL_DIG)) features.add("Can mine with shovel rules");
            if (stack.canPerformAction(ItemAbilities.HOE_DIG)) features.add("Can mine with hoe rules");
            if (stack.canPerformAction(ItemAbilities.HOE_TILL)) features.add("Can till hoe-compatible blocks");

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
            if (overrides(type, "elytraFlightTick", ItemStack.class,
                    net.minecraft.world.entity.LivingEntity.class, int.class)) {
                features.add("Has an elytra-flight tick implementation");
            }
            if (overrides(type, "canElytraFly", ItemStack.class,
                    net.minecraft.world.entity.LivingEntity.class)) {
                features.add("Can activate elytra flight");
            }
        }

        boolean functional = !features.isEmpty();
        String description = functional ? String.join(" · ", features) : "No verifiable gameplay behavior was found";
        return new Inspection(functional, List.copyOf(features), description);
    }


    /**
     * Checks an idea name against real loaded implementations. Names and
     * pictures are never accepted as proof of a mechanic.
     */
    public static IdeaInspection inspectIdea(String concept) {
        String value = concept == null ? "" : concept.toLowerCase(Locale.ROOT);
        String compact = value.replaceAll("[^a-zа-я0-9]", "");
        if (compact.isBlank()) {
            return new IdeaInspection(false, true, "No mechanic requested.");
        }

        boolean decorative = containsAny(compact,
                "decorative", "decoration", "ornamental", "statue", "display",
                "декоратив", "декор", "украш", "статуэт", "макет");
        boolean flight = containsAny(compact,
                "wing", "wings", "elytra", "glider", "flight", "flying", "fly",
                "крыл", "полет", "полёт", "планер", "летатель");
        boolean battery = containsAny(compact,
                "battery", "batteries", "charger", "energy", "powercell", "capacitor",
                "аккумулятор", "батар", "заряд", "энерг");
        String requiredFeature = null;
        String idToken = null;
        if (containsAny(compact, "pickaxe", "кирк")) {
            requiredFeature = "Can mine with pickaxe rules";
            idToken = "pickaxe";
        } else if (containsAny(compact, "shovel", "лопат")) {
            requiredFeature = "Can mine with shovel rules";
            idToken = "shovel";
        } else if (containsAny(compact, "hoe", "мотыг")) {
            requiredFeature = "Can till hoe-compatible blocks";
            idToken = "hoe";
        } else if (containsAny(compact, "axe", "топор")) {
            requiredFeature = "Can mine with axe rules";
            idToken = "axe";
        }

        if (decorative && (flight || battery || requiredFeature != null)) {
            return new IdeaInspection(true, false,
                    "This is described as decorative, so its appearance does not provide the requested active mechanic.");
        }

        if (flight) {
            for (Item candidate : BuiltInRegistries.ITEM) {
                String identity = (BuiltInRegistries.ITEM.getKey(candidate) + " "
                        + candidate.getClass().getName()).toLowerCase(Locale.ROOT);
                String expectedIdentity = containsAny(compact, "elytra") ? "elytra"
                        : containsAny(compact, "glider") ? "glider"
                        : containsAny(compact, "flight", "летатель") ? "flight" : "wing";
                if (!identity.contains(expectedIdentity)) continue;
                Inspection actual = inspect(new ItemStack(candidate));
                boolean supported = actual.features().stream()
                        .anyMatch(feature -> feature.toLowerCase(Locale.ROOT).contains("flight"));
                if (supported) {
                    return new IdeaInspection(true, true,
                            "Real flight implementation found: " + BuiltInRegistries.ITEM.getKey(candidate)
                                    + " — " + actual.description());
                }
            }
            return new IdeaInspection(true, false,
                    "No matching registered item with a working flight hook was found. Decorative wings do not count as flight.");
        }

        if (battery) {
            for (Item candidate : BuiltInRegistries.ITEM) {
                String identity = (BuiltInRegistries.ITEM.getKey(candidate) + " "
                        + candidate.getClass().getName()).toLowerCase(Locale.ROOT);
                if (!containsAny(identity, "battery", "energy", "powercell", "capacitor")) continue;
                Inspection actual = inspect(new ItemStack(candidate));
                boolean supported = actual.features().stream()
                        .anyMatch(feature -> feature.startsWith("Has real energy storage"));
                if (supported) {
                    return new IdeaInspection(true, true,
                            "Real energy-storage implementation found: " + BuiltInRegistries.ITEM.getKey(candidate)
                                    + " — " + actual.description());
                }
            }
            return new IdeaInspection(true, false,
                    "No matching registered battery/energy item exposes a real energy-storage capability.");
        }

        if (requiredFeature != null) {
            for (Item candidate : BuiltInRegistries.ITEM) {
                String identity = (BuiltInRegistries.ITEM.getKey(candidate) + " "
                        + candidate.getClass().getName()).toLowerCase(Locale.ROOT);
                if (!identity.contains(idToken)) continue;
                Inspection actual = inspect(new ItemStack(candidate));
                if (actual.features().contains(requiredFeature)) {
                    return new IdeaInspection(true, true,
                            "Registered tool implementation found: " + BuiltInRegistries.ITEM.getKey(candidate)
                                    + " — " + actual.description());
                }
            }
            return new IdeaInspection(true, false,
                    "No registered item with the required tool action was found.");
        }

        return new IdeaInspection(false, true,
                "No explicit active mechanic requested; this idea is not marked as missing a mechanic.");
    }

    private static boolean containsAny(String text, String... tokens) {
        for (String token : tokens) {
            if (text.contains(token)) return true;
        }
        return false;
    }

    public record IdeaInspection(boolean mechanicRequired, boolean mechanicVerified, String description) {}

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
                type.getDeclaredMethod(methodName, parameters);
                return true;
            } catch (NoSuchMethodException ignored) {
                // Check the next class in the hierarchy.
            } catch (SecurityException ignored) {
                return false;
            }
        }
        return false;
    }

    public record Inspection(boolean hasMechanics, List<String> features, String description) {}
}