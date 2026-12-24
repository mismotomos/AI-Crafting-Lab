package com.watermelon0117.aicraft.gpt;

import com.watermelon0117.aicraft.common.ItemStackArray;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.ArrayList;
import java.util.List;

/**
 * Live, read-only crafting knowledge extracted from the active world's
 * RecipeManager. This is not neural-network fine-tuning: it supplies exact
 * vanilla/datapack/mod recipe matches as grounded examples for the planner.
 */
public final class CraftingKnowledgeBase {
    private static final int MAX_EXACT_MATCHES = 8;
    private static final int MAX_OUTPUT_CHARS = 4_000;

    private CraftingKnowledgeBase() {
    }

    public static String describe(ServerLevel level, ItemStackArray recipe) {
        if (level == null || recipe == null || recipe.items == null || recipe.items.length != 9) {
            return "Live crafting knowledge unavailable; use the ordered 3x3 stack snapshots only.";
        }

        try {
            List<ItemStack> grid = new ArrayList<>(9);
            for (ItemStack stack : recipe.items) {
                grid.add(stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack.copy());
            }
            CraftingInput input = CraftingInput.of(3, 3, grid);
            List<RecipeHolder<CraftingRecipe>> matches =
                    level.getRecipeManager().getRecipesFor(RecipeType.CRAFTING, input, level);
            int totalLoaded = level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING).size();

            StringBuilder output = new StringBuilder(1024);
            output.append("Loaded crafting recipes in this world (vanilla + all loaded mods/datapacks): ")
                    .append(totalLoaded).append(".\n");
            if (matches.isEmpty()) {
                output.append("No exact existing recipe matches this exact 3x3 grid. ")
                        .append("Do NOT invent a match: infer intent from the real slot identities, ")
                        .append("components, tags and detected silhouette instead.\n");
                return output.toString();
            }

            output.append("Exact matches for this 3x3 grid (reference examples only; NEVER copy or return ")
                    .append("their existing output ItemStack):\n");
            int count = 0;
            for (RecipeHolder<CraftingRecipe> holder : matches) {
                if (count >= MAX_EXACT_MATCHES || output.length() >= MAX_OUTPUT_CHARS) break;
                ItemStack result;
                try {
                    result = holder.value().assemble(input, level.registryAccess());
                } catch (RuntimeException error) {
                    continue;
                }
                if (result == null || result.isEmpty()) continue;
                var outputId = BuiltInRegistries.ITEM.getKey(result.getItem());
                boolean block = result.getItem() instanceof BlockItem;
                output.append("- recipe_id=").append(holder.id())
                        .append(" | result_id=").append(outputId == null ? "unknown" : outputId)
                        .append(" | result_name=").append(compact(result.getHoverName().getString(), 80))
                        .append(" | category=").append(block ? "placeable block item" : "held item")
                        .append(" | count=").append(result.getCount()).append('\n');
                count++;
            }
            if (count == 0) {
                output.append("The matching recipe returned no safe readable result; rely on the grid analysis.\n");
            }
            return output.length() > MAX_OUTPUT_CHARS
                    ? output.substring(0, MAX_OUTPUT_CHARS) : output.toString();
        } catch (RuntimeException error) {
            return "Live recipe knowledge could not be read (" + error.getClass().getSimpleName()
                    + "); use the ordered 3x3 stack snapshots and recipe-shape analysis.";
        }
    }

    private static String compact(String value, int max) {
        if (value == null) return "";
        String clean = value.replace('\n', ' ').replace('\r', ' ').trim();
        return clean.length() <= max ? clean : clean.substring(0, max - 1) + "…";
    }
}
