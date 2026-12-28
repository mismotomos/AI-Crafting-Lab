package com.watermelon0117.aicraft.gpt;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.watermelon0117.aicraft.common.CraftVariationHistorySavedData;
import com.watermelon0117.aicraft.common.ItemStackArray;
import com.watermelon0117.aicraft.gpt.opanai.RecipeShapeMatcher;
import com.watermelon0117.aicraft.gpt.opanai.BlockJudge;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BrushItem;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Immutable, structured Stage 1 view of the real nine-slot recipe.
 *
 * The context reports ingredient facts and likely material roles. It never
 * creates mechanics or treats an ingredient name, class name, or visual hint
 * as proof of output behavior. The selected template remains the sole source
 * of base behavior; only explicitly supported AICraft transfer paths may
 * adapt ingredient state.
 */
public final class RecipeCompositionContext {
    public static final int SCHEMA_VERSION = 1;
    private static final String[] SLOT_POSITIONS = {
            "top_left", "top_middle", "top_right",
            "middle_left", "center", "middle_right",
            "bottom_left", "bottom_middle", "bottom_right"
    };

    private RecipeCompositionContext() {
    }

    public static JsonObject create(
            String requestedConcept,
            String requestedOutputKind,
            ItemStackArray recipe,
            RecipeShapeMatcher.Match shape
    ) {
        JsonObject root = new JsonObject();
        root.addProperty("schema_version", SCHEMA_VERSION);
        root.addProperty("mode", "existing_template_plus_supported_ingredient_properties");
        root.addProperty("requested_concept", safe(requestedConcept, 160));
        root.addProperty("requested_output_kind", normalizeOutputKind(requestedOutputKind));
        root.addProperty("recipe_shape", shape == null ? "UNRECOGNIZED" : safe(shape.shapeName(), 48));
        root.addProperty("recipe_material_summary", shape == null ? "" : safe(shape.material(), 160));
        root.addProperty("template_behavior_rule",
                "One selected registered template supplies the base behavior. Ingredients contribute only real facts and properties supported by existing AICraft transfer logic.");
        root.addProperty("no_new_mechanics_rule", true);
        root.addProperty("ingredient_plan_schema", "aicraft:ingredient_plan_v1");
        root.addProperty("ingredient_plan_required", recipe != null);
        root.addProperty("ingredient_plan_semantics",
                "Non-executable explanation only. Server validates each exact source slot; no new mechanics or transfer permission.");
        root.addProperty("recipe_fingerprint_sha256",
                recipe == null ? "" : CraftVariationHistorySavedData.recipeFingerprint(recipe));

        JsonArray slots = new JsonArray();
        int populatedSlots = 0;
        if (recipe != null && recipe.items != null && recipe.items.length == 9) {
            for (int slot = 0; slot < 9; slot++) {
                ItemStack stack = recipe.items[slot] == null ? ItemStack.EMPTY : recipe.items[slot];
                if (!stack.isEmpty()) populatedSlots++;
                slots.add(describeSlot(stack, slot, recipe, shape));
            }
        } else {
            for (int slot = 0; slot < 9; slot++) {
                slots.add(describeSlot(ItemStack.EMPTY, slot, null, null));
            }
        }
        root.addProperty("populated_slot_count", populatedSlots);
        root.add("ingredients", slots);
        root.add("combination_constraints", constraints());
        root.add("existing_transfer_policy", transferPolicy());
        return root;
    }

