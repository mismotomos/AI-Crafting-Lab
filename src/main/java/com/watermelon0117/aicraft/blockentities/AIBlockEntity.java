package com.watermelon0117.aicraft.blockentities;

import com.watermelon0117.aicraft.blocks.AIBlockHardness;
import com.watermelon0117.aicraft.blocks.AIBlockSound;
import com.watermelon0117.aicraft.blocks.AIBlockTool;
import com.watermelon0117.aicraft.blocks.PlantBounds;
import com.watermelon0117.aicraft.init.BlockEntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/** Stores the generated block identity and behavior selected when its item was placed. */
public class AIBlockEntity extends BlockEntity {
    public static final String DATA_KEY = "aicraft";
    public static final String TOOL_KEY = "tool";
    public static final String HARDNESS_KEY = "hardness";
    public static final String SOUND_KEY = "sound";
    public static final String FLAMMABLE_KEY = "flammable";
    public static final String SOUND_OF_KEY = "sound_of";
    public static final String PLANT_BOUNDS_KEY = "plant_bounds";
    public static final ModelProperty<String> ID_PROPERTY = new ModelProperty<>();
    public static final ModelProperty<Integer> PICTURE_TOP_PROPERTY = new ModelProperty<>();
    public static final ModelProperty<Integer> PICTURE_SIDE_PROPERTY = new ModelProperty<>();

    private CompoundTag aicraft = new CompoundTag();
    private AIBlockTool tool = AIBlockTool.PICKAXE;
    private AIBlockHardness hardness = AIBlockHardness.NORMAL;
    private AIBlockSound sound = AIBlockSound.STONE;
    private boolean flammable;
    @Nullable private SoundType soundOf;
    @Nullable private VoxelShape outline;
    @Nullable private VoxelShape outlineAtTop;
    private int pictureTop;
    private int pictureSide = PlantBounds.SIDE_16;

    public AIBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityInit.AI_BLOCK_BE.get(), pos, state);
    }

    @Nullable
    public String getTextureId() {
        return aicraft.contains("id", Tag.TAG_STRING) ? aicraft.getString("id") : null;
    }

    public AIBlockTool tool() { return tool; }
    public AIBlockHardness hardness() { return hardness; }
    public AIBlockSound sound() { return sound; }
    public boolean flammable() { return flammable; }
    public SoundType soundType() { return soundOf != null ? soundOf : sound.soundType(); }
    @Nullable public VoxelShape outline(boolean atTop) { return atTop ? outlineAtTop : outline; }
    public CompoundTag getAicraftTag() { return aicraft.copy(); }

    public void setAicraftTag(CompoundTag tag) {
        readAicraftTag(tag);
        setChanged();
        requestModelDataUpdate();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private void readAicraftTag(CompoundTag tag) {
        aicraft = tag == null ? new CompoundTag() : tag.copy();
        tool = AIBlockTool.byName(aicraft.getString(TOOL_KEY));
        hardness = AIBlockHardness.byName(aicraft.getString(HARDNESS_KEY));
        sound = AIBlockSound.byName(aicraft.getString(SOUND_KEY));
        flammable = aicraft.getBoolean(FLAMMABLE_KEY);
        soundOf = soundOfBlock(aicraft.getString(SOUND_OF_KEY));
        PlantBounds bounds = PlantBounds.fromTag(aicraft.getIntArray(PLANT_BOUNDS_KEY));
        outline = outlineOf(bounds);
        outlineAtTop = bounds == null ? null : outlineOf(bounds.atTop());
        pictureTop = bounds == null ? 0 : bounds.top();
        pictureSide = bounds == null ? PlantBounds.SIDE_16 : bounds.side();
    }

    @Nullable
    private static VoxelShape outlineOf(@Nullable PlantBounds bounds) {
        if (bounds == null) return null;
        int[] box = bounds.box();
        return Block.box(box[0], box[1], box[2], box[3], box[4], box[5]);
    }

    @Nullable
    private static SoundType soundOfBlock(String id) {
        ResourceLocation key = id == null || id.isBlank() ? null : ResourceLocation.tryParse(id);
        Block block = key == null ? null : BuiltInRegistries.BLOCK.getOptional(key).orElse(null);
        return block == null || block == Blocks.AIR ? null : block.defaultBlockState().getSoundType();
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        readAicraftTag(tag.getCompound(DATA_KEY));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!aicraft.isEmpty()) tag.put(DATA_KEY, aicraft.copy());
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        super.handleUpdateTag(tag, registries);
        readAicraftTag(tag.getCompound(DATA_KEY));
        requestModelDataUpdate();
    }

    @Override
    public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet,
                             HolderLookup.Provider registries) {
        String before = getTextureId();
        super.onDataPacket(connection, packet, registries);
        requestModelDataUpdate();
        if (level != null && !Objects.equals(before, getTextureId())) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public @NotNull ModelData getModelData() {
        String id = getTextureId();
        if (id == null) return ModelData.EMPTY;
        return ModelData.builder()
                .with(ID_PROPERTY, id)
                .with(PICTURE_TOP_PROPERTY, pictureTop)
                .with(PICTURE_SIDE_PROPERTY, pictureSide)
                .build();
    }
}
