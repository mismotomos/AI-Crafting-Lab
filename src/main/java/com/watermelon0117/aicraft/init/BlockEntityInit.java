package com.watermelon0117.aicraft.init;

import com.watermelon0117.aicraft.AICraftingTable;
import com.watermelon0117.aicraft.blockentities.AIBlockEntity;
import com.watermelon0117.aicraft.blockentities.AICraftingTableBlockEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@EventBusSubscriber(modid = AICraftingTable.MODID)
public class BlockEntityInit {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, AICraftingTable.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AICraftingTableBlockEntity>> AI_CRAFTING_TABLE_BE =
            BLOCK_ENTITIES.register("ai_crafting_table", () -> BlockEntityType.Builder
                    .of(AICraftingTableBlockEntity::new, BlockInit.AI_CRAFTING_TABLE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AIBlockEntity>> AI_BLOCK_BE =
            BLOCK_ENTITIES.register("ai_block", () -> BlockEntityType.Builder.of(
                    AIBlockEntity::new,
                    BlockInit.AI_BLOCK.get(), BlockInit.AI_SLAB.get(), BlockInit.AI_STAIRS.get(),
                    BlockInit.AI_FENCE.get(), BlockInit.AI_WALL.get(),
                    BlockInit.AI_PILLAR.get(), BlockInit.AI_CROSS.get()
            ).build(null));

    @SubscribeEvent
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                AI_CRAFTING_TABLE_BE.get(),
                (blockEntity, side) -> blockEntity.getAutomationInventory()
        );
    }
}
