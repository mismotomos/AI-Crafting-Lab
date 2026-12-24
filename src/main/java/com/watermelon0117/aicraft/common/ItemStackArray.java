package com.watermelon0117.aicraft.common;

import com.watermelon0117.aicraft.items.MainItem;
import com.watermelon0117.aicraft.menu.AICraftingTableMenu;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.Arrays;
import java.util.Locale;

public class ItemStackArray {
    /**
     * Datapack tag used to identify a modpack's special/turquoise modifier
     * book by exact registered item identity. The tag is intentionally empty
     * by default: a book is never inferred from its texture or display name.
     */
    public static final TagKey<Item> SPECIAL_BOOK_MODIFIERS = TagKey.create(
            Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath("aicraft", "special_book_modifiers"));

    /**
     * Exact item tag for modded books that may receive an open/seal state.
     * Vanilla book identities are recognized directly; modded identities must
     * opt in by registry ID instead of matching a display name or texture.
     */
    public static final TagKey<Item> SPECIAL_BOOK_TARGETS = TagKey.create(
            Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath("aicraft", "special_book_targets"));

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
        if (other == null || other.items == null || other.items.length != 9) return copy;
        for (int i = 0; i < 9; i++) {
            ItemStack stack = other.items[i];
            copy.items[i] = stack == null ? ItemStack.EMPTY : stack.copy();
        }
        return copy;
    }

    public String[] getDisplayNames() {
        String[] list = new String[9];
        for (int i = 0; i < 9; i++) {
            ItemStack stack = items == null || i >= items.length ? ItemStack.EMPTY : items[i];
            if (stack == null || stack.isEmpty()) {
                list[i] = "empty";
            } else if (MainItem.isMainItem(stack)) {
                list[i] = MainItem.getID(stack);
            } else {
                ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
                list[i] = itemId == null ? "unknown item" : toTitleCase(itemId.getPath());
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
            ItemStack stack = items == null || i >= items.length ? ItemStack.EMPTY : items[i];
            if (stack == null || stack.isEmpty()) {
                descriptions[i] = "Slot " + i + ": EMPTY";
                continue;
            }

            ResourceLocation itemKey = BuiltInRegistries.ITEM.getKey(stack.getItem());
            String registryId = itemKey == null ? "unknown" : itemKey.toString();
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

            // Put decision-critical state before verbose arbitrary components so
            // the bounded prompt snapshot never truncates charge/attribute evidence.
            try {
                IEnergyStorage energy = stack.getCapability(Capabilities.EnergyStorage.ITEM);
                if (energy != null) {
                    int stored = Math.max(0, energy.getEnergyStored());
                    int capacity = Math.max(0, energy.getMaxEnergyStored());
                    details.append("; energy_state=").append(stored > 0 ? "CHARGED" : "EMPTY")
                            .append("; energy_stored=").append(stored)
                            .append("; energy_capacity=").append(capacity)
                            .append("; energy_can_receive=").append(energy.canReceive())
                            .append("; energy_can_extract=").append(energy.canExtract());
                } else {
                    details.append("; energy_state=NO_ENERGY_CAPABILITY");
                }
            } catch (RuntimeException error) {
                details.append("; energy_state=UNKNOWN")
                        .append("; energy_error=").append(error.getClass().getSimpleName());
            }
            // Standard NeoForge capabilities reveal portable inventories and fluid tanks
            // without needing the owning mod's implementation class.
            try {
                var itemHandler = stack.getCapability(Capabilities.ItemHandler.ITEM);
                if (itemHandler == null) {
                    details.append("; item_handler=NONE");
                } else {
                    details.append("; item_handler_slots=").append(itemHandler.getSlots());
                    for (int slot = 0; slot < Math.min(8, itemHandler.getSlots()); slot++) {
                        ItemStack stored = itemHandler.getStackInSlot(slot);
                        if (stored != null && !stored.isEmpty()) {
                            ResourceLocation storedId = BuiltInRegistries.ITEM.getKey(stored.getItem());
                            details.append("; stored_item[").append(slot).append("]=")
                                    .append(storedId).append("x").append(stored.getCount());
                        }
                    }
                }
            } catch (RuntimeException error) {
                details.append("; item_handler=UNKNOWN(")
                        .append(error.getClass().getSimpleName()).append(')');
            }
            try {
                var fluidHandler = stack.getCapability(Capabilities.FluidHandler.ITEM);
                if (fluidHandler == null) {
                    details.append("; fluid_handler=NONE");
                } else {
                    details.append("; fluid_tanks=").append(fluidHandler.getTanks());
                    for (int tank = 0; tank < Math.min(8, fluidHandler.getTanks()); tank++) {
                        var fluid = fluidHandler.getFluidInTank(tank);
                        if (fluid != null && !fluid.isEmpty()) {
                            details.append("; fluid[").append(tank).append("]=")
                                    .append(BuiltInRegistries.FLUID.getKey(fluid.getFluid()))
                                    .append(':').append(fluid.getAmount());
                        }
                    }
                }
            } catch (RuntimeException error) {
                details.append("; fluid_handler=UNKNOWN(")
                        .append(error.getClass().getSimpleName()).append(')');
            }
            try {
                details.append("; default_attributes=")
                        .append(stack.getItem().getDefaultAttributeModifiers(stack))
                        .append("; effective_attributes=").append(stack.getAttributeModifiers())
                        .append("; raw_attribute_component=")
                        .append(String.valueOf(stack.get(DataComponents.ATTRIBUTE_MODIFIERS)));
            } catch (RuntimeException error) {
                details.append("; effective_attributes=UNKNOWN(")
                        .append(error.getClass().getSimpleName()).append(')');
            }
            details.append("; active_enchantments=")
                    .append(stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY))
                    .append("; stored_enchantments=")
                    .append(stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY));
            String customData = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().toString();
            if (!customData.isBlank() && !customData.equals("{}")) {
                details.append("; custom_nbt=").append(customData);
            }
            if (stack.getItem() instanceof BlockItem blockItem) {
                Block block = blockItem.getBlock();
                details.append("; block_class=").append(block.getClass().getName())
                        .append("; block_properties=").append(block.defaultBlockState().getProperties());
            }
            details.append("; all_components=").append(stack.getComponents());

            String value = details.toString();
            descriptions[i] = value.length() > 8000 ? value.substring(0, 8000) + "…[verbose components truncated]" : value;
        }
        return descriptions;
    }

    /**
     * Bounded, decision-focused snapshot for language-model prompts.
     * Keeps exact registry identity and useful live state while avoiding
     * dumping every arbitrary component/NBT field into the model context.
     */
    public String[] getPromptDescriptions() {
        String[] descriptions = new String[9];
        for (int i = 0; i < 9; i++) {
            ItemStack stack = items[i];
            if (stack == null || stack.isEmpty()) {
                descriptions[i] = "Slot " + i + ": EMPTY";
                continue;
            }

            ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
            StringBuilder details = new StringBuilder(512);
            details.append("Slot ").append(i)
                    .append(": id=").append(itemId == null ? "unknown" : itemId)
                    .append("; name=").append(promptValue(stack.getHoverName().getString(), 100))
                    .append("; class=").append(promptValue(stack.getItem().getClass().getName(), 150))
                    .append("; count=").append(stack.getCount());

            if (stack.getMaxDamage() > 0) {
                details.append("; durability=")
                        .append(Math.max(0, stack.getMaxDamage() - stack.getDamageValue()))
                        .append('/').append(stack.getMaxDamage());
            }

            try {
                IEnergyStorage energy = stack.getCapability(Capabilities.EnergyStorage.ITEM);
                if (energy == null) {
                    details.append("; energy=NONE");
                } else {
                    details.append("; energy=").append(Math.max(0, energy.getEnergyStored()))
                            .append('/').append(Math.max(0, energy.getMaxEnergyStored()))
                            .append("; can_receive=").append(energy.canReceive())
                            .append("; can_extract=").append(energy.canExtract());
                }
            } catch (RuntimeException error) {
                details.append("; energy=UNKNOWN");
            }

            try {
                var itemHandler = stack.getCapability(Capabilities.ItemHandler.ITEM);
                if (itemHandler != null && itemHandler.getSlots() > 0) {
                    details.append("; inventory_slots=").append(itemHandler.getSlots());
                    for (int slot = 0; slot < Math.min(3, itemHandler.getSlots()); slot++) {
                        ItemStack stored = itemHandler.getStackInSlot(slot);
                        if (stored != null && !stored.isEmpty()) {
                            ResourceLocation storedId = BuiltInRegistries.ITEM.getKey(stored.getItem());
                            details.append("; stored[").append(slot).append("]=")
                                    .append(storedId).append('x').append(stored.getCount());
                        }
                    }
                }
            } catch (RuntimeException error) {
                details.append("; inventory=UNKNOWN");
            }

            try {
                var fluidHandler = stack.getCapability(Capabilities.FluidHandler.ITEM);
                if (fluidHandler != null && fluidHandler.getTanks() > 0) {
                    details.append("; fluid_tanks=").append(fluidHandler.getTanks());
                    for (int tank = 0; tank < Math.min(2, fluidHandler.getTanks()); tank++) {
                        var fluid = fluidHandler.getFluidInTank(tank);
                        if (fluid != null && !fluid.isEmpty()) {
                            details.append("; fluid[").append(tank).append("]=")
                                    .append(BuiltInRegistries.FLUID.getKey(fluid.getFluid()))
                                    .append(':').append(fluid.getAmount());
                        }
                    }
                }
            } catch (RuntimeException error) {
                details.append("; fluid=UNKNOWN");
            }

            try {
                String tags = stack.getTags()
                        .map(tag -> tag.location().toString())
                        .limit(6)
                        .collect(java.util.stream.Collectors.joining(","));
                details.append("; tags=").append(tags.isBlank() ? "none" : promptValue(tags, 160));
            } catch (RuntimeException error) {
                details.append("; tags=UNKNOWN");
            }

            details.append("; components=")
                    .append(promptValue(String.valueOf(stack.getComponents()), 260));
            details.append("; attributes=")
                    .append(promptValue(String.valueOf(stack.getAttributeModifiers()), 180));

            try {
                CompoundTag customData = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
                if (!customData.isEmpty()) {
                    details.append("; custom_data=").append(promptValue(customData.toString(), 220));
                }
            } catch (RuntimeException error) {
                details.append("; custom_data=UNKNOWN");
            }

            String value = details.toString();
            descriptions[i] = value.length() > 1500
                    ? value.substring(0, 1499) + "…" : value;
        }
        return descriptions;
    }

    private static String promptValue(String value, int maximumLength) {
        if (value == null) return "";
        String normalized = value.replace('\n', ' ').replace('\r', ' ').trim();
        return normalized.length() <= maximumLength
                ? normalized : normalized.substring(0, maximumLength) + "…";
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
     * Modifier mode is accepted only for exactly one real enchanted book and
     * exactly one non-book target. Ordinary and writable books cannot act as
     * targets or modifiers merely because their names contain "book".
     */
    public boolean hasBookModifierWithTarget() {
        return findBookModifierPair() != null;
    }

    public boolean hasSpecialBookModifierWithTarget() {
        BookModifierPair pair = findBookModifierPair();
        return pair != null && pair.special();
    }

    /** Returns a normal enchanted book only when it has real stored enchantments. */
    public ItemStack getEnchantedBookModifier() {
        BookModifierPair pair = findBookModifierPair();
        return pair != null && !pair.special() ? pair.modifier().copy() : ItemStack.EMPTY;
    }

    /** Returns a special book identified by the exact datapack item tag. */
    public ItemStack getSpecialBookModifier() {
        BookModifierPair pair = findBookModifierPair();
        return pair != null && pair.special() ? pair.modifier().copy() : ItemStack.EMPTY;
    }

    /** Returns the exact target whose implementation must be preserved. */
    public ItemStack getBookModifierTarget() {
        BookModifierPair pair = findBookModifierPair();
        return pair == null ? ItemStack.EMPTY : pair.target().copy();
    }

    private BookModifierPair findBookModifierPair() {
        ItemStack first = ItemStack.EMPTY;
        ItemStack second = ItemStack.EMPTY;
        int occupied = 0;

        for (ItemStack stack : items) {
            if (stack == null || stack.isEmpty()) continue;
            if (occupied == 0) first = stack;
            else if (occupied == 1) second = stack;
            else return null;
            occupied++;
        }
        if (occupied != 2) return null;

        boolean firstSpecial = first.is(SPECIAL_BOOK_MODIFIERS) || SpecialBookRegistry.isModifier(first);
        boolean secondSpecial = second.is(SPECIAL_BOOK_MODIFIERS) || SpecialBookRegistry.isModifier(second);

        // The exact special marker always wins over a book-like target,
        // including a target EnchantedBookItem that has stored enchantments.
        if (firstSpecial != secondSpecial) {
            return firstSpecial
                    ? new BookModifierPair(first, second, true)
                    : new BookModifierPair(second, first, true);
        }
        if (firstSpecial) return null; // Two registered marker books are ambiguous.

        boolean firstEnchanted = first.getItem() instanceof EnchantedBookItem
                && !first.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY).isEmpty();
        boolean secondEnchanted = second.getItem() instanceof EnchantedBookItem
                && !second.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY).isEmpty();

        if (firstEnchanted == secondEnchanted) return null;
        ItemStack modifier = firstEnchanted ? first : second;
        ItemStack target = firstEnchanted ? second : first;

        // A normal enchanted book transfers stored enchantments to a
        // non-book item; only the exact special marker may target another book.
        return !isBookLike(target)
                ? new BookModifierPair(modifier, target, false)
                : null;
    }

    public static boolean isBookLike(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        return stack.getItem() instanceof EnchantedBookItem
                || stack.is(Items.BOOK)
                || stack.is(Items.WRITABLE_BOOK)
                || stack.is(Items.WRITTEN_BOOK)
                || stack.is(Items.ENCHANTED_BOOK)
                || stack.is(SPECIAL_BOOK_TARGETS)
                || SpecialBookRegistry.isTarget(stack);
    }

    private record BookModifierPair(ItemStack modifier, ItemStack target, boolean special) {
    }

    /**
     * Returns the original generated texture ID when a book is modifying
     * an existing generated item of the exact output implementation.
     */
    public String getTextureSourceIdForBookModifiedResult(net.minecraft.world.item.Item outputItem) {
        if (!hasBookModifierWithTarget()) return "";
        for (ItemStack stack : items) {
            if (stack == null || stack.isEmpty() || stack.getItem() != outputItem
                    || !(stack.getItem() instanceof MainItem)) {
                continue;
            }
            CompoundTag itemData = MainItem.getAICraftData(stack);
            String textureId = itemData.getString("baseTextureId");
            if (textureId == null || textureId.isBlank()) {
                textureId = itemData.getString("textureId");
            }
            if (textureId == null || textureId.isBlank()) {
                textureId = MainItem.getID(stack);
            }
            if (textureId == null || !textureId.matches("[a-z0-9_]{1,64}")) {
                return "";
            }
            return FileUtil.getTextureFolder().toPath().resolve(textureId + ".png").toFile().isFile()
                    ? textureId : "";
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
