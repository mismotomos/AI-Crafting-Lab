package com.mismotomos.aicraft.runtime;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

/** Persistent two-process proof for exact energy state on fresh AICraft results. */
public final class Stage1EnergyTransferProofData extends SavedData {
    private static final String DATA_NAME = "aicraft_stage1_energy_transfer_proof";
    private static final Factory<Stage1EnergyTransferProofData> FACTORY = new Factory<>(
            Stage1EnergyTransferProofData::new,
            Stage1EnergyTransferProofData::load,
            DataFixTypes.SAVED_DATA_COMMAND_STORAGE
    );

    private String phase = "EMPTY";
    private ItemStack chargedOutput = ItemStack.EMPTY;
    private ItemStack emptyOutput = ItemStack.EMPTY;
    private ItemStack noCapabilityOutput = ItemStack.EMPTY;

    private Stage1EnergyTransferProofData() {
    }

    public static Stage1EnergyTransferProofData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    public String phase() { return phase; }
    public ItemStack chargedOutput() { return chargedOutput.copy(); }
    public ItemStack emptyOutput() { return emptyOutput.copy(); }
    public ItemStack noCapabilityOutput() { return noCapabilityOutput.copy(); }

    public void created(ItemStack charged, ItemStack empty, ItemStack noCapability) {
        if (charged == null || charged.isEmpty()
                || empty == null || empty.isEmpty()
                || noCapability == null || noCapability.isEmpty()) {
            throw new IllegalArgumentException("Stage 1 energy proof requires all three fresh AICraft result stacks.");
        }
        chargedOutput = charged.copy();
        emptyOutput = empty.copy();
        noCapabilityOutput = noCapability.copy();
        phase = "CREATED";
        setDirty();
    }

    public void verified() {
        if (!"CREATED".equals(phase)
                || chargedOutput.isEmpty() || emptyOutput.isEmpty() || noCapabilityOutput.isEmpty()) {
            throw new IllegalStateException("Only a complete CREATE energy proof may become VERIFIED.");
        }
        phase = "VERIFIED";
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("schemaVersion", 1);
        tag.putString("phase", phase);
        if (!chargedOutput.isEmpty()) tag.put("chargedOutput", chargedOutput.save(registries));
        if (!emptyOutput.isEmpty()) tag.put("emptyOutput", emptyOutput.save(registries));
        if (!noCapabilityOutput.isEmpty()) tag.put("noCapabilityOutput", noCapabilityOutput.save(registries));
        return tag;
    }

    private static Stage1EnergyTransferProofData load(CompoundTag tag, HolderLookup.Provider registries) {
        Stage1EnergyTransferProofData data = new Stage1EnergyTransferProofData();
        if (tag.getInt("schemaVersion") != 1) {
            data.phase = "UNKNOWN";
            return data;
        }
        data.phase = tag.getString("phase");
        data.chargedOutput = tag.contains("chargedOutput", net.minecraft.nbt.Tag.TAG_COMPOUND)
                ? ItemStack.parseOptional(registries, tag.getCompound("chargedOutput")) : ItemStack.EMPTY;
        data.emptyOutput = tag.contains("emptyOutput", net.minecraft.nbt.Tag.TAG_COMPOUND)
                ? ItemStack.parseOptional(registries, tag.getCompound("emptyOutput")) : ItemStack.EMPTY;
        data.noCapabilityOutput = tag.contains("noCapabilityOutput", net.minecraft.nbt.Tag.TAG_COMPOUND)
                ? ItemStack.parseOptional(registries, tag.getCompound("noCapabilityOutput")) : ItemStack.EMPTY;
        return data;
    }
}
