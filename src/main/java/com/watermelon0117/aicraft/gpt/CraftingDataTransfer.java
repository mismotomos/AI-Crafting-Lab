package com.watermelon0117.aicraft.gpt;

import com.watermelon0117.aicraft.common.ItemStackArray;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * Moves stack state only when the chosen result is the exact same registered
 * item implementation as an ingredient. That preserves charge, durability,
 * attributes and mod-owned components without copying foreign components
 * onto a different item class.
 */
public final class CraftingDataTransfer {
    private CraftingDataTransfer() {
    }

    public static ItemStack apply(ItemStackArray recipe, ItemStack generated) {
        if (generated == null || generated.isEmpty()) {
            return generated;
        }

        ItemStack base = findMatchingIngredient(recipe, generated.getItem());
        if (base.isEmpty()) {
            return generated;
        }

        ItemStack result = base.copyWithCount(1);
        if (generated.has(DataComponents.CUSTOM_NAME)) {
            result.set(DataComponents.CUSTOM_NAME, generated.get(DataComponents.CUSTOM_NAME));
        }
        copyAICraftingMarker(generated, result);

        ItemStack book = findEnchantedBook(recipe);
        if (!book.isEmpty() && isSupportedEnchantmentTarget(result)) {
            mergeBookEnchantments(result, book);
        }
        return result;
    }

    /**
     * Prefer the matching stack with the most energy. For all other data the
     * stack itself is copied unchanged, so the complete component map survives.
     */
    private static ItemStack findMatchingIngredient(ItemStackArray recipe, Item outputItem) {
        ItemStack best = ItemStack.EMPTY;
        int bestEnergy = -1;
        for (ItemStack stack : recipe.items) {
            if (stack == null || stack.isEmpty() || stack.getItem() != outputItem) {
                continue;
            }

            int energyAmount = 0;
            try {
                IEnergyStorage energy = stack.getCapability(Capabilities.EnergyStorage.ITEM);
                if (energy != null) {
                    energyAmount = energy.getEnergyStored();
                }
            } catch (Throwable ignored) {
            }

            if (best.isEmpty() || energyAmount > bestEnergy) {
                best = stack;
                bestEnergy = energyAmount;
            }
        }
        return best;
    }

    private static boolean isSupportedEnchantmentTarget(ItemStack stack) {
        Item item = stack.getItem();
        return item instanceof PickaxeItem
                || item instanceof ShovelItem
                || item instanceof HoeItem;
    }

    private static void copyAICraftingMarker(ItemStack generated, ItemStack result) {
        CompoundTag resultData = result.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag generatedData = generated.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (generatedData.contains("aicraft", Tag.TAG_COMPOUND)) {
            resultData.put("aicraft", generatedData.getCompound("aicraft").copy());
            result.set(DataComponents.CUSTOM_DATA, CustomData.of(resultData));
        }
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
        ItemEnchantments mergedBase = EnchantmentHelper.getEnchantmentsForCrafting(target);
        ItemEnchantments.Mutable merged = new ItemEnchantments.Mutable(mergedBase);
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
