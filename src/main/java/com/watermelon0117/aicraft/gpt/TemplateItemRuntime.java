package com.watermelon0117.aicraft.gpt;

import com.watermelon0117.aicraft.items.MainItem;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.lang.reflect.Method;

/**
 * Delegates selected, already-registered gameplay hooks to a source item class
 * while keeping the crafted output as a new AICraft meta item.
 *
 * The source Item instance is used as a behavior template only. It is never
 * placed in the crafted output stack. Every hook receives the generated stack
 * or a context containing that generated stack.
 */
public final class TemplateItemRuntime {
    private TemplateItemRuntime() {
    }

    public static String templateId(ItemStack generatedStack) {
        if (generatedStack == null || generatedStack.isEmpty()) return "";
        return MainItem.getAICraftData(generatedStack).getString("templateId");
    }

    public static Item resolveTemplate(String templateId) {
        ResourceLocation id = ResourceLocation.tryParse(templateId == null ? "" : templateId.trim());
        if (id == null) return null;
        Item template = BuiltInRegistries.ITEM.getOptional(id).orElse(null);
        if (template == null || !GeneratedItemClassRegistry.isAllowedItemImplementation(template)) return null;
        if (template instanceof MainItem || "aicraft".equals(id.getNamespace())) return null;
        return template;
    }

    public static Item template(ItemStack generatedStack) {
        return resolveTemplate(templateId(generatedStack));
    }

    public static boolean overrides(Item implementation, String methodName, Class<?>... parameters) {
        if (implementation == null) return false;
        for (Class<?> type = implementation.getClass();
             type != null && type != Item.class; type = type.getSuperclass()) {
            try {
                Method method = type.getDeclaredMethod(methodName, parameters);
                return method.getDeclaringClass() != Item.class;
            } catch (NoSuchMethodException ignored) {
                // Continue through the class hierarchy.
            } catch (SecurityException ignored) {
                return false;
            }
        }
        return false;
    }

    public static boolean hasUseHook(Item template) {
        return overrides(template, "use", Level.class, Player.class, InteractionHand.class)
                || overrides(template, "useOn", UseOnContext.class);
    }

    public static boolean hasUseHook(ItemStack stack) {
        return hasUseHook(template(stack));
    }

    public static boolean hasUseOnHook(ItemStack stack) {
        return overrides(template(stack), "useOn", UseOnContext.class);
    }

    public static boolean hasUseInAirHook(ItemStack stack) {
        return overrides(template(stack), "use", Level.class, Player.class, InteractionHand.class);
    }

    public static InteractionResultHolder<ItemStack> use(
            ItemStack stack, Level level, Player player, InteractionHand hand) {
        Item template = template(stack);
        if (overrides(template, "use", Level.class, Player.class, InteractionHand.class)) {
            InteractionResultHolder<ItemStack> result = template.use(level, player, hand);
            ItemStack returned = result.getObject();
            if (returned != null && !returned.isEmpty()
                    && returned.getItem() != stack.getItem()) {
                return new InteractionResultHolder<>(result.getResult(), stack);
            }
            return result;
        }
        return null;
    }

    public static InteractionResult useOn(UseOnContext context) {
        Item template = template(context.getItemInHand());
        if (overrides(template, "useOn", UseOnContext.class)) {
            return template.useOn(context);
        }
        return null;
    }

    public static boolean canPerformAction(ItemStack stack, net.neoforged.neoforge.common.ItemAbility ability) {
        Item template = template(stack);
        return template != null && template.canPerformAction(stack, ability);
    }

