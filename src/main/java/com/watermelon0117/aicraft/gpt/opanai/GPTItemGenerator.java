package com.watermelon0117.aicraft.gpt.opanai;

import com.google.gson.FieldNamingPolicy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.watermelon0117.aicraft.common.ItemStackArray;
import com.watermelon0117.aicraft.gpt.GeneratedItemClassRegistry;

import java.util.concurrent.CompletableFuture;

public class GPTItemGenerator {
    private static final String inst = "Design a Minecraft crafting result using REAL REGISTERED implementations.\n" +
            "You receive complete data-only snapshots of all 9 crafting slots. Never judge an item by its picture.\n" +
            "Use the exact registry IDs, Java implementation classes, data components, attributes, durability, custom data, and energy capability values in the ingredient snapshots.\n" +
            "A battery is charged only when its current energy_stored value is greater than zero; preserve that state only when the output reuses the same item implementation.\n" +
            "Enchantments and stored enchantments are explicit data. Do not infer them from an icon or display name.\n" +
            "If a book and another item are both present, treat the non-book item as the object being modified. Keep its exact registered implementation, silhouette, and original texture; the book acts as a modifier, not as the visual subject.\n" +
            "When the input item is already enchanted, preserve its existing enchantments and combine compatible book enchantments without replacing the existing ones.\n" +
            "Do not copy arbitrary components onto a different item class. Preserve a stateful item only by reusing its exact registered item implementation.\n" +
            "Return JSON with fields: implementation_type (item, block, or legacy), implementation_id (exact catalogue ID), item_class (legacy standard, food, or brush), visual_description, is_shapeless_crafting, is_tool, tier, is_suitable_for_breaking_stone, is_suitable_for_breaking_woods, is_suitable_for_breaking_dirt, is_suitable_to_plow, is_melee_weapon, damage, attack_speed, is_edible, nutrition_value, food_is_solid_or_liquid.\n" +
            "Choose only real registered implementations. Never invent IDs, classes, component values, or mechanics. If no matching implementation exists, choose the legacy generated item and clearly state that its mechanics are unavailable.\n";

    private final OpenAIChatClient client = new OpenAIChatClient("gpt-4.1", 1.0, 1536, "", "json_object");
    private final Gson gson = new GsonBuilder()
            .setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES)
            .create();
    private final GPTImageGenerator imgClient = new GPTImageGenerator();

    private static String buildPrompt(String name, ItemStackArray recipe) {
        StringBuilder ingredients = new StringBuilder("CRAFTING GRID — AUTHORITATIVE ITEM DATA:\n");
        String[] descriptions = recipe.getDetailedDescriptions();
        for (String description : descriptions) {
            ingredients.append(description).append('\n');
        }

        boolean bookModifier = recipe.hasBookModifierWithTarget();
        String rules = bookModifier
                ? "\nBOOK MODIFIER MODE: the non-book item is the result's visual and implementation base. " +
                  "Keep that item's exact registry ID, class, components and original texture. " +
                  "Do not turn the object into a book or redraw its silhouette. " +
                  "Apply only data changes supported by the actual input book components.\n"
                : "\nDATA RULE: each output property must be justified by an input component, registered implementation, or real recipe mechanic.\n";

        return inst + "\n" + GeneratedItemClassRegistry.promptDescription()
                + "\nRequested result concept: " + name
                + rules + ingredients
                + "\nReturn only a valid JSON object matching the requested fields.";
    }

    public CompletableFuture<GPTItemGeneratorResult> generate(String id, ItemStackArray recipe, String user) {
        String prompt = buildPrompt(id, recipe);
        System.out.println("AI implementation catalogue and complete ingredient data built for: " + id);
        return client.chat(prompt, "Design", user).thenCompose(rawJson -> {
            System.out.println(rawJson);
            ItemResult json = gson.fromJson(rawJson, ItemResult.class);
            if (json == null) {
                return CompletableFuture.failedFuture(new IllegalStateException("AI returned an empty item result"));
            }
            if (json.visual_description == null) {
                json.visual_description = "";
            }

            // Existing item + book must retain the base item's exact texture.
            CompletableFuture<String> texture = GeneratedItemClassRegistry.usesGeneratedTexture(json)
                    && !recipe.hasBookModifierWithTarget()
                    ? imgClient.generateItem(id, json.visual_description)
                    : CompletableFuture.completedFuture(null);

            return texture.thenApply(textureB64 ->
                    new GPTItemGeneratorResult(rawJson, textureB64, json));
        });
    }

    public record GPTItemGeneratorResult(String rawJson, String b64Tex, ItemResult json) {
    }
}
