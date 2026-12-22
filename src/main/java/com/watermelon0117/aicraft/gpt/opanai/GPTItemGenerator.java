package com.watermelon0117.aicraft.gpt.opanai;

import com.google.gson.FieldNamingPolicy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.watermelon0117.aicraft.gpt.GeneratedItemClassRegistry;

import java.util.concurrent.CompletableFuture;

public class GPTItemGenerator {
    private static final String inst = "Design the Minecraft crafting result using a REAL registered implementation.\\n" +
            "Return JSON with these fields:\\n" +
            "implementation_type (exactly item, block, or legacy)\\n" +
            "implementation_id (exact registry ID from the catalogue; for legacy use standard, food, or brush)\\n" +
            "item_class (legacy fallback: standard, food, or brush)\\n" +
            "visual_description (one sentence describing the concept; for a reused implementation describe its existing visual style)\\n" +
            "is_shapeless_crafting (boolean)\\n" +
            "is_tool (boolean)\\n" +
            "tier (wooden, stone, iron, diamond, netherite, bedrock, or golden)\\n" +
            "is_suitable_for_breaking_stone (boolean)\\n" +
            "is_suitable_for_breaking_woods (boolean)\\n" +
            "is_suitable_for_breaking_dirt (boolean)\\n" +
            "is_suitable_to_plow (boolean)\\n" +
            "is_melee_weapon (boolean)\\n" +
            "damage (low, normal, or high)\\n" +
            "attack_speed (slow, normal, or fast)\\n" +
            "is_edible (boolean)\\n" +
            "nutrition_value (0 to 20)\\n" +
            "food_is_solid_or_liquid (solid or liquid)\\n\\n" +
            "Choose implementation based on its real Minecraft behavior. Use an existing item's or block's exact registry ID when its mechanics fit. " +
            "Choose a block for a placeable block result. Choose legacy standard/food/brush only when no existing registered implementation is a better fit. " +
            "Never invent IDs or Java classes. Do not claim that a reused sword, food, tool, or block has different mechanics from its real implementation.\\n";

    private final OpenAIChatClient client = new OpenAIChatClient("gpt-4.1", 1.0, 1024, "", "json_object");
    private final Gson gson = new GsonBuilder()
            .setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES)
            .create();
    private final GPTImageGenerator imgClient = new GPTImageGenerator();

    private static String buildPrompt(String name, String[] in) {
        String recipe = String.format("Recipe:\\n" +
                        "\\tTop Left: %s\\n" +
                        "\\tTop: %s\\n" +
                        "\\tTop Right: %s\\n" +
                        "\\tLeft: %s\\n" +
                        "\\tCenter: %s\\n" +
                        "\\tRight: %s\\n" +
                        "\\tBottom Left: %s\\n" +
                        "\\tBottom: %s\\n" +
                        "\\tBottom Right: %s\\n",
                in[0], in[1], in[2], in[3], in[4], in[5], in[6], in[7], in[8]
        );

        // This is a live scan of the built-in registries, so all loaded mods
        // are included without requiring an explicit mod dependency.
        String availableImplementations = GeneratedItemClassRegistry.promptDescription();
        return inst + "\\n" + availableImplementations
                + "\\nCrafting result concept: " + name + "\\n" + recipe
                + "\\nReturn only a valid JSON object matching the requested fields.";
    }

    public CompletableFuture<GPTItemGeneratorResult> generate(String id, String[] recipe, String user) {
        String prompt = buildPrompt(id, recipe);
        System.out.println("AI implementation catalogue and prompt built for: " + id);
        return client.chat(prompt, "Design", user).thenCompose(rawJson -> {
            System.out.println(rawJson);
            ItemResult json = gson.fromJson(rawJson, ItemResult.class);
            if (json == null) {
                return CompletableFuture.failedFuture(new IllegalStateException("AI returned an empty item result"));
            }
            if (json.visual_description == null) {
                json.visual_description = "";
            }

            // Only our dynamic MainItem renderer can use a newly generated
            // texture. Reused modded items and blocks keep their own assets.
            CompletableFuture<String> texture = GeneratedItemClassRegistry.usesGeneratedTexture(json)
                    ? imgClient.generateItem(id, json.visual_description)
                    : CompletableFuture.completedFuture(null);

            return texture.thenApply(textureB64 ->
                    new GPTItemGeneratorResult(rawJson, textureB64, json));
        });
    }

    public record GPTItemGeneratorResult(String rawJson, String b64Tex, ItemResult json) {
    }
}
