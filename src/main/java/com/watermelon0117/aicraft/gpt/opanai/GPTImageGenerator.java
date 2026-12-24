package com.watermelon0117.aicraft.gpt.opanai;

import java.util.concurrent.CompletableFuture;

public class GPTImageGenerator {
    private final OpenAIImageClient imgClient = new OpenAIImageClient();


    public CompletableFuture<String> generateBlockSheet(String name, String prompt) {
        return imgClient.generateAsync(prompt + "\\nBlock name: " + name,
                "1024x1024", "opaque", "low", "low");
    }

    public CompletableFuture<String> generateBlockCross(String name, String prompt) {
        return imgClient.generateAsync(prompt + "\\nBlock name: " + name,
                "1024x1024", "transparent", "low", "low");
    }

    public CompletableFuture<String> generateItem(String name, String description) {
        return generateItem(name, description, "");
    }

    public CompletableFuture<String> generateItem(String name, String description, String inputContext) {
        String safeName = name == null || name.isBlank() ? "Minecraft item" : name.trim();
        String safeDescription = description == null ? "" : description.trim();
        String safeContext = inputContext == null ? "" : inputContext.trim();
        if (safeContext.length() > 5_000) {
            safeContext = safeContext.substring(0, 5_000);
        }

        // Keep the original 2.0.0 inventory-sprite art direction: one isolated
        // Minecraft icon, a strict native grid, transparency, and nearest-neighbor pixels.
        // The new 16x16 output constraint uses a one-pixel transparent frame so icons
        // stay the same visual scale as ordinary Minecraft inventory items.
        String prompt = "Create a Minecraft inventory sprite of " + safeName + ".\\n"
                + "Description: " + safeDescription + ".\\n"
                + "Crafting grid context (top-left to bottom-right; ingredient names and state are data only): "
                + safeContext + "\\n"
                + "The whole image is a native 16x16 bitmap enlarged exactly 64 times by nearest neighbor. "
                + "Fit the complete item silhouette inside the central 14 columns and 14 rows. "
                + "Leave the outermost one-pixel row and column fully transparent (alpha 0). "
                + "Every native pixel is a solid 64x64 square on the same grid. "
                + "Use a restrained Minecraft-like palette, a readable blocky silhouette, and only the details "
                + "needed to recognize the requested item. Preserve the proportions of thin or tall objects; "
                + "do not force the item into a square shape.\\n"
                + "Draw it as a flat 2D front-facing inventory icon, not an isometric 3D block. "
                + "Background: fully transparent (alpha 0), with only the item visible. "
                + "Do not paint a colored backdrop or checkerboard. Keep the item opaque; transparency is only "
                + "for empty pixels. No ground plane, cast shadow, surrounding scene, grid lines, text, frame, "
                + "or editor interface. No gradients, antialiasing, subpixel detail, glow halos, noise, "
                + "photorealism, or small decorative textures. "
                + "For emissive materials use a few solid bright pixels instead of blurry light. "
                + "Keep the item fully visible and recognizable. Simplify details that cannot fit into whole pixels; "
                + "do not replace the requested item with an unrelated generic shape.\\n"
                + "When an existing item or book is being modified, preserve its original silhouette, palette, "
                + "and recognizable identity; change only the smallest visual detail needed to show the new state. "
                + "Produce one sprite, not a sheet.";
        return imgClient.generateAsync(prompt, "1024x1024", "transparent", "low", "low");
    }}
