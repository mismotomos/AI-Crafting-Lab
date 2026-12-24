package com.watermelon0117.aicraft.gpt.opanai;

import com.watermelon0117.aicraft.common.ItemStackArray;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.ItemAbilities;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class RecipeShapeMatcher {
    private static final String[] MATERIAL_TAGS = {
            "c:ingots", "forge:ingots", "c:ores", "forge:ores",
            "c:gems", "forge:gems", "c:raw_materials", "forge:raw_materials",
            "c:nuggets", "forge:nuggets", "c:dusts", "forge:dusts",
            "c:storage_blocks", "forge:storage_blocks", "c:plates", "forge:plates",
            "c:materials", "forge:materials", "c:stones", "forge:stones",
            "c:leathers", "forge:leathers", "c:leather", "forge:leather",
            "c:fabrics", "forge:fabrics", "c:wool", "forge:wool",
            "c:scales", "forge:scales",
            "c:rubber", "forge:rubber", "c:plastic", "forge:plastic",
            "c:glass", "forge:glass"
    };

    private static final List<Map.Entry<String, String>> PATTERNS = List.of(
            // Held mining tools and armor remain separate categories.
            Map.entry("Pickaxe", "III S  S "),
            Map.entry("Axe", "II IS  S "),
            Map.entry("Axe", " II SI S "),
            Map.entry("Shovel", " I  S  S "),
            Map.entry("Hoe", "II  S  S "),
            Map.entry("Hoe", " II S  S "),
            Map.entry("Helmet", "IIII I   "),
            Map.entry("Chestplate", "I IIIIIII"),
            Map.entry("Leggings", "IIII II I"),
            Map.entry("Boots", "I II I   "),

            // Common non-combat construction recipes, read from real ItemStacks.
            Map.entry("Door", "WW WW WW "),
            Map.entry("Door", "II II II "),
            Map.entry("Trapdoor", "WWW WWW  "),
            Map.entry("Fence", "WSW WSW  "),
            Map.entry("FenceGate", "SWS SWS  "),
            Map.entry("Chest", "WWWW WWWW"),
            Map.entry("Slab", "III      "),
            Map.entry("Stairs", "I  II III"),
            Map.entry("Stairs", "  I IIIII"),
            Map.entry("Sign", "WWWWWW S "),
            Map.entry("Ladder", "S SSSSS S"),
            Map.entry("Block", "IIIIIIIII")
    );

    public record Match(String shapeName, String material) {}

    private RecipeShapeMatcher() {}

    /** Stack-aware matcher used by generation. Material identity and tags
     * are read from real ItemStacks instead of guessing from display names. */
    public static Match match(ItemStackArray recipe) {
        return recipe == null ? null : match(recipe.items);
    }

    public static Match match(ItemStack[] grid) {
        if (grid == null || grid.length != 9) return null;

        Match mixedPickaxe = matchMixedMaterialPickaxe(grid);
        if (mixedPickaxe != null) return mixedPickaxe;

        for (Map.Entry<String, String> entry : PATTERNS) {
            for (String shifted : shiftPattern(entry.getValue())) {
                String material = tryMatchStacks(grid, shifted);
                if (!material.isEmpty()) return new Match(entry.getKey(), material);
            }
        }
        return null;
    }

    public static Match match(String[] grid) {
        if (grid == null || grid.length != 9) return null;

        // A mixed-material pickaxe is valid: top row may contain three
        // different ores/metals/gems, while the two handle slots may use
        // any registered stick/rod/shaft/handle-like item.
        Match mixedPickaxe = matchMixedMaterialPickaxe(grid);
        if (mixedPickaxe != null) return mixedPickaxe;

        for (Map.Entry<String, String> entry : PATTERNS) {
            for (String shifted : shiftPattern(entry.getValue())) {
                String material = tryMatch(grid, shifted);
                if (!material.isEmpty()) return new Match(entry.getKey(), material);
            }
        }
        return null;
    }

    private static Match matchMixedMaterialPickaxe(String[] grid) {
        if (!isMaterialCandidate(grid[0]) || !isMaterialCandidate(grid[1]) || !isMaterialCandidate(grid[2])) return null;
        if (normalize(grid[0]).equals(normalize(grid[1]))
                || normalize(grid[0]).equals(normalize(grid[2]))
                || normalize(grid[1]).equals(normalize(grid[2]))) return null;
        if (!isEmpty(grid[3]) || !isStickLike(grid[4]) || !isEmpty(grid[5])
                || !isEmpty(grid[6]) || !isStickLike(grid[7]) || !isEmpty(grid[8])) {
            return null;
        }
        return new Match("Pickaxe", grid[0] + " + " + grid[1] + " + " + grid[2]);
    }

    private static Match matchMixedMaterialPickaxe(ItemStack[] grid) {
        if (!isMaterialCandidate(grid[0]) || !isMaterialCandidate(grid[1]) || !isMaterialCandidate(grid[2])) {
            return null;
        }
        Item first = grid[0].getItem();
        Item second = grid[1].getItem();
        Item third = grid[2].getItem();
        if (first == second || first == third || second == third) return null;

        if (!isEmpty(grid[3]) || !isStickLike(grid[4]) || !isEmpty(grid[5])
                || !isEmpty(grid[6]) || !isStickLike(grid[7]) || !isEmpty(grid[8])) {
            return null;
        }
        return new Match("Pickaxe", materialLabel(grid[0]) + " + "
                + materialLabel(grid[1]) + " + " + materialLabel(grid[2]));
    }

    private static String tryMatchStacks(ItemStack[] grid, String pattern) {
        Item firstMaterial = null;
        String firstLabel = "";
        for (int i = 0; i < 9; i++) {
            char expected = pattern.charAt(i);
            ItemStack actual = grid[i] == null ? ItemStack.EMPTY : grid[i];
            switch (expected) {
                case ' ' -> {
                    if (!actual.isEmpty()) return "";
                }
                case 'S' -> {
                    if (!isStickLike(actual)) return "";
                }
                case 'W' -> {
                    if (!isWoodMaterialCandidate(actual)) return "";
                    if (firstMaterial == null) {
                        firstMaterial = actual.getItem();
                        firstLabel = materialLabel(actual);
                    } else if (actual.getItem() != firstMaterial) {
                        return "";
                    }
                }
                case 'I' -> {
                    if (!isMaterialCandidate(actual)) return "";
                    if (firstMaterial == null) {
                        firstMaterial = actual.getItem();
                        firstLabel = materialLabel(actual);
                    } else if (actual.getItem() != firstMaterial) {
                        return "";
                    }
                }
            }
        }
        return firstLabel;
    }

    private static boolean isEmpty(ItemStack stack) {
        return stack == null || stack.isEmpty();
    }

    private static String materialLabel(ItemStack stack) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        // Production stacks are registered; the class fallback also lets the
        // debug suite exercise arbitrary untagged Item implementations.
        return id == null ? stack.getItem().getClass().getName() : id.toString();
    }

    private static boolean isMaterialCandidate(ItemStack stack) {
        if (stack == null || stack.isEmpty() || isStickLike(stack)) return false;

        // Exclusions must run BEFORE tag checks. A mod may accidentally or
        // intentionally tag a tool, food, wearable or container as a material;
        // that tag must never make the wrong implementation a pickaxe head.
        if (isExcludedMaterialStack(stack)) return false;
        if (hasAnyItemTag(stack, MATERIAL_TAGS)) return true;

        if (stack.getItem() instanceof BlockItem blockItem) {
            var state = blockItem.getBlock().defaultBlockState();
            if (state.is(BlockTags.MINEABLE_WITH_PICKAXE)
                    || state.is(BlockTags.MINEABLE_WITH_AXE)
                    || state.is(BlockTags.MINEABLE_WITH_SHOVEL)
                    || state.is(BlockTags.MINEABLE_WITH_HOE)
                    || state.is(BlockTags.NEEDS_STONE_TOOL)
                    || state.is(BlockTags.NEEDS_IRON_TOOL)
                    || state.is(BlockTags.NEEDS_DIAMOND_TOOL)) {
                return true;
            }
        }

        // For untagged modded materials, use the registered ID and class
        // hierarchy. A shaped silhouette alone is NOT enough to turn food,
        // decorative items, machinery or arbitrary stackables into tool heads.
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        String identity = id == null ? "" : normalize(id.getPath());
        for (Class<?> type = stack.getItem().getClass();
             type != null && type != Item.class; type = type.getSuperclass()) {
            identity += " " + normalize(type.getSimpleName());
        }
        return containsAny(identity,
                "ingot", "ore", "gem", "crystal", "raw", "nugget", "dust", "plate",
                "alloy", "metal", "material", "fragment", "shard", "stone", "rock",
                "wood", "plank", "log", "leather", "hide", "scale", "shell", "bone",
                "fiber", "fibre", "cloth", "wool", "silk", "resin", "rubber", "plastic",
                "glass", "flint", "quartz", "coal", "charcoal", "copper", "iron", "gold",
                "silver", "steel", "bronze", "titanium", "cobalt", "nickel", "zinc",
                "желез", "мед", "сталь", "камень", "дерев", "руд", "слиток", "самоцвет",
                "кристалл", "алмаз", "золот", "бронз", "титан", "серебр", "олов",
                "кож", "чешу", "кость", "шерст", "стекл", "угол");
    }

    private static boolean isWoodMaterialCandidate(ItemStack stack) {
        if (stack == null || stack.isEmpty() || isExcludedMaterialStack(stack)) return false;
        if (hasAnyItemTag(stack, "c:planks", "forge:planks", "minecraft:planks",
                "c:wooden_rods", "forge:wooden_rods")) return true;
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (id == null) return false;
        String path = normalize(id.getPath());
        if (containsAny(path, "plank", "planks", "wood", "log", "bamboo_block")) return true;
        if (stack.getItem() instanceof BlockItem blockItem) {
            ResourceLocation blockId = BuiltInRegistries.BLOCK.getKey(blockItem.getBlock());
            if (blockId != null && containsAny(normalize(blockId.getPath()),
                    "plank", "planks", "wood", "log", "bamboo_block")) return true;
        }
        return false;
    }

    private static boolean isExcludedMaterialStack(ItemStack stack) {
        if (stack.getMaxDamage() > 0 || stack.getItem() instanceof net.minecraft.world.item.Equipable
                || stack.has(DataComponents.TOOL)
                || stack.has(DataComponents.FOOD)
                || stack.has(DataComponents.CONTAINER)
                || stack.has(DataComponents.BUNDLE_CONTENTS)
                || stack.has(DataComponents.ATTRIBUTE_MODIFIERS)) {
            return true;
        }

        try {
            return stack.canPerformAction(ItemAbilities.PICKAXE_DIG)
                    || stack.canPerformAction(ItemAbilities.AXE_DIG)
                    || stack.canPerformAction(ItemAbilities.SHOVEL_DIG)
                    || stack.canPerformAction(ItemAbilities.HOE_DIG)
                    || stack.canPerformAction(ItemAbilities.SWORD_SWEEP);
        } catch (RuntimeException error) {
            // An item whose actions cannot be inspected is not safe to treat
            // as generic crafting material.
            return true;
        }
    }

    private static boolean isStickLike(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        if (stack.is(Items.STICK)
                || hasAnyItemTag(stack, "c:rods", "forge:rods", "c:wooden_rods", "forge:wooden_rods")) {
            return true;
        }
        // Use tags, registered ID and implementation class only. A custom
        // display name must never turn an unrelated item into a crafting handle.
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        String normalized = normalize(itemId == null ? "" : itemId.getPath());
        if (containsAny(normalized, "stick", "rod", "shaft", "handle",
                "staff", "pole", "haft", "stave",
                "палк", "стерж", "древк", "рукоят", "жезл", "посох")) {
            return true;
        }
        for (Class<?> type = stack.getItem().getClass();
             type != null && type != Item.class; type = type.getSuperclass()) {
            String simpleName = normalize(type.getSimpleName());
            if (containsAny(simpleName, "stick", "rod", "shaft", "handle",
                    "staff", "pole", "haft", "stave")) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasAnyItemTag(ItemStack stack, String... ids) {
        for (String id : ids) {
            int separator = id.indexOf(':');
            if (separator <= 0 || separator == id.length() - 1) continue;
            TagKey<Item> tag = TagKey.create(Registries.ITEM,
                    ResourceLocation.fromNamespaceAndPath(id.substring(0, separator), id.substring(separator + 1)));
            if (stack.is(tag)) return true;
        }
        return false;
    }

    private static String tryMatch(String[] grid, String pattern) {
        String firstMaterial = "";
        for (int i = 0; i < 9; i++) {
            char expected = pattern.charAt(i);
            String actual = grid[i] == null ? "empty" : grid[i];
            switch (expected) {
                case ' ' -> {
                    if (!isEmpty(actual)) return "";
                }
                case 'S' -> {
                    if (!isStickLike(actual)) return "";
                }
                case 'W' -> {
                    if (!isWoodLike(actual)) return "";
                    if (firstMaterial.isEmpty()) firstMaterial = actual;
                    else if (!actual.equals(firstMaterial)) return "";
                }
                case 'I' -> {
                    if (!isMaterialLike(actual) || isStickLike(actual)) return "";
                    if (firstMaterial.isEmpty()) firstMaterial = actual;
                    else if (!actual.equals(firstMaterial)) return "";
                }
            }
        }
        return firstMaterial;
    }

    public static boolean isStickLike(String value) {
        String normalized = normalize(value);
        return normalized.contains("stick") || normalized.contains("rod")
                || normalized.contains("shaft") || normalized.contains("handle")
                || normalized.contains("staff") || normalized.contains("pole")
                || normalized.contains("haft");
    }

    /** Exact occupied cells in row-major 3x3 order. */
    public static String occupiedMask(ItemStackArray recipe) {
        return recipe == null ? "000000000" : occupiedMask(recipe.items);
    }

    public static String occupiedMask(ItemStack[] grid) {
        if (grid == null || grid.length != 9) return "INVALID";
        StringBuilder mask = new StringBuilder(9);
        for (ItemStack stack : grid) mask.append(stack != null && !stack.isEmpty() ? '1' : '0');
        return mask.toString();
    }

    /** Standard tools and armor require an exact supported recipe silhouette. */
    public static boolean isPatternBoundToolOrArmorName(String value) {
        String normalized = normalize(value).replace('ё', 'е');
        return containsAny(normalized,
                "pickaxe", "axe", "shovel", "hoe", "scythe", "hammer",
                "helmet", "chestplate", "leggings", "boots", "armor", "armour",
                "кирк", "топор", "лопат", "мотыг", "кос", "молот",
                "шлем", "нагруд", "понож", "ботин", "брон");
    }


    /**
     * Modded materials have arbitrary names. The exact pickaxe silhouette is
     * strong enough evidence to accept any three different non-handle items.
     * Known material names remain supported, but are no longer a whitelist.
     */
    private static boolean isMaterialCandidate(String value) {
        return !isEmpty(value) && !isStickLike(value) && isMaterialLike(value);
    }

    private static boolean isWoodLike(String value) {
        String normalized = normalize(value);
        return containsAny(normalized, "plank", "wood", "log", "bamboo", "доска", "дерев", "брев");
    }

    public static boolean isMaterialLike(String value) {
        String normalized = normalize(value);
        if (isEmpty(normalized)) return false;
        return containsAny(normalized,
                "ingot", "ore", "gem", "diamond", "iron", "gold", "copper", "netherite",
                "crystal", "alloy", "metal", "steel", "bronze", "stone", "flint", "obsidian",
                "quartz", "wood", "plank", "bone", "emerald", "lapis", "amethyst", "ruby",
                "sapphire", "titanium", "silver", "cobalt", "tin", "lead", "ingot", "nugget",
                "dust", "raw", "material", "adamant", "mythril", "mithril", "orichalcum",
                "uranium", "nickel", "zinc", "cinnabar", "желез", "мед", "сталь", "камень",
                "дерев", "руд", "слиток", "самоцвет", "кристалл", "алмаз", "золот", "бронз",
                "титан", "серебр", "кобальт", "олов", "свинец");
    }

    private static boolean containsAny(String value, String... words) {
        for (String word : words) if (value.contains(word)) return true;
        return false;
    }

    private static boolean isEmpty(String value) {
        return value == null || value.isBlank() || value.equalsIgnoreCase("empty");
    }

    private static String normalize(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT).replace('_', ' ').replace(':', ' ');
    }

    private static List<String> shiftPattern(String pattern) {
        List<String> output = new ArrayList<>(9);
        char[][] source = new char[3][3];
        for (int i = 0; i < 9; i++) source[i / 3][i % 3] = pattern.charAt(i);

        int minX = 3, minY = 3, maxX = -1, maxY = -1;
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 3; x++) {
                if (source[y][x] != ' ') {
                    minX = Math.min(minX, x);
                    maxX = Math.max(maxX, x);
                    minY = Math.min(minY, y);
                    maxY = Math.max(maxY, y);
                }
            }
        }

        int width = maxX - minX + 1;
        int height = maxY - minY + 1;
        char[][] shape = new char[height][width];
        for (int y = 0; y < height; y++) System.arraycopy(source[minY + y], minX, shape[y], 0, width);

        for (int dy = 0; dy <= 3 - height; dy++) {
            for (int dx = 0; dx <= 3 - width; dx++) {
                StringBuilder shifted = new StringBuilder("         ");
                for (int y = 0; y < height; y++) {
                    for (int x = 0; x < width; x++) {
                        shifted.setCharAt((y + dy) * 3 + (x + dx), shape[y][x]);
                    }
                }
                output.add(shifted.toString());
            }
        }
        return output;
    }
}
