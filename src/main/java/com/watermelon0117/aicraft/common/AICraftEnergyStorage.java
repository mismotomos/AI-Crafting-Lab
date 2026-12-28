package com.watermelon0117.aicraft.common;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

import java.util.Objects;

/**
 * Real per-ItemStack EnergyStorage for newly generated AICraft items.
 *
 * The storage is backed by the stack's saved AICraft CustomData, so it survives
 * copies, inventory moves, saves and reloads. It is intentionally opt-in:
 * ordinary generated items do not expose an energy capability.
 */
public final class AICraftEnergyStorage implements IEnergyStorage {
    private static final String DATA_KEY = "aicraft";
    private static final String ENABLED_KEY = "energyEnabled";
    private static final String CAPACITY_KEY = "energyCapacity";
    private static final String STORED_KEY = "energyStored";
    private static final String RECEIVE_KEY = "energyCanReceive";
    private static final String EXTRACT_KEY = "energyCanExtract";
    private static final String MAX_RECEIVE_KEY = "energyMaxReceive";
    private static final String MAX_EXTRACT_KEY = "energyMaxExtract";

    private final ItemStack stack;

    public AICraftEnergyStorage(ItemStack stack) {
        this.stack = Objects.requireNonNull(stack, "stack");
    }

    public static boolean isEnabled(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        CompoundTag data = readAicraftData(stack);
        return data.getBoolean(ENABLED_KEY) && data.getInt(CAPACITY_KEY) > 0;
    }

    /**
     * Configures the new AICraft output with the actual values read from the
     * source capability. The source ItemStack is never used as the output.
     */
    public static void configure(
            ItemStack stack, int capacity, int stored,
            boolean canReceive, boolean canExtract) {
        if (stack == null || stack.isEmpty()) {
            throw new IllegalArgumentException("Cannot configure EnergyStorage on an empty ItemStack.");
        }
        int safeCapacity = Math.max(0, capacity);
        int safeStored = Math.max(0, Math.min(safeCapacity, stored));
        updateAicraftData(stack, data -> {
            data.putBoolean(ENABLED_KEY, safeCapacity > 0);
            data.putInt(CAPACITY_KEY, safeCapacity);
            data.putInt(STORED_KEY, safeStored);
            data.putBoolean(RECEIVE_KEY, safeCapacity > 0 && canReceive);
            data.putBoolean(EXTRACT_KEY, safeCapacity > 0 && canExtract);
            data.putInt(MAX_RECEIVE_KEY, safeCapacity);
            data.putInt(MAX_EXTRACT_KEY, safeCapacity);
            data.putString("sourceEnergyState", safeCapacity > 0 ? "TRANSFERRED" : "MISSING");
            data.putBoolean("sourceEnergyOperationallyTransferred", safeCapacity > 0);
        });
    }

    public static void markUnknown(ItemStack stack, String reason) {
        if (stack == null || stack.isEmpty()) return;
        updateAicraftData(stack, data -> {
            data.putBoolean(ENABLED_KEY, false);
            data.putInt(CAPACITY_KEY, 0);
            data.putInt(STORED_KEY, 0);
            data.putString("sourceEnergyState", "UNKNOWN");
            data.putBoolean("sourceEnergyOperationallyTransferred", false);
            data.putString("sourceEnergyReason", reason == null ? "Capability could not be inspected." : reason);
        });
    }

    public static void markMissing(ItemStack stack, String reason) {
        if (stack == null || stack.isEmpty()) return;
        updateAicraftData(stack, data -> {
            data.putBoolean(ENABLED_KEY, false);
            data.putInt(CAPACITY_KEY, 0);
            data.putInt(STORED_KEY, 0);
            data.putString("sourceEnergyState", "MISSING");
            data.putBoolean("sourceEnergyOperationallyTransferred", false);
            data.putString("sourceEnergyReason", reason == null ? "No source capability was found." : reason);
        });
    }

