package com.watermelon0117.aicraft.gpt.delegate;

import com.watermelon0117.aicraft.common.AICraftingTableCommonConfigs;
import com.watermelon0117.aicraft.common.ItemStackArray;
import com.watermelon0117.aicraft.common.LegacyModEncoder;
import com.watermelon0117.aicraft.common.SpritePixelizer;
import com.watermelon0117.aicraft.gpt.GeneratedBlock;
import com.watermelon0117.aicraft.gpt.GeneratedItem;
import com.watermelon0117.aicraft.gpt.GeneratedItemClassRegistry;
import com.watermelon0117.aicraft.gpt.RecipeNameResolver;
import com.watermelon0117.aicraft.gpt.CraftIntentClassifier;
import com.watermelon0117.aicraft.gpt.CraftingKnowledgeBase;
import com.watermelon0117.aicraft.gpt.BuiltInCraftingAI;
import net.minecraft.server.level.ServerLevel;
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

    public CompletableFuture<GeneratedItem> generate(String id, String name, ItemStackArray recipe, String user) {
        return generate(id, name, recipe, user, "");
    }

    public CompletableFuture<GeneratedItem> generate(
            String id, String name, ItemStackArray recipe, String user,
            String requiredImplementationId) {
        return generate(id, name, recipe, user, requiredImplementationId, null);
    }

    public CompletableFuture<GeneratedItem> generate(
            String id, String name, ItemStackArray recipe, String user,
            String requiredImplementationId, ServerLevel level) {
        return generate(id, name, recipe, user, requiredImplementationId, level, "");
    }

    public CompletableFuture<GeneratedItem> generate(
            String id, String name, ItemStackArray recipe, String user,
            String requiredImplementationId, ServerLevel level, String customPrompt) {
        if (!AICraftingTableCommonConfigs.isOpenAIConfigured()) {
            return CompletableFuture.failedFuture(new IllegalStateException(
                    "The bundled Qwen3 model/runtime is missing. Install the complete AI bundle beside the mods folder."));
        }
        // A remote legacy proxy does not receive live registry and stack evidence.
        if (!AICraftingTableCommonConfigs.isOpenAIConfigured()) {
            return CompletableFuture.failedFuture(new IllegalStateException(
                    "Item generation requires the bundled Qwen3 AI package or a configured remote provider."));
        }

        String generatedName = RecipeNameResolver.resolve(name, recipe);
        String liveRecipeKnowledge = CraftingKnowledgeBase.describe(level, recipe);

        // Route placeable construction concepts and supported block silhouettes
        // directly into the AICraft block pipeline. Do not send a BlockItem
        // template through the ordinary meta-item generator.
        if ("aicraft:ai_block".equals(requiredImplementationId)
                || CraftIntentClassifier.requiresGeneratedBlock(generatedName, recipe, "")) {
            return gptBlockGenerator.generate(generatedName, recipe, user, liveRecipeKnowledge, customPrompt)
                    .thenApply(optional -> {
                        GeneratedBlock block = optional.orElseThrow(() -> new IllegalArgumentException(
                                "The AI classified this requested generated block as an item. "
                                        + "Regenerate and choose an item concept or a block-shaped idea."));
                        return new GeneratedItem(ItemStack.EMPTY, null, block.shapeless(), block);
                    });
        }

        return gptItemGenerator.generate(
                        id, generatedName, recipe, user, requiredImplementationId, liveRecipeKnowledge, customPrompt)
                .thenCompose(response -> {
            if (GeneratedItemClassRegistry.isGeneratedBlockAdapter(response.json())) {
                // Keep planning and image generation separate from world mutation.
                // SSelectIdeaPacket installs the resulting block on the server thread.
                return gptBlockGenerator.generate(
                        generatedName, recipe, user, liveRecipeKnowledge, customPrompt).thenApply(optional -> {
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
            } else if (GeneratedItemClassRegistry.usesGeneratedTexture(response.json())
                    && !(recipe != null && recipe.hasBookModifierWithTarget())) {
                // A new dynamic AICraft item must never reach the renderer
                // without a unique per-result sprite. Use the local pixel-art
                // renderer only as a deterministic fallback when image output
                // was not provided by the configured visual stage.
                texture = Base64.getDecoder().decode(BuiltInCraftingAI.generateLocalSpriteBase64(
                        generatedName + " " + response.json().visual_description, recipe, true));
                texture = pixelizeGeneratedItemTexture(texture);
            }
            return CompletableFuture.completedFuture(
                    GeneratedItem.fromJson(response.json(), id, generatedName, texture, recipe));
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
