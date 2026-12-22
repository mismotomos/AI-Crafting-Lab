package com.watermelon0117.aicraft.common;

import com.watermelon0117.aicraft.items.MainItem;
import com.watermelon0117.aicraft.menu.AICraftingTableMenu;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.ItemEnchantments;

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
            try {
                details.append("; default_attributes=")
                        .append(stack.getItem().getDefaultAttributeModifiers(stack));
            } catch (RuntimeException error) {
                details.append("; default_attributes=<unavailable>");
            }
            if (stack.getItem() instanceof BlockItem blockItem) {
                Block block = blockItem.getBlock();
                details.append("; block_class=").append(block.getClass().getName())
                        .append("; block_properties=").append(block.defaultBlockState().getProperties());
            }
            try {
                IEnergyStorage energy = stack.getCapability(Capabilities.EnergyStorage.ITEM);
                if (energy != null) {
                    details.append("; energy_stored=").append(energy.getEnergyStored())
                            .append("; energy_capacity=").append(energy.getMaxEnergyStored())
                            .append("; energy_can_receive=").append(energy.canReceive())
                            .append("; energy_can_extract=").append(energy.canExtract());
                } else {
                    details.append("; energy_capability=none");
                }
            } catch (RuntimeException error) {
                details.append("; energy_capability=<unavailable>");
            }
            String customData = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().toString();
            if (!customData.isBlank() && !customData.equals("{}")) {
                details.append("; custom_nbt=").append(customData);
            }

            String value = details.toString();
            descriptions[i] = value.length() > 2600 ? value.substring(0, 2600) + "…[truncated]" : value;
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


    /**
     * True when a book is used as a modifier alongside another ingredient.
     * Book-only recipes are intentionally not classified as item modification.
     */
    /**
     * Enchanted-book modifier mode is enabled only by a real stored-enchantment
     * component. Ordinary and writable books are ingredients, not modifiers.
     */
    public boolean hasBookModifierWithTarget() {
        boolean hasEnchantedBook = false;
        boolean hasTarget = false;
        for (ItemStack stack : items) {
            if (stack == null || stack.isEmpty()) continue;

            String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath()
                    .toLowerCase(Locale.ROOT);
            String displayName = stack.getHoverName().getString().toLowerCase(Locale.ROOT);
            boolean bookLike = path.contains("book") || displayName.contains("book")
                    || displayName.contains("книг");
            ItemEnchantments stored = stack.getOrDefault(
                    DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);

            if (bookLike && !stored.isEmpty()) {
                hasEnchantedBook = true;
            } else if (!bookLike) {
                hasTarget = true;
            }
        }
        return hasEnchantedBook && hasTarget;
    }

    /** Returns a copy of the actual enchanted-book modifier, if present. */
    public ItemStack getEnchantedBookModifier() {
        for (ItemStack stack : items) {
            if (stack == null || stack.isEmpty()) continue;
            String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath()
                    .toLowerCase(Locale.ROOT);
            String displayName = stack.getHoverName().getString().toLowerCase(Locale.ROOT);
            boolean bookLike = path.contains("book") || displayName.contains("book")
                    || displayName.contains("книг");
            ItemEnchantments stored = stack.getOrDefault(
                    DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
            if (bookLike && !stored.isEmpty()) {
                return stack.copy();
            }
        }
        return ItemStack.EMPTY;
    }


    /**
     * Returns the original generated texture ID when a book is modifying
     * an existing generated item of the exact output implementation.
     */
    public String getTextureSourceIdForBookModifiedResult(net.minecraft.world.item.Item outputItem) {
        if (!hasBookModifierWithTarget()) return "";
        for (ItemStack stack : items) {
            if (stack == null || stack.isEmpty() || stack.getItem() != outputItem
                    || !MainItem.isMainItem(stack)) {
                continue;
            }
            String textureId = MainItem.getAICraftData(stack).getString("textureId");
            if (textureId == null || textureId.isBlank()) {
                textureId = MainItem.getID(stack);
            }
            return textureId == null ? "" : textureId;
        }
        return "";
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
