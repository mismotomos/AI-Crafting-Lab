package com.watermelon0117.aicraft.gpt.delegate;

import com.watermelon0117.aicraft.common.AICraftingTableCommonConfigs;
import com.watermelon0117.aicraft.common.ItemStackArray;
import com.watermelon0117.aicraft.common.CraftVariationHistorySavedData;
import com.watermelon0117.aicraft.common.CraftVariationHistorySavedData.VariationContext;
import com.watermelon0117.aicraft.common.CraftVariationHistorySavedData.CraftExampleContext;
import com.watermelon0117.aicraft.gpt.GeneratedBlock;
import com.watermelon0117.aicraft.gpt.GeneratedItem;
import com.watermelon0117.aicraft.gpt.GeneratedItemClassRegistry;
import com.watermelon0117.aicraft.gpt.BlockOutputIntent;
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
        return generate(id, name, recipe, user, requiredImplementationId,
                variationContext, CraftExampleContext.none());
    }

    public CompletableFuture<GeneratedItem> generate(
            String id, String name, ItemStackArray recipe, String user,
            String requiredImplementationId, VariationContext variationContext,
            CraftExampleContext craftExamples) {
        VariationContext safeVariationContext = variationContext == null
                ? VariationContext.none() : variationContext;
        CraftExampleContext safeCraftExamples = craftExamples == null
                ? CraftExampleContext.none() : craftExamples;
        boolean localOpenAIConfigured = AICraftingTableCommonConfigs.isOpenAIConfigured();
        boolean blockRequested = BlockOutputIntent.requestsBlockOutput(name, requiredImplementationId);
        String blockTemplateId = blockRequested
                ? BlockOutputIntent.selectTemplateRegistryId(name, requiredImplementationId) : "";

        // Block concepts have a separate AICraft BlockItem output path. Do not
        // send them through the legacy item-only response parser: that path
        // creates MainItem and can only report Block placement as MISSING.
        if (blockRequested) {
            if (!localOpenAIConfigured) {
                return proxyItemGenerator.generateBlock(
                        id, name, recipe, user, blockTemplateId);
            }
            return gptBlockGenerator.generate(name, recipe, user, blockTemplateId, safeCraftExamples)
                    .thenApply(optional -> {
                        GeneratedBlock block = optional.orElseThrow(() -> new IllegalArgumentException(
                                "The block generator classified this explicit block request as an item. "
                                        + "No ordinary item was created."));
                        return new GeneratedItem(ItemStack.EMPTY, null, block.shapeless(), block);
                    });
        }

        // Preserve the original 2.0.0 provider fallback for non-block concepts.
        // Its ItemStack and PNG still use the original table/result flow.
        if (!localOpenAIConfigured) {
            return proxyItemGenerator.generate(id, name, recipe, user, requiredImplementationId)
                    .thenApply(generated -> {
                        if (generated == null) {
                            throw new IllegalStateException("The legacy item provider returned no generated result.");
                        }
                        return new GeneratedItem(generated.itemStack(), generated.rawTexture(),
                                generated.shapeless(), generated.generatedBlock());
                    });
        }

        return gptItemGenerator.generate(
                id, recipe, user, requiredImplementationId, safeVariationContext, safeCraftExamples).thenCompose(response -> {
            if (GeneratedItemClassRegistry.isGeneratedBlockAdapter(response.json())) {
                // Keep planning and image generation separate from world mutation.
                // SSelectIdeaPacket installs the resulting block on the server thread.
                String plannedBlockTemplateId = response.json() == null
                        ? "" : response.json().implementation_id;
                return gptBlockGenerator.generate(name, recipe, user, plannedBlockTemplateId, safeCraftExamples).thenApply(optional -> {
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
