package com.watermelon0117.aicraft.common;

import com.watermelon0117.aicraft.gpt.GeneratedBlock;
import com.watermelon0117.aicraft.gpt.GeneratedItem;
import com.watermelon0117.aicraft.gpt.GeneratedResult;
import com.watermelon0117.aicraft.network.CAddTexturePacket;
import com.watermelon0117.aicraft.network.PacketHandler;
import net.minecraft.world.item.ItemStack;

import java.io.IOException;

/** Installs a generated item or block on the server thread. */
public final class GeneratedInstaller {
    private GeneratedInstaller() {
    }

    public static ItemStack install(String id, String name, GeneratedResult generated) throws IOException {
        if (generated instanceof GeneratedBlock block) {
            return AIBlockInstaller.install(id, name, block);
        }
        if (!(generated instanceof GeneratedItem item)) {
            throw new IllegalArgumentException("Unsupported generated result type.");
        }
        if (item.generatedBlock() != null) {
            return AIBlockInstaller.install(id, name, item.generatedBlock());
        }

        ItemStack stack = item.itemStack();
        if (stack == null || stack.isEmpty()) {
            throw new IllegalStateException("The generated item result is empty.");
        }

        // Registered mod items may deliberately reuse their own texture. Only
        // a real generated PNG is written and synchronized.
        if (item.rawTexture() != null && item.rawTexture().length > 0) {
            byte[] processed = TextureManager.applyTexture(item.rawTexture(), id);
            PacketHandler.sendToAllClients(new CAddTexturePacket(id, processed));
        }
        return stack;
    }
}
