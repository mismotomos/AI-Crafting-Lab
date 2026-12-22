package com.watermelon0117.aicraft.gpt.opanai;

import com.watermelon0117.aicraft.common.ItemStackArray;
import com.watermelon0117.aicraft.gpt.ItemIdeas;

import java.util.Locale;
import java.util.concurrent.CompletableFuture;

public class GPTIdeaGenerator {
    private final String inst = "Given a 3x3 Minecraft crafting grid, generate exactly three plausible result ideas.\n"
            + "Use the actual item registry IDs, Java implementation classes, stack components, and stored data supplied below. "
            + "Do not infer battery charge, enchantments, durability, color, or other state from an item's picture or name alone.\n"
            + "Treat different top-row materials as distinct valid ingredients; do not require them to be identical.\n"
            + "When the shape is a tool pattern, at least one of the three suggestions MUST be that tool type. "
            + "For a mixed-material pickaxe pattern, at least one suggestion must be a pickaxe, not a decorative object.\n"
            + "Return concise Minecraft-style names, with no explanations or step-by-step reasoning.\n";

    private final BaseGPTIdeaGeneratorwParser generator =
            new BaseGPTIdeaGeneratorwParser("You are a Minecraft crafting recipe solver.", "gpt-4.1", 0.0);

    private String buildPrompt(ItemStackArray recipe, String lang) {
        String[] names = recipe.getDisplayNames();
        String[] details = recipe.getDetailedDescriptions();
        StringBuilder prompt = new StringBuilder(inst)
                .append("Target language: ").append(lang).append("\n")
                .append("Recipe (3x3 grid, slot order is row-major):\n");

        String[] positions = {"Top Left", "Top Middle", "Top Right", "Middle Left", "Center",
                "Middle Right", "Bottom Left", "Bottom Middle", "Bottom Right"};
        for (int i = 0; i < 9; i++) {
            prompt.append(positions[i]).append(": ").append(names[i]).append("\n")
                    .append("  Real stack data: ").append(details[i]).append("\n");
        }

        RecipeShapeMatcher.Match match = RecipeShapeMatcher.match(names);
        if (match != null) {
            prompt.append("Detected vanilla-like shape: ").append(match.shapeName())
                    .append("; materials: ").append(match.material()).append(".\n");
            if (match.shapeName().equals("Pickaxe")) {
                prompt.append("MANDATORY: one candidate must be a functional Pickaxe. The top material slots may be different materials. "
                        + "The two handle slots may be any stick-, rod-, shaft-, or handle-like registered items.\n");
            }
        }
        prompt.append("Generate exactly three useful result names. Do not claim mechanics based only on appearance.");
        return prompt.toString();
    }

    public CompletableFuture<ItemIdeas> generate(ItemStackArray recipe, String lang, String user) {
        RecipeShapeMatcher.Match match = RecipeShapeMatcher.match(recipe.getDisplayNames());
        return generator.generate(buildPrompt(recipe, lang), lang, user)
                .thenApply(ideas -> {
                    ItemIdeas result = ensureRequiredToolIdea(ideas, match, lang);
                    result.analyzeMechanics();
                    return result;
                });
    }

    private static ItemIdeas ensureRequiredToolIdea(ItemIdeas ideas, RecipeShapeMatcher.Match match, String lang) {
        if (ideas == null) ideas = new ItemIdeas();
        if (match == null || !match.shapeName().equals("Pickaxe")) return ideas;

        if (ideas.id != null) {
            for (String id : ideas.id) {
                if (id != null && id.toLowerCase(Locale.ROOT).contains("pickaxe")) return ideas;
            }
        }

        if (ideas.id == null || ideas.id.length < 3) ideas.id = new String[]{"", "", ""};
        if (ideas.names == null || ideas.names.length < 3) ideas.names = new String[]{"", "", ""};

        ideas.id[2] = "Mixed-Material Pickaxe";
        ideas.names[2] = lang != null && lang.toLowerCase(Locale.ROOT).startsWith("ru")
                ? "Кирка из разных материалов"
                : "Mixed-Material Pickaxe";
        return ideas;
    }
}
