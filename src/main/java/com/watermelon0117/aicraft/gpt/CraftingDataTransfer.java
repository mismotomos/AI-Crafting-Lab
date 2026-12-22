package com.watermelon0117.aicraft.gpt;

import com.watermelon0117.aicraft.common.ItemStackArray;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * Moves state only when the chosen result is the exact same registered item
 * as the stateful ingredient. Its original components remain intact, while
 * the AI-crafting marker is copied from the generated result so normal result
 * validation and persistence continue to work.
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
        copyAICraftingMarker(generated, result);

        ItemStack book = findEnchantedBook(recipe);
        if (!book.isEmpty()) {
            mergeBookEnchantments(result, book);
        }
        return result;
    }

    private static void copyAICraftingMarker(ItemStack generated, ItemStack result) {
        CompoundTag resultData = result.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag generatedData = generated.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (generatedData.contains("aicraft", Tag.TAG_COMPOUND)) {
            resultData.put("aicraft", generatedData.getCompound("aicraft").copy());
            result.set(DataComponents.CUSTOM_DATA, CustomData.of(resultData));
        }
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