    public static boolean selfTest() {
        // Every native AICraft item output family must expose the same real,
        // per-stack EnergyStorage contract. In particular, armor and Elytra
        // must not retain energy metadata without a live capability.
        net.minecraft.world.item.Item[] outputTypes = {
                com.watermelon0117.aicraft.init.ItemInit.MAIN_ITEM.get(),
                com.watermelon0117.aicraft.init.ItemInit.MAIN_FOOD_ITEM.get(),
                com.watermelon0117.aicraft.init.ItemInit.MAIN_BRUSH_ITEM.get(),
                com.watermelon0117.aicraft.init.ItemInit.MAIN_ELYTRA.get(),
                com.watermelon0117.aicraft.init.ItemInit.MAIN_HELMET.get(),
                com.watermelon0117.aicraft.init.ItemInit.MAIN_CHESTPLATE.get(),
                com.watermelon0117.aicraft.init.ItemInit.MAIN_LEGGINGS.get(),
                com.watermelon0117.aicraft.init.ItemInit.MAIN_BOOTS.get()
        };
        for (net.minecraft.world.item.Item outputType : outputTypes) {
            if (!selfTestOutputType(outputType)) return false;
        }
        return true;
    }

    private static boolean selfTestOutputType(net.minecraft.world.item.Item outputType) {
        ItemStack stack = new ItemStack(outputType);
        configure(stack, 1_000, 250, true, true);
        if (!isEnabled(stack)) return false;

        IEnergyStorage storage = stack.getCapability(Capabilities.EnergyStorage.ITEM);
        if (storage == null || storage.getEnergyStored() != 250 || storage.getMaxEnergyStored() != 1_000) {
            return false;
        }
        if (storage.receiveEnergy(100, true) != 100 || storage.getEnergyStored() != 250) return false;
        if (storage.receiveEnergy(100, false) != 100 || storage.getEnergyStored() != 350) return false;
        if (storage.extractEnergy(50, false) != 50 || storage.getEnergyStored() != 300) return false;

        ItemStack copy = stack.copy();
        IEnergyStorage copiedStorage = copy.getCapability(Capabilities.EnergyStorage.ITEM);
        return copiedStorage != null
                && copiedStorage.getEnergyStored() == 300
                && copiedStorage.getMaxEnergyStored() == 1_000
                && copiedStorage.canReceive()
                && copiedStorage.canExtract();
    }

    @Override
    public int receiveEnergy(int maxReceive, boolean simulate) {
        if (maxReceive <= 0 || !canReceive()) return 0;
        CompoundTag data = readAicraftData(stack);
        int capacity = Math.max(0, data.getInt(CAPACITY_KEY));
        int stored = clamp(data.getInt(STORED_KEY), 0, capacity);
        int transfer = Math.min(Math.min(maxReceive, Math.max(0, data.getInt(MAX_RECEIVE_KEY))), capacity - stored);
        if (transfer <= 0) return 0;
        if (!simulate) updateAicraftData(stack, tag -> tag.putInt(STORED_KEY, stored + transfer));
        return transfer;
    }

    @Override
    public int extractEnergy(int maxExtract, boolean simulate) {
        if (maxExtract <= 0 || !canExtract()) return 0;
        CompoundTag data = readAicraftData(stack);
        int capacity = Math.max(0, data.getInt(CAPACITY_KEY));
        int stored = clamp(data.getInt(STORED_KEY), 0, capacity);
        int transfer = Math.min(Math.min(maxExtract, Math.max(0, data.getInt(MAX_EXTRACT_KEY))), stored);
        if (transfer <= 0) return 0;
        if (!simulate) updateAicraftData(stack, tag -> tag.putInt(STORED_KEY, stored - transfer));
        return transfer;
    }

    @Override
    public int getEnergyStored() {
        CompoundTag data = readAicraftData(stack);
        return clamp(data.getInt(STORED_KEY), 0, Math.max(0, data.getInt(CAPACITY_KEY)));
    }

    @Override
    public int getMaxEnergyStored() {
        return Math.max(0, readAicraftData(stack).getInt(CAPACITY_KEY));
    }

    @Override
    public boolean canExtract() {
        CompoundTag data = readAicraftData(stack);
        return data.getBoolean(ENABLED_KEY) && data.getBoolean(EXTRACT_KEY);
    }

    @Override
    public boolean canReceive() {
        CompoundTag data = readAicraftData(stack);
        return data.getBoolean(ENABLED_KEY) && data.getBoolean(RECEIVE_KEY);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static CompoundTag readAicraftData(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return new CompoundTag();
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                .copyTag().getCompound(DATA_KEY);
    }

    private static void updateAicraftData(ItemStack stack, java.util.function.Consumer<CompoundTag> update) {
        CompoundTag root = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag aicraft = root.getCompound(DATA_KEY).copy();
        update.accept(aicraft);
        root.put(DATA_KEY, aicraft);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
    }
}
