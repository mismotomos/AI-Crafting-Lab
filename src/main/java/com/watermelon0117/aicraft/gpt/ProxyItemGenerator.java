package com.watermelon0117.aicraft.gpt;

import com.watermelon0117.aicraft.common.ItemStackArray;

import java.util.Base64;
import java.util.concurrent.CompletableFuture;

public class ProxyItemGenerator {
    JsonHttpClient<ItemRequest, ItemRespond> client = new JsonHttpClient<>("https://mod.aicraftingtable.com/textures", ItemRespond.class);

    public CompletableFuture<GeneratedItem> generate(String id, String name, ItemStackArray recipe, String user) {
        return generate(id, name, recipe, user, "");
    }

    /**
     * Original provider fallback. A non-empty candidate ID comes from local
     * mechanic inspection on the exact idea/recipe; it is resolved through the
     * same live-registry template path as the local GPT provider.
     */
    public CompletableFuture<GeneratedItem> generate(
            String id, String name, ItemStackArray recipe, String user,
            String requiredImplementationId) {
        if (recipe == null || recipe.isEmpty()) {
            return CompletableFuture.failedFuture(
                    new IllegalArgumentException("Cannot generate an item from an empty recipe."));
        }
        ItemRequest request = new ItemRequest(recipe.getDisplayNames(), id, name);
        return client.send(request, user).thenApply(itemRespond -> {
            if (itemRespond == null || itemRespond.json == null || itemRespond.json.isBlank()) {
                throw new IllegalArgumentException("The configured AICraft provider returned an empty item result.");
            }
            byte[] bytes = null;
            if (itemRespond.b64Image != null && !itemRespond.b64Image.isBlank()) {
                try {
                    bytes = Base64.getDecoder().decode(itemRespond.b64Image);
                } catch (IllegalArgumentException error) {
                    throw new IllegalArgumentException("The configured AICraft provider returned invalid texture data.", error);
                }
            }
            String json = itemRespond.json;
            if (requiredImplementationId != null && !requiredImplementationId.isBlank()) {
                com.google.gson.JsonObject object = com.google.gson.JsonParser.parseString(json).getAsJsonObject();
                object.addProperty("implementation_type", "item");
                object.addProperty("implementation_id", requiredImplementationId);
                json = object.toString();
            }
            return GeneratedItem.fromJson(json, id, name, bytes, recipe);
        });
    }
    public record ItemRequest(String[] craftingGrid, String id, String name) {
    }
    public static class ItemRespond {
        String b64Image;
        String json;
        public ItemRespond(String b64Image, String json) {
            this.b64Image = b64Image;
            this.json = json;
        }
    }
}
