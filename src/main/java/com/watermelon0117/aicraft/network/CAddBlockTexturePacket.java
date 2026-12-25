package com.watermelon0117.aicraft.network;

import com.watermelon0117.aicraft.AICraftingTable;
import com.watermelon0117.aicraft.client.block.ClientBlockPackets;
import com.watermelon0117.aicraft.common.BlockFaces;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.regex.Pattern;

/** One bounded block texture transfer. Bulk login sync is sent as multiple packets. */
public final class CAddBlockTexturePacket implements CustomPacketPayload {
    public static final int MAX_FACE_BYTES = 160 * 1024;
    public static final int MAX_PACKET_BYTES = 512 * 1024;
    private static final Pattern SAFE_ID = Pattern.compile("[a-z0-9_.-]{1,128}");
    public static final Type<CAddBlockTexturePacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(AICraftingTable.MODID, "add_block_texture"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CAddBlockTexturePacket> STREAM_CODEC =
            StreamCodec.ofMember(CAddBlockTexturePacket::encode, CAddBlockTexturePacket::new);

    private final String id;
    private final BlockFaces faces;

    public CAddBlockTexturePacket(String id, BlockFaces faces) {
        validateId(id);
        validateFaces(faces);
        this.id = id;
        this.faces = new BlockFaces(faces.top().clone(), faces.front().clone(), faces.side().clone());
    }

    private CAddBlockTexturePacket(RegistryFriendlyByteBuf buf) {
        this.id = buf.readUtf(128);
        validateId(id);
        byte[] top = buf.readByteArray(MAX_FACE_BYTES);
        byte[] front = buf.readByteArray(MAX_FACE_BYTES);
        byte[] side = buf.readByteArray(MAX_FACE_BYTES);
        this.faces = new BlockFaces(top, front, side);
        validateFaces(faces);
        if (top.length + front.length + side.length > MAX_PACKET_BYTES) {
            throw new IllegalArgumentException("Block texture packet exceeds byte limit.");
        }
    }

    private void encode(RegistryFriendlyByteBuf buf) {
        validateId(id);
        validateFaces(faces);
        buf.writeUtf(id, 128);
        buf.writeByteArray(faces.top());
        buf.writeByteArray(faces.front());
        buf.writeByteArray(faces.side());
    }

    private static void validateId(String id) {
        if (id == null || !SAFE_ID.matcher(id).matches()) {
            throw new IllegalArgumentException("Invalid generated block texture ID.");
        }
    }

    private static void validateFaces(BlockFaces faces) {
        if (faces == null || faces.top().length == 0 || faces.front().length == 0 || faces.side().length == 0
                || faces.top().length > MAX_FACE_BYTES || faces.front().length > MAX_FACE_BYTES
                || faces.side().length > MAX_FACE_BYTES
                || faces.byteSize() > MAX_PACKET_BYTES) {
            throw new IllegalArgumentException("Generated block texture faces exceed the packet limits.");
        }
        faces.validatedForTransport();
    }

    public void handle(IPayloadContext context) {
        context.enqueueWork(() -> ClientBlockPackets.add(id, faces));
    }

    @Override
    public Type<CAddBlockTexturePacket> type() {
        return TYPE;
    }
}
