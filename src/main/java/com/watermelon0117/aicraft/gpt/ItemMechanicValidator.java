package com.watermelon0117.aicraft.gpt;

import com.watermelon0117.aicraft.items.MainItem;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.nbt.CompoundTag;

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

        if (hasComponent(stack, "FOOD") || hasComponent(stack, "CONSUMABLE")) {
            features.add("Has real food/consumption behavior");
        }
        if (hasComponent(stack, "TOOL")) features.add("Has Minecraft tool rules");
        if (hasComponent(stack, "EQUIPPABLE")) features.add("Can be equipped");
        if (hasComponent(stack, "BLOCKS_ATTACKS")) features.add("Has a real blocking/guard component");
        if (hasComponent(stack, "ATTRIBUTE_MODIFIERS")) features.add("Has gameplay attribute modifiers");
        if (hasComponent(stack, "CHARGED_PROJECTILES")) features.add("Has charged-projectile data");
        if (hasComponent(stack, "CONTAINER") || hasComponent(stack, "BUNDLE_CONTENTS")) {
            features.add("Stores item contents");
        }

        if (MainItem.isMainItem(stack)) {
            CompoundTag data = MainItem.getAICraftData(stack);
            if (data.getBoolean("isPickaxe")) features.add("Can mine pickaxe-tagged blocks");
            if (data.getBoolean("isAxe")) features.add("Can use axe block transformations");
            if (data.getBoolean("isShovel")) features.add("Can use shovel block transformations");
            if (data.getBoolean("isHoe")) features.add("Can till hoe-compatible blocks");
            if (data.getBoolean("isMelee")) features.add("Has melee attack behavior");
            if (data.getBoolean("isFood") || data.getBoolean("isDrink")) {
                features.add("Can be consumed as generated food/drink");
            }
        }

        if (!(item instanceof MainItem)) {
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
            if (overrides(type, "hurtEnemy", ItemStack.class,
                    net.minecraft.world.entity.LivingEntity.class, net.minecraft.world.entity.LivingEntity.class)) {
                features.add("Has custom attack behavior");
            }
            if (overrides(type, "getDefaultAttributeModifiers", ItemStack.class)) {
                features.add("Defines item-specific combat/equipment attributes");
            }
            if (overrides(type, "releaseUsing", ItemStack.class,
                    net.minecraft.world.level.Level.class, net.minecraft.world.entity.LivingEntity.class, int.class)) {
                features.add("Has a release/use-charge interaction");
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