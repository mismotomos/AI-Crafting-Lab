package com.mismotomos.aicraft.runtime;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Minimal independent registration seam for Q-05.
 *
 * The per-stack Stage 1 output is a first-party Item. The optional persistence
 * acceptance fixture runs on the GAME bus only when the explicit JVM property
 * is enabled, so ordinary play is unaffected.
 */
@EventBusSubscriber(modid = "aicraft")
public final class Stage1UtilityRuntimeBootstrap {
    private static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(BuiltInRegistries.ITEM, "aicraft");

    public static final DeferredHolder<Item, Stage1UtilityOutputItem> UTILITY_OUTPUT =
            ITEMS.register("stage1_utility_output", Stage1UtilityOutputItem::new);

    private Stage1UtilityRuntimeBootstrap() {
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        Stage1UtilityAttributeAcceptance.run(event.getServer().overworld());
        Stage1EnergyTransferAcceptance.run(event.getServer().overworld());
        Stage1TextureResolutionAcceptance.run(event.getServer().overworld());
        Stage1ElytraTransferAcceptance.run(event.getServer().overworld());
    }
}
