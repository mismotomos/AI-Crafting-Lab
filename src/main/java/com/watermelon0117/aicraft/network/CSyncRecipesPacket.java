package com.watermelon0117.aicraft.network;

import com.watermelon0117.aicraft.AICraftingTable;
import com.watermelon0117.aicraft.common.RecipeManager;
import io.netty.handler.codec.DecoderException;
import io.netty.handler.codec.EncoderException;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

public class CSyncRecipesPacket implements CustomPacketPayload {
    public static final int MAX_RECIPES_PER_PACKET = 32;
    private static final int MAX_PACKET_BYTES = 900 * 1024;

    public static final Type<CSyncRecipesPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(AICraftingTable.MODID, "sync_recipes"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CSyncRecipesPacket> STREAM_CODEC =
            StreamCodec.ofMember(CSyncRecipesPacket::encode, CSyncRecipesPacket::new);

    private final List<RecipeManager.Recipe> payload;
    private final boolean replace;

    public CSyncRecipesPacket(List<RecipeManager.Recipe> payload) {
        this(payload, true);
    }

    public CSyncRecipesPacket(List<RecipeManager.Recipe> payload, boolean replace) {
        if (payload == null || payload.size() > MAX_RECIPES_PER_PACKET) {
            throw new IllegalArgumentException("Recipe sync packet exceeds " + MAX_RECIPES_PER_PACKET + " entries");
        }
        this.payload = List.copyOf(payload);
        this.replace = replace;
    }

    private CSyncRecipesPacket(RegistryFriendlyByteBuf buf) {
        if (buf.readableBytes() > MAX_PACKET_BYTES) {
            throw new DecoderException("Recipe sync packet exceeds the maximum payload size");
        }
        replace = buf.readBoolean();
        int size = buf.readVarInt();
        if (size < 0 || size > MAX_RECIPES_PER_PACKET) {
            throw new DecoderException("Invalid recipe sync entry count: " + size);
        }
        payload = new ArrayList<>(size);
        for (int index = 0; index < size; index++) {
            payload.add(fromNetwork(buf));
        }
    }

    private void encode(RegistryFriendlyByteBuf buf) {
        int start = buf.writerIndex();
        buf.writeBoolean(replace);
        buf.writeVarInt(payload.size());
        for (RecipeManager.Recipe recipe : payload) {
            toNetwork(buf, recipe);
            if (buf.writerIndex() - start > MAX_PACKET_BYTES) {
                throw new EncoderException("Recipe sync packet exceeds the maximum payload size");
            }
        }
    }

    public void handle(IPayloadContext context) {
        RecipeManager.ClientSide.applySync(payload, replace);
    }

    public static RecipeManager.Recipe fromNetwork(RegistryFriendlyByteBuf buf) {
        boolean shapeless = buf.readBoolean();
        ItemStack result = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
        ItemStack[] grid = new ItemStack[9];
        for (int index = 0; index < 9; index++) {
            grid[index] = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
        }
        return new RecipeManager.Recipe(result, grid, shapeless);
    }

    public static void toNetwork(RegistryFriendlyByteBuf buf, RecipeManager.Recipe recipe) {
        buf.writeBoolean(recipe.shapeless);
        ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, recipe.result);
        for (int index = 0; index < 9; index++) {
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, recipe.grid[index]);
        }
    }

    @Override
    public Type<CSyncRecipesPacket> type() {
        return TYPE;
    }
}
