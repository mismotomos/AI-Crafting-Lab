package com.watermelon0117.aicraft.items;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.core.component.DataComponents;
import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * Per-stack EnergyStorage used by generated items. State is serialized inside
 * the generated stack's aicraft custom data, so it survives save/reload,
 * transfer and normal ItemStack copying.
 */
public final class GeneratedItemEnergyStorage implements IEnergyStorage {
    private final ItemStack stack;

    public GeneratedItemEnergyStorage(ItemStack stack) {
        this.stack = stack;
    }

    public static boolean hasEnergyState(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        CompoundTag tag = MainItem.getAICraftData(stack);
        return tag.getBoolean("energyCapability") && tag.getInt("energyCapacity") > 0;
    }

    @Override
    public int receiveEnergy(int maxReceive, boolean simulate) {
        if (maxReceive <= 0 || !canReceive()) return 0;
        int stored = getEnergyStored();
        int accepted = Math.min(maxReceive, getMaxEnergyStored() - stored);
        if (!simulate && accepted > 0) writeStoredEnergy(stored + accepted);
        return accepted;
    }

    @Override
    public int extractEnergy(int maxExtract, boolean simulate) {
        if (maxExtract <= 0 || !canExtract()) return 0;
        int stored = getEnergyStored();
        int extracted = Math.min(maxExtract, stored);
        if (!simulate && extracted > 0) writeStoredEnergy(stored - extracted);
        return extracted;
    }

    @Override
    public int getEnergyStored() {
        return Math.max(0, Math.min(getMaxEnergyStored(),
                MainItem.getAICraftData(stack).getInt("energyStored")));
    }

    @Override
    public int getMaxEnergyStored() {
        return Math.max(0, MainItem.getAICraftData(stack).getInt("energyCapacity"));
    }

    @Override
    public boolean canExtract() {
        return getMaxEnergyStored() > 0 && MainItem.getAICraftData(stack).getBoolean("energyCanExtract");
    }

    @Override
    public boolean canReceive() {
        return getMaxEnergyStored() > getEnergyStored()
                && MainItem.getAICraftData(stack).getBoolean("energyCanReceive");
    }

    private void writeStoredEnergy(int value) {
        CompoundTag root = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag aicraft = root.getCompound("aicraft").copy();
        aicraft.putInt("energyStored", Math.max(0, Math.min(getMaxEnergyStored(), value)));
        root.put("aicraft", aicraft);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
    }
}
