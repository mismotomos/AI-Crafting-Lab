package com.watermelon0117.aicraft.gpt.delegate;

import com.watermelon0117.aicraft.common.AICraftingTableCommonConfigs;
import com.watermelon0117.aicraft.common.ItemStackArray;
import com.watermelon0117.aicraft.common.ShapedBlockRecipe;
import com.watermelon0117.aicraft.gpt.ItemIdeas;
import com.watermelon0117.aicraft.gpt.opanai.GPTIdeaGenerator;
import com.watermelon0117.aicraft.gpt.opanai.RecipeShapeMatcher;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

import java.util.concurrent.CompletableFuture;

public class IdeaGenerator {
    private final GPTIdeaGenerator gptIdeaGenerator = new GPTIdeaGenerator();
    private final com.watermelon0117.aicraft.gpt.ProxyIdeaGenerator proxyIdeaGenerator =
            new com.watermelon0117.aicraft.gpt.ProxyIdeaGenerator();

    public CompletableFuture<ItemIdeas> generate(ItemStackArray recipe, String lang, String user) {
        boolean legacyProvider = !AICraftingTableCommonConfigs.isOpenAIConfigured();
        CompletableFuture<ItemIdeas> generated;
        if (legacyProvider) {
            // The public 2.0.0 idea endpoint predates output_kind. Keep its
            // original request/response contract, then recover output families
            // locally from the exact 3x3 stack layout and returned concept names.
            generated = proxyIdeaGenerator.generate(recipe, lang, user).thenApply(ideas -> {
                if (ideas == null) {
                    throw new IllegalArgumentException("The configured AICraft provider returned no ideas.");
                }
                ideas.inferLegacyOutputKinds();
                return ideas;
            });
        } else {
            generated = gptIdeaGenerator.generate(recipe, lang, user);
        }

        return generated.thenApply(ideas -> {
            if (ideas == null) {
                throw new IllegalArgumentException("The configured AICraft provider returned no ideas.");
            }
            // Apply the same structural family correction to both providers.
            // A valid 3x3 pickaxe/axe/shovel/hoe, armor or brush recipe must not
            // be stranded as a decorative generic item by the legacy service.
            GPTIdeaGenerator.ensureRequiredToolIdea(
                    ideas, RecipeShapeMatcher.match(recipe), lang);
            ensureRecipeBlockIdea(ideas, recipe, lang, legacyProvider);
            // Re-evaluate the exact ingredient/template evidence after the
            // deterministic output family has been selected.
            ideas.analyzeMechanics(recipe);
            return ideas;
        });
    }

    private static void ensureRecipeBlockIdea(
            ItemIdeas ideas, ItemStackArray recipe, String language, boolean ensureLegacyBlockChoice) {
        if (ideas == null || recipe == null || recipe.items == null || recipe.items.length != 9) {
            return;
        }

        ideas.id = ensureThree(ideas.id);
        ideas.names = ensureThree(ideas.names);
        ideas.outputKinds = ensureThree(ideas.outputKinds);
        for (int i = 0; i < ideas.outputKinds.length; i++) {
            if (ideas.outputKinds[i] == null || ideas.outputKinds[i].isBlank()) {
                ideas.outputKinds[i] = "item";
            }
        }
        if (ideas.candidateImplementationIds == null || ideas.candidateImplementationIds.length != 3) {
            ideas.candidateImplementationIds = new String[]{"", "", ""};
        }

        var shaped = ShapedBlockRecipe.matchAny(recipe.items);
        boolean blockMaterialRecipe = isBlockMaterialRecipe(recipe.items);
        if (shaped.isEmpty() && !blockMaterialRecipe && !ensureLegacyBlockChoice) {
            return;
        }

        if (shaped.isPresent()) {
            for (int i = 0; i < 3; i++) {
                if ("block".equalsIgnoreCase(ideas.outputKinds[i])
                        && ShapedBlockRecipe.match(recipe.items, ideas.id[i]).isPresent()) {
                    return;
                }
            }
        } else {
            for (String kind : ideas.outputKinds) {
                if ("block".equalsIgnoreCase(kind)) return;
            }
        }

        String english;
        String localized;
        if (shaped.isPresent()) {
            english = switch (shaped.get().shape()) {
                case SLAB -> "Crafted Slab";
                case STAIRS -> "Crafted Stairs";
                case WALL -> "Crafted Wall";
                case FENCE -> "Crafted Fence";
                default -> "Crafted Building Block";
            };
            localized = switch (shaped.get().shape()) {
                case SLAB -> "Плита из блока";
                case STAIRS -> "Ступени из блока";
                case WALL -> "Стена из блока";
                case FENCE -> "Забор из блоков";
                default -> "Строительный блок";
            };
        } else {
            english = "Crafted Building Block";
            localized = "Строительный блок";
        }

        // Preserve explicit specialized outputs (tool, armor, food, brush,
        // elytra) and retain as many original provider ideas as possible.
        // On the legacy item-only provider, reserve the last generic ITEM idea
        // as a real BLOCK choice. This makes placeable block crafting available
        // even when the recipe is not a vanilla slab/stairs/wall/fence pattern.
        int blockChoice = -1;
        for (int i = 2; i >= 0; i--) {
            if ("item".equalsIgnoreCase(ideas.outputKinds[i])) {
                blockChoice = i;
                break;
            }
        }
        if (blockChoice < 0) {
            return;
        }
        ideas.id[blockChoice] = english;
        ideas.names[blockChoice] = language != null && language.toLowerCase(java.util.Locale.ROOT).startsWith("ru")
                ? localized : english;
        ideas.outputKinds[blockChoice] = "block";
        ideas.candidateImplementationIds[blockChoice] = "";
    }

