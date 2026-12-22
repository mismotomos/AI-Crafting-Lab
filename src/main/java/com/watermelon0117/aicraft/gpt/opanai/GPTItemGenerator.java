package com.watermelon0117.aicraft.gpt.opanai;

import com.google.gson.FieldNamingPolicy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.watermelon0117.aicraft.common.ItemStackArray;
import com.watermelon0117.aicraft.gpt.GeneratedItemClassRegistry;

import java.util.concurrent.CompletableFuture;

public class GPTItemGenerator {
    private static final String INSTRUCTIONS =
            "Create a Minecraft crafting result using a REAL registered implementation.\n"
            + "Return one JSON object with fields: implementation_type (item, block, or legacy), "
            + "implementation_id (exact ID from the catalogue; legacy: standard, food, brush), "
            + "item_class (legacy fallback), visual_description (short visual description), "
            + "requires_mechanic (boolean), mechanic_description (short description of the intended function), "
            + "is_shapeless_crafting (boolean), is_tool (boolean), tier (wooden, stone, iron, diamond, netherite, bedrock, golden), "
            + "is_suitable_for_breaking_stone (boolean), is_suitable_for_breaking_woods (boolean), "
            + "is_suitable_for_breaking_dirt (boolean), is_suitable_to_plow (boolean), "
            + "is_edible (boolean), nutrition_value (0 to 20), food_is_solid_or_liquid (solid or liquid).\n"
            + "Make decisions from the real registry ID, Java class, and actual stack components listed below. "
            + "Never analyze or infer mechanics from an image. Stack components and custom data are authoritative for stored state.\n"
            + "When an energy capability is present, use energy_stored and energy_capacity as the actual battery state; zero means empty. Do not invent charge or assume a battery is full from its name.\\n"
            + "Create utility items, tools, food, storage, equipment, and placeable blocks. Do not design combat weapons or combat-use functionality. "
            + "Preserve the exact behavior of the selected implementation. Never describe a capability that the selected class/components do not provide. "
            + "If the concept requires a mechanic and no existing registered item/block has that mechanic, select legacy standard and configure its supported tool/food behavior. "
            + "Do not select a merely decorative or similarly named object as a substitute for a functional result. "
            + "Set requires_mechanic=true whenever the concept promises a functional capability (for example mining, planting, eating, storage, flight, charging, opening, or placing). "
            + "If no supported implementation exists, do not pretend that it works; the result will be marked as missing a mechanic.\n"
            + "When an enchanted book (STORED_ENCHANTMENTS) is placed with an existing enchantable item, treat that non-book item as the result base. "
            + "Select the exact same registered item implementation, preserve its full existing stack data and enchantments, and apply only compatible stored book enchantments. "
            + "Never replace the target with a book or discard its existing enchantments.\n";

