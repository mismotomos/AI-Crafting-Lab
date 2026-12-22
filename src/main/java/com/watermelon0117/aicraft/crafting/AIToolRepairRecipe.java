package com.watermelon0117.aicraft.crafting;

import com.mojang.datafixers.util.Pair;
import com.watermelon0117.aicraft.init.RecipeInit;
import com.watermelon0117.aicraft.items.MainItem;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Repairs two copies of the same generated, damageable AI item by combining
 * their remaining durability and adding the original 5% repair bonus.
 */
public class AIToolRepairRecipe extends CustomRecipe {
    public AIToolRepairRecipe(CraftingBookCategory category) {
        super(category);
    }

    private static Pair<ItemStack, ItemStack> getToolsToCombine(CraftingInput input) {
        ItemStack first = ItemStack.EMPTY;
        ItemStack second = ItemStack.EMPTY;

        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (first.isEmpty()) {
                first = stack;
            } else if (second.isEmpty()) {
                second = stack;
            } else {
                return null;
            }
        }

        if (!canCombine(first) || !canCombine(second)) {
            return null;
        }

        String firstId = MainItem.getID(first);
        return firstId != null && firstId.equals(MainItem.getID(second))
                ? Pair.of(first, second)
                : null;
    }

    private static boolean canCombine(ItemStack stack) {
        return MainItem.isMainItem(stack)
                && stack.getCount() == 1
                && stack.isDamageableItem();
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return getToolsToCombine(input) != null;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        Pair<ItemStack, ItemStack> pair = getToolsToCombine(input);
        if (pair == null) {
            return ItemStack.EMPTY;
        }

        ItemStack first = pair.getFirst();
        ItemStack second = pair.getSecond();
        int maxDamage = first.getMaxDamage();
        ItemStack result = first.copy();
        result.setDamageValue(calculateResultDamage(
                maxDamage, first.getDamageValue(), second.getDamageValue()));
        return result;
    }

    /**
     * Original repair rule: combine both remaining-durability values, then add
     * the 5% bonus. The result is capped at full durability.
     */
    public static int calculateResultDamage(int maxDamage, int firstDamage, int secondDamage) {
        if (maxDamage <= 0 || firstDamage < 0 || secondDamage < 0
                || firstDamage > maxDamage || secondDamage > maxDamage) {
            throw new IllegalArgumentException("Invalid tool durability values.");
        }
        int remainingDurability = (maxDamage - firstDamage)
                + (maxDamage - secondDamage)
                + maxDamage * 5 / 100;
        return Math.max(0, maxDamage - remainingDurability);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return RecipeInit.AI_TOOL_REPAIR.get();
    }
}
