package com.watermelon0117.aicraft.gpt.delegate;

import com.watermelon0117.aicraft.common.AICraftingTableCommonConfigs;
import com.watermelon0117.aicraft.common.ItemStackArray;
import com.watermelon0117.aicraft.gpt.ItemIdeas;
import com.watermelon0117.aicraft.gpt.opanai.GPTIdeaGenerator;
import net.minecraft.server.level.ServerLevel;

import java.util.concurrent.CompletableFuture;

public class IdeaGenerator {
    private final GPTIdeaGenerator gptIdeaGenerator = new GPTIdeaGenerator();

    public CompletableFuture<ItemIdeas> generate(ItemStackArray recipe, String lang, String user) {
        // The legacy proxy only receives display names. It cannot inspect
        // live components from every installed mod, so it must not be used
        // when accurate state-aware suggestions are requested.
        if (!AICraftingTableCommonConfigs.isOpenAIConfigured()) {
            return CompletableFuture.failedFuture(new IllegalStateException(
                    "Idea generation requires the bundled Qwen3 AI package or a configured remote provider."));
        }
        return gptIdeaGenerator.generate(recipe, lang, user);
    }

    public CompletableFuture<ItemIdeas> generate(
            ItemStackArray recipe, String lang, String user, ServerLevel level) {
        return generate(recipe, lang, user, level, "");
    }

    public CompletableFuture<ItemIdeas> generate(
            ItemStackArray recipe, String lang, String user, ServerLevel level, String customPrompt) {
        if (!AICraftingTableCommonConfigs.isOpenAIConfigured()) {
            return CompletableFuture.failedFuture(new IllegalStateException(
                    "Idea generation requires the bundled Qwen3 AI package or a configured remote provider."));
        }
        return gptIdeaGenerator.generate(recipe, lang, user, level, customPrompt);
    }
}
