package com.watermelon0117.aicraft.gpt.opanai;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class RecipeShapeMatcher {
    private static final List<Map.Entry<String, String>> PATTERNS = List.of(
            Map.entry("Pickaxe", "III S  S "),
            Map.entry("Axe", "II IS  S "),
            Map.entry("Axe", " II SI S "),
            Map.entry("Shovel", " I  S  S "),
            Map.entry("Hoe", "II  S  S "),
            Map.entry("Hoe", " II S  S "),
            Map.entry("Sword", " I  I  S "),
            Map.entry("Helmet", "IIII I   "),
            Map.entry("Chestplate", "I IIIIIII"),
            Map.entry("Leggings", "IIII II I"),
            Map.entry("Boots", "I II I   ")
    );

    public record Match(String shapeName, String material) {
    }

    private RecipeShapeMatcher() {
    }

    public static Match match(String[] grid) {
        if (grid == null || grid.length != 9) {
            return null;
        }
        for (Map.Entry<String, String> entry : PATTERNS) {
            for (String shifted : shiftPattern(entry.getValue())) {
                String materials = tryMatch(grid, shifted);
                if (materials != null) {
                    return new Match(entry.getKey(), materials);
                }
            }
        }
        return null;
    }

    private static String tryMatch(String[] grid, String pattern) {
        Set<String> materials = new LinkedHashSet<>();
        for (int i = 0; i < 9; i++) {
            String actual = grid[i] == null ? "empty" : grid[i].trim();
            char expected = pattern.charAt(i);
            switch (expected) {
                case ' ' -> {
                    if (!actual.equalsIgnoreCase("empty")) {
                        return null;
                    }
                }
                case 'S' -> {
                    if (!isStickLike(actual)) {
                        return null;
                    }
                }
                case 'I' -> {
                    if (actual.isEmpty() || actual.equalsIgnoreCase("empty")) {
                        return null;
                    }
                    materials.add(actual);
                }
                default -> {
                    return null;
                }
            }
        }
        return materials.isEmpty() ? null : String.join(", ", materials);
    }

    private static boolean isStickLike(String name) {
        String normalized = name.toLowerCase(java.util.Locale.ROOT)
                .replace('_', ' ')
                .replace(':', ' ')
                .trim();
        return normalized.contains("stick")
                || normalized.endsWith("rod")
                || normalized.contains(" rod ")
                || normalized.contains("shaft");
    }

    private static List<String> shiftPattern(String pattern) {
        List<String> out = new ArrayList<>(9);
        char[][] src = new char[3][3];

        for (int i = 0; i < 9; i++) {
            src[i / 3][i % 3] = pattern.charAt(i);
        }

        int minX = 3, minY = 3, maxX = -1, maxY = -1;
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 3; x++) {
                if (src[y][x] != ' ') {
                    minX = Math.min(minX, x);
                    maxX = Math.max(maxX, x);
                    minY = Math.min(minY, y);
                    maxY = Math.max(maxY, y);
                }
            }
        }

        int w = maxX - minX + 1;
        int h = maxY - minY + 1;
        char[][] shape = new char[h][w];
        for (int y = 0; y < h; y++) {
            System.arraycopy(src[minY + y], minX, shape[y], 0, w);
        }

        for (int dy = 0; dy <= 3 - h; dy++) {
            for (int dx = 0; dx <= 3 - w; dx++) {
                StringBuilder shifted = new StringBuilder("         ");
                for (int y = 0; y < h; y++) {
                    for (int x = 0; x < w; x++) {
                        shifted.setCharAt((y + dy) * 3 + x + dx, shape[y][x]);
                    }
                }
                out.add(shifted.toString());
            }
        }
        return out;
    }

    /** Lightweight deterministic checks exposed by /aicraft debug selftest. */
    public static List<String> runSelfTests() {
        List<String> results = new ArrayList<>();
        String[] mixedPickaxe = {
                "Copper Ingot", "Iron Ingot", "Diamond",
                "empty", "Oak Stick", "empty",
                "empty", "Bamboo Stick", "empty"
        };
        Match pickaxe = match(mixedPickaxe);
        results.add("mixed-material pickaxe: " + (pickaxe != null && pickaxe.shapeName().equals("Pickaxe") ? "PASS" : "FAIL"));

        String[] mixedShovel = {
                "empty", "Copper Ingot", "empty",
                "empty", "Oak Stick", "empty",
                "empty", "Bamboo Stick", "empty"
        };
        Match shovel = match(mixedShovel);
        results.add("mixed-material shovel: " + (shovel != null && shovel.shapeName().equals("Shovel") ? "PASS" : "FAIL"));

        String[] empty = {"empty", "empty", "empty", "empty", "empty", "empty", "empty", "empty", "empty"};
        results.add("empty grid rejected: " + (match(empty) == null ? "PASS" : "FAIL"));
        return results;
    }
}