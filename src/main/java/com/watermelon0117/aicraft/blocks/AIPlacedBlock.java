package com.watermelon0117.aicraft.blocks;

import com.watermelon0117.aicraft.blockentities.AIBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.extensions.IBlockExtension;
import org.jetbrains.annotations.Nullable;

/** Shared runtime behavior for each generated block shape. */
public interface AIPlacedBlock extends EntityBlock, IBlockExtension {
    EnumProperty<AIBlockLight> LIGHT = EnumProperty.create("light", AIBlockLight.class);
    EnumProperty<AIBlockTransparency> TRANSPARENCY =
            EnumProperty.create("transparency", AIBlockTransparency.class);

    static BlockBehaviour.Properties properties() {
        return BlockBehaviour.Properties.of()
                .strength(AIBlockHardness.NORMAL.hardness(), AIBlockHardness.NORMAL.blastResistance())
                .ignitedByLava()
                .lightLevel(state -> state.getValue(LIGHT).level())
                .isRedstoneConductor((state, level, pos) ->
                        !seeThrough(state) && state.isCollisionShapeFullBlock(level, pos))
                .isSuffocating((state, level, pos) ->
                        !seeThrough(state) && state.blocksMotion() && state.isCollisionShapeFullBlock(level, pos))
                .isViewBlocking((state, level, pos) ->
                        !seeThrough(state) && state.blocksMotion() && state.isCollisionShapeFullBlock(level, pos))
                .isValidSpawn((state, level, pos, type) ->
                        !seeThrough(state) && state.isFaceSturdy(level, pos, Direction.UP)
                                && state.getLightEmission(level, pos) < 14);
    }

    static BlockState withStateOfItem(BlockState state, BlockPlaceContext context) {
        CompoundTag data = context.getItemInHand()
                .getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                .copyTag().getCompound(AIBlockEntity.DATA_KEY);
        if (data.isEmpty()) return state;
        state = state.setValue(LIGHT,
                LIGHT.getValue(data.getString(LIGHT.getName())).orElse(AIBlockLight.NONE));
        return state.hasProperty(TRANSPARENCY)
                ? state.setValue(TRANSPARENCY,
                    AIBlockTransparency.byName(data.getString(TRANSPARENCY.getName())))
                : state;
    }

    static boolean seeThrough(BlockState state) {
        return state.hasProperty(TRANSPARENCY) && state.getValue(TRANSPARENCY).seeThrough();
    }

    static VoxelShape emptyIfSeeThrough(BlockState state, VoxelShape solid) {
        return seeThrough(state) ? Shapes.empty() : solid;
    }

    static boolean propagatesSkylightDown(BlockState state, boolean solid) {
        return seeThrough(state) && state.getFluidState().isEmpty() || solid;
    }

    static boolean hiddenAgainst(BlockState state, BlockState adjacent) {
        return seeThrough(state) && adjacent.isSolidRender(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
    }

    static float shadeBrightness(BlockState state, float solid) {
        return seeThrough(state) ? 1.0F : solid;
    }

    @Override
    default boolean hidesNeighborFace(BlockGetter level, BlockPos pos, BlockState state,
                                       BlockState neighborState, Direction direction) {
        if (!seeThrough(state) || !seeThrough(neighborState)) return false;
        BlockPos neighborPos = pos.relative(direction);
        String id = idAt(level, pos);
        if (id == null || !id.equals(idAt(level, neighborPos))) return false;
        VoxelShape neighborFace = Shapes.getFaceShape(
                neighborState.getShape(level, neighborPos), direction.getOpposite());
        return !neighborFace.isEmpty()
                && !Shapes.joinIsNotEmpty(neighborFace,
                Shapes.getFaceShape(state.getShape(level, pos), direction), BooleanOp.ONLY_FIRST);
    }

    @Nullable
    private static String idAt(BlockGetter level, BlockPos pos) {
        return level.getExistingBlockEntity(pos) instanceof AIBlockEntity entity
                ? entity.getTextureId() : null;
    }

    private static AIBlockTool toolAt(BlockGetter level, BlockPos pos) {
        return level.getExistingBlockEntity(pos) instanceof AIBlockEntity entity
                ? entity.tool() : AIBlockTool.PICKAXE;
    }

    private static AIBlockHardness hardnessAt(BlockGetter level, BlockPos pos) {
        return level.getExistingBlockEntity(pos) instanceof AIBlockEntity entity
                ? entity.hardness() : AIBlockHardness.NORMAL;
    }

    private static SoundType soundAt(BlockGetter level, BlockPos pos) {
        return level.getExistingBlockEntity(pos) instanceof AIBlockEntity entity
                ? entity.soundType() : AIBlockSound.STONE.soundType();
    }

    private static boolean burnsAt(BlockGetter level, BlockPos pos) {
        return level.getExistingBlockEntity(pos) instanceof AIBlockEntity entity
                && entity.flammable() && entity.hardness() != AIBlockHardness.UNBREAKABLE;
    }

    static float destroyProgress(Player player, BlockGetter level, BlockPos pos) {
        AIBlockHardness hardness = hardnessAt(level, pos);
        if (hardness == AIBlockHardness.UNBREAKABLE) return 0.0F;
        BlockState standIn = toolAt(level, pos).standIn();
        int divisor = player.hasCorrectToolForDrops(standIn, player.level(), pos) ? 30 : 100;
        return player.getDigSpeed(standIn, pos) / hardness.hardness() / divisor;
    }

    @Nullable
    @Override
    default BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AIBlockEntity(pos, state);
    }

    @Override
    default ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level,
                                        BlockPos pos, Player player) {
        ItemStack stack = IBlockExtension.super.getCloneItemStack(state, target, level, pos, player);
        if (level.getExistingBlockEntity(pos) instanceof AIBlockEntity entity) {
            CompoundTag data = entity.getAicraftTag();
            if (!data.isEmpty()) {
                CompoundTag root = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
                root.put(AIBlockEntity.DATA_KEY, data);
                stack.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
            }
        }
        return stack;
    }

    @Override
    default boolean canHarvestBlock(BlockState state, BlockGetter level, BlockPos pos, Player player) {
        return player.hasCorrectToolForDrops(toolAt(level, pos).standIn(), player.level(), pos);
    }

    @Override
    default SoundType getSoundType(BlockState state, LevelReader level, BlockPos pos, @Nullable Entity entity) {
        return soundAt(level, pos);
    }

    @Override
    default MapColor getMapColor(BlockState state, BlockGetter level, BlockPos pos, MapColor defaultColor) {
        return toolAt(level, pos).standIn().getMapColor(level, pos);
    }

    @Override
    default float getExplosionResistance(BlockState state, BlockGetter level, BlockPos pos, Explosion explosion) {
        return hardnessAt(level, pos).blastResistance();
    }

    @Override
    default boolean canEntityDestroy(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
        return hardnessAt(level, pos) != AIBlockHardness.UNBREAKABLE
                && IBlockExtension.super.canEntityDestroy(state, level, pos, entity);
    }

    @Override
    default int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return burnsAt(level, pos)
                ? Blocks.OAK_PLANKS.defaultBlockState().getFlammability(level, pos, direction) : 0;
    }

    @Override
    default int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return burnsAt(level, pos)
                ? Blocks.OAK_PLANKS.defaultBlockState().getFireSpreadSpeed(level, pos, direction) : 0;
    }
}
