package com.watermelon0117.aicraft.gpt.delegate;

import com.watermelon0117.aicraft.common.AICraftingTableCommonConfigs;
import com.watermelon0117.aicraft.common.ItemStackArray;
import com.watermelon0117.aicraft.common.CraftVariationHistorySavedData.VariationContext;
import com.watermelon0117.aicraft.gpt.GeneratedBlock;
import com.watermelon0117.aicraft.gpt.GeneratedItem;
import com.watermelon0117.aicraft.gpt.GeneratedItemClassRegistry;
import com.watermelon0117.aicraft.gpt.opanai.GPTBlockGenerator;
import com.watermelon0117.aicraft.gpt.opanai.GPTItemGenerator;
import com.watermelon0117.aicraft.gpt.opanai.GPTItemGenerator.GPTItemGeneratorResult;

import net.minecraft.world.item.ItemStack;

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
        return generate(id, name, recipe, user, requiredImplementationId, VariationContext.none());
    }

    public CompletableFuture<GeneratedItem> generate(
            String id, String name, ItemStackArray recipe, String user,
            String requiredImplementationId, VariationContext variationContext) {
        VariationContext safeVariationContext = variationContext == null
                ? VariationContext.none() : variationContext;
        // Preserve the original 2.0.0 provider fallback when no local key is
        // configured. Local mechanic analysis still runs on the real recipe,
        // and any evidence-backed candidate is enforced through the same
        // server-side template resolver. Unsupported mechanics remain red.
        if (!AICraftingTableCommonConfigs.isOpenAIConfigured()) {
            return proxyItemGenerator.generate(id, name, recipe, user, requiredImplementationId)
                    .thenApply(generated -> {
                        if (generated == null) {
                            throw new IllegalStateException("The legacy item provider returned no generated result.");
                        }
                        // Preserve the provider's raw PNG. TextureManager owns the
                        // single final pixel-grid recovery and 16x16 normalization pass.
                        return new GeneratedItem(generated.itemStack(), generated.rawTexture(),
                                generated.shapeless(), generated.generatedBlock());
                    });
        }

        return gptItemGenerator.generate(
                id, recipe, user, requiredImplementationId, safeVariationContext).thenCompose(response -> {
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

            if (response == null || response.json() == null) {
                throw new IllegalStateException("The item planner returned no validated result.");
            }
            byte[] texture = response.b64Tex() == null || response.b64Tex().isBlank()
                    ? null
                    : Base64.getDecoder().decode(response.b64Tex());
            return CompletableFuture.completedFuture(
                    GeneratedItem.fromJson(response.json(), id, name, texture, recipe));
        });
    }


}
