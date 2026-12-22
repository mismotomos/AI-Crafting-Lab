package com.watermelon0117.aicraft.gpt.opanai;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class RecipeShapeMatcher {
    private static final List<Map.Entry<String, String>> PATTERNS = List.of(
            Map.entry("Pickaxe", "III S  S "),
            Map.entry("Axe", "II IS  S "),
            Map.entry("Axe", " II SI S "),
            Map.entry("Shovel", " I  S  S "),
            Map.entry("Hoe", "II  S  S "),
            Map.entry("Hoe", " II S  S "),
            Map.entry("Helmet", "IIII I   "),
            Map.entry("Chestplate", "I IIIIIII"),
            Map.entry("Leggings", "IIII II I"),
            Map.entry("Boots", "I II I   ")
    );

    public record Match(String shapeName, String material) {}

    private RecipeShapeMatcher() {}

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
                case 'I' -> {
                    if (isEmpty(actual)) return "";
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


    /**
     * Modded materials have arbitrary names. The exact pickaxe silhouette is
     * strong enough evidence to accept any three different non-handle items.
     * Known material names remain supported, but are no longer a whitelist.
     */
    private static boolean isMaterialCandidate(String value) {
        return !isEmpty(value) && !isStickLike(value);
    }

    public static boolean isMaterialLike(String value) {
        String normalized = normalize(value);
        if (isEmpty(normalized)) return false;
        return containsAny(normalized,
                "ingot", "ore", "gem", "diamond", "iron", "gold", "copper", "netherite",
                "crystal", "alloy", "metal", "steel", "bronze", "stone", "flint", "obsidian",
                "quartz", "wood", "plank", "bone", "emerald", "lapis", "amethyst", "ruby",
                "sapphire", "titanium", "silver", "cobalt", "tin", "lead");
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
