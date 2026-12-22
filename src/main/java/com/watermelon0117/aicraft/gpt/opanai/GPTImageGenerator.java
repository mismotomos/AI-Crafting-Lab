package com.watermelon0117.aicraft.gpt.opanai;

import java.util.concurrent.CompletableFuture;

public class GPTImageGenerator {
    OpenAIImageClient imgClient = new OpenAIImageClient();

    public CompletableFuture<String> generateItem(String name, String desc) {
        String prompt = "Create one Minecraft Java Edition resource-pack item sprite. " +
                "Use crisp 16x16 pixel art; use 32x32 only when the subject genuinely needs extra detail. " +
                "Every pixel must align to a clean pixel grid with hard edges and a limited Minecraft-like palette. " +
                "Transparent background, centered single item, recognizable silhouette at inventory size. " +
                "No text, letters, UI, borders, glow, realistic rendering, gradients, or photographic texture. " +
                "Match the visual language of high-quality vanilla Minecraft and established Minecraft mods. " +
                "Do not draw a block unless the requested object is itself a placeable block. " +
                "Item concept: " + name + ". " + desc;
        return imgClient.generateAsync(prompt, "1024x1024", "transparent", "low", "low");
    }
}
