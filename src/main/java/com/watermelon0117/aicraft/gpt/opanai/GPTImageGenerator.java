package com.watermelon0117.aicraft.gpt.opanai;

import com.watermelon0117.aicraft.common.AICraftingTableCommonConfigs;
import com.watermelon0117.aicraft.gpt.BuiltInCraftingAI;
import java.util.concurrent.CompletableFuture;

public class GPTImageGenerator {
    private final OpenAIImageClient imgClient = new OpenAIImageClient();


    public CompletableFuture<String> generateBlockSheet(String name, String prompt) {
        if (AICraftingTableCommonConfigs.usesBuiltInAI()) {
            return CompletableFuture.completedFuture(
                    BuiltInCraftingAI.generateLocalSpriteBase64(name + " " + prompt, null, false));
        }
        return imgClient.generateAsync(prompt + "\\nBlock name: " + name,
                "1024x1024", "opaque", "low", AICraftingTableCommonConfigs.imageQuality());
    }

    public CompletableFuture<String> generateBlockCross(String name, String prompt) {
        if (AICraftingTableCommonConfigs.usesBuiltInAI()) {
            return CompletableFuture.completedFuture(
                    BuiltInCraftingAI.generateLocalSpriteBase64(name + " " + prompt, null, true));
        }
        return imgClient.generateAsync(prompt + "\\nBlock name: " + name,
                "1024x1024", "transparent", "low", AICraftingTableCommonConfigs.imageQuality());
    }

    public CompletableFuture<String> generateItem(String name, String description) {
        return generateItem(name, description, "");
    }

    public CompletableFuture<String> generateItem(String name, String description, String inputContext) {
        if (AICraftingTableCommonConfigs.usesBuiltInAI()) {
            return CompletableFuture.completedFuture(BuiltInCraftingAI.generateLocalSpriteBase64(
                    name + " " + description + " " + inputContext, null, true));
        }
        String prompt = "Create one Minecraft Java Edition mod item sprite. "
                + "The final in-game art must look like a high-quality Minecraft resource-pack item icon: "
                + "crisp pixel art on a 16x16 pixel grid (use a few larger pixel clusters only when the shape genuinely needs them), "
                + "blocky silhouette, simple readable palette, deliberate pixel outlines, no anti-aliased painting, "
                + "no photorealism, no smooth gradients, no 3D render, no UI, no text, and no watermark. "
                + "Center one isolated item on a transparent background.\n"
                + "Item concept: " + name + ".\n"
                + "Visual description: " + description + ".\n"
                + "Crafting input data (text only; do not invent state that is not present): " + inputContext + ".\n"
                + "When an existing item or book is being modified, preserve its original silhouette, palette, and recognizable identity; "
                + "change only the smallest visual detail needed to show the new state (for example, open versus sealed book). "
                + "Do not redesign the entire item. Produce a single sprite, not a sheet.";
        return imgClient.generateAsync(prompt, "1024x1024", "transparent", "low", AICraftingTableCommonConfigs.imageQuality());
    }
}
