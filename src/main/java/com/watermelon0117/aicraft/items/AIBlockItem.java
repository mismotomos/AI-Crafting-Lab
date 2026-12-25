package com.watermelon0117.aicraft.items;

import com.watermelon0117.aicraft.blockentities.AIBlockEntity;
import com.watermelon0117.aicraft.blocks.AIBlockAttach;
import com.watermelon0117.aicraft.blocks.AIBlockHardness;
import com.watermelon0117.aicraft.blocks.AIBlockLight;
import com.watermelon0117.aicraft.blocks.AIBlockSound;
import com.watermelon0117.aicraft.blocks.AIBlockTool;
import com.watermelon0117.aicraft.blocks.AIBlockTransparency;
import com.watermelon0117.aicraft.blocks.AICrossBlock;
import com.watermelon0117.aicraft.blocks.AIPlacedBlock;
import com.watermelon0117.aicraft.blocks.PlantBounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class AIBlockItem extends BlockItem {
    @Nullable
    public static String getGeneratedId(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        CompoundTag data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                .copyTag().getCompound(AIBlockEntity.DATA_KEY);
        String id = data.getString("id");
        return id.isBlank() ? null : id;
    }
    public AIBlockItem(Block block, Item.Properties properties) {
        super(block, properties);
    }

    public ItemStack makeStack(String id, String name, AIBlockTool tool,
                               AIBlockHardness hardness, AIBlockLight light, AIBlockSound sound,
                               @Nullable String soundOf, boolean flammable,
                               AIBlockTransparency transparency, @Nullable PlantBounds plantBounds,
                               @Nullable AIBlockAttach attach) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", id);
        tag.putString("name", name);
        tag.putString(AIBlockEntity.TOOL_KEY, tool.getSerializedName());
        tag.putString(AIBlockEntity.HARDNESS_KEY, hardness.getSerializedName());
        tag.putString(AIPlacedBlock.LIGHT.getName(), light.getSerializedName());
        tag.putString(AIBlockEntity.SOUND_KEY, sound.getSerializedName());
        if (soundOf != null) tag.putString(AIBlockEntity.SOUND_OF_KEY, soundOf);
        tag.putBoolean(AIBlockEntity.FLAMMABLE_KEY, flammable);
        tag.putString(AIPlacedBlock.TRANSPARENCY.getName(), transparency.getSerializedName());
        if (plantBounds != null) tag.putIntArray(AIBlockEntity.PLANT_BOUNDS_KEY, plantBounds.toTag());
        if (attach != null) tag.putString(AICrossBlock.ATTACH.getName(), attach.getSerializedName());

        ItemStack stack = new ItemStack(this);
        CompoundTag root = new CompoundTag();
        root.put(AIBlockEntity.DATA_KEY, tag);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
        return stack;
    }

    @Override
    protected boolean updateCustomBlockEntityTag(BlockPos pos, Level level,
                                                  @Nullable Player player, ItemStack stack, BlockState state) {
        boolean changed = super.updateCustomBlockEntityTag(pos, level, player, stack, state);
        CompoundTag root = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag data = root.getCompound(AIBlockEntity.DATA_KEY);
        if (!data.isEmpty() && level.getBlockEntity(pos) instanceof AIBlockEntity blockEntity) {
            blockEntity.setAicraftTag(data);
            return true;
        }
        return changed;
    }

    @Override
    public Component getName(ItemStack stack) {
        CompoundTag data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                .copyTag().getCompound(AIBlockEntity.DATA_KEY);
        String name = data.getString("name");
        if (name.isBlank()) return super.getName(stack);
        Component displayName = Component.literal(name);
        if (data.getBoolean("mechanicRequired") && !data.getBoolean("mechanicVerified")) {
            displayName = displayName.copy().withStyle(ChatFormatting.RED);
        }
        return displayName;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context,
                                List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        CompoundTag data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                .copyTag().getCompound(AIBlockEntity.DATA_KEY);
        if (!data.isEmpty() && tooltip.stream().noneMatch(line ->
                line.getString().startsWith("AICraft:"))) {
            boolean required = data.getBoolean("mechanicRequired");
            boolean verified = data.getBoolean("mechanicVerified");
            String description;
            String label;
            ChatFormatting color;
            if (required && verified) {
                description = data.getString("mechanicDescription");
                label = "AICraft: Verified - ";
                color = ChatFormatting.GREEN;
            } else if (required) {
                description = data.getString("mechanicFailureReason");
                label = "AICraft: MISSING - ";
                color = ChatFormatting.RED;
            } else {
                description = "Placeable block; tool=" + data.getString(AIBlockEntity.TOOL_KEY)
                        + "; hardness=" + data.getString(AIBlockEntity.HARDNESS_KEY)
                        + "; light=" + data.getString(AIPlacedBlock.LIGHT.getName())
                        + "; sound=" + data.getString(AIBlockEntity.SOUND_KEY)
                        + "; flammable=" + data.getBoolean(AIBlockEntity.FLAMMABLE_KEY)
                        + "; transparency=" + data.getString(AIPlacedBlock.TRANSPARENCY.getName());
                label = "AICraft: Block properties - ";
                color = ChatFormatting.GRAY;
            }
            if (description == null || description.isBlank()) {
                description = "No mechanic evidence was stored.";
            }
            if (description.length() > 220) description = description.substring(0, 217) + "...";
            tooltip.add(Component.literal(label + description).withStyle(color));
        }
        if (flag.isAdvanced() && !data.isEmpty()) {
            tooltip.add(Component.literal(data.toString()).withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
