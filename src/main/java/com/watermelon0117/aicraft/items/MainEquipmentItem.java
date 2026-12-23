package com.watermelon0117.aicraft.items;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Equipable;

/**
 * Dynamic AICraft armor base. Four registry instances carry the correct
 * Minecraft equipment slot while remaining newly-generated MainItem stacks.
 */
public final class MainEquipmentItem extends MainItem implements Equipable {
    private final EquipmentSlot slot;

    public MainEquipmentItem(Properties properties, EquipmentSlot slot) {
        super(properties.durability(0));
        this.slot = slot;
    }

    @Override
    public EquipmentSlot getEquipmentSlot() {
        return slot;
    }
}
