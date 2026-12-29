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
import java.util.UUID;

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
            String uniqueBlockSuffix = UUID.randomUUID().toString().replace("-", "").substring(0, 10);
            ensureRecipeBlockIdea(ideas, recipe, lang, legacyProvider, uniqueBlockSuffix);
            // Re-evaluate the exact ingredient/template evidence after the
            // deterministic output family has been selected.
            ideas.analyzeMechanics(recipe);
            return ideas;
        });
    }

    private static void ensureRecipeBlockIdea(
            ItemIdeas ideas, ItemStackArray recipe, String language,
            boolean ensureLegacyBlockChoice, String uniqueSuffix) {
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

        boolean hasBlockChoice = false;
        for (int i = 0; i < 3; i++) {
            if (!"block".equalsIgnoreCase(ideas.outputKinds[i])) continue;
            hasBlockChoice = true;
            ideas.id[i] = safeBlockIdeaId(ideas.id[i], ideas.names[i], shaped, uniqueSuffix, i);
        }
        if (hasBlockChoice) {
            if (shaped.isEmpty()) return;
            for (int i = 0; i < 3; i++) {
                if ("block".equalsIgnoreCase(ideas.outputKinds[i])
                        && ShapedBlockRecipe.match(recipe.items, ideas.id[i]).isPresent()) {
                    return;
                }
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
        ideas.id[blockChoice] = safeBlockIdeaId(english, localized, shaped, uniqueSuffix, blockChoice);
        ideas.names[blockChoice] = language != null && language.toLowerCase(java.util.Locale.ROOT).startsWith("ru")
                ? localized : english;
        ideas.outputKinds[blockChoice] = "block";
        ideas.candidateImplementationIds[blockChoice] = "";
    }

    /**
     * AIBlockInstaller uses this value as a texture/file key and accepts only
     * lowercase [a-z0-9_]. Keep the localized display name separate, preserve
     * the detected structural word so ShapedBlockRecipe can re-match it, and
     * add a per-response suffix so different crafted blocks never overwrite
     * one another's registered ID or texture.
     */
    private static String safeBlockIdeaId(
            String preferredId, String displayName,
            java.util.Optional<ShapedBlockRecipe> shaped, String suffix, int optionIndex) {
        String base;
        if (shaped.isPresent()) {
            base = switch (shaped.get().shape()) {
                case SLAB -> "crafted_slab";
                case STAIRS -> "crafted_stairs";
                case WALL -> "crafted_wall";
                case FENCE -> "crafted_fence";
                default -> "crafted_building_block";
            };
        } else {
            String source = ((preferredId == null ? "" : preferredId) + " "
                    + (displayName == null ? "" : displayName)).toLowerCase(java.util.Locale.ROOT);
            base = source.replaceAll("[^a-z0-9]+", "_")
                    .replaceAll("^_+|_+$", "");
            if (base.isBlank()) base = "crafted_block";
            if (base.length() > 40) base = base.substring(0, 40).replaceAll("_+$", "");
            if (base.isBlank()) base = "crafted_block";
        }

        String normalizedSuffix = suffix == null
                ? UUID.randomUUID().toString().replace("-", "").substring(0, 10)
                : suffix.replaceAll("[^a-z0-9]", "").toLowerCase(java.util.Locale.ROOT);
        if (normalizedSuffix.isBlank()) normalizedSuffix = "block";
        if (normalizedSuffix.length() > 12) normalizedSuffix = normalizedSuffix.substring(0, 12);
        return base + "_" + normalizedSuffix + "_" + optionIndex;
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
        ensureRecipeBlockIdea(ideas, new ItemStackArray(slab), "en", true, "test123456");

        ItemStack[] buildingMaterials = new ItemStack[9];
        for (int i = 0; i < buildingMaterials.length; i++) {
            buildingMaterials[i] = new ItemStack(net.minecraft.world.item.Items.COBBLESTONE);
        }
        ItemIdeas buildingIdeas = new ItemIdeas();
        ensureRecipeBlockIdea(buildingIdeas, new ItemStackArray(buildingMaterials), "en", true, "test123456");

        ItemStack[] mixedMaterials = new ItemStack[9];
        for (int i = 0; i < 3; i++) {
            mixedMaterials[i] = new ItemStack(net.minecraft.world.item.Items.DIAMOND);
        }
        for (int i = 3; i < 9; i++) mixedMaterials[i] = ItemStack.EMPTY;
        ItemIdeas mixedIdeas = new ItemIdeas();
        mixedIdeas.id = new String[]{"Idea A", "Idea B", "Idea C"};
        mixedIdeas.names = new String[]{"Idea A", "Idea B", "Idea C"};
        mixedIdeas.outputKinds = new String[]{"item", "item", "tool"};
        ensureRecipeBlockIdea(mixedIdeas, new ItemStackArray(mixedMaterials), "en", true, "test123456");

        return "block".equals(ideas.outputKinds[2])
                && ShapedBlockRecipe.match(slab, ideas.id[2]).isPresent()
                && "block".equals(buildingIdeas.outputKinds[2])
                && "Crafted Building Block".equals(buildingIdeas.names[2])
                && buildingIdeas.id[2].matches("[a-z0-9_]{1,64}")
                && buildingIdeas.id[2].startsWith("crafted_building_block_test123456_")
                && "tool".equals(mixedIdeas.outputKinds[2])
                && java.util.Arrays.asList(mixedIdeas.outputKinds).contains("block")
                && java.util.Arrays.stream(mixedIdeas.id)
                    .filter(value -> value.startsWith("crafted_building_block_"))
                    .allMatch(value -> value.matches("[a-z0-9_]{1,64}"));
    }
}
