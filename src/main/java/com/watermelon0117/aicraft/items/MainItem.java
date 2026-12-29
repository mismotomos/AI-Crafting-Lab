package com.watermelon0117.aicraft.items;

import com.mojang.datafixers.util.Pair;
import com.watermelon0117.aicraft.client.renderer.MyBlockEntityWithoutLevelRenderer;
import com.watermelon0117.aicraft.init.ItemInit;
import com.watermelon0117.aicraft.items.AIBlockItem;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Predicate;

public class MainItem extends Item implements AICraftGeneratedOutput {
    public static MyBlockEntityWithoutLevelRenderer renderer;
    public MainItem(Properties p_41383_) {
        super(p_41383_);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (getAICraftData(held).getBoolean("isDecorativeFirework")) {
            return useDecorativeFirework(level, player, hand, held);
        }
        return super.use(level, player, hand);
    }

    /**
     * AICraft's firework template is deliberately adapted to a harmless visual
     * effect: particles and sound only, with no rocket entity, projectile,
     * collision, blast or damage behavior.
     */
    private InteractionResultHolder<ItemStack> useDecorativeFirework(
            Level level, Player player, InteractionHand hand, ItemStack held) {
        if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
            double centerX = player.getX();
            double centerY = player.getY() + player.getBbHeight() + 1.2;
            double centerZ = player.getZ();
            for (int i = 0; i < 36; i++) {
                double angle = (Math.PI * 2.0 * i) / 36.0;
                double radius = 0.65 + (i % 3) * 0.12;
                double x = centerX + Math.cos(angle) * radius;
                double z = centerZ + Math.sin(angle) * radius;
                double y = centerY + Math.sin(angle * 2.0) * 0.25;
                serverLevel.sendParticles(ParticleTypes.END_ROD, x, y, z, 1, 0.0, 0.0, 0.0, 0.01);
                if (i % 2 == 0) {
                    serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                            x, y + 0.15, z, 1, 0.0, 0.0, 0.0, 0.0);
                }
                if (i % 4 == 0) {
                    serverLevel.sendParticles(ParticleTypes.FLAME,
                            x, y + 0.25, z, 1, 0.0, 0.0, 0.0, 0.0);
                }
            }
            serverLevel.playSound(null, player.blockPosition(), SoundEvents.FIREWORK_ROCKET_BLAST,
                    SoundSource.PLAYERS, 0.6F, 1.0F);
            if (!player.getAbilities().instabuild) {
                held.shrink(1);
            }
            player.getCooldowns().addCooldown(this, 8);
        }
        return InteractionResultHolder.sidedSuccess(held, level.isClientSide);
    }
    @Override
    public InteractionResult useOn(UseOnContext context) {
        CompoundTag tag = getAICraftData(context.getItemInHand());
        if (tag.getBoolean("isAxe"))
            return axeUseOn(context);
        if (tag.getBoolean("isShovel"))
            return shovelUseOn(context);
        if (tag.getBoolean("isHoe"))
            return hoeUseOn(context);
        return InteractionResult.PASS;
    }
    @Override
    public boolean canPerformAction(ItemStack stack, ItemAbility itemAbility) {
        CompoundTag tag = getAICraftData(stack);

        // Only expose the abilities actually configured on this generated item.
        // In particular, never advertise every non-sword action by default.
        if (tag.getBoolean("isPickaxe") && itemAbility == ItemAbilities.PICKAXE_DIG) {
            return true;
        }
        if (tag.getBoolean("isAxe") && (itemAbility == ItemAbilities.AXE_DIG
                || itemAbility == ItemAbilities.AXE_STRIP
                || itemAbility == ItemAbilities.AXE_SCRAPE
                || itemAbility == ItemAbilities.AXE_WAX_OFF)) {
            return true;
        }
        if (tag.getBoolean("isShovel") && (itemAbility == ItemAbilities.SHOVEL_DIG
                || itemAbility == ItemAbilities.SHOVEL_FLATTEN)) {
            return true;
        }
        return tag.getBoolean("isHoe") && (itemAbility == ItemAbilities.HOE_DIG
                || itemAbility == ItemAbilities.HOE_TILL);
    }

    /** Package-independent fixture used by /aicraft debug selftest. */
    public static boolean selfTestActionMapping() {
        ItemStack bare = new ItemStack(ItemInit.MAIN_ITEM.get());
        if (bare.canPerformAction(ItemAbilities.PICKAXE_DIG)
                || bare.canPerformAction(ItemAbilities.AXE_DIG)
                || bare.canPerformAction(ItemAbilities.SHOVEL_DIG)
                || bare.canPerformAction(ItemAbilities.HOE_TILL)) {
            return false;
        }

        ItemStack pickaxe = abilityProbe("isPickaxe");
        ItemStack axe = abilityProbe("isAxe");
        ItemStack shovel = abilityProbe("isShovel");
        ItemStack hoe = abilityProbe("isHoe");
        return pickaxe.canPerformAction(ItemAbilities.PICKAXE_DIG)
                && !pickaxe.canPerformAction(ItemAbilities.AXE_DIG)
                && axe.canPerformAction(ItemAbilities.AXE_DIG)
                && axe.canPerformAction(ItemAbilities.AXE_STRIP)
                && !axe.canPerformAction(ItemAbilities.PICKAXE_DIG)
                && shovel.canPerformAction(ItemAbilities.SHOVEL_DIG)
                && shovel.canPerformAction(ItemAbilities.SHOVEL_FLATTEN)
                && !shovel.canPerformAction(ItemAbilities.HOE_TILL)
                && hoe.canPerformAction(ItemAbilities.HOE_DIG)
                && hoe.canPerformAction(ItemAbilities.HOE_TILL)
                && !hoe.canPerformAction(ItemAbilities.SHOVEL_DIG);
    }

    private static ItemStack abilityProbe(String mechanic) {
        ItemStack stack = new ItemStack(ItemInit.MAIN_ITEM.get());
        CompoundTag root = new CompoundTag();
        CompoundTag aicraft = new CompoundTag();
        aicraft.putBoolean(mechanic, true);
        root.put("aicraft", aicraft);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
        return stack;
    }
    private static boolean isCorrectTool(ItemStack stack, BlockState state){
        CompoundTag tag = getAICraftData(stack);
        boolean ret = false;
        if (tag.getBoolean("isPickaxe"))
            ret = ret || state.is(BlockTags.MINEABLE_WITH_PICKAXE);
        if (tag.getBoolean("isAxe"))
            ret = ret || state.is(BlockTags.MINEABLE_WITH_AXE);
        if (tag.getBoolean("isShovel"))
            ret = ret || state.is(BlockTags.MINEABLE_WITH_SHOVEL);
        if (tag.getBoolean("isHoe"))
            ret = ret || state.is(BlockTags.MINEABLE_WITH_HOE);
        return ret;
    }
    @Override
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        CompoundTag tag = getAICraftData(stack);
        return isCorrectTool(stack, state) && !state.is(getTier(tag).getIncorrectBlocksForDrops());
    }
    @Override
    public float getDestroySpeed(ItemStack itemStack, BlockState state) {
        CompoundTag tag = getAICraftData(itemStack);
        return isCorrectTool(itemStack, state) ? getTier(tag).getSpeed() : 1.0F;
    }
    @Override
    public boolean hurtEnemy(ItemStack p_40994_, LivingEntity p_40995_, LivingEntity p_40996_) {
        p_40994_.hurtAndBreak(2, p_40996_, EquipmentSlot.MAINHAND);
        return true;
    }
    @Override
    public boolean mineBlock(ItemStack p_40998_, Level p_40999_, BlockState p_41000_, BlockPos p_41001_, LivingEntity p_41002_) {
        if (!p_40999_.isClientSide && p_41000_.getDestroySpeed(p_40999_, p_41001_) != 0.0F) {
            p_40998_.hurtAndBreak(1, p_41002_, EquipmentSlot.MAINHAND);
        }
        return true;
    }
    @Override
    public boolean isDamageable(ItemStack stack) {
        CompoundTag tag = getAICraftData(stack);
        return !tag.getBoolean("invincible") && isToolMelee(stack);
    }
    private static boolean isToolMelee(ItemStack stack) {
        CompoundTag tag = getAICraftData(stack);
        return tag.getBoolean("isPickaxe") ||
                tag.getBoolean("isAxe") ||
                tag.getBoolean("isShovel") ||
                tag.getBoolean("isHoe") ||
                tag.getBoolean("isMelee");
    }
    @Override
    public int getMaxStackSize(ItemStack stack) {
        return isToolMelee(stack) ? 1 : 64;
    }
    @Override
    public int getMaxDamage(ItemStack stack) {
        CompoundTag tag = getAICraftData(stack);
        return getTier(tag).getUses();
    }
    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers(ItemStack stack) {
        if(!isToolMelee(stack))
            return ItemAttributeModifiers.EMPTY;
        CompoundTag tag = getAICraftData(stack);
        double num1=tag.getDouble("attackDamage");
        double num2=tag.getDouble("attackSpeed");
        double attackDamage=num1 + getTier(tag).getAttackDamageBonus();
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(BASE_ATTACK_DAMAGE_ID, attackDamage, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED,
                        new AttributeModifier(BASE_ATTACK_SPEED_ID, num2, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .build();
    }
    /*@Override
    public boolean isRepairable(ItemStack stack) {
        return isToolMelee(stack);
    }
    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack material) {
        CompoundTag tag = stack.getOrCreateTag();
        return tag.getString("repairMaterial").contentEquals(strip(material.getDisplayName().getString()));
    }*/

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag tooltipFlag) {
        if (tooltipFlag.isAdvanced()) {
            CompoundTag tag = getAICraftData(stack);
            tooltip.add(Component.literal(tag.toString()).withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    @Override
    public Component getName(ItemStack itemStack) {
        return getGeneratedDisplayName(itemStack, "Main Item");
    }

    /**
     * One shared name renderer ensures every built-in AICraft output, including
     * brush and armor subclasses, uses the same red status for missing or
     * unverified required mechanics.
     */
    public static Component getGeneratedDisplayName(ItemStack stack, String fallback) {
        CompoundTag tag = getAICraftData(stack);
        String name = tag.getString("name");
        if (name == null || name.isBlank()) name = fallback;
        Component displayName = Component.literal(name);
        if (tag.getBoolean("mechanicRequired") && !tag.getBoolean("mechanicVerified")) {
            displayName = displayName.copy().withStyle(ChatFormatting.RED);
        }
        return displayName;
    }

    public static void validateGeneratedIdentity(ItemStack stack, String generatedId, String displayName) {
        if (stack == null || stack.isEmpty()
                || generatedId == null || generatedId.isBlank()
                || displayName == null || displayName.isBlank()) {
            throw new IllegalStateException(
                    "Generated AICraft output is missing its stack, generated ID or display name.");
        }
        CompoundTag tag = getAICraftData(stack);
        if (!generatedId.equals(tag.getString("id"))
                || !displayName.equals(tag.getString("name"))) {
            throw new IllegalStateException(
                    "Generated AICraft output did not retain the common generated ID and display name.");
        }
    }

    @Override
    public void initializeAICraftOutput(
            ItemStack output, String generatedId, String displayName,
            com.watermelon0117.aicraft.gpt.opanai.ItemResult design) {
        validateGeneratedIdentity(output, generatedId, displayName);
    }
    public static String getID(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !MainItem.isMainItem(stack))
            return null;
        CompoundTag tag = getAICraftData(stack);
        return tag.contains("id", Tag.TAG_STRING) ? tag.getString("id") : null;
    }
    public static boolean isMainItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        if (stack.is(ItemInit.MAIN_ITEM.get())
                || stack.is(ItemInit.MAIN_FOOD_ITEM.get())
                || stack.is(ItemInit.MAIN_BRUSH_ITEM.get())
                || stack.is(ItemInit.MAIN_HELMET.get())
                || stack.is(ItemInit.MAIN_CHESTPLATE.get())
                || stack.is(ItemInit.MAIN_LEGGINGS.get())
                || stack.is(ItemInit.MAIN_BOOTS.get())
                || stack.getItem() instanceof AIBlockItem) {
            return true;
        }

        // Any class registered with GeneratedItemClassRegistry receives this
        // marker, so recipe, texture, removal and persistence code can identify
        // generated items even when their base class is not MainItem.
        CompoundTag data = getAICraftData(stack);
        return data.contains("id", Tag.TAG_STRING)
                && data.contains("itemClass", Tag.TAG_STRING);
    }
    private static Tier getTier(CompoundTag tag){
        int index = Math.max(0, Math.min(Tiers.values().length - 1, tag.getByte("tier")));
        return Tiers.values()[index];
    }

    public static CompoundTag getAICraftData(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return new CompoundTag();
        }
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                .copyTag()
                .getCompound("aicraft");
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        if (renderer == null) {
            renderer = new MyBlockEntityWithoutLevelRenderer();
        }
        consumer.accept(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return renderer;
            }
        });
    }
    private InteractionResult axeUseOn(UseOnContext p_40529_){
        Level level = p_40529_.getLevel();
        BlockPos blockpos = p_40529_.getClickedPos();
        Player player = p_40529_.getPlayer();
        BlockState blockstate = level.getBlockState(blockpos);
        Optional<BlockState> optional = Optional.ofNullable(blockstate.getToolModifiedState(p_40529_, ItemAbilities.AXE_STRIP, false));
        Optional<BlockState> optional1 = optional.isPresent() ? Optional.empty() : Optional.ofNullable(blockstate.getToolModifiedState(p_40529_, ItemAbilities.AXE_SCRAPE, false));
        Optional<BlockState> optional2 = optional.isPresent() || optional1.isPresent() ? Optional.empty() : Optional.ofNullable(blockstate.getToolModifiedState(p_40529_, ItemAbilities.AXE_WAX_OFF, false));
        ItemStack itemstack = p_40529_.getItemInHand();
        Optional<BlockState> optional3 = Optional.empty();
        if (optional.isPresent()) {
            level.playSound(player, blockpos, SoundEvents.AXE_STRIP, SoundSource.BLOCKS, 1.0F, 1.0F);
            optional3 = optional;
        } else if (optional1.isPresent()) {
            level.playSound(player, blockpos, SoundEvents.AXE_SCRAPE, SoundSource.BLOCKS, 1.0F, 1.0F);
            level.levelEvent(player, 3005, blockpos, 0);
            optional3 = optional1;
        } else if (optional2.isPresent()) {
            level.playSound(player, blockpos, SoundEvents.AXE_WAX_OFF, SoundSource.BLOCKS, 1.0F, 1.0F);
            level.levelEvent(player, 3004, blockpos, 0);
            optional3 = optional2;
        }

        if (optional3.isPresent()) {
            if (player instanceof ServerPlayer) {
                CriteriaTriggers.ITEM_USED_ON_BLOCK.trigger((ServerPlayer)player, blockpos, itemstack);
            }

            level.setBlock(blockpos, optional3.get(), 11);
            level.gameEvent(GameEvent.BLOCK_CHANGE, blockpos, GameEvent.Context.of(player, optional3.get()));
            if (player != null) {
                itemstack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(p_40529_.getHand()));
            }

            return InteractionResult.sidedSuccess(level.isClientSide);
        } else {
            return InteractionResult.PASS;
        }
    }
    private InteractionResult shovelUseOn(UseOnContext p_43119_) {
        Level level = p_43119_.getLevel();
        BlockPos blockpos = p_43119_.getClickedPos();
        BlockState blockstate = level.getBlockState(blockpos);
        if (p_43119_.getClickedFace() == Direction.DOWN) {
            return InteractionResult.PASS;
        } else {
            Player player = p_43119_.getPlayer();
            BlockState blockstate1 = blockstate.getToolModifiedState(p_43119_, ItemAbilities.SHOVEL_FLATTEN, false);
            BlockState blockstate2 = null;
            if (blockstate1 != null && level.isEmptyBlock(blockpos.above())) {
                level.playSound(player, blockpos, SoundEvents.SHOVEL_FLATTEN, SoundSource.BLOCKS, 1.0F, 1.0F);
                blockstate2 = blockstate1;
            } else if ((blockstate2 = blockstate.getToolModifiedState(p_43119_, ItemAbilities.SHOVEL_DOUSE, false)) != null) {
                if (!level.isClientSide) {
                    level.levelEvent((Player)null, 1009, blockpos, 0);
                }
            }

            if (blockstate2 != null) {
                if (!level.isClientSide) {
                    level.setBlock(blockpos, blockstate2, 11);
                    level.gameEvent(GameEvent.BLOCK_CHANGE, blockpos, GameEvent.Context.of(player, blockstate2));
                    if (player != null) {
                        p_43119_.getItemInHand().hurtAndBreak(
                                1, player, LivingEntity.getSlotForHand(p_43119_.getHand()));
                    }
                }

                return InteractionResult.sidedSuccess(level.isClientSide);
            } else {
                return InteractionResult.PASS;
            }
        }
    }
    private InteractionResult hoeUseOn(UseOnContext p_41341_) {
        Level level = p_41341_.getLevel();
        BlockPos blockpos = p_41341_.getClickedPos();
        BlockState toolModifiedState = level.getBlockState(blockpos).getToolModifiedState(p_41341_, ItemAbilities.HOE_TILL, false);
        Pair<Predicate<UseOnContext>, Consumer<UseOnContext>> pair = toolModifiedState == null ? null : Pair.of(ctx -> true, HoeItem.changeIntoState(toolModifiedState));
        if (pair == null) {
            return InteractionResult.PASS;
        } else {
            Predicate<UseOnContext> predicate = pair.getFirst();
            Consumer<UseOnContext> consumer = pair.getSecond();
            if (predicate.test(p_41341_)) {
                Player player = p_41341_.getPlayer();
                level.playSound(player, blockpos, SoundEvents.HOE_TILL, SoundSource.BLOCKS, 1.0F, 1.0F);
                if (!level.isClientSide) {
                    consumer.accept(p_41341_);
                    if (player != null) {
                        p_41341_.getItemInHand().hurtAndBreak(
                                1, player, LivingEntity.getSlotForHand(p_41341_.getHand()));
                    }
                }

                return InteractionResult.sidedSuccess(level.isClientSide);
            } else {
                return InteractionResult.PASS;
            }
        }
    }
}
