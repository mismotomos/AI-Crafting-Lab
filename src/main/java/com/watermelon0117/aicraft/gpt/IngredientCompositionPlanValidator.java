package com.watermelon0117.aicraft.gpt;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.FieldNamingPolicy;
import com.watermelon0117.aicraft.common.ItemStackArray;
import com.watermelon0117.aicraft.gpt.opanai.ItemResult;
import com.watermelon0117.aicraft.gpt.opanai.RecipeShapeMatcher;
import com.watermelon0117.aicraft.items.MainItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Validates the planner's ingredient-to-result composition notes.
 *
 * The plan is explanatory provenance and a visual-design hint only. It never
 * authorizes an executable mechanic or data transfer; GeneratedItem's real
 * transfer adapters and server validation remain authoritative.
 */
public final class IngredientCompositionPlanValidator {
    private static final Set<String> ROLES = Set.of(
            "EMPTY", "UNCLASSIFIED", "INGREDIENT", "GENERIC_MATERIAL",
            "TOOL_HEAD_MATERIAL", "TOOL_MATERIAL", "ARMOR_MATERIAL", "HANDLE",
            "BRUSH_BRISTLE", "BRUSH_CORE_MATERIAL", "STAFF_FOCUS", "STAFF_SHAFT",
            "WAND_FOCUS", "WAND_HANDLE", "CORE_MATERIAL", "BODY_MATERIAL",
            "STRUCTURAL_MATERIAL", "POWER_SOURCE", "ENERGY_SOURCE", "CHARGE_SOURCE",
            "ENCHANTMENT_MODIFIER", "FOOD_COMPONENT", "BLOCK_MATERIAL",
            "SHAPE_COMPONENT", "VISUAL_ACCENT", "DECORATION"
    );

    private static final Set<String> CONTRIBUTIONS = Set.of(
            "NONE", "UNKNOWN", "VISUAL_ONLY", "MATERIAL_PROFILE",
            "DURABILITY_CANDIDATE", "ACTIVE_ENCHANTMENT_CANDIDATE",
            "STORED_ENCHANTMENT_MODIFIER", "ENERGY_CANDIDATE",
            "UTILITY_ATTRIBUTE_CANDIDATE", "FOOD_PROFILE_CANDIDATE",
            "CONTAINER_PROFILE_ONLY", "POTION_PROFILE_ONLY",
            "INHERITED_AICRAFT_PROFILE"
    );

    private IngredientCompositionPlanValidator() {
    }

    /**
     * Requires one exact slot record for each cell when real ItemStacks exist.
     * Legacy/name-only callers pass recipe=null and retain their old response path.
     */
    public static void validate(
            List<ItemResult.IngredientPlanEntry> plan,
            ItemStackArray recipe,
            RecipeShapeMatcher.Match recipeShape
    ) {
        if (recipe == null) {
            if (plan != null && !plan.isEmpty()) {
                throw new IllegalArgumentException(
                        "ingredient_plan cannot claim exact slot identities when no real ItemStacks were supplied.");
            }
            return;
        }
        if (recipe.items == null || recipe.items.length != 9) {
            throw new IllegalArgumentException("ingredient_plan requires the exact nine-slot crafting grid.");
        }
        if (plan == null || plan.size() != 9) {
            throw new IllegalArgumentException("ingredient_plan must contain exactly nine slot records.");
        }

        Map<Integer, ItemResult.IngredientPlanEntry> bySlot = new HashMap<>();
        for (ItemResult.IngredientPlanEntry entry : plan) {
            if (entry == null || entry.slot == null || entry.slot < 0 || entry.slot > 8) {
                throw new IllegalArgumentException("ingredient_plan contains a missing or invalid slot index.");
            }
            if (bySlot.putIfAbsent(entry.slot, entry) != null) {
                throw new IllegalArgumentException("ingredient_plan contains duplicate slot " + entry.slot + ".");
            }
        }

        for (int slot = 0; slot < 9; slot++) {
            ItemStack source = recipe.items[slot] == null ? ItemStack.EMPTY : recipe.items[slot];
            ItemResult.IngredientPlanEntry entry = bySlot.get(slot);
            if (entry == null) {
                throw new IllegalArgumentException("ingredient_plan is missing slot " + slot + ".");
            }

            String expectedId = source.isEmpty() ? "EMPTY"
                    : String.valueOf(BuiltInRegistries.ITEM.getKey(source.getItem()));
            String actualId = clean(entry.source_item_id, 160);
            if (!expectedId.equals(actualId)) {
                throw new IllegalArgumentException("ingredient_plan source_item_id mismatch at slot "
                        + slot + ": expected " + expectedId + ".");
            }

            String role = canonical(entry.role);
            String contribution = canonical(entry.contribution);
            if (!ROLES.contains(role)) {
                throw new IllegalArgumentException("ingredient_plan has an unsupported role at slot " + slot + ".");
            }
            if (!CONTRIBUTIONS.contains(contribution)) {
                throw new IllegalArgumentException(
                        "ingredient_plan has an unsupported contribution at slot " + slot + ".");
            }
            String rationale = clean(entry.rationale, 180);
            if (entry.rationale != null && entry.rationale.length() > 180) {
                throw new IllegalArgumentException("ingredient_plan rationale exceeds 180 characters at slot " + slot + ".");
            }
            if (rationale.indexOf('\n') >= 0 || rationale.indexOf('\r') >= 0) {
                throw new IllegalArgumentException("ingredient_plan rationale must be a single line at slot " + slot + ".");
            }

            if (source.isEmpty()) {
                if (!"EMPTY".equals(role) || !"NONE".equals(contribution)) {
                    throw new IllegalArgumentException(
                            "Empty slot " + slot + " must use role=EMPTY and contribution=NONE.");
                }
            } else {
                if ("EMPTY".equals(role)) {
                    throw new IllegalArgumentException("Non-empty slot " + slot + " cannot use role=EMPTY.");
                }
                validateKnownServerRole(slot, role, recipe, recipeShape);
                validateContribution(slot, contribution, source, recipe);
            }
        }
    }

