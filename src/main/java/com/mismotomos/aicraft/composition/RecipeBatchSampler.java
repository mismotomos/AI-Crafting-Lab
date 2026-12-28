package com.mismotomos.aicraft.composition;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BrushItem;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.ItemAbilities;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

/**
 * Builds isolated, reproducible samples from recipes actually loaded on the
 * server. The source recipe output is an expectation only; it is never used
 * as the generated AICraft result.
 */
public final class RecipeBatchSampler {
    private static final int GRID_SIZE = 9;
    private static final int MAX_ALTERNATIVE_ATTEMPTS = 24;

    private RecipeBatchSampler() {
    }

    public enum ExpectedFamily {
        BLOCK,
        TOOL_PICKAXE,
        TOOL_SHOVEL,
        TOOL_HOE,
        ARMOR,
        BRUSH,
        ELYTRA,
        FOOD,
        ITEM
    }

    public record RecipeCase(
            String recipeId,
            List<ItemStack> input,
            ItemStack expectedVanillaOrModOutput,
            String expectedItemRegistryId,
            String expectedDisplayName,
            ExpectedFamily expectedFamily
    ) {
        public RecipeCase {
            if (recipeId == null || recipeId.isBlank()) {
                throw new IllegalArgumentException("Recipe case requires an exact recipe ID.");
            }
            if (input == null || input.size() != GRID_SIZE) {
                throw new IllegalArgumentException("Recipe case requires exactly nine input slots.");
            }
            input = input.stream().map(stack -> stack == null ? ItemStack.EMPTY : stack.copy()).toList();
            expectedVanillaOrModOutput = Objects.requireNonNull(expectedVanillaOrModOutput,
                    "expected output").copy();
            if (expectedVanillaOrModOutput.isEmpty()) {
                throw new IllegalArgumentException("Recipe case requires a non-empty expected output.");
            }
            expectedItemRegistryId = Objects.requireNonNull(expectedItemRegistryId, "expected registry ID");
            expectedDisplayName = Objects.requireNonNull(expectedDisplayName, "expected display name");
            Objects.requireNonNull(expectedFamily, "expected family");
        }

        @Override
        public List<ItemStack> input() {
            return input.stream().map(ItemStack::copy).toList();
        }

        @Override
        public ItemStack expectedVanillaOrModOutput() {
            return expectedVanillaOrModOutput.copy();
        }

        public boolean expectedIsBlock() {
            return expectedFamily == ExpectedFamily.BLOCK;
        }
    }

    public record Batch(
            long seed,
            int requestedCount,
            int availableCraftingRecipes,
            List<RecipeCase> cases,
            int rejectedRecipeCount
    ) {
        public Batch {
            cases = List.copyOf(cases == null ? List.of() : cases);
            if (requestedCount < 1) throw new IllegalArgumentException("Requested count must be positive.");
            if (cases.size() > requestedCount) throw new IllegalArgumentException("Batch exceeds requested count.");
        }

        public int selectedCount() {
            return cases.size();
        }

        public boolean complete() {
            return selectedCount() == requestedCount;
        }
    }

    /**
     * Samples unique recipe IDs from the live server recipe manager.
     * Ingredient alternatives are selected randomly, then the complete 3x3
     * arrangement is checked against the exact recipe before acceptance.
     */
    public static Batch sample(ServerLevel level, int count, long seed) {
        Objects.requireNonNull(level, "level");
        if (count < 1 || count > 100) {
            throw new IllegalArgumentException("Batch size must be between 1 and 100.");
        }

        List<? extends RecipeHolder<?>> loaded = level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING);
        List<RecipeCase> candidates = new ArrayList<>();
        int rejected = 0;
        Random random = new Random(seed);

        for (RecipeHolder<?> holder : loaded) {
            if (!(holder.value() instanceof CraftingRecipe recipe)) {
                rejected++;
                continue;
            }

            Optional<RecipeCase> sample = sampleRecipe(level, holder, recipe, random);
            if (sample.isPresent()) {
                candidates.add(sample.get());
            } else {
                rejected++;
            }
        }

