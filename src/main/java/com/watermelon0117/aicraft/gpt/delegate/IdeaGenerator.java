package com.watermelon0117.aicraft.gpt.delegate;

import com.watermelon0117.aicraft.common.AICraftingTableCommonConfigs;
import com.watermelon0117.aicraft.common.ItemStackArray;
import com.watermelon0117.aicraft.gpt.ItemIdeas;
import com.watermelon0117.aicraft.gpt.opanai.GPTIdeaGenerator;

import java.util.concurrent.CompletableFuture;

public class IdeaGenerator {
    private final GPTIdeaGenerator gptIdeaGenerator = new GPTIdeaGenerator();
    private final com.watermelon0117.aicraft.gpt.ProxyIdeaGenerator proxyIdeaGenerator =
            new com.watermelon0117.aicraft.gpt.ProxyIdeaGenerator();

    public CompletableFuture<ItemIdeas> generate(ItemStackArray recipe, String lang, String user) {
        // Keep the 2.0.0 public-provider fallback for the original idea list.
        // Mechanic validation is then performed locally against the actual
        // ItemStack recipe, so the proxy cannot claim a mechanic is verified.
        if (!AICraftingTableCommonConfigs.isOpenAIConfigured()) {
            return proxyIdeaGenerator.generate(recipe, lang, user).thenApply(ideas -> {
                if (ideas == null) {
                    throw new IllegalArgumentException("The configured AICraft provider returned no ideas.");
                }
                // The original proxy response predates typed output kinds.
                // Keep its contract intact and infer only obvious legacy types.
                ideas.inferLegacyOutputKinds();
                ideas.analyzeMechanics(recipe);
                return ideas;
            });
        }
        return gptIdeaGenerator.generate(recipe, lang, user);
    }
}