    private static JsonObject describeSlot(
            ItemStack stack, int slot,
            ItemStackArray recipe,
            RecipeShapeMatcher.Match shape
    ) {
        JsonObject value = new JsonObject();
        value.addProperty("slot", slot);
        value.addProperty("position", SLOT_POSITIONS[slot]);
        value.addProperty("row", slot / 3);
        value.addProperty("column", slot % 3);
        if (stack == null || stack.isEmpty()) {
            value.addProperty("empty", true);
            value.addProperty("semantic_role", "EMPTY");
            value.add("facts", new JsonObject());
            value.add("possible_contributions", new JsonArray());
            value.add("limitations", new JsonArray());
            return value;
        }

        Item item = stack.getItem();
        ResourceLocation itemKey = BuiltInRegistries.ITEM.getKey(item);
        String registryId = itemKey == null ? "UNKNOWN" : itemKey.toString();
        String semanticRole = recipe == null || shape == null
                ? "UNCLASSIFIED"
                : RecipeShapeMatcher.roleForSlot(recipe, shape, slot);

        value.addProperty("empty", false);
        value.addProperty("item_id", registryId);
        value.addProperty("mod_id", itemKey == null ? "UNKNOWN" : itemKey.getNamespace());
        value.addProperty("display_name", safe(stack.getHoverName().getString(), 96));
        value.addProperty("implementation_class", safe(item.getClass().getName(), 192));
        value.add("class_hierarchy", classHierarchy(item.getClass()));
        value.addProperty("count", stack.getCount());
        value.addProperty("max_stack_size", stack.getMaxStackSize());
        value.addProperty("semantic_role", semanticRole);

        JsonObject facts = new JsonObject();
        boolean damageable = stack.getMaxDamage() > 0;
        facts.addProperty("damageable", damageable);
        facts.addProperty("damage", stack.getDamageValue());
        facts.addProperty("max_damage", stack.getMaxDamage());
        facts.addProperty("remaining_durability",
                damageable ? Math.max(0, stack.getMaxDamage() - stack.getDamageValue()) : -1);
        // Minecraft 1.21.1 exposes food behavior through FOOD; CONSUMABLE is
        // not a DataComponents field in this target version.
        facts.addProperty("is_food", stack.has(DataComponents.FOOD));
        facts.addProperty("is_consumable", stack.has(DataComponents.FOOD));
        facts.addProperty("has_tool_component", stack.has(DataComponents.TOOL));
        facts.addProperty("is_equippable", item instanceof Equipable);
        facts.addProperty("is_brush", item instanceof BrushItem);
        facts.addProperty("has_container_component", stack.has(DataComponents.CONTAINER));
        facts.addProperty("has_bundle_contents", stack.has(DataComponents.BUNDLE_CONTENTS));
        facts.addProperty("has_potion_contents", stack.has(DataComponents.POTION_CONTENTS));
        facts.addProperty("has_dyed_color", stack.has(DataComponents.DYED_COLOR));
        facts.addProperty("has_trim", stack.has(DataComponents.TRIM));
        facts.addProperty("has_custom_data", stack.has(DataComponents.CUSTOM_DATA));
        facts.addProperty("effective_attribute_modifier_count", effectiveAttributeCount(stack));
        var activeEnchantments = stack.getOrDefault(
                DataComponents.ENCHANTMENTS,
                net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY);
        var storedEnchantments = stack.getOrDefault(
                DataComponents.STORED_ENCHANTMENTS,
                net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY);
        facts.addProperty("has_active_enchantments", !activeEnchantments.isEmpty());
        facts.addProperty("has_stored_enchantments", !storedEnchantments.isEmpty());
        facts.addProperty("active_enchantments", safe(String.valueOf(activeEnchantments), 512));
        facts.addProperty("stored_enchantments", safe(String.valueOf(storedEnchantments), 512));
        facts.add("component_types", componentTypes(stack));
        facts.add("item_tags", itemTags(stack));
        facts.add("tool_actions", toolActions(stack));
        facts.add("energy", energyFacts(stack));

        if (item instanceof BlockItem blockItem) {
            ResourceLocation blockKey = BuiltInRegistries.BLOCK.getKey(blockItem.getBlock());
            facts.addProperty("block_id", blockKey == null ? "UNKNOWN" : blockKey.toString());
            facts.addProperty("block_class", safe(blockItem.getBlock().getClass().getName(), 192));
            facts.addProperty("block_entity",
                    blockItem.getBlock() instanceof net.minecraft.world.level.block.EntityBlock);
            facts.addProperty("block_state_properties",
                    safe(String.valueOf(blockItem.getBlock().defaultBlockState().getValues()), 360));
        }

        value.add("facts", facts);
        value.add("possible_contributions", contributionHints(semanticRole, facts));
        value.add("limitations", limitations(facts));
        return value;
    }

    private static JsonArray classHierarchy(Class<?> initial) {
        JsonArray result = new JsonArray();
        Set<Class<?>> visited = new java.util.LinkedHashSet<>();
        appendHierarchy(initial, visited);
        visited.stream().map(Class::getName).sorted().limit(32)
                .forEach(name -> result.add(safe(name, 192)));
        return result;
    }

    private static void appendHierarchy(Class<?> type, Set<Class<?>> visited) {
        if (type == null || !visited.add(type)) return;
        for (Class<?> iface : type.getInterfaces()) appendHierarchy(iface, visited);
        appendHierarchy(type.getSuperclass(), visited);
    }

    private static JsonArray componentTypes(ItemStack stack) {
        JsonArray result = new JsonArray();
        try {
            stack.getComponents().keySet().stream()
                    .map(String::valueOf)
                    .map(value -> safe(value, 160))
                    .sorted()
                    .limit(96)
                    .forEach(result::add);
        } catch (RuntimeException error) {
            result.add("UNKNOWN:" + error.getClass().getSimpleName());
        }
        return result;
    }

