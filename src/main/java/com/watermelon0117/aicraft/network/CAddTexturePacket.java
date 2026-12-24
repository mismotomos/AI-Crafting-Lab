package com.watermelon0117.aicraft.network;

import com.watermelon0117.aicraft.AICraftingTable;
import com.watermelon0117.aicraft.items.MainItem;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public class CAddTexturePacket implements CustomPacketPayload {
    public static final int MAX_ID_LENGTH = 128;
    /**
     * Keep each dynamic texture comfortably below the custom-payload transport
     * limit. Textures are synchronized independently so one large cache cannot
     * create a single oversized login packet.
     */
    public static final int MAX_TEXTURE_BYTES = 512 * 1024;

    public static final Type<CAddTexturePacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(AICraftingTable.MODID, "add_texture"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CAddTexturePacket> STREAM_CODEC =
            StreamCodec.ofMember(CAddTexturePacket::encode, CAddTexturePacket::new);

    private final String id;
    private final byte[] text;

    public CAddTexturePacket(String id, byte[] text) {
        if (id == null || id.isBlank() || id.length() > MAX_ID_LENGTH) {
            throw new IllegalArgumentException("Texture ID must contain 1-" + MAX_ID_LENGTH + " characters");
        }
        if (text == null || text.length == 0 || text.length > MAX_TEXTURE_BYTES) {
            throw new IllegalArgumentException("Texture payload must contain 1-" + MAX_TEXTURE_BYTES + " bytes");
        }
        this.id = id;
        this.text = text.clone();
    }

    private CAddTexturePacket(RegistryFriendlyByteBuf buf) {
        id = buf.readUtf(MAX_ID_LENGTH);
        text = buf.readByteArray(MAX_TEXTURE_BYTES);
        if (id.isBlank() || text.length == 0) {
            throw new DecoderException("Invalid empty dynamic texture payload");
        }
    }

    private void encode(RegistryFriendlyByteBuf buf) {
        buf.writeUtf(id, MAX_ID_LENGTH);
        buf.writeByteArray(text);
    }

    public void handle(IPayloadContext context) {
        // DynamicTexture/NativeImage and the renderer cache are client-render
        // resources. Apply packet data on the client work queue and ensure
        // initialization even when a texture arrives before the first item render.
        context.enqueueWork(() -> MainItem.getRenderer().addFromPacket(id, text));
    }

    @Override
    public Type<CAddTexturePacket> type() {
        return TYPE;
    }
}
