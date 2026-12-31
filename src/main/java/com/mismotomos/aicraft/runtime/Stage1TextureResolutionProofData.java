package com.mismotomos.aicraft.runtime;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

/** Persistent CREATE/second-process-RELOAD proof for Visual Architect native texture sizes. */
public final class Stage1TextureResolutionProofData extends SavedData {
    private static final String DATA_NAME = "aicraft_stage1_texture_resolution_proof";
    private static final Factory<Stage1TextureResolutionProofData> FACTORY = new Factory<>(
            Stage1TextureResolutionProofData::new,
            Stage1TextureResolutionProofData::load,
            DataFixTypes.SAVED_DATA_COMMAND_STORAGE
    );

    private String phase = "EMPTY";
    private ItemStack output16 = ItemStack.EMPTY;
    private ItemStack output24 = ItemStack.EMPTY;
    private ItemStack output32 = ItemStack.EMPTY;

    private Stage1TextureResolutionProofData() {
    }

    public static Stage1TextureResolutionProofData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    public String phase() { return phase; }
    public ItemStack output16() { return output16.copy(); }
    public ItemStack output24() { return output24.copy(); }
    public ItemStack output32() { return output32.copy(); }

    public void created(ItemStack value16, ItemStack value24, ItemStack value32) {
        if (value16 == null || value16.isEmpty()
                || value24 == null || value24.isEmpty()
                || value32 == null || value32.isEmpty()) {
            throw new IllegalArgumentException("Visual Architect proof requires all three generated AICraft outputs.");
        }
        output16 = value16.copy();
        output24 = value24.copy();
        output32 = value32.copy();
        phase = "CREATED";
        setDirty();
    }

    public void verified() {
        if (!"CREATED".equals(phase)
                || output16.isEmpty() || output24.isEmpty() || output32.isEmpty()) {
            throw new IllegalStateException("Only a complete Visual Architect CREATE proof can become VERIFIED.");
        }
        phase = "VERIFIED";
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("schemaVersion", 1);
        tag.putString("phase", phase);
        if (!output16.isEmpty()) tag.put("output16", output16.save(registries));
        if (!output24.isEmpty()) tag.put("output24", output24.save(registries));
        if (!output32.isEmpty()) tag.put("output32", output32.save(registries));
        return tag;
    }

    private static Stage1TextureResolutionProofData load(
            CompoundTag tag, HolderLookup.Provider registries) {
        Stage1TextureResolutionProofData data = new Stage1TextureResolutionProofData();
        if (tag.getInt("schemaVersion") != 1) {
            data.phase = "UNKNOWN";
            return data;
        }
        data.phase = tag.getString("phase");
        data.output16 = tag.contains("output16", net.minecraft.nbt.Tag.TAG_COMPOUND)
                ? ItemStack.parseOptional(registries, tag.getCompound("output16")) : ItemStack.EMPTY;
        data.output24 = tag.contains("output24", net.minecraft.nbt.Tag.TAG_COMPOUND)
                ? ItemStack.parseOptional(registries, tag.getCompound("output24")) : ItemStack.EMPTY;
        data.output32 = tag.contains("output32", net.minecraft.nbt.Tag.TAG_COMPOUND)
                ? ItemStack.parseOptional(registries, tag.getCompound("output32")) : ItemStack.EMPTY;
        return data;
    }
}