        Collections.shuffle(candidates, random);
        Set<String> seen = new HashSet<>();
        List<RecipeCase> selected = new ArrayList<>(Math.min(count, candidates.size()));
        for (RecipeCase candidate : candidates) {
            if (!seen.add(candidate.recipeId())) continue;
            selected.add(candidate);
            if (selected.size() == count) break;
        }

        return new Batch(seed, count, loaded.size(), selected, rejected);
    }

    private static Optional<RecipeCase> sampleRecipe(
            ServerLevel level, RecipeHolder<?> holder, CraftingRecipe recipe, Random random) {
        List<Ingredient> ingredients = recipe.getIngredients();
        if (ingredients == null || ingredients.isEmpty()) return Optional.empty();

        for (int attempt = 0; attempt < MAX_ALTERNATIVE_ATTEMPTS; attempt++) {
            ItemStack[] grid = emptyGrid();
            if (!populateGrid(recipe, ingredients, grid, random)) return Optional.empty();

            CraftingInput input = CraftingInput.of(3, 3, Arrays.asList(grid));
            if (!recipe.matches(input, level)) continue;

            ItemStack expected = recipe.assemble(input, level.registryAccess());
            if (expected == null || expected.isEmpty() || !isAllowedBatchOutput(expected)) return Optional.empty();

            String expectedId = BuiltInRegistries.ITEM.getKey(expected.getItem()).toString();
            String expectedName = expected.getHoverName().getString();
            return Optional.of(new RecipeCase(holder.id().toString(), Arrays.asList(grid),
                    expected, expectedId, expectedName, classify(expected)));
        }
        return Optional.empty();
    }

    private static boolean populateGrid(
            CraftingRecipe recipe, List<Ingredient> ingredients, ItemStack[] grid, Random random) {
        if (recipe instanceof ShapedRecipe shaped) {
            int width = shaped.getWidth();
            int height = shaped.getHeight();
            if (width < 1 || height < 1 || width > 3 || height > 3
                    || ingredients.size() != width * height) return false;

            for (int i = 0; i < ingredients.size(); i++) {
                Ingredient ingredient = ingredients.get(i);
                if (ingredient == null || ingredient.isEmpty()) continue;
                ItemStack chosen = chooseAlternative(ingredient, random);
                if (chosen.isEmpty()) return false;
                int x = i % width;
                int y = i / width;
                grid[y * 3 + x] = chosen;
            }
            return true;
        }

        if (ingredients.size() > GRID_SIZE) return false;
        int targetSlot = 0;
        for (Ingredient ingredient : ingredients) {
            if (ingredient == null || ingredient.isEmpty()) return false;
            ItemStack chosen = chooseAlternative(ingredient, random);
            if (chosen.isEmpty()) return false;
            grid[targetSlot++] = chosen;
        }
        return true;
    }

    private static ItemStack chooseAlternative(Ingredient ingredient, Random random) {
        ItemStack[] options = ingredient.getItems();
        if (options == null || options.length == 0) return ItemStack.EMPTY;
        List<ItemStack> usable = Arrays.stream(options)
                .filter(stack -> stack != null && !stack.isEmpty())
                .map(ItemStack::copy)
                .toList();
        if (usable.isEmpty()) return ItemStack.EMPTY;
        ItemStack chosen = usable.get(random.nextInt(usable.size()));
        chosen.setCount(1);
        return chosen;
    }

    private static ItemStack[] emptyGrid() {
        ItemStack[] result = new ItemStack[GRID_SIZE];
        Arrays.fill(result, ItemStack.EMPTY);
        return result;
    }


    /**
     * Decides whether a live recipe output may be used as a diagnostic oracle.
     * The stack is never returned as the AICraft result. Combat weapons, axes,
     * ammunition, shields and explosives are rejected. Pickaxes stay allowed:
     * their names contain "axe" but they are not the removed axe family.
     * Shovels, hoes, armor, brushes, elytra, food, ordinary items and
     * non-explosive blocks remain eligible.
     */
    private static boolean isAllowedBatchOutput(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        try {
            if (stack.canPerformAction(ItemAbilities.SWORD_SWEEP)
                    || stack.canPerformAction(ItemAbilities.AXE_DIG)) {
                return false;
            }
        } catch (RuntimeException ignored) {
            return false;
        }
        if (hasDisallowedTypeName(stack.getItem().getClass())) {
            return false;
        }
        if (stack.getItem() instanceof BlockItem blockItem) {
            if (hasDisallowedTypeName(blockItem.getBlock().getClass())) {
                return false;
            }
            var blockId = BuiltInRegistries.BLOCK.getKey(blockItem.getBlock());
            return blockId != null && !hasDisallowedRegistryPath(blockId.getPath());
        }
        var itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return itemId != null && !hasDisallowedRegistryPath(itemId.getPath());
    }

    private static boolean hasDisallowedTypeName(Class<?> type) {
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            String name = current.getSimpleName().toLowerCase(Locale.ROOT);
            if (name.isEmpty() || "object".equals(name)) {
                break;
            }
            if (isDisallowedSimpleName(name)) {
                return true;
            }
            if ("item".equals(name) || "block".equals(name) || "blockitem".equals(name)) {
                break;
            }
        }
        return false;
    }

    private static boolean isDisallowedSimpleName(String name) {
        if (name.contains("pickaxe")) {
            return false;
        }
        if (name.equals("sworditem") || name.equals("axeitem") || name.equals("bowitem")
                || name.equals("crossbowitem") || name.equals("tridentitem")
                || name.equals("maceitem") || name.equals("shielditem")
                || name.equals("arrowitem") || name.equals("spectralarrowitem")
                || name.equals("tippedarrowitem") || name.equals("fireworkrocketitem")
                || name.equals("projectileweaponitem") || name.equals("tntblock")) {
            return true;
        }
        if (name.endsWith("sworditem") || name.endsWith("axeitem") || name.endsWith("shielditem")
                || name.endsWith("tridentitem") || name.endsWith("maceitem")
                || name.endsWith("arrowitem") || name.equals("crossbowitem")) {
            return true;
        }
        return name.contains("explosive")
                || name.contains("dynamite")
                || name.contains("grenade")
                || name.contains("warhead")
                || name.contains("missile")
                || name.contains("nuke")
                || name.contains("tnt");
    }

    private static final Set<String> DISALLOWED_PATH_TOKENS = Set.of(
            "sword", "bow", "crossbow", "trident", "mace", "shield", "arrow",
            "gun", "rifle", "pistol", "ammo", "bullet", "projectile", "weapon",
            "tnt", "explosive", "dynamite", "grenade", "rocket", "nuclear",
            "nuke", "warhead", "missile", "launcher", "axe"
    );

    private static boolean hasDisallowedRegistryPath(String path) {
        if (path == null || path.isBlank()) {
            return true;
        }
        for (String token : path.toLowerCase(Locale.ROOT).split("[^a-z0-9]+")) {
            if (token.isEmpty() || "pickaxe".equals(token)) {
                continue;
            }
            if (DISALLOWED_PATH_TOKENS.contains(token)
                    || token.endsWith("sword")
                    || token.endsWith("shield")
                    || token.endsWith("trident")
                    || token.endsWith("arrow")
                    || (token.endsWith("axe") && !"pickaxe".equals(token))) {
                return true;
            }
        }
        return false;
    }

    public static ExpectedFamily classify(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return ExpectedFamily.ITEM;
        var item = stack.getItem();
        if (item instanceof BlockItem) return ExpectedFamily.BLOCK;
        if (item instanceof BrushItem) return ExpectedFamily.BRUSH;
        if (item instanceof PickaxeItem) return ExpectedFamily.TOOL_PICKAXE;
        if (item instanceof ShovelItem) return ExpectedFamily.TOOL_SHOVEL;
        if (item instanceof HoeItem) return ExpectedFamily.TOOL_HOE;
        if (item instanceof ArmorItem) return ExpectedFamily.ARMOR;
        if (item instanceof ElytraItem) return ExpectedFamily.ELYTRA;
        if (stack.has(DataComponents.FOOD)) return ExpectedFamily.FOOD;
        return ExpectedFamily.ITEM;
    }
}
