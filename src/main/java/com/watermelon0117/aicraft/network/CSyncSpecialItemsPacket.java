package com.watermelon0117.aicraft.network;

import com.watermelon0117.aicraft.AICraftingTable;
import com.watermelon0117.aicraft.common.SpecialItemManager;
import io.netty.handler.codec.DecoderException;
import io.netty.handler.codec.EncoderException;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.LinkedHashMap;
import java.util.Map;

public class CSyncSpecialItemsPacket implements CustomPacketPayload {
    public static final int MAX_ITEMS_PER_PACKET = 32;
    public static final int MAX_ID_LENGTH = 256;
    private static final int MAX_PACKET_BYTES = 900 * 1024;

    public static final Type<CSyncSpecialItemsPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(AICraftingTable.MODID, "sync_special_items"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CSyncSpecialItemsPacket> STREAM_CODEC =
            StreamCodec.ofMember(CSyncSpecialItemsPacket::encode, CSyncSpecialItemsPacket::new);

    private final Map<String, ItemStack> payload;
    private final boolean replace;

    public CSyncSpecialItemsPacket(Map<String, ItemStack> payload) {
        this(payload, true);
    }

    public CSyncSpecialItemsPacket(Map<String, ItemStack> payload, boolean replace) {
        if (payload == null || payload.size() > MAX_ITEMS_PER_PACKET) {
            throw new IllegalArgumentException("Special-item sync packet exceeds " + MAX_ITEMS_PER_PACKET + " entries");
        }
        this.payload = new LinkedHashMap<>();
        payload.forEach((id, stack) -> {
            validateId(id);
            if (stack == null) {
                throw new IllegalArgumentException("Special-item sync cannot contain a null stack");
            }
            this.payload.put(id, stack.copy());
        });
        this.replace = replace;
    }

    private CSyncSpecialItemsPacket(RegistryFriendlyByteBuf buf) {
        int packetStart = buf.readerIndex();
        if (buf.readableBytes() > MAX_PACKET_BYTES) {
            throw new DecoderException("Special-item sync packet exceeds the maximum payload size");
        }
        replace = buf.readBoolean();
        int size = buf.readVarInt();
        if (size < 0 || size > MAX_ITEMS_PER_PACKET) {
            throw new DecoderException("Invalid special-item sync entry count: " + size);
        }
        payload = new LinkedHashMap<>();
        for (int index = 0; index < size; index++) {
            String id = buf.readUtf(MAX_ID_LENGTH);
            if (id.isBlank() || payload.containsKey(id)) {
                throw new DecoderException("Invalid or duplicate special-item ID");
            }
            payload.put(id, ItemStack.OPTIONAL_STREAM_CODEC.decode(buf));
            if (buf.readerIndex() - packetStart > MAX_PACKET_BYTES) {
                throw new DecoderException("Special-item sync packet exceeds the maximum payload size");
            }
        }
    }

    private void encode(RegistryFriendlyByteBuf buf) {
        int start = buf.writerIndex();
        buf.writeBoolean(replace);
        buf.writeVarInt(payload.size());
        for (Map.Entry<String, ItemStack> entry : payload.entrySet()) {
            buf.writeUtf(entry.getKey(), MAX_ID_LENGTH);
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, entry.getValue());
            if (buf.writerIndex() - start > MAX_PACKET_BYTES) {
                throw new EncoderException("Special-item sync packet exceeds the maximum payload size");
            }
        }
    }

    public void handle(IPayloadContext context) {
        ClientHandler.handle(payload, replace);
    }

    @Override
    public Type<CSyncSpecialItemsPacket> type() {
        return TYPE;
    }

    @OnlyIn(Dist.CLIENT)
    private static final class ClientHandler {
        private ClientHandler() {}

        private static void handle(Map<String, ItemStack> payload, boolean replace) {
            SpecialItemManager.ClientSide.applySync(payload, replace);
            com.watermelon0117.aicraft.client.ClientCreativeTabRefresher.refresh();
        }
    }

    private static void validateId(String id) {
        if (id == null || id.isBlank() || id.length() > MAX_ID_LENGTH) {
            throw new IllegalArgumentException("Special-item ID must contain 1-" + MAX_ID_LENGTH + " characters");
        }
    }
}
