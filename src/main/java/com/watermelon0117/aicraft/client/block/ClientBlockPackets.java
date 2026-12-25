package com.watermelon0117.aicraft.client.block;

import com.watermelon0117.aicraft.common.BlockFaces;

/** Client-only handoff kept separate from network payload classes. */
public final class ClientBlockPackets {
    private ClientBlockPackets() {
    }

    public static void add(String id, BlockFaces faces) {
        BlockTileAtlas.put(id, faces);
    }
}
