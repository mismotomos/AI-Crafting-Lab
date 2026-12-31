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
        if (MainItem.renderer == null) {
            throw new DecoderException("AICraft dynamic item renderer is not initialized for texture sync.");
        }
        MainItem.renderer.addFromPacket(id, text);
        String fixturePrefix = "stage1_texture_resolution_";
        if (id.startsWith(fixturePrefix)) {
            String suffix = id.substring(fixturePrefix.length());
            final int expectedSize;
            try {
                expectedSize = Integer.parseInt(suffix);
            } catch (NumberFormatException error) {
                throw new DecoderException("Invalid Stage 1 Visual Architect texture fixture ID: " + id);
            }
            int actualSize = MainItem.renderer.getSpriteSize(id);
            if ((expectedSize != 16 && expectedSize != 24 && expectedSize != 32)
                    || actualSize != expectedSize) {
                throw new DecoderException("Stage 1 Visual Architect client texture size mismatch for "
                        + id + ": expected " + expectedSize + " but loaded " + actualSize);
            }
            System.out.println("[AICRAFT_STAGE1_TEXTURE_SYNC] CLIENT_LOAD_PASS id="
                    + id + " size=" + actualSize);
        }
    }

    @Override
    public Type<CAddTexturePacket> type() {
        return TYPE;
    }
}
