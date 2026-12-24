package com.watermelon0117.aicraft.gpt.delegate;

import com.watermelon0117.aicraft.common.AICraftingTableCommonConfigs;
import com.watermelon0117.aicraft.common.ItemStackArray;
import com.watermelon0117.aicraft.common.LegacyModEncoder;
import com.watermelon0117.aicraft.common.SpritePixelizer;
import com.watermelon0117.aicraft.gpt.GeneratedBlock;
import com.watermelon0117.aicraft.gpt.GeneratedItem;
import com.watermelon0117.aicraft.gpt.GeneratedItemClassRegistry;
import com.watermelon0117.aicraft.gpt.opanai.GPTBlockGenerator;
import com.watermelon0117.aicraft.gpt.opanai.GPTItemGenerator;
import com.watermelon0117.aicraft.gpt.opanai.GPTItemGenerator.GPTItemGeneratorResult;

import net.minecraft.world.item.ItemStack;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.concurrent.CompletableFuture;

public class ItemGenerator {
    private final GPTItemGenerator gptItemGenerator = new GPTItemGenerator();
    private final GPTBlockGenerator gptBlockGenerator = new GPTBlockGenerator();
    private final com.watermelon0117.aicraft.gpt.ProxyItemGenerator proxyItemGenerator =
            new com.watermelon0117.aicraft.gpt.ProxyItemGenerator();

    public CompletableFuture<GeneratedItem> generate(String id, String name, ItemStackArray recipe, String user) {
        return generate(id, name, recipe, user, "");
    }

    public CompletableFuture<GeneratedItem> generate(
            String id, String name, ItemStackArray recipe, String user,
            String requiredImplementationId) {
        // Preserve the original 2.0.0 provider fallback when no local key is
        // configured. Local mechanic analysis still runs on the real recipe,
        // and any evidence-backed candidate is enforced through the same
        // server-side template resolver. Unsupported mechanics remain red.
        if (!AICraftingTableCommonConfigs.isOpenAIConfigured()) {
            return proxyItemGenerator.generate(id, name, recipe, user, requiredImplementationId)
                    .thenApply(generated -> {
                        byte[] texture = generated.rawTexture();
                        if (texture != null) {
                            texture = pixelizeGeneratedItemTexture(texture);
                        }
                        return new GeneratedItem(
                                generated.itemStack(), texture, generated.shapeless(), generated.generatedBlock());
                    });
        }

        return gptItemGenerator.generate(id, recipe, user, requiredImplementationId).thenCompose(response -> {
            if (GeneratedItemClassRegistry.isGeneratedBlockAdapter(response.json())) {
                // Keep planning and image generation separate from world mutation.
                // SSelectIdeaPacket installs the resulting block on the server thread.
                String blockTemplateId = response.json() == null
                        ? "" : response.json().implementation_id;
                return gptBlockGenerator.generate(name, recipe, user, blockTemplateId).thenApply(optional -> {
                    GeneratedBlock block = optional.orElseThrow(() -> new IllegalArgumentException(
                            "The block adapter was selected, but the block judge classified the result as an item. "
                                    + "Regenerate and choose an actual item implementation for this recipe."));
                    return new GeneratedItem(ItemStack.EMPTY, null, block.shapeless(), block);
                });
            }

            byte[] texture = response.b64Tex() == null || response.b64Tex().isBlank()
                    ? null
                    : Base64.getDecoder().decode(response.b64Tex());
            if (texture != null) {
                texture = pixelizeGeneratedItemTexture(texture);
            }
            return CompletableFuture.completedFuture(
                    GeneratedItem.fromJson(response.json(), id, name, texture, recipe));
        });
    }

    /**
     * The dynamic item renderer consumes the PNG directly. Pixelize before
     * storing/syncing it so the model's 1024px source never becomes a huge
     * in-game item texture.
     */
    private static byte[] pixelizeGeneratedItemTexture(byte[] sourcePng) {
        try {
            BufferedImage source = ImageIO.read(new ByteArrayInputStream(sourcePng));
            if (source == null) {
                throw new IllegalArgumentException("The generated item image is not a readable PNG.");
            }
            BufferedImage sprite = SpritePixelizer.pixelizeGuaranteed(source);
            LegacyModEncoder.Encoded encoded = LegacyModEncoder.encode(sprite)
                    .orElseThrow(() -> new IllegalStateException(
                            "Could not safely encode the pixel-art sprite for the existing texture pipeline."));
            System.out.println("[AICraft] Item sprite pixelized to "
                    + encoded.playerTexture().getWidth() + "x" + encoded.playerTexture().getHeight()
                    + " and verified through the legacy image processor"
                    + " (cell=" + encoded.cellSize() + ", seams=" + encoded.seams() + ")");
            return encoded.png();
        } catch (IOException error) {
            throw new IllegalStateException("Could not pixelize the generated item texture.", error);
        }
    }
}
