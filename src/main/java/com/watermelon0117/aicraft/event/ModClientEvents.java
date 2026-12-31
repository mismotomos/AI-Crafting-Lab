package com.watermelon0117.aicraft.event;

import com.watermelon0117.aicraft.AICraftingTable;
import com.watermelon0117.aicraft.client.screen.AICraftingTableScreen;
import com.watermelon0117.aicraft.client.screen.MyCraftingScreen;
import com.watermelon0117.aicraft.client.screen.OptionsComponent;
import com.mojang.logging.LogUtils;
import com.watermelon0117.aicraft.gpt.ItemMechanicValidator;
import com.watermelon0117.aicraft.init.*;
import com.watermelon0117.aicraft.items.MainItem;
import com.watermelon0117.aicraft.particle.DynFoodParticle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.core.component.DataComponents;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = AICraftingTable.MODID, value = Dist.CLIENT)
public class ModClientEvents {
    private static boolean guiOptionsSmokeTestRun;

    @SubscribeEvent
    public static void runGuiOptionsSmokeTest(ClientTickEvent.Pre event) {
        if (guiOptionsSmokeTestRun || !Boolean.getBoolean("aicraft.guiOptionsSmokeTest")) return;
        guiOptionsSmokeTestRun = true;

        List<Integer> selectedIndices = new ArrayList<>();
        OptionsComponent options = new OptionsComponent();
        options.init(100, 100, (button, index) -> selectedIndices.add(index));
        options.setMessage(new String[]{"First choice", "Second choice", "Third choice"});

        boolean firstClicked = options.mouseClicked(232.5, 124.5, 0);
        boolean secondClicked = options.mouseClicked(232.5, 141.5, 0);
        boolean thirdClicked = options.mouseClicked(232.5, 159.5, 0);
        if (!firstClicked || !secondClicked || !thirdClicked
                || !selectedIndices.equals(List.of(0, 1, 2))) {
            throw new IllegalStateException(
                    "The three AI suggestion hitboxes did not dispatch indices 0,1,2: "
                            + selectedIndices + " clicked=" + firstClicked + "," + secondClicked + "," + thirdClicked);
        }
        LogUtils.getLogger().info(
                "[AICRAFT_GUI_OPTIONS] THREE_BUTTON_CLICK_PASS indices={} hitboxes=PASS",
                selectedIndices);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        /* PROGRAM INSERT POINT */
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
    public static void addVerifiedMechanicTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty()) return;

        CompoundTag root = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (!root.contains("aicraft")) return;
        CompoundTag data = root.getCompound("aicraft");
        if (!data.getBoolean("mechanicRequired")) return;

        String status = data.getString("mechanicStatus");
        if ("verified".equals(status)) {
            String description = data.getString("mechanicDescription");
            if (!description.isBlank()) {
                event.getToolTip().add(Component.translatable("tooltip.aicraft.mechanic_verified", description)
                        .withStyle(ChatFormatting.GRAY));
            }
        } else if ("missing".equals(status)) {
            event.getToolTip().add(Component.translatable("tooltip.aicraft.mechanic_missing")
                    .withStyle(ChatFormatting.RED));
            String reason = data.getString("mechanicFailureReason");
            if (!reason.isBlank()) {
                event.getToolTip().add(Component.literal(reason).withStyle(ChatFormatting.DARK_RED));
            }
        }
    }
}
