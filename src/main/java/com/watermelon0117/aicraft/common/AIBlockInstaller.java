package com.watermelon0117.aicraft.common;

import com.watermelon0117.aicraft.blocks.AIBlockHardness;
import com.watermelon0117.aicraft.blocks.AIBlockShape;
import com.watermelon0117.aicraft.blocks.PlantBounds;
import com.watermelon0117.aicraft.gpt.GeneratedBlock;
import java.util.regex.Pattern;
import com.watermelon0117.aicraft.init.BlockInit;
import com.watermelon0117.aicraft.network.CAddBlockTexturePacket;
import com.watermelon0117.aicraft.network.PacketHandler;
import net.minecraft.world.item.ItemStack;

import java.io.IOException;

/** Saves and installs one generated block item on the server thread. */
public final class AIBlockInstaller {
    private static final Pattern SAFE_ID = Pattern.compile("[a-z0-9_]{1,64}");
    private AIBlockInstaller() {
    }

    public static ItemStack install(String id, String name, GeneratedBlock block) throws IOException {
        if (id == null || !SAFE_ID.matcher(id).matches()) {
            throw new IllegalArgumentException("Unsafe generated block ID: " + id);
        }
        BlockTextureStore.save(FileUtil.getBlockTextureFolder(), id, block.faces());
        PacketHandler.sendToAllClients(new CAddBlockTexturePacket(id, block.faces()));

        PlantBounds plantBounds = block.shape() == AIBlockShape.CROSS
                ? block.faces().plantBounds() : null;
        AIBlockHardness hardness = block.hardness();
        return BlockInit.itemFor(block.shape()).makeStack(
                id, name, block.tool(), hardness, block.light(), block.sound(), block.soundOf(),
                block.flammable(), block.transparency(), plantBounds,
                block.shape() == AIBlockShape.CROSS ? block.attach() : null);
    }
}
