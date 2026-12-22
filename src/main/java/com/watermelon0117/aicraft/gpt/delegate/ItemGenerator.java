package com.watermelon0117.aicraft.gpt.delegate;

import com.watermelon0117.aicraft.common.AICraftingTableCommonConfigs;
import com.watermelon0117.aicraft.common.ItemStackArray;
import com.watermelon0117.aicraft.gpt.GeneratedItem;
import com.watermelon0117.aicraft.gpt.opanai.GPTItemGenerator;

import java.util.Base64;
import java.util.concurrent.CompletableFuture;

public class ItemGenerator {
    private final GPTItemGenerator gptItemGenerator = new GPTItemGenerator();

    public CompletableFuture<GeneratedItem> generate(String id, String name, ItemStackArray recipe, String user) {
        // The remote legacy proxy does not receive the live registry catalogue
        // or actual ItemStack component data. Refuse that path instead of
        // silently guessing and producing an unverified result.
        if (!AICraftingTableCommonConfigs.isOpenAIConfigured()) {
            return CompletableFuture.failedFuture(new IllegalStateException(
                    "Verified item generation requires a local OpenAI API key. Set it in the aicraft common config."));
        }

        return gptItemGenerator.generate(id, recipe, user).thenApply(response -> {
            byte[] texture = response.b64Tex() == null || response.b64Tex().isBlank()
                    ? null
                    : Base64.getDecoder().decode(response.b64Tex());
            return GeneratedItem.fromJson(response.json(), id, name, texture, recipe);
        });
    }
}
