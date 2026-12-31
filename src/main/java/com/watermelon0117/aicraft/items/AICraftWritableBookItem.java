package com.watermelon0117.aicraft.items;

import com.watermelon0117.aicraft.client.renderer.MyBlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.WritableBookItem;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

import java.util.function.Consumer;

/** Fresh AICraft output that keeps vanilla writable-book editing behavior. */
public final class AICraftWritableBookItem extends WritableBookItem implements AICraftGeneratedOutput {
    public AICraftWritableBookItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public net.minecraft.network.chat.Component getName(ItemStack stack) {
        return MainItem.getGeneratedDisplayName(stack, "Generated Writable Book");
    }

    @Override
    public void initializeAICraftOutput(
            ItemStack output, String generatedId, String displayName,
            com.watermelon0117.aicraft.gpt.opanai.ItemResult design) {
        MainItem.validateGeneratedIdentity(output, generatedId, displayName);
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
