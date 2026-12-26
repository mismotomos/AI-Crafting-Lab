package com.watermelon0117.aicraft.items;

import com.watermelon0117.aicraft.client.renderer.MyBlockEntityWithoutLevelRenderer;
import com.watermelon0117.aicraft.gpt.opanai.ItemResult;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

import java.util.function.Consumer;

/**
 * Fresh AICraft Elytra output.
 *
 * The output deliberately inherits the vanilla ElytraItem implementation and
 * delegates both NeoForge flight hooks to it. This preserves the real chest
 * equipment, activation, flight-tick and durability behavior instead of
 * pretending that a name or lore line grants flight.
 *
 * The item inventory icon uses the existing AICraft dynamic renderer. Worn
 * wing texture selection remains the vanilla ElytraLayer texture; per-output
 * custom wing textures require a separate client render-layer integration.
 */
public final class AICraftElytraItem extends ElytraItem implements AICraftGeneratedOutput {
    public static final int VANILLA_MAX_DURABILITY = 432;

    public AICraftElytraItem(Item.Properties properties) {
        super(properties.durability(VANILLA_MAX_DURABILITY));
    }

    @Override
    public Component getName(ItemStack stack) {
        return MainItem.getGeneratedDisplayName(stack, "Generated Elytra");
    }

    @Override
    public void initializeAICraftOutput(
            ItemStack output, String generatedId, String displayName, ItemResult design) {
        MainItem.validateGeneratedIdentity(output, generatedId, displayName);
    }

    @Override
    public boolean canElytraFly(ItemStack stack, LivingEntity entity) {
        return super.canElytraFly(stack, entity);
    }

    @Override
    public boolean elytraFlightTick(ItemStack stack, LivingEntity entity, int flightTicks) {
        return super.elytraFlightTick(stack, entity, flightTicks);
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