    private static JsonArray itemTags(ItemStack stack) {
        JsonArray result = new JsonArray();
        try {
            stack.getTags().map(holder -> holder.location().toString())
                    .sorted().limit(128).forEach(result::add);
        } catch (RuntimeException error) {
            result.add("UNKNOWN:" + error.getClass().getSimpleName());
        }
        return result;
    }

    private static JsonObject toolActions(ItemStack stack) {
        JsonObject result = new JsonObject();
        try {
            result.addProperty("pickaxe_dig",
                    stack.canPerformAction(net.neoforged.neoforge.common.ItemAbilities.PICKAXE_DIG));
            result.addProperty("axe_dig",
                    stack.canPerformAction(net.neoforged.neoforge.common.ItemAbilities.AXE_DIG));
            result.addProperty("shovel_dig",
                    stack.canPerformAction(net.neoforged.neoforge.common.ItemAbilities.SHOVEL_DIG));
            result.addProperty("hoe_dig",
                    stack.canPerformAction(net.neoforged.neoforge.common.ItemAbilities.HOE_DIG));
            result.addProperty("hoe_till",
                    stack.canPerformAction(net.neoforged.neoforge.common.ItemAbilities.HOE_TILL));
        } catch (RuntimeException error) {
            result.addProperty("status", "UNKNOWN:" + error.getClass().getSimpleName());
        }
        return result;
    }

    private static JsonObject energyFacts(ItemStack stack) {
        JsonObject result = new JsonObject();
        try {
            IEnergyStorage storage = stack.getCapability(Capabilities.EnergyStorage.ITEM);
            if (storage == null) {
                result.addProperty("status", "NO_CAPABILITY");
            } else {
                int stored = Math.max(0, storage.getEnergyStored());
                int capacity = Math.max(0, storage.getMaxEnergyStored());
                result.addProperty("status", capacity <= 0 ? "UNKNOWN"
                        : stored > 0 ? "CHARGED" : "EMPTY");
                result.addProperty("stored", stored);
                result.addProperty("capacity", capacity);
                result.addProperty("can_receive", storage.canReceive());
                result.addProperty("can_extract", storage.canExtract());
            }
        } catch (RuntimeException error) {
            result.addProperty("status", "UNKNOWN");
            result.addProperty("error", error.getClass().getSimpleName());
        }
        return result;
    }

    private static int effectiveAttributeCount(ItemStack stack) {
        try {
            var modifiers = stack.getAttributeModifiers();
            return modifiers == null ? 0 : modifiers.modifiers().size();
        } catch (RuntimeException error) {
            return -1;
        }
    }

    private static JsonArray contributionHints(String role, JsonObject facts) {
        JsonArray result = new JsonArray();
        switch (role) {
            case "TOOL_HEAD_MATERIAL", "TOOL_MATERIAL", "ARMOR_MATERIAL",
                    "BRUSH_CORE_MATERIAL", "STAFF_FOCUS", "WAND_FOCUS" -> {
                result.add("material_identity");
                result.add("visual_theme");
                result.add("supported_tier_or_material_mapping_only_when_a_transfer_rule_exists");
            }
            case "HANDLE", "STAFF_SHAFT", "WAND_HANDLE" -> {
                result.add("structural_material");
                result.add("visual_theme");
            }
            case "BRUSH_BRISTLE" -> {
                result.add("bristle_or_surface_material_role");
                result.add("visual_theme");
            }
            case "EMPTY" -> {
                // Empty positions cannot contribute to the output.
            }
            case "UNCLASSIFIED" -> {
                result.add("ingredient_facts_only");
                result.add("no_semantic_role_inferred");
            }
            default -> {
                result.add("ingredient_facts_only");
                result.add("visual_theme");
            }
        }
        if (facts.has("has_active_enchantments")
                && facts.get("has_active_enchantments").getAsBoolean()) {
            result.add("active_enchantments_candidate_compatible_entries_can_transfer_through_existing_logic");
        }
        if (facts.has("has_stored_enchantments")
                && facts.get("has_stored_enchantments").getAsBoolean()) {
            result.add("stored_enchantments_are_provenance_only_in_ordinary_crafts_book_modifier_flow_is_separate");
        }
        if (facts.has("damageable") && facts.get("damageable").getAsBoolean()) {
            result.add("durability_state_candidate_requires_compatible_existing_transfer");
        }
        if (facts.has("energy") && facts.getAsJsonObject("energy").has("status")) {
            String status = facts.getAsJsonObject("energy").get("status").getAsString();
            if ("EMPTY".equals(status) || "CHARGED".equals(status)) {
                result.add("energy_state_candidate_requires_exact_supported_energy_transfer");
            }
        }
        if (facts.has("effective_attribute_modifier_count")
                && facts.get("effective_attribute_modifier_count").getAsInt() > 0) {
            result.add("utility_attributes_candidate_allowlist_only_from_selected_source");
        }
        if (facts.has("has_dyed_color") && facts.get("has_dyed_color").getAsBoolean()
                || facts.has("has_trim") && facts.get("has_trim").getAsBoolean()) {
            result.add("armor_cosmetic_state_candidate_only_for_matching_armor_output");
        }
        if (facts.has("has_container_component") && facts.get("has_container_component").getAsBoolean()
                || facts.has("has_bundle_contents") && facts.get("has_bundle_contents").getAsBoolean()) {
            result.add("container_contents_are_observed_but_not_generically_transferred");
        }
        if (facts.has("has_potion_contents") && facts.get("has_potion_contents").getAsBoolean()) {
            result.add("potion_contents_are_observed_but_no_generic_effect_transfer_is_claimed");
        }
        if (facts.has("has_custom_data") && facts.get("has_custom_data").getAsBoolean()) {
            result.add("custom_data_is_provenance_only_not_applied_to_an_unrelated_output");
        }
        return result;
    }

