package com.watermelon0117.aicraft.items;

import com.watermelon0117.aicraft.client.renderer.MyBlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BrushItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

import java.util.List;
import java.util.function.Consumer;

/**
 * Dynamic AI-created brush which keeps the real vanilla BrushItem behavior.
 * Only its identity, name and visual are supplied by the AI crafting system.
 */
public class MainBrushItem extends BrushItem {
    public MainBrushItem(Properties properties) {
        super(properties.durability(64));
    }

    @Override
    public Component getName(ItemStack stack) {
        CompoundTag tag = MainItem.getAICraftData(stack);
        String name = tag.getString("name");
        return Component.literal(name.isBlank() ? "Generated Brush" : name);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context,
                                List<Component> tooltip, TooltipFlag tooltipFlag) {
        if (tooltipFlag.isAdvanced()) {
            tooltip.add(Component.literal(MainItem.getAICraftData(stack).toString()));
        }
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        if (MainItem.renderer == null) {
            MainItem.renderer = new MyBlockEntityWithoutLevelRenderer();
        }
        consumer.accept(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return MainItem.renderer;
            }
        });
    }
}
