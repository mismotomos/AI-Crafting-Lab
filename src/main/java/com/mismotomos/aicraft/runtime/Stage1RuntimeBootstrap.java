package com.mismotomos.aicraft.runtime;

import com.mismotomos.aicraft.debug.DegCraftingCommand;
import com.watermelon0117.aicraft.AICraftingTable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Narrow runtime integration seam for the independent Stage 1 implementation.
 * The current mod entrypoint delegates only registration here; Stage 1 logic
 * remains in the first-party com.mismotomos.aicraft namespace.
 */
@EventBusSubscriber(modid = AICraftingTable.MODID)
public final class Stage1RuntimeBootstrap {
    private static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(BuiltInRegistries.ITEM, AICraftingTable.MODID);

    public static final DeferredHolder<Item, Stage1GeneratedItem> GENERATED_OUTPUT =
            ITEMS.register("stage1_generated_output", Stage1GeneratedItem::new);

    /** Neutral, behavior-free source template; never used as a crafting result. */
    public static final DeferredHolder<Item, Stage1GenericBaseItem> GENERIC_BASE_TEMPLATE =
            ITEMS.register("stage1_generic_base_template", Stage1GenericBaseItem::new);

    /** Independent per-stack output used by the clean-room transfer adapter. */
    public static final DeferredHolder<Item, Stage1UtilityOutputItem> UTILITY_OUTPUT =
            ITEMS.register("stage1_utility_output", Stage1UtilityOutputItem::new);

    private Stage1RuntimeBootstrap() {
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
    }

    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent event) {
        DegCraftingCommand.installVerifier(Stage1CraftingDesignService::verifySample);
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        Stage1UtilityAttributeAcceptance.run(event.getServer().overworld());
    }
}
