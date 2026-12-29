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
        return generate(id, name, recipe, user, requiredImplementationId, "");
    }

    public CompletableFuture<GeneratedItem> generate(
            String id, String name, ItemStackArray recipe, String user,
            String requiredImplementationId, String requestedOutputKind) {
        String outputKind = requestedOutputKind == null || requestedOutputKind.isBlank()
                ? "" : ItemIdeas.normalizeOutputKind(requestedOutputKind);
        if ("block".equals(outputKind)) {
            return CompletableFuture.failedFuture(new IllegalArgumentException(
                    "Block output must use the dedicated AICraft block generator."));
        }
        if (("armor".equals(outputKind) || "tool".equals(outputKind) || "elytra".equals(outputKind))
                && (requiredImplementationId == null || requiredImplementationId.isBlank())) {
            return CompletableFuture.failedFuture(new IllegalStateException(
                    "The legacy proxy returned no exact implementation for " + outputKind
                            + " output. This family requires a registered matching template; it will not be downgraded to a generic item."));
        }

        return request(id, name, recipe, user).thenApply(itemRespond -> {
            byte[] bytes = decodeImage(itemRespond);
            String json = itemRespond.json;
            com.google.gson.JsonObject object =
                    com.google.gson.JsonParser.parseString(json).getAsJsonObject();
            if (requiredImplementationId != null && !requiredImplementationId.isBlank()) {
                object.addProperty("implementation_type", "item");
                object.addProperty("implementation_id", requiredImplementationId);
            } else if ("food".equals(outputKind) || "brush".equals(outputKind)) {
                // The original public provider schema has no output-kind field.
                // Force only legacy adapters whose exact behavior already exists.
                object.addProperty("implementation_type", "legacy");
                object.addProperty("implementation_id", outputKind);
                object.addProperty("item_class", outputKind);
            }
            if (!outputKind.isBlank()) object.addProperty("output_kind", outputKind);
            GeneratedItem generated = GeneratedItem.fromJson(
                    object.toString(), id, name, bytes, recipe);
            if ("food".equals(outputKind)
                    && !(generated.itemStack().getItem() instanceof com.watermelon0117.aicraft.items.MainFoodItem)) {
                throw new IllegalStateException("The selected food idea did not resolve to a real AICraft consumable.");
            }
            if ("brush".equals(outputKind)
                    && !(generated.itemStack().getItem() instanceof net.minecraft.world.item.BrushItem)) {
                throw new IllegalStateException("The selected brush idea did not resolve to a real AICraft BrushItem.");
            }
            if ("armor".equals(outputKind)
                    && !(generated.itemStack().getItem() instanceof com.watermelon0117.aicraft.items.AICraftArmorItem)) {
                throw new IllegalStateException("The selected armor template did not resolve to an AICraft armor output.");
            }
            return generated;
        });
    }
    /**
     * The remote 2.0.0 provider is item-oriented. Preserve its existing request
     * and image response, but route explicit block concepts through AICraft's
     * own dynamic block installer instead of creating a generic MainItem.
     */
    public CompletableFuture<GeneratedItem> generateBlock(
            String id, String name, ItemStackArray recipe, String user, String requestedBlockId) {
        return request(id, name, recipe, user).thenApply(response -> {
            byte[] image = decodeImage(response);
            if (image == null || image.length == 0) {
                throw new IllegalArgumentException(
                        "The configured AICraft provider returned no image for this block. The result was not downgraded to an ordinary item.");
            }
            com.watermelon0117.aicraft.gpt.opanai.ItemResult itemResult =
                    new com.google.gson.Gson().fromJson(response.json, com.watermelon0117.aicraft.gpt.opanai.ItemResult.class);
            boolean shapeless = itemResult != null && itemResult.is_shapeless_crafting;
            String templateId = BlockOutputIntent.selectTemplateRegistryId(name, requestedBlockId);
            GeneratedBlock block;
            try {
                block = BlockOutputIntent.fromProxyImage(name, image, shapeless, templateId);
            } catch (java.io.IOException error) {
                throw new IllegalArgumentException("Could not convert the existing provider image into a block texture.", error);
            }
            return new GeneratedItem(net.minecraft.world.item.ItemStack.EMPTY, null, block.shapeless(), block);
        });
    }

    private CompletableFuture<ItemRespond> request(
            String id, String name, ItemStackArray recipe, String user) {
        if (recipe == null || recipe.isEmpty()) {
            return CompletableFuture.failedFuture(
                    new IllegalArgumentException("Cannot generate a result from an empty recipe."));
        }
        return client.send(new ItemRequest(recipe.getDisplayNames(), id, name), user)
                .thenApply(response -> {
                    if (response == null || response.json == null || response.json.isBlank()) {
                        throw new IllegalArgumentException(
                                "The configured AICraft provider returned an empty item result.");
                    }
                    return response;
                });
    }

    private static byte[] decodeImage(ItemRespond response) {
        if (response == null || response.b64Image == null || response.b64Image.isBlank()) return null;
        try {
            return Base64.getDecoder().decode(response.b64Image);
        } catch (IllegalArgumentException error) {
            throw new IllegalArgumentException(
                    "The configured AICraft provider returned invalid texture data.", error);
        }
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
