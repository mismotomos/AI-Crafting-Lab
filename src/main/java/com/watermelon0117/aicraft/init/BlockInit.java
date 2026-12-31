package com.watermelon0117.aicraft.init;

import com.watermelon0117.aicraft.AICraftingTable;
import com.watermelon0117.aicraft.blocks.AICraftingTableBlock;
import com.watermelon0117.aicraft.blocks.AIBlock;
import com.watermelon0117.aicraft.blocks.AIBlockShape;
import com.watermelon0117.aicraft.blocks.AICrossBlock;
import com.watermelon0117.aicraft.blocks.AIFenceBlock;
import com.watermelon0117.aicraft.blocks.AISlabBlock;
import com.watermelon0117.aicraft.blocks.AIStairBlock;
import com.watermelon0117.aicraft.blocks.AIWallBlock;
import com.watermelon0117.aicraft.blocks.AIPillarBlock;
import com.watermelon0117.aicraft.items.AIBlockItem;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class BlockInit {
    private static final ResourceLocation VANILLA_CRAFTING_TABLE_ID =
            ResourceLocation.withDefaultNamespace("crafting_table");

    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(BuiltInRegistries.BLOCK, AICraftingTable.MODID);
    public static final DeferredRegister<Item> BLOCK_ITEMS =
            DeferredRegister.create(BuiltInRegistries.ITEM, AICraftingTable.MODID);

    public static final DeferredHolder<Block, AICraftingTableBlock> AI_CRAFTING_TABLE =
            BLOCKS.register("ai_crafting_table", () -> new AICraftingTableBlock(
                    BlockBehaviour.Properties.of().strength(1f).explosionResistance(1f).sound(SoundType.WOOD)));
    public static final DeferredHolder<Item, BlockItem> AI_CRAFTING_TABLE_BLOCK_ITEM =
            BLOCK_ITEMS.register("ai_crafting_table", () -> new BlockItem(AI_CRAFTING_TABLE.get(), new Item.Properties()));

    public static final DeferredHolder<Block, AIBlock> AI_BLOCK = BLOCKS.register("ai_block", AIBlock::new);
    public static final DeferredHolder<Block, AISlabBlock> AI_SLAB = BLOCKS.register("ai_slab", AISlabBlock::new);
    public static final DeferredHolder<Block, AIStairBlock> AI_STAIRS = BLOCKS.register("ai_stairs", AIStairBlock::new);
    public static final DeferredHolder<Block, AIFenceBlock> AI_FENCE = BLOCKS.register("ai_fence", AIFenceBlock::new);
    public static final DeferredHolder<Block, AIWallBlock> AI_WALL = BLOCKS.register("ai_wall", AIWallBlock::new);
    public static final DeferredHolder<Block, AIPillarBlock> AI_PILLAR = BLOCKS.register("ai_pillar", AIPillarBlock::new);
    public static final DeferredHolder<Block, AICrossBlock> AI_CROSS = BLOCKS.register("ai_cross", AICrossBlock::new);

    public static final DeferredHolder<Item, AIBlockItem> AI_BLOCK_ITEM = registerBlockItem("ai_block", AI_BLOCK);
    public static final DeferredHolder<Item, AIBlockItem> AI_SLAB_ITEM = registerBlockItem("ai_slab", AI_SLAB);
    public static final DeferredHolder<Item, AIBlockItem> AI_STAIRS_ITEM = registerBlockItem("ai_stairs", AI_STAIRS);
    public static final DeferredHolder<Item, AIBlockItem> AI_FENCE_ITEM = registerBlockItem("ai_fence", AI_FENCE);
    public static final DeferredHolder<Item, AIBlockItem> AI_WALL_ITEM = registerBlockItem("ai_wall", AI_WALL);
    public static final DeferredHolder<Item, AIBlockItem> AI_PILLAR_ITEM = registerBlockItem("ai_pillar", AI_PILLAR);
    public static final DeferredHolder<Item, AIBlockItem> AI_CROSS_ITEM = registerBlockItem("ai_cross", AI_CROSS);

    // Keep the original public handles without replacing entries in the minecraft namespace.
    public static final Supplier<Block> MY_CRAFTING_TABLE =
            () -> BuiltInRegistries.BLOCK.get(VANILLA_CRAFTING_TABLE_ID);
    public static final Supplier<Item> MY_CRAFTING_TABLE_BLOCK_ITEM =
            () -> BuiltInRegistries.ITEM.get(VANILLA_CRAFTING_TABLE_ID);

    private static DeferredHolder<Item, AIBlockItem> registerBlockItem(
            String id, DeferredHolder<Block, ? extends Block> block) {
        return BLOCK_ITEMS.register(id, () -> new AIBlockItem(block.get(), new Item.Properties()));
    }

    public static AIBlockItem itemFor(AIBlockShape shape) {
        return switch (shape) {
            case CUBE -> AI_BLOCK_ITEM.get();
            case SLAB -> AI_SLAB_ITEM.get();
            case STAIRS -> AI_STAIRS_ITEM.get();
            case FENCE -> AI_FENCE_ITEM.get();
            case WALL -> AI_WALL_ITEM.get();
            case PILLAR -> AI_PILLAR_ITEM.get();
            case CROSS -> AI_CROSS_ITEM.get();
        };
    }
}
