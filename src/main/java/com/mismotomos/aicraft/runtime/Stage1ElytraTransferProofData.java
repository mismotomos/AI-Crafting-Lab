package com.mismotomos.aicraft.runtime;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

/** CREATE/second-process-RELOAD evidence for the native AICraft Elytra output. */
public final class Stage1ElytraTransferProofData extends SavedData {
    private static final String DATA_NAME = "aicraft_stage1_elytra_transfer_proof";
    private static final Factory<Stage1ElytraTransferProofData> FACTORY = new Factory<>(
            Stage1ElytraTransferProofData::new,
            Stage1ElytraTransferProofData::load,
            DataFixTypes.SAVED_DATA_COMMAND_STORAGE
    );

    private String phase = "EMPTY";
    private ItemStack output = ItemStack.EMPTY;

    private Stage1ElytraTransferProofData() {
    }

    public static Stage1ElytraTransferProofData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    public String phase() {
        return phase;
    }

    public ItemStack output() {
        return output.copy();
    }

    public void created(ItemStack value) {
        if (value == null || value.isEmpty()) {
            throw new IllegalArgumentException("Cannot persist an empty native Elytra output.");
        }
        output = value.copy();
        phase = "CREATED";
        setDirty();
    }

    public void verified() {
        if (!"CREATED".equals(phase) || output.isEmpty()) {
            throw new IllegalStateException("Only a persisted CREATE Elytra output can become VERIFIED.");
        }
        phase = "VERIFIED";
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("schemaVersion", 1);
        tag.putString("phase", phase);
        if (!output.isEmpty()) {
            tag.put("output", output.save(registries));
        }
        return tag;
    }

    private static Stage1ElytraTransferProofData load(
            CompoundTag tag, HolderLookup.Provider registries) {
        Stage1ElytraTransferProofData data = new Stage1ElytraTransferProofData();
        if (tag.getInt("schemaVersion") != 1) {
            data.phase = "UNKNOWN";
            return data;
        }
        data.phase = tag.getString("phase");
        data.output = tag.contains("output", net.minecraft.nbt.Tag.TAG_COMPOUND)
                ? ItemStack.parseOptional(registries, tag.getCompound("output"))
                : ItemStack.EMPTY;
        return data;
    }
}