    private final OpenAIChatClient client = new OpenAIChatClient("gpt-4.1", 0.2, 1400, "", "json_object");
    private final Gson gson = new GsonBuilder()
            .setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES)
            .create();
    private final GPTImageGenerator imgClient = new GPTImageGenerator();

    private static String buildPrompt(String name, String[] names, String[] details,
                                       com.watermelon0117.aicraft.common.ItemStackArray recipe) {
        StringBuilder prompt = new StringBuilder(INSTRUCTIONS).append("\n")
                .append(GeneratedItemClassRegistry.promptDescription())
                .append("\nCrafting result concept: ").append(name).append("\n")
                .append("Actual crafting grid data (row-major):\n");
        String[] positions = {"Top Left", "Top Middle", "Top Right", "Middle Left", "Center",
                "Middle Right", "Bottom Left", "Bottom Middle", "Bottom Right"};
        for (int i = 0; i < 9; i++) {
            prompt.append(positions[i]).append(": ").append(names[i]).append("\n")
                    .append("  Stack data: ").append(details[i]).append("\n");
        }
        RecipeShapeMatcher.Match shape = recipe == null
                ? RecipeShapeMatcher.match(names)
                : RecipeShapeMatcher.match(recipe);
        if (shape != null) {
            prompt.append("Detected recipe shape: ").append(shape.shapeName())
                    .append("; materials: ").append(shape.material()).append(".\n");
            if ("Pickaxe".equals(shape.shapeName())) {
                prompt.append("This recipe is a pickaxe pattern. Return a genuinely functional pickaxe implementation: "
                        + "a registered pickaxe if its implementation really mines blocks, or legacy standard with is_tool=true "
                        + "and is_suitable_for_breaking_stone=true. Do not return decorative wings or a non-functional prop.\n");
            }
        }
        prompt.append("Return JSON only. No markdown.");
        return prompt.toString();
    }

    public CompletableFuture<GPTItemGeneratorResult> generate(String id, String[] recipe, String user) {
        String[] details = new String[9];
        for (int i = 0; i < 9; i++) details[i] = "Slot " + i + ": " + recipe[i] + " (no ItemStack data available)";
        return generateInternal(id, recipe, details, "", null, user);
    }

    public CompletableFuture<GPTItemGeneratorResult> generate(String id, ItemStackArray recipe, String user) {
        return generateInternal(id, recipe.getDisplayNames(), recipe.getDetailedDescriptions(),
                String.join("\n", recipe.getDetailedDescriptions()), recipe, user);
    }

    private CompletableFuture<GPTItemGeneratorResult> generateInternal(
            String id, String[] names, String[] details, String visualContext,
            com.watermelon0117.aicraft.common.ItemStackArray recipe, String user) {
        String prompt = buildPrompt(id, names, details, recipe);
        if (recipe != null && recipe.hasSpecialBookModifierWithTarget()) {
            prompt += "\nSPECIAL TURQUOISE BOOK MODIFIER MODE: the tagged special book is a modifier, never the output subject. "
                    + "The exact non-book target is the output base and its registered implementation must be preserved. "
                    + "Keep every existing component, durability value, custom data value and original texture identity. "
                    + "Do not replace the target with a new generic book. If the requested behavior is to open or seal an existing book, "
                    + "represent only that small state change and preserve the original silhouette, palette and pixel layout. "
                    + "Do not claim a new mechanic merely because the special book was present.\n";
        } else if (recipe != null && recipe.hasBookModifierWithTarget()) {
            prompt += "\nENCHANTED BOOK MODIFIER MODE: the non-book ingredient is the output base. "
                    + "Prefer its exact same registered implementation; keep its silhouette and all existing data components. "
                    + "Merge compatible STORED_ENCHANTMENTS from the book without removing existing enchantments. "
                    + "The book is a modifier, not the output's visual subject.\n";
        }
        System.out.println("[AICraft] Building live implementation prompt for: " + id);
        return client.chat(prompt, "Design", user).thenCompose(rawJson -> {
            System.out.println("[AICraft] Item generation response received for: " + id);
            ItemResult json = gson.fromJson(rawJson, ItemResult.class);
            if (json == null) {
                return CompletableFuture.failedFuture(new IllegalStateException("AI returned an empty item result"));
            }
            if (json.visual_description == null) json.visual_description = "";
            if (json.mechanic_description == null) json.mechanic_description = "";

            boolean keepOriginalTexture = false;
            if (recipe != null && GeneratedItemClassRegistry.usesGeneratedTexture(json)) {
                net.minecraft.world.item.Item outputItem = GeneratedItemClassRegistry.resolve(json).stack().getItem();
                keepOriginalTexture = !recipe.getTextureSourceIdForBookModifiedResult(outputItem).isBlank();
            }
            CompletableFuture<String> texture = GeneratedItemClassRegistry.usesGeneratedTexture(json)
                    && !keepOriginalTexture
                    ? imgClient.generateItem(id, json.visual_description, visualContext)
                    : CompletableFuture.completedFuture(null);

            return texture.thenApply(textureB64 -> new GPTItemGeneratorResult(rawJson, textureB64, json));
        });
    }

    public record GPTItemGeneratorResult(String rawJson, String b64Tex, ItemResult json) {}
}
