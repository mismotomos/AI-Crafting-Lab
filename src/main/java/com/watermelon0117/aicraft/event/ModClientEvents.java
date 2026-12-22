package com.watermelon0117.aicraft.event;

import com.watermelon0117.aicraft.AICraftingTable;
import com.watermelon0117.aicraft.client.screen.AICraftingTableScreen;
import com.watermelon0117.aicraft.client.screen.MyCraftingScreen;
import com.watermelon0117.aicraft.init.*;
import com.watermelon0117.aicraft.items.MainItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

@EventBusSubscriber(modid = AICraftingTable.MODID, value = Dist.CLIENT)
public class ModClientEvents {
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        /*PROGRAM INSERT POINT*/
    }

    @SubscribeEvent
    public static void registerMenuScreens(RegisterMenuScreensEvent event) {
        event.register(MenuInit.MAIN_MENU.get(), AICraftingTableScreen::new);
        event.register(MenuInit.MY_CRAFTING_MENU.get(), MyCraftingScreen::new);
    }

    @SubscribeEvent
    public static void registerParticleProvidersEvent(RegisterParticleProvidersEvent event) {
        event.registerSpecial(ParticleInit.DYN_FOOD.get(), new DynFoodParticle.Provider());
    }

    @SubscribeEvent
    public static void appendGeneratedMechanics(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (!MainItem.isMainItem(stack)) {
            return;
        }

        var data = MainItem.getAICraftData(stack);
        String implementationId = data.getString("implementationId");
        if (!implementationId.isBlank()) {
            event.getToolTip().add(Component.translatable(
                    "tooltip.aicraft.implementation", implementationId).withStyle(ChatFormatting.DARK_GRAY));
        }

        event.getToolTip().add(Component.translatable("tooltip.aicraft.mechanics")
                .withStyle(ChatFormatting.GRAY));

        boolean found = false;
        if (stack.getItem() instanceof PickaxeItem || data.getBoolean("isPickaxe")) {
            event.getToolTip().add(Component.translatable("tooltip.aicraft.pickaxe").withStyle(ChatFormatting.GRAY));
            found = true;
        }
        if (stack.getItem() instanceof ShovelItem || data.getBoolean("isShovel")) {
            event.getToolTip().add(Component.translatable("tooltip.aicraft.shovel").withStyle(ChatFormatting.GRAY));
            found = true;
        }
        if (stack.getItem() instanceof HoeItem || data.getBoolean("isHoe")) {
            event.getToolTip().add(Component.translatable("tooltip.aicraft.hoe").withStyle(ChatFormatting.GRAY));
            found = true;
        }
        if (stack.getItem() instanceof ElytraItem) {
            event.getToolTip().add(Component.translatable("tooltip.aicraft.flight").withStyle(ChatFormatting.GRAY));
            found = true;
        }
        if (stack.getItem() instanceof BlockItem) {
            event.getToolTip().add(Component.translatable("tooltip.aicraft.placeable").withStyle(ChatFormatting.GRAY));
            found = true;
        }

        try {
            IEnergyStorage energy = stack.getCapability(Capabilities.EnergyStorage.ITEM);
            if (energy != null) {
                event.getToolTip().add(Component.translatable(
                        "tooltip.aicraft.energy", energy.getEnergyStored(), energy.getMaxEnergyStored())
                        .withStyle(ChatFormatting.GRAY));
                found = true;
            }
        } catch (Throwable ignored) {
        }

        ItemEnchantments enchantments = stack.get(DataComponents.ENCHANTMENTS);
        ItemEnchantments stored = stack.get(DataComponents.STORED_ENCHANTMENTS);
        if ((enchantments != null && !enchantments.isEmpty())
                || (stored != null && !stored.isEmpty())) {
            event.getToolTip().add(Component.translatable("tooltip.aicraft.enchantments")
                    .withStyle(ChatFormatting.GRAY));
            found = true;
        }

        if (!found) {
            event.getToolTip().add(Component.translatable("tooltip.aicraft.no_mechanics")
                    .withStyle(ChatFormatting.RED));
        }
    }
}
