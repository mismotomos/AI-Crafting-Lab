package com.watermelon0117.aicraft.gpt.delegate;

import com.watermelon0117.aicraft.common.AICraftingTableCommonConfigs;
import com.watermelon0117.aicraft.common.ItemStackArray;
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

    public CompletableFuture<GeneratedItem> generate(String id, String name, ItemStackArray recipe, String user) {
        // A remote legacy proxy does not receive live registry and stack evidence.
        if (!AICraftingTableCommonConfigs.isOpenAIConfigured()) {
            return CompletableFuture.failedFuture(new IllegalStateException(
                    "Verified item generation requires a local OpenAI API key. Set it in the aicraft common config."));
        }

        return gptItemGenerator.generate(id, recipe, user).thenCompose(response -> {
            if (GeneratedItemClassRegistry.isGeneratedBlockAdapter(response.json())) {
                // Keep planning and image generation separate from world mutation.
                // SSelectIdeaPacket installs the resulting block on the server thread.
                return gptBlockGenerator.generate(name, recipe, user).thenApply(optional -> {
                    GeneratedBlock block = optional.orElseThrow(() -> new IllegalArgumentException(
                            "The block adapter was selected, but the block judge classified the result as an item. "
                                    + "Regenerate and choose an actual item implementation for this recipe."));
                    return new GeneratedItem(ItemStack.EMPTY, null, block.shapeless(), block);
                });
            }

            byte[] texture = response.b64Tex() == null || response.b64Tex().isBlank()
                    ? null
                    : Base64.getDecoder().decode(response.b64Tex());
            return CompletableFuture.completedFuture(
                    GeneratedItem.fromJson(response.json(), id, name, texture, recipe));
        });
    }
}