    private static boolean isBlockMaterialRecipe(ItemStack[] grid) {
        int nonEmpty = 0;
        for (ItemStack stack : grid) {
            if (stack == null || stack.isEmpty()) continue;
            if (!(stack.getItem() instanceof BlockItem)) return false;
            nonEmpty++;
        }
        return nonEmpty >= 3;
    }

    private static String[] ensureThree(String[] values) {
        if (values == null) return new String[]{"", "", ""};
        String[] result = new String[]{"", "", ""};
        System.arraycopy(values, 0, result, 0, Math.min(values.length, result.length));
        return result;
    }

    /** Deterministic contract test for legacy block-family recovery. */
    public static boolean selfTestRecipeBlockIdeaInference() {
        ItemStack[] slab = new ItemStack[]{
                new ItemStack(net.minecraft.world.item.Items.STONE),
                new ItemStack(net.minecraft.world.item.Items.STONE),
                new ItemStack(net.minecraft.world.item.Items.STONE),
                ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY,
                ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY
        };
        ItemIdeas ideas = new ItemIdeas();
        ideas.id = new String[]{"Decorative Pattern", "Useful Item", "Generic Result"};
        ideas.names = new String[]{"Decorative Pattern", "Useful Item", "Generic Result"};
        ideas.outputKinds = new String[]{"item", "item", "item"};
        ideas.candidateImplementationIds = new String[]{"", "", ""};
        ensureRecipeBlockIdea(ideas, new ItemStackArray(slab), "en", true);

        ItemStack[] buildingMaterials = new ItemStack[9];
        for (int i = 0; i < buildingMaterials.length; i++) {
            buildingMaterials[i] = new ItemStack(net.minecraft.world.item.Items.COBBLESTONE);
        }
        ItemIdeas buildingIdeas = new ItemIdeas();
        ensureRecipeBlockIdea(buildingIdeas, new ItemStackArray(buildingMaterials), "en", true);

        ItemStack[] mixedMaterials = new ItemStack[9];
        for (int i = 0; i < 3; i++) {
            mixedMaterials[i] = new ItemStack(net.minecraft.world.item.Items.DIAMOND);
        }
        for (int i = 3; i < 9; i++) mixedMaterials[i] = ItemStack.EMPTY;
        ItemIdeas mixedIdeas = new ItemIdeas();
        mixedIdeas.id = new String[]{"Idea A", "Idea B", "Idea C"};
        mixedIdeas.names = new String[]{"Idea A", "Idea B", "Idea C"};
        mixedIdeas.outputKinds = new String[]{"item", "item", "tool"};
        ensureRecipeBlockIdea(mixedIdeas, new ItemStackArray(mixedMaterials), "en", true);

        return "block".equals(ideas.outputKinds[2])
                && ShapedBlockRecipe.match(slab, ideas.id[2]).isPresent()
                && "block".equals(buildingIdeas.outputKinds[2])
                && "Crafted Building Block".equals(buildingIdeas.id[2])
                && "tool".equals(mixedIdeas.outputKinds[2])
                && java.util.Arrays.asList(mixedIdeas.outputKinds).contains("block")
                && java.util.Arrays.asList(mixedIdeas.id).contains("Crafted Building Block");
    }
}
