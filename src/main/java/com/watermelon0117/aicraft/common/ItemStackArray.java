package com.watermelon0117.aicraft.common;

import com.watermelon0117.aicraft.items.MainItem;
import com.watermelon0117.aicraft.menu.AICraftingTableMenu;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.Arrays;
import java.util.Locale;

public class ItemStackArray {
    public ItemStack[] items = new ItemStack[9];

    public ItemStackArray() {
        for (int i = 0; i < 9; i++) items[i] = ItemStack.EMPTY;
    }

    public ItemStackArray(AICraftingTableMenu menu) {
        for (int i = 0; i < 9; i++) items[i] = menu.slots.get(i + 1).getItem().copy();
    }

    public ItemStackArray(ItemStack[] items) {
        if (items == null || items.length != 9) throw new IllegalArgumentException("A crafting grid must contain 9 slots");
        for (int i = 0; i < items.length; i++) this.items[i] = items[i] == null ? ItemStack.EMPTY : items[i].copy();
    }

    public static ItemStackArray deepCopy(ItemStackArray other) {
        ItemStackArray copy = new ItemStackArray();
        for (int i = 0; i < 9; i++) copy.items[i] = other.items[i].copy();
        return copy;
    }

    public String[] getDisplayNames() {
        String[] list = new String[9];
        for (int i = 0; i < 9; i++) {
            ItemStack stack = items[i];
            if (stack.isEmpty()) {
                list[i] = "empty";
            } else if (MainItem.isMainItem(stack)) {
                list[i] = MainItem.getID(stack);
            } else {
                list[i] = toTitleCase(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath());
            }
        }
        return list;
    }

    /**
     * Full, image-independent crafting data sent to the local AI provider.
     * Item components and custom data are included so charge, durability,
     * enchantments, dye/color data, and mod-specific state are visible.
     */
    public String[] getDetailedDescriptions() {
        String[] descriptions = new String[9];
        for (int i = 0; i < 9; i++) {
            ItemStack stack = items[i];
            if (stack.isEmpty()) {
                descriptions[i] = "Slot " + i + ": EMPTY";
                continue;
            }

            String registryId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            StringBuilder details = new StringBuilder(512);
            details.append("Slot ").append(i)
                    .append(": id=").append(registryId)
                    .append("; name=").append(stack.getHoverName().getString())
                    .append("; class=").append(stack.getItem().getClass().getName())
                    .append("; count=").append(stack.getCount());

            if (stack.getMaxDamage() > 0) {
                details.append("; durability=")
                        .append(Math.max(0, stack.getMaxDamage() - stack.getDamageValue()))
                        .append('/').append(stack.getMaxDamage())
                        .append("; damage=").append(stack.getDamageValue());
            }

            details.append("; components=").append(stack.getComponents());
            String customData = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().toString();
            if (!customData.isBlank() && !customData.equals("{}")) {
                details.append("; custom_nbt=").append(customData);
            }

            String value = details.toString();
            descriptions[i] = value.length() > 1800 ? value.substring(0, 1800) + "…[truncated]" : value;
        }
        return descriptions;
    }

    public static String toTitleCase(String input) {
        StringBuilder result = new StringBuilder();
        boolean capitalizeNext = true;
        for (char c : input.toCharArray()) {
            if (c == '_') {
                result.append(' ');
                capitalizeNext = true;
            } else {
                result.append(capitalizeNext ? Character.toUpperCase(c) : c);
                capitalizeNext = false;
            }
        }
        return result.toString();
    }

    public boolean isEmpty() {
        for (ItemStack item : items) if (!item.isEmpty()) return false;
        return true;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof ItemStackArray recipe)) return false;
        for (int i = 0; i < 9; i++) {
            if (!ItemStack.matches(items[i], recipe.items[i])) return false;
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
        return "Recipe{" + "items=" + Arrays.toString(getDisplayNames()) + '}';
    }
}
