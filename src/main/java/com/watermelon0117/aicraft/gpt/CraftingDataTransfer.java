package com.watermelon0117.aicraft.gpt;

import com.watermelon0117.aicraft.common.ItemStackArray;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.core.Holder;
import net.minecraft.world.item.enchantment.Enchantment;

/**
 * Moves state only when the chosen result is the exact same registered item
 * as the stateful ingredient. This preserves batteries, durability, custom
 * components, attributes, and any mod-owned data without copying foreign
 * component sets onto unrelated item classes.
 */
public final class CraftingDataTransfer {
    private CraftingDataTransfer() {
    }

    public static ItemStack apply(ItemStackArray recipe, ItemStack generated) {
        if (generated == null || generated.isEmpty()) {
            return generated;
        }

        ItemStack base = findStatefulTool(recipe);
        if (base.isEmpty() || base.getItem() != generated.getItem()) {
            return generated;
        }

        ItemStack result = base.copyWithCount(1);
        if (generated.has(DataComponents.CUSTOM_NAME)) {
            result.set(DataComponents.CUSTOM_NAME, generated.get(DataComponents.CUSTOM_NAME));
        }

        ItemStack book = findEnchantedBook(recipe);
        if (!book.isEmpty()) {
            mergeBookEnchantments(result, book);
        }
        return result;
    }

    private static ItemStack findStatefulTool(ItemStackArray recipe) {
        for (ItemStack stack : recipe.items) {
            if (stack == null || stack.isEmpty()) continue;
            if (stack.getItem() instanceof PickaxeItem
                    || stack.getItem() instanceof ShovelItem
                    || stack.getItem() instanceof HoeItem) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    private static ItemStack findEnchantedBook(ItemStackArray recipe) {
        for (ItemStack stack : recipe.items) {
            if (stack == null || stack.isEmpty()) continue;
            ItemEnchantments stored = stack.get(DataComponents.STORED_ENCHANTMENTS);
            if (stored != null && !stored.isEmpty()) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    private static void mergeBookEnchantments(ItemStack target, ItemStack book) {
        ItemEnchantments baseEnchantments = EnchantmentHelper.getEnchantmentsForCrafting(target);
        ItemEnchantments.Mutable merged = new ItemEnchantments.Mutable(baseEnchantments);

        ItemEnchantments storedEnchantments = book.get(DataComponents.STORED_ENCHANTMENTS);
        if (storedEnchantments == null || storedEnchantments.isEmpty()) {
            return;
        }
        for (Holder<Enchantment> enchantment : storedEnchantments.keySet()) {
            if (!target.supportsEnchantment(enchantment)) {
                continue;
            }
            int incomingLevel = storedEnchantments.getLevel(enchantment);
            int existingLevel = merged.getLevel(enchantment);
            merged.set(enchantment, Math.max(existingLevel, incomingLevel));
        }

        EnchantmentHelper.setEnchantments(target, merged.toImmutable());
    }
}
