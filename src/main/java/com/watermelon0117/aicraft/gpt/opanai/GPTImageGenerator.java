package com.watermelon0117.aicraft.gpt.opanai;

import com.watermelon0117.aicraft.common.AICraftingTableCommonConfigs;
import com.watermelon0117.aicraft.gpt.BuiltInCraftingAI;
import com.watermelon0117.aicraft.common.ItemStackArray;
import java.util.concurrent.CompletableFuture;

public class GPTImageGenerator {
    private final OpenAIImageClient imgClient = new OpenAIImageClient();


    public CompletableFuture<String> generateBlockSheet(String name, String prompt) {
        return generateBlockSheet(name, prompt, null, false);
    }

    public CompletableFuture<String> generateBlockSheet(
            String name, String prompt, ItemStackArray recipe) {
        return generateBlockSheet(name, prompt, recipe, false);
    }

    public CompletableFuture<String> generateBlockSheet(
            String name, String prompt, ItemStackArray recipe, boolean seeThrough) {
        String safeName = name == null || name.isBlank() ? "Minecraft block" : name.trim();
        String safePrompt = prompt == null ? "" : prompt.trim();
        if (AICraftingTableCommonConfigs.usesBuiltInAI()) {
            return CompletableFuture.completedFuture(
                    BuiltInCraftingAI.generateLocalBlockSheetBase64(
                            safeName + " " + safePrompt, recipe, seeThrough));
        }
        return imgClient.generateAsync(safePrompt + "\\nBlock name: " + safeName
                        + "\\nOrdered crafting grid:\\n" + recipeContext(recipe),
                "1024x1024", seeThrough ? "transparent" : "opaque",
                "low", AICraftingTableCommonConfigs.imageQuality());
    }

    public CompletableFuture<String> generateBlockCross(String name, String prompt) {
        return generateBlockCross(name, prompt, null);
    }

    public CompletableFuture<String> generateBlockCross(String name, String prompt, ItemStackArray recipe) {
        if (AICraftingTableCommonConfigs.usesBuiltInAI()) {
            return CompletableFuture.completedFuture(
                    BuiltInCraftingAI.generateLocalSpriteBase64(name + " " + prompt, recipe, true));
        }
        String safePrompt = prompt == null ? "" : prompt.trim();
        String safeName = name == null || name.isBlank() ? "Minecraft plant block" : name.trim();
        return imgClient.generateAsync(safePrompt + "\\nBlock name: " + safeName
                        + "\\nOrdered crafting grid:\\n" + recipeContext(recipe),
                "1024x1024", "transparent", "low", AICraftingTableCommonConfigs.imageQuality());
    }

    public CompletableFuture<String> generateItem(String name, String description) {
        return generateItem(name, description, "");
    }

    public CompletableFuture<String> generateItem(String name, String description, String inputContext) {
        return generateItem(name, description, null, inputContext);
    }

    public CompletableFuture<String> generateItem(
            String name, String description, ItemStackArray recipe, String inputContext) {
        String safeName = name == null || name.isBlank() ? "crafted Minecraft item" : name.trim();
        String safeDescription = description == null ? "" : description.trim();
        String safeContext = inputContext == null ? "" : inputContext.trim();
        if (AICraftingTableCommonConfigs.usesBuiltInAI()) {
            return CompletableFuture.completedFuture(BuiltInCraftingAI.generateLocalSpriteBase64(
                    safeName + " " + safeDescription + " " + safeContext, recipe, true));
        }
        String prompt = "Create one Minecraft Java Edition mod item sprite. "
                + "The final in-game art must look like a high-quality Minecraft resource-pack item icon: "
                + "crisp pixel art on a 16x16 pixel grid (use a few larger pixel clusters only when the shape genuinely needs them), "
                + "blocky silhouette, simple readable palette, deliberate pixel outlines, no anti-aliased painting, "
                + "no photorealism, no smooth gradients, no 3D render, no UI, no text, and no watermark. "
                + "Center one isolated item on a transparent background.\n"
                + "Item concept: " + safeName + ".\n"
                + "Visual description: " + safeDescription + ".\n"
                + "Crafting input data in exact 3x3 row-major order (text only; do not invent state): "
                + safeContext + ".\n"
                + "When an existing item or book is being modified, preserve its original silhouette, palette, and recognizable identity; "
                + "change only the smallest visual detail needed to show the new state (for example, open versus sealed book). "
                + "Do not redesign the entire item. Produce a single sprite, not a sheet.";
        return imgClient.generateAsync(prompt, "1024x1024", "transparent", "low", AICraftingTableCommonConfigs.imageQuality());
    }
    private static String recipeContext(ItemStackArray recipe) {
        if (recipe == null) return "No live ItemStack snapshot was supplied.";
        return String.join("\\n", recipe.getPromptDescriptions());
    }

}