    private static void validateKnownServerRole(
            int slot, String plannerRole, ItemStackArray recipe, RecipeShapeMatcher.Match recipeShape) {
        String authoritative = RecipeShapeMatcher.roleForSlot(recipe, recipeShape, slot);
        if (authoritative == null || authoritative.isBlank()
                || "UNCLASSIFIED".equals(authoritative) || "INGREDIENT".equals(authoritative)) {
            return;
        }
        if (!authoritative.equals(plannerRole)) {
            throw new IllegalArgumentException("Planner role conflicts with the server-recognized recipe role at slot "
                    + slot + ": expected " + authoritative + ".");
        }
    }

    private static void validateContribution(
            int slot, String contribution, ItemStack source, ItemStackArray recipe) {
        boolean supported = switch (contribution) {
            case "NONE", "UNKNOWN", "VISUAL_ONLY", "MATERIAL_PROFILE" -> true;
            case "DURABILITY_CANDIDATE" -> source.getMaxDamage() > 0;
            case "ACTIVE_ENCHANTMENT_CANDIDATE" -> !source.getOrDefault(
                    DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).isEmpty();
            case "STORED_ENCHANTMENT_MODIFIER" -> source.getItem() instanceof EnchantedBookItem
                    && !source.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY).isEmpty()
                    && recipe.hasBookModifierWithTarget();
            case "ENERGY_CANDIDATE" -> hasUsableEnergyCapability(source);
            case "UTILITY_ATTRIBUTE_CANDIDATE" -> hasEffectiveAttributes(source);
            case "FOOD_PROFILE_CANDIDATE" -> source.has(DataComponents.FOOD);
            case "CONTAINER_PROFILE_ONLY" -> source.has(DataComponents.CONTAINER)
                    || source.has(DataComponents.BUNDLE_CONTENTS);
            case "POTION_PROFILE_ONLY" -> source.has(DataComponents.POTION_CONTENTS);
            case "INHERITED_AICRAFT_PROFILE" -> MainItem.isMainItem(source);
            default -> false;
        };
        if (!supported) {
            throw new IllegalArgumentException("ingredient_plan contribution " + contribution
                    + " is not supported by the actual stack at slot " + slot + ".");
        }
    }

    private static boolean hasUsableEnergyCapability(ItemStack stack) {
        try {
            IEnergyStorage storage = stack.getCapability(Capabilities.EnergyStorage.ITEM);
            return storage != null && storage.getMaxEnergyStored() > 0;
        } catch (RuntimeException error) {
            return false;
        }
    }

    private static boolean hasEffectiveAttributes(ItemStack stack) {
        try {
            var modifiers = stack.getAttributeModifiers();
            return modifiers != null && !modifiers.modifiers().isEmpty();
        } catch (RuntimeException error) {
            return false;
        }
    }

    /** Appends only model-assigned composition roles to the visual-only context. */
    public static String appendVisualSummary(
            String visualContext, List<ItemResult.IngredientPlanEntry> plan) {
        StringBuilder result = new StringBuilder(visualContext == null ? "" : visualContext);
        if (plan == null || plan.size() != 9) return result.toString();
        result.append("\nValidated ingredient composition labels (appearance/context only; never mechanics):\n");
        plan.stream().sorted(java.util.Comparator.comparingInt(entry -> entry.slot == null ? 99 : entry.slot))
                .forEach(entry -> {
                    if (entry == null || entry.slot == null) return;
                    // Do not feed free-form planner rationale back into another
                    // model prompt. Exact slot names/details already exist in
                    // the trusted source context; only validated enums survive.
                    result.append("slot ").append(entry.slot)
                            .append(": role=").append(canonical(entry.role))
                            .append(", contribution=").append(canonical(entry.contribution))
                            .append('\n');
                });
        return result.toString();
    }

    private static String canonical(String raw) {
        return raw == null ? "" : raw.trim().toUpperCase(Locale.ROOT);
    }

    private static String clean(String raw, int limit) {
        if (raw == null) return "";
        String value = raw.replace('\n', ' ').replace('\r', ' ').trim();
        return value.length() <= limit ? value : value.substring(0, limit);
    }

    /** Deterministic positive/negative fixtures for the live debug audit. */
    public static boolean selfTest() {
        ItemStack[] grid = new ItemStack[9];
        java.util.Arrays.fill(grid, ItemStack.EMPTY);
        grid[1] = new ItemStack(Items.FEATHER);
        grid[4] = new ItemStack(Items.COPPER_INGOT);
        grid[7] = new ItemStack(Items.STICK);
        ItemStackArray recipe = new ItemStackArray(grid);
        RecipeShapeMatcher.Match shape = RecipeShapeMatcher.match(recipe, "Turquoise Brush");

        List<ItemResult.IngredientPlanEntry> valid = new ArrayList<>();
        for (int slot = 0; slot < 9; slot++) {
            ItemResult.IngredientPlanEntry entry = new ItemResult.IngredientPlanEntry();
            entry.slot = slot;
            ItemStack source = recipe.items[slot];
            entry.source_item_id = source.isEmpty() ? "EMPTY"
                    : BuiltInRegistries.ITEM.getKey(source.getItem()).toString();
            entry.role = source.isEmpty() ? "EMPTY"
                    : RecipeShapeMatcher.roleForSlot(recipe, shape, slot);
            entry.contribution = source.isEmpty() ? "NONE" : "VISUAL_ONLY";
            entry.rationale = source.isEmpty() ? "" : "visual material hint";
            valid.add(entry);
        }
        try {
            validate(valid, recipe, shape);
        } catch (RuntimeException error) {
            return false;
        }

        // Match the exact Gson field naming policy used by GPTItemGenerator.
        // This catches DTO regressions before an external planner is called.
        Gson gson = new GsonBuilder()
                .setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES)
                .create();
        ItemResult dto = new ItemResult();
        dto.ingredient_plan = valid;
        ItemResult roundTrip = gson.fromJson(gson.toJson(dto), ItemResult.class);
        if (roundTrip == null || roundTrip.ingredient_plan == null
                || roundTrip.ingredient_plan.size() != 9
                || roundTrip.ingredient_plan.get(1).slot != 1
                || !"minecraft:feather".equals(roundTrip.ingredient_plan.get(1).source_item_id)
                || !"BRUSH_BRISTLE".equals(roundTrip.ingredient_plan.get(1).role)) {
            return false;
        }

        List<ItemResult.IngredientPlanEntry> wrongIdentity = copy(valid);
        wrongIdentity.get(1).source_item_id = "minecraft:paper";
        if (!rejects(wrongIdentity, recipe, shape)) return false;

        List<ItemResult.IngredientPlanEntry> unsupportedEnergy = copy(valid);
        unsupportedEnergy.get(1).contribution = "ENERGY_CANDIDATE";
        if (!rejects(unsupportedEnergy, recipe, shape)) return false;

        List<ItemResult.IngredientPlanEntry> contradictoryRole = copy(valid);
        contradictoryRole.get(1).role = "HANDLE";
        if (!rejects(contradictoryRole, recipe, shape)) return false;

        List<ItemResult.IngredientPlanEntry> missingSlot = copy(valid);
        missingSlot.remove(8);
        if (!rejects(missingSlot, recipe, shape)) return false;

        List<ItemResult.IngredientPlanEntry> duplicateSlot = copy(valid);
        duplicateSlot.get(8).slot = 1;
        if (!rejects(duplicateSlot, recipe, shape)) return false;

        String visualSummary = appendVisualSummary("grid", valid);
        return visualSummary.contains("role=BRUSH_BRISTLE")
                && !visualSummary.contains("visual material hint")
                && !visualSummary.contains("rationale=")
                && rejects(valid, null, null);
    }

    private static boolean rejects(
            List<ItemResult.IngredientPlanEntry> plan,
            ItemStackArray recipe,
            RecipeShapeMatcher.Match shape) {
        try {
            validate(plan, recipe, shape);
            return false;
        } catch (IllegalArgumentException expected) {
            return true;
        }
    }

    private static List<ItemResult.IngredientPlanEntry> copy(
            List<ItemResult.IngredientPlanEntry> source) {
        List<ItemResult.IngredientPlanEntry> result = new ArrayList<>();
        for (ItemResult.IngredientPlanEntry entry : source) {
            ItemResult.IngredientPlanEntry copy = new ItemResult.IngredientPlanEntry();
            copy.slot = entry.slot;
            copy.source_item_id = entry.source_item_id;
            copy.role = entry.role;
            copy.contribution = entry.contribution;
            copy.rationale = entry.rationale;
            result.add(copy);
        }
        return result;
    }
}
