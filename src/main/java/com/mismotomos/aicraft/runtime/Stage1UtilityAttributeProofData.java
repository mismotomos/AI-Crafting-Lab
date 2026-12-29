package com.mismotomos.aicraft.runtime;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Disposable CREATE/second-process-VERIFY evidence for both the independent
 * Q-05 output carrier and the ordinary AI Crafting Table result output path.
 */
public final class Stage1UtilityAttributeProofData extends SavedData {
    private static final String DATA_NAME = "aicraft_stage1_utility_attribute_proof";
    private static final Factory<Stage1UtilityAttributeProofData> FACTORY = new Factory<>(
            Stage1UtilityAttributeProofData::new,
            Stage1UtilityAttributeProofData::load,
            DataFixTypes.SAVED_DATA_COMMAND_STORAGE
    );

    private String phase = "EMPTY";
    private ItemStack output = ItemStack.EMPTY;
    private ItemStack normalOutput = ItemStack.EMPTY;

    private Stage1UtilityAttributeProofData() {
    }

    public static Stage1UtilityAttributeProofData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    public String phase() {
        return phase;
    }

    public ItemStack output() {
        return output.copy();
    }

    public ItemStack normalOutput() {
        return normalOutput.copy();
    }

    public void created(ItemStack independentValue, ItemStack normalValue) {
        if (independentValue == null || independentValue.isEmpty()
                || normalValue == null || normalValue.isEmpty()) {
            throw new IllegalArgumentException("Cannot persist an incomplete Stage 1 proof output pair.");
        }
        output = independentValue.copy();
        normalOutput = normalValue.copy();
        phase = "CREATED";
        setDirty();
    }

    public void verified() {
        if (!"CREATED".equals(phase) || output.isEmpty() || normalOutput.isEmpty()) {
            throw new IllegalStateException("Only a complete persisted CREATE fixture can advance to VERIFIED.");
        }
        phase = "VERIFIED";
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("schemaVersion", 2);
        tag.putString("phase", phase);
        if (!output.isEmpty()) {
            tag.put("output", output.save(registries));
        }
        if (!normalOutput.isEmpty()) {
            tag.put("normalOutput", normalOutput.save(registries));
        }
        return tag;
    }

    private static Stage1UtilityAttributeProofData load(
            CompoundTag tag, HolderLookup.Provider registries) {
        Stage1UtilityAttributeProofData data = new Stage1UtilityAttributeProofData();
        if (tag.getInt("schemaVersion") != 2) {
            data.phase = "UNKNOWN";
            return data;
        }
        data.phase = tag.getString("phase");
        data.output = tag.contains("output", net.minecraft.nbt.Tag.TAG_COMPOUND)
                ? ItemStack.parseOptional(registries, tag.getCompound("output"))
                : ItemStack.EMPTY;
        data.normalOutput = tag.contains("normalOutput", net.minecraft.nbt.Tag.TAG_COMPOUND)
                ? ItemStack.parseOptional(registries, tag.getCompound("normalOutput"))
                : ItemStack.EMPTY;
        return data;
    }
}
