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
        return generate(recipe, lang, user, "auto");
    }

    /**
     * An explicit family is applied server-side to all three ideas before the
     * client sees them. AUTO keeps the original provider-specific inference.
     */
    public CompletableFuture<ItemIdeas> generate(
            ItemStackArray recipe, String lang, String user, String requestedOutputKind) {
        String requested = requestedOutputKind == null || requestedOutputKind.isBlank()
                ? "auto" : requestedOutputKind.trim().toLowerCase(java.util.Locale.ROOT);
        boolean forced = !"auto".equals(requested);
        if (forced) {
            requested = ItemIdeas.normalizeOutputKind(requested);
        }

        if (!AICraftingTableCommonConfigs.isOpenAIConfigured()) {
            final String outputKind = requested;
            return proxyIdeaGenerator.generate(recipe, lang, user).thenApply(ideas -> {
                if (ideas == null) {
                    throw new IllegalArgumentException("The configured AICraft provider returned no ideas.");
                }
                // The legacy endpoint does not return output_kinds. AUTO uses
                // its historic name inference; an explicit UI selection wins.
                ideas.inferLegacyOutputKinds();
                if (!forced) ideas.enforceRecipeSupportedOutputFamilies(recipe);
                if (forced) {
                    ideas.applyOutputKindOverride(outputKind);
                }
                ideas.analyzeMechanics(recipe);
                return ideas;
            });
        }

        if (!forced) {
            return gptIdeaGenerator.generate(recipe, lang, user);
        }
        final String outputKind = requested;
        return gptIdeaGenerator.generate(recipe, lang, user).thenApply(ideas -> {
            if (ideas == null) {
                throw new IllegalArgumentException("The configured AICraft idea generator returned no ideas.");
            }
            ideas.applyOutputKindOverride(outputKind);
            // Re-run validation against the forced family so candidate IDs are
            // resolved from the correct ITEM or BLOCK registry.
            ideas.analyzeMechanics(recipe);
            return ideas;
        });
    }
}
