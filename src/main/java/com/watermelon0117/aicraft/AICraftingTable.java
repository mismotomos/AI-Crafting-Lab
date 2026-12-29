package com.watermelon0117.aicraft;

import com.watermelon0117.aicraft.common.AICraftingTableCommonConfigs;
import com.watermelon0117.aicraft.common.AICraftEnergyStorage;
import com.watermelon0117.aicraft.common.MisspelledConfigKey;
import com.watermelon0117.aicraft.config.AICraftingTableServerConfigs;
import com.mismotomos.aicraft.runtime.Stage1RuntimeBootstrap;
import com.watermelon0117.aicraft.init.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;


@Mod(AICraftingTable.MODID)
public class AICraftingTable {
    public static final String MODID="aicraft";

    public AICraftingTable(IEventBus bus, ModContainer container){
        BlockInit.BLOCKS.register(bus);
        BlockInit.BLOCK_ITEMS.register(bus);
        ItemInit.ITEMS.register(bus);
        EntityInit.ENTITIES.register(bus);
        BlockEntityInit.BLOCK_ENTITIES.register(bus);
        RecipeInit.RECIPE_SERIALIZERS.register(bus);
        FluidInit.FLUID_TYPES.register(bus);
        FluidInit.FLUIDS.register(bus);
        MenuInit.MENU_TYPES.register(bus);
        ParticleInit.PARTICLE_TYPES.register(bus);
        ArgumentInit.ARGUMENTS.register(bus);
        CreativeModeTabInit.CREATIVE_MODE_TABS.register(bus);
        Stage1RuntimeBootstrap.register(bus);
        bus.addListener(AICraftingTable::registerCapabilities);
        // Preserve API keys written by old versions before NeoForge loads the spec
        // and discards unknown config entries.
        MisspelledConfigKey.fix(FMLPaths.CONFIGDIR.get());
        container.registerConfig(ModConfig.Type.COMMON, AICraftingTableCommonConfigs.SPEC);
        container.registerConfig(ModConfig.Type.SERVER, AICraftingTableServerConfigs.SPEC, "aicraft-server.toml");
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerItem(Capabilities.EnergyStorage.ITEM,
                (stack, context) -> AICraftEnergyStorage.isEnabled(stack)
                        ? new AICraftEnergyStorage(stack) : null,
                ItemInit.MAIN_ITEM.get(),
                ItemInit.MAIN_FOOD_ITEM.get(),
                ItemInit.MAIN_BRUSH_ITEM.get(),
                ItemInit.MAIN_ELYTRA.get(),
                ItemInit.MAIN_HELMET.get(),
                ItemInit.MAIN_CHESTPLATE.get(),
                ItemInit.MAIN_LEGGINGS.get(),
                ItemInit.MAIN_BOOTS.get());
    }
}
