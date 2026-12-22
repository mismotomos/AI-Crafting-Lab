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
 * Conservative runtime check for real item behavior. AI text is not accepted
 * as proof: a required mechanic must be backed by an actual BlockItem,
 * Minecraft data component, or an overridden behavior method.
 */
public final class ItemMechanicValidator {
    private ItemMechanicValidator() {}

    public static Inspection inspect(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return new Inspection(false, List.of(), "Empty result");

        List<String> features = new ArrayList<>();
        Item item = stack.getItem();

        if (item instanceof BlockItem) features.add("Can be placed as a block");

        if (hasComponent(stack, "FOOD") || hasComponent(stack, "CONSUMABLE")) {
            features.add("Has real food/consumption data");
        }
        if (hasComponent(stack, "TOOL")) features.add("Has Minecraft tool rules");
        if (hasComponent(stack, "EQUIPPABLE")) features.add("Has equipment/slot behavior");
        if (hasComponent(stack, "BLOCKS_ATTACKS")) features.add("Has the Minecraft block/guard component");
        if (hasComponent(stack, "CHARGED_PROJECTILES")) features.add("Contains charged projectile data");
        if (hasComponent(stack, "CONTAINER") || hasComponent(stack, "BUNDLE_CONTENTS")) {
            features.add("Stores item contents");
        }
        if (hasComponent(stack, "ENCHANTMENTS") || hasComponent(stack, "STORED_ENCHANTMENTS")) {
            features.add("Has enchantment data");
        }
        if (stack.getMaxDamage() > 0) features.add("Has durability");

        if (MainItem.isMainItem(stack)) {
            CompoundTag data = MainItem.getAICraftData(stack);
            if (data.getBoolean("isPickaxe")) features.add("Can mine pickaxe-tagged blocks");
            if (data.getBoolean("isAxe")) features.add("Can use axe block transformations");
            if (data.getBoolean("isShovel")) features.add("Can use shovel block transformations");
            if (data.getBoolean("isHoe")) features.add("Can till hoe-compatible blocks");
            if (data.getBoolean("isFood") || data.getBoolean("isDrink")) features.add("Has the generated food/drink behavior");
        }

        // Do not trust the generic MainItem class alone: its interactions are
        // conditional on metadata flags. Other mod classes are inspected for
        // real overrides of functional Item hooks.
        if (!(item instanceof MainItem)) {
            if (overrides(item.getClass(), "useOn", net.minecraft.world.item.context.UseOnContext.class)) {
                features.add("Has a custom block-use interaction");
            }
            if (overrides(item.getClass(), "use", net.minecraft.world.level.Level.class,
                    net.minecraft.world.entity.player.Player.class, net.minecraft.world.InteractionHand.class)) {
                features.add("Has a custom use interaction");
            }
            if (overrides(item.getClass(), "finishUsingItem", ItemStack.class,
                    net.minecraft.world.level.Level.class, net.minecraft.world.entity.LivingEntity.class)) {
                features.add("Has a custom use-finish interaction");
            }
            if (overrides(item.getClass(), "inventoryTick", ItemStack.class,
                    net.minecraft.world.level.Level.class, net.minecraft.world.entity.Entity.class,
                    int.class, boolean.class)) {
                features.add("Has custom inventory-tick behavior");
            }
            if (overrides(item.getClass(), "mineBlock", ItemStack.class,
                    net.minecraft.world.level.Level.class, net.minecraft.world.level.block.state.BlockState.class,
                    net.minecraft.core.BlockPos.class, net.minecraft.world.entity.LivingEntity.class)) {
                features.add("Has custom block-mining behavior");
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
                Method method = type.getDeclaredMethod(methodName, parameters);
                return method.getDeclaringClass() != Item.class;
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
