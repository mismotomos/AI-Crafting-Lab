package com.watermelon0117.aicraft.network;

import com.watermelon0117.aicraft.AICraftingTable;
import com.watermelon0117.aicraft.items.MainItem;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.HashMap;
import java.util.Map;

public class CSendAllTexturePacket implements CustomPacketPayload {
    public static final Type<CSendAllTexturePacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(AICraftingTable.MODID, "send_all_textures"));
    private static final StreamCodec<RegistryFriendlyByteBuf, Map<String, byte[]>> PAYLOAD_CODEC =
            ByteBufCodecs.map(
                    size -> new HashMap<>(size),
                    ByteBufCodecs.STRING_UTF8,
                    ByteBufCodecs.BYTE_ARRAY);
    public static final StreamCodec<RegistryFriendlyByteBuf, CSendAllTexturePacket> STREAM_CODEC =
            StreamCodec.composite(PAYLOAD_CODEC, packet -> packet.payload, CSendAllTexturePacket::new);

    private final Map<String, byte[]> payload;

    public CSendAllTexturePacket(Map<String, byte[]> payload){
        this.payload=payload;
    }

    public void handle(IPayloadContext context) {
        if (MainItem.renderer == null) {
            throw new io.netty.handler.codec.DecoderException(
                    "AICraft dynamic item renderer is not initialized for bulk texture sync.");
        }
        MainItem.renderer.loadFromPacket(payload);
        String fixturePrefix = "stage1_texture_resolution_";
        int[] expectedSizes = {16, 24, 32};
        for (int expectedSize : expectedSizes) {
            String id = fixturePrefix + expectedSize;
            if (!payload.containsKey(id)) {
                throw new io.netty.handler.codec.DecoderException(
                        "Bulk login texture payload is missing the Stage 1 Visual Architect fixture: " + id);
            }
            int actualSize = MainItem.renderer.getSpriteSize(id);
            if (actualSize != expectedSize) {
                throw new io.netty.handler.codec.DecoderException(
                        "Bulk login texture size mismatch for " + id + ": expected "
                                + expectedSize + " but loaded " + actualSize);
            }
            System.out.println("[AICRAFT_STAGE1_TEXTURE_SYNC] CLIENT_LOAD_PASS id="
                    + id + " size=" + actualSize + " via=bulk_login");
        }
    }

    @Override
    public Type<CSendAllTexturePacket> type() {
        return TYPE;
    }
}
