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
                    "The configured AI provider is unavailable. Check the bundled Qwen3 package or remote provider settings."));
        }

        ItemStackArray safeRecipe;
        try {
            safeRecipe = recipe == null ? new ItemStackArray() : ItemStackArray.deepCopy(recipe);
        } catch (RuntimeException error) {
            return CompletableFuture.failedFuture(new IllegalArgumentException(
                    "The crafting grid is null or malformed; expected exactly nine ItemStack slots.", error));
        }
        String requestedName = name == null || name.isBlank() ? "Crafted item" : name.trim();
        String generatedId = id == null || id.isBlank()
                ? requestedName.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9_]+", "_")
                : id.trim();
        String safeUser = user == null ? "" : user;
        String generatedName = RecipeNameResolver.resolve(requestedName, safeRecipe);
        String liveRecipeKnowledge = CraftingKnowledgeBase.describe(level, safeRecipe);

        // Route placeable construction concepts and supported block silhouettes
        // directly into the AICraft block pipeline. Do not send a BlockItem
        // template through the ordinary meta-item generator.
        if ("aicraft:ai_block".equals(requiredImplementationId)
                || CraftIntentClassifier.requiresGeneratedBlock(generatedName, safeRecipe, "")) {
            return gptBlockGenerator.generate(generatedName, safeRecipe, safeUser, liveRecipeKnowledge, customPrompt)
                    .thenApply(optional -> {
                        GeneratedBlock block = optional.orElseThrow(() -> new IllegalArgumentException(
                                "The AI classified this requested generated block as an item. "
                                        + "Regenerate and choose an item concept or a block-shaped idea."));
                        return new GeneratedItem(ItemStack.EMPTY, null, block.shapeless(), block);
                    });
        }

        return gptItemGenerator.generate(
                        generatedId, generatedName, safeRecipe, safeUser,
                        requiredImplementationId, liveRecipeKnowledge, customPrompt)
                .thenCompose(response -> {
            if (response == null || response.json() == null) {
                return CompletableFuture.failedFuture(new IllegalStateException(
                        "The AI returned a null item-generation result or missing structured item data."));
            }
            if (GeneratedItemClassRegistry.isGeneratedBlockAdapter(response.json())) {
                // Keep planning and image generation separate from world mutation.
                // SSelectIdeaPacket installs the resulting block on the server thread.
                return gptBlockGenerator.generate(
                        generatedName, safeRecipe, safeUser, liveRecipeKnowledge, customPrompt).thenApply(optional -> {
                    GeneratedBlock block = optional.orElseThrow(() -> new IllegalArgumentException(
                            "The block adapter was selected, but the block judge classified the result as an item. "
                                    + "Regenerate and choose an actual item implementation for this recipe."));
                    return new GeneratedItem(ItemStack.EMPTY, null, block.shapeless(), block);
                });
            }

            byte[] texture = null;
            if (response.b64Tex() != null && !response.b64Tex().isBlank()) {
                try {
                    texture = Base64.getDecoder().decode(response.b64Tex());
                    if (texture.length == 0) texture = null;
                } catch (IllegalArgumentException invalidTexture) {
                    System.err.println("[AICraft] AI returned invalid texture base64; using native pixel-art fallback: "
                            + invalidTexture.getClass().getSimpleName());
                }
            }
            if (texture != null) {
                try {
                    texture = pixelizeGeneratedItemTexture(texture);
                } catch (RuntimeException invalidImage) {
                    System.err.println("[AICraft] Generated image could not be decoded/pixelized; "
                            + "using recipe-aware native sprite fallback: "
                            + invalidImage.getClass().getSimpleName());
                    texture = null;
                }
            }
            if (texture == null && GeneratedItemClassRegistry.usesGeneratedTexture(response.json())
                    && !safeRecipe.hasBookModifierWithTarget()) {
                // A new dynamic AICraft item must never reach the renderer
                // without a unique per-result sprite. Use the local pixel-art
                // renderer only as a deterministic fallback when image output
                // was not provided by the configured visual stage.
                texture = Base64.getDecoder().decode(BuiltInCraftingAI.generateLocalSpriteBase64(
                        generatedName + " " + response.json().visual_description, safeRecipe, true));
                texture = pixelizeGeneratedItemTexture(texture);
            }
            return CompletableFuture.completedFuture(
                    GeneratedItem.fromJson(response.json(), generatedId, generatedName, texture, safeRecipe));
        });
    }

    /**
     * The dynamic item renderer consumes the PNG directly. Pixelize before
     * storing/syncing it so the model's 1024px source never becomes a huge
     * in-game item texture.
     */
    private static int[] visibleContentBounds(BufferedImage image) {
        if (image == null) return new int[]{0, 0, 0, 0};
        int minX = image.getWidth();
        int minY = image.getHeight();
        int maxX = -1;
        int maxY = -1;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if ((image.getRGB(x, y) >>> 24) == 0) continue;
                minX = Math.min(minX, x);
                minY = Math.min(minY, y);
                maxX = Math.max(maxX, x);
                maxY = Math.max(maxY, y);
            }
        }
        return maxX < minX || maxY < minY
                ? new int[]{0, 0, 0, 0}
                : new int[]{minX, minY, maxX - minX + 1, maxY - minY + 1};
    }

    private static byte[] pixelizeGeneratedItemTexture(byte[] sourcePng) {
        if (sourcePng == null || sourcePng.length == 0) {
            throw new IllegalArgumentException("The generated item PNG is null or empty.");
        }
        try {
            BufferedImage source = ImageIO.read(new ByteArrayInputStream(sourcePng));
            if (source == null) {
                throw new IllegalArgumentException("The generated item image is not a readable PNG.");
            }
            BufferedImage recovered = SpritePixelizer.pixelizeGuaranteed(source);
            BufferedImage sprite = SpritePixelizer.fitNativeInventoryIcon(recovered);
            java.util.Optional<LegacyModEncoder.Encoded> legacy = LegacyModEncoder.encode(sprite);
            if (legacy.isPresent()) {
                LegacyModEncoder.Encoded encoded = legacy.get();
                int[] content = visibleContentBounds(encoded.playerTexture());
                System.out.println("[AICraft] Item sprite normalized to "
                        + encoded.playerTexture().getWidth() + "x" + encoded.playerTexture().getHeight()
                        + " with " + content[2] + "x" + content[3] + " visible pixels; legacy round-trip verified"
                        + " (cell=" + encoded.cellSize() + ", seams=" + encoded.seams() + ")");
                return encoded.png();
            }

            // The current dynamic renderer accepts the direct native sprite.
            // If legacy colour-key encoding cannot reproduce an unusual palette,
            // keep the readable 16x16 texture rather than failing the whole craft.
            try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
                if (!ImageIO.write(sprite, "png", output)) {
                    throw new IOException("PNG writer is unavailable for the normalized item sprite.");
                }
                System.out.println("[AICraft] Item sprite normalized to 16x16; direct renderer fallback used.");
                return output.toByteArray();
            }
        } catch (IOException error) {
            throw new IllegalStateException("Could not pixelize the generated item texture.", error);
        }
    }
}
