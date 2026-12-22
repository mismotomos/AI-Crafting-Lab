package com.watermelon0117.aicraft.common;

import com.mojang.serialization.Dynamic;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.world.item.ItemStack;

/**
 * Compatibility helpers for ItemStacks saved with the pre-1.20.5 NBT format.
 *
 * The original 2.0.0 mod used Minecraft's ITEM_STACK data fixer to upgrade
 * legacy stacks from data version 3465 (1.20.1) before deserializing them
 * with the 1.21.1 HolderLookup-aware APIs.
 */
public final class LegacyItemStackSerialization {
    private static final int MINECRAFT_1_20_1_DATA_VERSION = 3465;

    private LegacyItemStackSerialization() {
    }

    static boolean isLegacy(CompoundTag tag) {
        return tag != null && (tag.contains("Count", Tag.TAG_BYTE)
                || tag.contains("tag", Tag.TAG_COMPOUND));
    }

    static ItemStack parseOptional(HolderLookupProvider registries, CompoundTag tag) {
        return ItemStack.parseOptional(registries.provider(), upgrade(tag));
    }

    static CompoundTag upgrade(CompoundTag tag) {
        if (tag == null || !isLegacy(tag)) {
            return tag;
        }

        int currentDataVersion = SharedConstants.getCurrentVersion()
                .getDataVersion()
                .getVersion();
        Dynamic<?> upgraded = DataFixers.getDataFixer().update(
                References.ITEM_STACK,
                new Dynamic<>(NbtOps.INSTANCE, tag.copy()),
                MINECRAFT_1_20_1_DATA_VERSION,
                currentDataVersion
        );

        Object value = upgraded.getValue();
        if (!(value instanceof CompoundTag compoundTag)) {
            throw new IllegalStateException("Legacy ItemStack did not upgrade to a compound tag");
        }
        return compoundTag;
    }

    /**
     * Upgrades every legacy entry in a NeoForge ItemStackHandler payload.
     * The input is not modified when no legacy entries are present.
     */
    public static CompoundTag upgradeItemHandler(CompoundTag handlerTag) {
        if (handlerTag == null) {
            return new CompoundTag();
        }

        ListTag items = handlerTag.getList("Items", Tag.TAG_COMPOUND);
        if (items.isEmpty()) {
            return handlerTag;
        }

        boolean legacy = false;
        ListTag upgradedItems = new ListTag();
        for (int i = 0; i < items.size(); i++) {
            CompoundTag stackTag = items.getCompound(i);
            legacy |= isLegacy(stackTag);
            upgradedItems.add(upgrade(stackTag));
        }

        if (!legacy) {
            return handlerTag;
        }

        CompoundTag upgradedHandler = handlerTag.copy();
        upgradedHandler.put("Items", upgradedItems);
        return upgradedHandler;
    }

    public static boolean hasLegacyItemHandler(CompoundTag handlerTag) {
        if (handlerTag == null) {
            return false;
        }

        ListTag items = handlerTag.getList("Items", Tag.TAG_COMPOUND);
        for (int i = 0; i < items.size(); i++) {
            if (isLegacy(items.getCompound(i))) {
                return true;
            }
        }
        return false;
    }

    /**
     * Tiny wrapper which keeps the parse helper's registry dependency explicit
     * without exposing internal conversion details to callers.
     */
    static final class HolderLookupProvider {
        private final net.minecraft.core.HolderLookup.Provider provider;

        HolderLookupProvider(net.minecraft.core.HolderLookup.Provider provider) {
            this.provider = provider;
        }

        net.minecraft.core.HolderLookup.Provider provider() {
            return provider;
        }
    }
}
