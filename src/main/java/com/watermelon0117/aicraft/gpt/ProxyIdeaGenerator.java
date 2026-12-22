package com.watermelon0117.aicraft.gpt;

import com.watermelon0117.aicraft.common.ItemStackArray;

import java.util.concurrent.CompletableFuture;

public class ProxyIdeaGenerator {
    JsonHttpClient<IdeaRequest, ItemIdeas> client = new JsonHttpClient<>("https://mod.aicraftingtable.com/ideas", ItemIdeas.class);

    public CompletableFuture<ItemIdeas> generate(ItemStackArray recipe, String lang, String user) {
        IdeaRequest request = new IdeaRequest(
                recipe.getDisplayNames(), recipe.getDetailedDescriptions(), lang, new String[]{});
        return client.send(request, user);
    }

    public record IdeaRequest(String[] craftingGrid, String[] ingredientData, String lang, String[] banList) {
    }
}
