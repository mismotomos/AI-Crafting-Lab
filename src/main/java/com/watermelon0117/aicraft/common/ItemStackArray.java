package com.watermelon0117.aicraft.common;

import com.watermelon0117.aicraft.gpt.GeneratedItemClassRegistry;
import com.watermelon0117.aicraft.items.MainItem;
import com.watermelon0117.aicraft.menu.AICraftingTableMenu;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

import java.util.Arrays;

public class ItemStackArray {
    public ItemStack[] items = new ItemStack[9];

    public ItemStackArray() {
        for (int i = 0; i < 9; i++) {
            items[i] = ItemStack.EMPTY;
        }
    }

    public ItemStackArray(AICraftingTableMenu menu) {
        for (int i = 0; i < 9; i++) {
            items[i] = menu.slots.get(i + 1).getItem().copy();
        }
    }

    public ItemStackArray(ItemStack[] items) {
        if (items == null || items.length != 9) {
            throw new IllegalArgumentException("A crafting grid must contain exactly 9 stacks");
        }
        for (int i = 0; i < items.length; i++) {
            this.items[i] = items[i] == null ? ItemStack.EMPTY : items[i].copy();
        }
    }

    public static ItemStackArray deepCopy(ItemStackArray other) {
        ItemStackArray copy = new ItemStackArray();
        for (int i = 0; i < 9; i++) {
            copy.items[i] = other.items[i].copy();
        }
        return copy;
    }

    public String[] getDisplayNames() {
        String[] list = new String[9];
        for (int i = 0; i < 9; i++) {
            if (items[i].isEmpty()) {
                list[i] = "empty";
            } else if (MainItem.isMainItem(items[i])) {
                list[i] = MainItem.getID(items[i]);
            } else {
                list[i] = toTitleCase(BuiltInRegistries.ITEM.getKey(items[i].getItem()).getPath());
            }
        }
        return list;
    }

    /**
     * Full server-side stack descriptions for AI reasoning. Unlike getDisplayNames(),
     * this includes registry IDs, implementation classes, count, durability and the
     * complete 1.21 data-component map (including modded battery/charge data,
     * enchantments, attributes and custom data). No item image is consulted.
     */
    public String[] getDetailedDescriptions() {
        String[] descriptions = new String[9];
        for (int i = 0; i < 9; i++) {
            descriptions[i] = GeneratedItemClassRegistry.describeStack(items[i], i);
        }
        return descriptions;
    }

    public boolean containsBookLikeItem() {
        for (ItemStack stack : items) {
            if (stack == null || stack.isEmpty()) {
                continue;
            }
            String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().toLowerCase(java.util.Locale.ROOT);
            String name = stack.getHoverName().getString().toLowerCase(java.util.Locale.ROOT);
            if (path.contains("book") || name.contains("book") || name.contains("книг")) {
                return true;
            }
        }
        return false;
    }


    public boolean hasBookModifierWithTarget() {
        boolean hasBook = false;
        boolean hasTarget = false;
        for (ItemStack stack : items) {
            if (stack == null || stack.isEmpty()) continue;
            String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath()
                    .toLowerCase(java.util.Locale.ROOT);
            String name = stack.getHoverName().getString().toLowerCase(java.util.Locale.ROOT);
            boolean book = path.contains("book") || name.contains("book") || name.contains("книг");
            hasBook |= book;
            hasTarget |= !book;
        }
        return hasBook && hasTarget;
    }

    public boolean isEmpty() {
        for (int i = 0; i < 9; i++) {
            if (!items[i].isEmpty()) {
                return false;
            }
        }
        return true;
    }

    public static String toTitleCase(String input) {
        StringBuilder result = new StringBuilder();
        boolean capitalizeNext = true;
        for (char c : input.toCharArray()) {
            if (c == '_') {
                result.append(' ');
                capitalizeNext = true;
            } else if (capitalizeNext) {
                result.append(Character.toUpperCase(c));
                capitalizeNext = false;
            } else {
                result.append(c);
            }
        }
        return result.toString();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ItemStackArray recipe = (ItemStackArray) o;
        for (int i = 0; i < 9; i++) {
            if (!ItemStack.matches(items[i], recipe.items[i])) {
                return false;
            }
        }
        return true;
    }

    @Override
    public int hashCode() {
        int result = 1;
        for (ItemStack item : items) {
            result = 31 * result + ItemStack.hashItemAndComponents(item);
            result = 31 * result + item.getCount();
        }
        return result;
    }

    @Override
    public String toString() {
        return "Recipe{" + "items=" + Arrays.toString(getDetailedDescriptions()) + '}';
    }
}