    private static JsonArray limitations(JsonObject facts) {
        JsonArray result = new JsonArray();
        result.add("This ingredient never grants a new executable mechanic by itself.");
        result.add("A possible contribution is not proof that the final output can retain it.");
        result.add("Only an explicit AICraft transfer implementation may apply state to the output.");
        if (facts.has("energy") && "NO_CAPABILITY".equals(
                facts.getAsJsonObject("energy").get("status").getAsString())) {
            result.add("No energy capability was found on this actual ingredient stack.");
        }
        if (facts.has("energy") && "UNKNOWN".equals(
                facts.getAsJsonObject("energy").get("status").getAsString())) {
            result.add("Energy state could not be established.");
        }
        return result;
    }

    private static JsonObject constraints() {
        JsonObject result = new JsonObject();
        result.addProperty("base_behavior_source", "one_selected_template_and_its_fresh_aicraft_output_adapter");
        result.addProperty("multiple_template_behavior_merge", false);
        result.addProperty("ingredient_role_is_behavior_proof", false);
        result.addProperty("unknown_facts_may_be_assumed", false);
        result.addProperty("unsupported_transfers_are_executable", false);
        return result;
    }

    /**
     * Describes only transfers already implemented in AICraft. This is a
     * boundary contract for planning, not an instruction to invent adapters.
     */
    private static JsonObject transferPolicy() {
        JsonObject result = new JsonObject();
        result.addProperty("active_enchantments",
                "Compatible active enchantments may be merged from recipe ingredients through existing enchantment logic.");
        result.addProperty("stored_enchantments",
                "Stored enchantments remain provenance-only in ordinary crafts. The separate validated enchanted-book modifier flow is the exception.");
        result.addProperty("durability",
                "Durability ratio can be mapped only from the exact selected template ingredient or a unique stateful fallback, and only if the fresh output is damageable. Armor uses its exact armor transfer route.");
        result.addProperty("utility_attributes",
                "Only allow-listed non-combat attributes may transfer from the exact selected template source. Unsupported entries remain provenance-only; ambiguous sources are UNKNOWN.");
        result.addProperty("energy",
                "Energy capacity comes from the exact selected template capability or a sole unambiguous energy source. Charge is copied only from an actual recipe ingredient; a default template probe never creates charge.");
        result.addProperty("armor_cosmetics",
                "Dye color and trim transfer only through the exact matching armor output path.");
        result.addProperty("custom_data",
                "Arbitrary source CustomData is retained as provenance only; it is never applied to an unrelated output.");
        result.addProperty("containers_and_potions",
                "Container contents, bundle contents and potion effects are reported as facts but are not claimed as generically transferable.");
        result.addProperty("unknown_or_unsupported",
                "Preserve bounded provenance and report UNKNOWN/MISSING/PRESERVED_NOT_APPLIED. Never silently copy or assume.");
        return result;
    }

    private static String normalizeOutputKind(String value) {
        if (value == null || value.isBlank()) return "unspecified";
        try {
            return ItemIdeas.normalizeOutputKind(value);
        } catch (IllegalArgumentException error) {
            return "unknown";
        }
    }

