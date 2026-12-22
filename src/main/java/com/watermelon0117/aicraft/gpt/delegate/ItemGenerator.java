package com.watermelon0117.aicraft.gpt.delegate;

import com.watermelon0117.aicraft.common.AICraftingTableCommonConfigs;
import com.watermelon0117.aicraft.common.ItemStackArray;
import com.watermelon0117.aicraft.gpt.GeneratedItem;
import com.watermelon0117.aicraft.gpt.ProxyItemGenerator;
import com.watermelon0117.aicraft.gpt.opanai.GPTItemGenerator;

import java.util.Base64;
import java.util.concurrent.CompletableFuture;

public class ItemGenerator {
    GPTItemGenerator gptItemGenerator = new GPTItemGenerator();
    ProxyItemGenerator proxyItemGenerator = new ProxyItemGenerator();

    public CompletableFuture<GeneratedItem> generate(String id, String name, ItemStackArray recipe, String user) {
        if (AICraftingTableCommonConfigs.isOpenAIConfigured()) {
            return gptItemGenerator.generate(id, recipe, user).thenApply(res -> {
                byte[] texture = res.b64Tex() == null || res.b64Tex().isBlank()
                        ? null
                        : Base64.getDecoder().decode(res.b64Tex());
                GeneratedItem generated = GeneratedItem.fromJson(res.json(), id, name, texture);
                ItemStack transferred = com.watermelon0117.aicraft.gpt.CraftingDataTransfer
                        .apply(recipe, generated.itemStack());
                return new GeneratedItem(transferred, generated.rawTexture(), generated.shapeless());
            });
        } else {
            return proxyItemGenerator.generate(id, name, recipe, user).thenApply(generated -> {
                ItemStack transferred = com.watermelon0117.aicraft.gpt.CraftingDataTransfer
                        .apply(recipe, generated.itemStack());
                return new GeneratedItem(transferred, generated.rawTexture(), generated.shapeless());
            });
        }
    }
}
