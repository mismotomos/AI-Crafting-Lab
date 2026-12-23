package com.watermelon0117.aicraft.items;

import com.watermelon0117.aicraft.client.renderer.MyBlockEntityWithoutLevelRenderer;
import com.watermelon0117.aicraft.gpt.TemplateItemRuntime;
import net.minecraft.ChatFormatting;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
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
        Component displayName = Component.literal(name.isBlank() ? "Generated Brush" : name);
        if (tag.getBoolean("mechanicRequired")) {
            displayName = displayName.copy().withStyle(
                    tag.getBoolean("mechanicVerified") ? ChatFormatting.GREEN : ChatFormatting.RED);
        }
        return displayName;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        InteractionResultHolder<ItemStack> delegated =
                TemplateItemRuntime.use(player.getItemInHand(hand), level, player, hand);
        return delegated == null ? super.use(level, player, hand) : delegated;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        InteractionResult delegated = TemplateItemRuntime.useOn(context);
        return delegated == null ? super.useOn(context) : delegated;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        UseAnim delegated = TemplateItemRuntime.useAnimation(stack);
        return delegated == null ? super.getUseAnimation(stack) : delegated;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        Integer delegated = TemplateItemRuntime.useDuration(stack, entity);
        return delegated == null ? super.getUseDuration(stack, entity) : delegated;
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remainingTicks) {
        if (TemplateItemRuntime.template(stack) != null) {
            TemplateItemRuntime.onUseTick(level, entity, stack, remainingTicks);
        } else {
            super.onUseTick(level, entity, stack, remainingTicks);
        }
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeCharged) {
        if (TemplateItemRuntime.template(stack) != null) {
            TemplateItemRuntime.releaseUsing(stack, level, entity, timeCharged);
        } else {
            super.releaseUsing(stack, level, entity, timeCharged);
        }
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack delegated = TemplateItemRuntime.finishUsingItem(stack, level, entity);
        return delegated == null ? super.finishUsingItem(stack, level, entity) : delegated;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, net.minecraft.world.entity.Entity entity,
                              int slotId, boolean isSelected) {
        TemplateItemRuntime.inventoryTick(stack, level, entity, slotId, isSelected);
        super.inventoryTick(stack, level, entity, slotId, isSelected);
    }

    @Override
    public boolean canElytraFly(ItemStack stack, LivingEntity entity) {
        Boolean delegated = TemplateItemRuntime.canElytraFly(stack, entity);
        return delegated != null && delegated;
    }

    @Override
    public boolean elytraFlightTick(ItemStack stack, LivingEntity entity, int flightTicks) {
        Boolean delegated = TemplateItemRuntime.elytraFlightTick(stack, entity, flightTicks);
        return delegated != null && delegated;
    }

    @Override
    public boolean canEquip(ItemStack stack, net.minecraft.world.entity.EquipmentSlot slot, LivingEntity entity) {
        Boolean delegated = TemplateItemRuntime.canEquip(stack, slot, entity);
        return delegated == null ? super.canEquip(stack, slot, entity) : delegated;
    }

    @Override
    public boolean canWalkOnPowderedSnow(ItemStack stack, LivingEntity entity) {
        Boolean delegated = TemplateItemRuntime.canWalkOnPowderedSnow(stack, entity);
        return delegated != null && delegated;
    }

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers(ItemStack stack) {
        ItemAttributeModifiers delegated = TemplateItemRuntime.attributeModifiers(stack);
        return delegated == null || delegated.modifiers().isEmpty()
                ? super.getDefaultAttributeModifiers(stack) : delegated;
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