    private static String safe(String value, int maximum) {
        if (value == null) return "";
        String compact = value.replace('\n', ' ').replace('\r', ' ').trim();
        return compact.length() <= maximum
                ? compact : compact.substring(0, maximum - 1) + "…";
    }

    /** Live server fixtures for ingredient identity, role, energy and fingerprint facts. */
    public static boolean selfTest() {
        ItemStack[] grid = new ItemStack[9];
        java.util.Arrays.fill(grid, ItemStack.EMPTY);
        grid[1] = new ItemStack(Items.FEATHER);
        grid[4] = new ItemStack(Items.COPPER_INGOT);
        grid[7] = new ItemStack(Items.STICK);
        ItemStackArray recipe = new ItemStackArray(grid);
        RecipeShapeMatcher.Match shape = RecipeShapeMatcher.match(recipe, "Turquoise Brush");
        JsonObject context = create("Turquoise Brush", "brush", recipe, shape);
        JsonArray ingredients = context.getAsJsonArray("ingredients");
        JsonObject feather = ingredients.get(1).getAsJsonObject();
        JsonObject copper = ingredients.get(4).getAsJsonObject();
        JsonObject stick = ingredients.get(7).getAsJsonObject();

        boolean slotsPreserved = ingredients.size() == 9
                && "top_middle".equals(feather.get("position").getAsString())
                && "BRUSH_BRISTLE".equals(feather.get("semantic_role").getAsString())
                && "minecraft:feather".equals(feather.get("item_id").getAsString())
                && "BRUSH_CORE_MATERIAL".equals(copper.get("semantic_role").getAsString())
                && "HANDLE".equals(stick.get("semantic_role").getAsString());
        boolean noMechanicGeneration = !context.getAsJsonObject("combination_constraints")
                .get("multiple_template_behavior_merge").getAsBoolean()
                && !context.getAsJsonObject("combination_constraints")
                .get("ingredient_role_is_behavior_proof").getAsBoolean()
                && !context.getAsJsonObject("combination_constraints")
                .get("unknown_facts_may_be_assumed").getAsBoolean()
                && context.get("no_new_mechanics_rule").getAsBoolean()
                && context.getAsJsonObject("existing_transfer_policy")
                        .get("stored_enchantments").getAsString().contains("provenance-only")
                && context.getAsJsonObject("existing_transfer_policy")
                        .get("custom_data").getAsString().contains("provenance only");
        boolean fingerprintPresent = context.get("recipe_fingerprint_sha256").getAsString().matches("[0-9a-f]{64}")
                && "aicraft:ingredient_plan_v1".equals(context.get("ingredient_plan_schema").getAsString())
                && context.get("ingredient_plan_required").getAsBoolean();
        boolean energyUnknownIsNotPositive = "NO_CAPABILITY".equals(
                feather.getAsJsonObject("facts").getAsJsonObject("energy").get("status").getAsString())
                && feather.getAsJsonArray("limitations").size() >= 3;
        // Block-planner regression: a real chest ingredient is identified as a
        // BlockEntity source, but the block planner's policy still forbids
        // claiming or recreating its storage/interaction behavior.
        ItemStack[] blockGrid = new ItemStack[9];
        java.util.Arrays.fill(blockGrid, ItemStack.EMPTY);
        blockGrid[0] = new ItemStack(Items.CHEST);
        blockGrid[4] = new ItemStack(Items.STONE);
        ItemStackArray blockRecipe = new ItemStackArray(blockGrid);
        JsonObject blockContext = create("Stone Generator Block", "block", blockRecipe, null);
        JsonObject chestFacts = blockContext.getAsJsonArray("ingredients")
                .get(0).getAsJsonObject().getAsJsonObject("facts");
        String blockPrompt = BlockJudge.buildPrompt("Stone Generator Block",
                blockRecipe.getDisplayNames(), blockRecipe.getDetailedDescriptions(),
                "minecraft:stone", blockRecipe);
        String blockPolicy = BlockJudge.systemPrompt();
        boolean blockFactsAndPolicy = "minecraft:chest".equals(chestFacts.get("block_id").getAsString())
                && chestFacts.get("block_entity").getAsBoolean()
                && blockPrompt.contains("SERVER-DERIVED INGREDIENT COMPOSITION CONTEXT")
                && blockPrompt.contains("minecraft:chest")
                && blockPolicy.contains("An ingredient's possible contribution is not proof of block behavior")
                && blockPolicy.contains("Never infer a new capability, interactive behavior, BlockEntity");
        return slotsPreserved && noMechanicGeneration && fingerprintPresent
                && energyUnknownIsNotPositive && blockFactsAndPolicy;
    }
}
