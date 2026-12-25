package com.watermelon0117.aicraft.gpt.delegate;

import com.watermelon0117.aicraft.common.AICraftingTableCommonConfigs;
import com.watermelon0117.aicraft.common.ItemStackArray;
import com.watermelon0117.aicraft.common.CraftVariationHistorySavedData.CraftExampleContext;
import com.watermelon0117.aicraft.gpt.ItemIdeas;
import com.watermelon0117.aicraft.gpt.opanai.GPTIdeaGenerator;

import java.util.concurrent.CompletableFuture;

public class IdeaGenerator {
    private final GPTIdeaGenerator gptIdeaGenerator = new GPTIdeaGenerator();
    private final com.watermelon0117.aicraft.gpt.ProxyIdeaGenerator proxyIdeaGenerator =
            new com.watermelon0117.aicraft.gpt.ProxyIdeaGenerator();

    public CompletableFuture<ItemIdeas> generate(ItemStackArray recipe, String lang, String user) {
        return generate(recipe, lang, user, CraftExampleContext.none());
    }

    public CompletableFuture<ItemIdeas> generate(
            ItemStackArray recipe, String lang, String user, CraftExampleContext examples) {
        // Keep the original public-provider request exactly unchanged. Retrieved
        // examples are fed only to the local GPT planner that supports the new
        // structured context field.
        if (!AICraftingTableCommonConfigs.isOpenAIConfigured()) {
            return proxyIdeaGenerator.generate(recipe, lang, user).thenApply(ideas -> {
                if (ideas == null) {
                    throw new IllegalArgumentException("The configured AICraft provider returned no ideas.");
                }
                ideas.analyzeMechanics(recipe);
                return ideas;
            });
        }
        return gptIdeaGenerator.generate(recipe, lang, user, examples);
    }
}