    public static Boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        Item template = template(stack);
        if (overrides(template, "isCorrectToolForDrops", ItemStack.class, BlockState.class)) {
            return template.isCorrectToolForDrops(stack, state);
        }
        return null;
    }

    public static Float destroySpeed(ItemStack stack, BlockState state) {
        Item template = template(stack);
        if (overrides(template, "getDestroySpeed", ItemStack.class, BlockState.class)) {
            return template.getDestroySpeed(stack, state);
        }
        return null;
    }

    public static Boolean mineBlock(
            ItemStack stack, Level level, BlockState state,
            net.minecraft.core.BlockPos pos, LivingEntity entity) {
        Item template = template(stack);
        if (overrides(template, "mineBlock", ItemStack.class, Level.class, BlockState.class,
                net.minecraft.core.BlockPos.class, LivingEntity.class)) {
            return template.mineBlock(stack, level, state, pos, entity);
        }
        return null;
    }

    public static Boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        Item template = template(stack);
        if (overrides(template, "hurtEnemy", ItemStack.class, LivingEntity.class, LivingEntity.class)) {
            return template.hurtEnemy(stack, target, attacker);
        }
        return null;
    }

    public static ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        Item template = template(stack);
        if (overrides(template, "finishUsingItem", ItemStack.class, Level.class, LivingEntity.class)) {
            ItemStack result = template.finishUsingItem(stack, level, entity);
            if (result != null && !result.isEmpty() && result.getItem() != stack.getItem()) {
                // A source template must never replace the generated output with its own Item.
                return stack.isEmpty() ? ItemStack.EMPTY : stack;
            }
            return result;
        }
        return null;
    }

    public static void inventoryTick(
            ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        Item template = template(stack);
        if (overrides(template, "inventoryTick", ItemStack.class, Level.class, Entity.class,
                int.class, boolean.class)) {
            template.inventoryTick(stack, level, entity, slot, selected);
        }
    }

    public static UseAnim useAnimation(ItemStack stack) {
        Item source = template(stack);
        return overrides(source, "getUseAnimation", ItemStack.class)
                ? source.getUseAnimation(stack) : null;
    }

    public static Integer useDuration(ItemStack stack, LivingEntity entity) {
        Item source = template(stack);
        return overrides(source, "getUseDuration", ItemStack.class, LivingEntity.class)
                ? source.getUseDuration(stack, entity) : null;
    }

    public static void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remainingTicks) {
        Item source = template(stack);
        if (overrides(source, "onUseTick", Level.class, LivingEntity.class, ItemStack.class, int.class)) {
            source.onUseTick(level, entity, stack, remainingTicks);
        }
    }

    public static void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeCharged) {
        Item source = template(stack);
        if (overrides(source, "releaseUsing", ItemStack.class, Level.class, LivingEntity.class, int.class)) {
            source.releaseUsing(stack, level, entity, timeCharged);
        }
    }

    public static Boolean canElytraFly(ItemStack stack, LivingEntity entity) {
        Item source = template(stack);
        if (overrides(source, "canElytraFly", ItemStack.class, LivingEntity.class)) {
            return source.canElytraFly(stack, entity);
        }
        return null;
    }

    public static Boolean elytraFlightTick(ItemStack stack, LivingEntity entity, int flightTicks) {
        Item source = template(stack);
        if (overrides(source, "elytraFlightTick", ItemStack.class, LivingEntity.class, int.class)) {
            return source.elytraFlightTick(stack, entity, flightTicks);
        }
        return null;
    }

    public static Boolean canEquip(ItemStack stack, net.minecraft.world.entity.EquipmentSlot slot,
                                   LivingEntity entity) {
        Item source = template(stack);
        if (overrides(source, "canEquip", ItemStack.class,
                net.minecraft.world.entity.EquipmentSlot.class, LivingEntity.class)) {
            return source.canEquip(stack, slot, entity);
        }
        return null;
    }

    public static Boolean canWalkOnPowderedSnow(ItemStack stack, LivingEntity entity) {
        Item source = template(stack);
        if (overrides(source, "canWalkOnPowderedSnow", ItemStack.class, LivingEntity.class)) {
            return source.canWalkOnPowderedSnow(stack, entity);
        }
        return null;
    }

    public static ItemAttributeModifiers attributeModifiers(ItemStack stack) {
        Item template = template(stack);
        if (template == null) return ItemAttributeModifiers.EMPTY;
        ItemAttributeModifiers modifiers = template.getDefaultAttributeModifiers(stack);
        return modifiers == null ? ItemAttributeModifiers.EMPTY : modifiers;
    }
}
