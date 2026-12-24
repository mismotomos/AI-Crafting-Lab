package com.watermelon0117.aicraft.gpt;

import com.watermelon0117.aicraft.common.ItemStackArray;
import com.watermelon0117.aicraft.gpt.opanai.RecipeShapeMatcher;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Set;

/**
 * Separates new placed-block concepts from held-item concepts.
 *
 * The classifier is deliberately conservative: it never treats a BlockItem
 * source as the crafted result. Placed results are routed to AICraft's own
 * generated block adapter and get a new generated ID and block texture.
 */
public final class CraftIntentClassifier {
    private static final Set<String> PLACEABLE_WORDS = Set.of(
            "block", "blocks", "placeable", "structure", "stake", "post", "pillar",
            "pylon", "marker", "door", "trapdoor", "gate", "fence", "wall",
            "slab", "stairs", "stair", "step", "barrier", "grate", "bars",
            "sign", "panel", "platform", "tile", "lantern", "lamp",
            "board", "boards", "plank", "planks", "wooden_board", "timber",
            "доска", "доски", "дощечка", "дощечки", "плашка", "планка",
            "блок", "блоки", "размещаемый", "конструкция", "кол", "стойка",
            "столб", "опора", "дверь", "дверца", "люк", "ворота", "забор",
            "стена", "плита", "ступени", "ступень", "барьер", "решетка",
            "решётка", "перила", "табличка", "панель", "платформа", "плитка",
            "фонарь", "лампа");

    private CraftIntentClassifier() {
    }

    public static boolean requiresGeneratedBlock(
            String concept, ItemStackArray recipe, String declaredMechanic) {
        RecipeShapeMatcher.Match shape = RecipeShapeMatcher.match(recipe);
        if (shape != null && isBlockRecipeShape(shape.shapeName())) return true;

        if (containsPlaceableIntent(declaredMechanic)) return true;

        String normalized = normalize(concept);
        if (containsPlaceableIntent(normalized)) return true;

        return false;
    }

    public static boolean containsPlaceableIntent(String value) {
        String normalized = normalize(value);
        if (normalized.isBlank()) return false;
        for (String token : normalized.split("\\s+")) {
            if (PLACEABLE_WORDS.contains(token)) return true;
        }
        return normalized.contains("blockplacement")
                || normalized.contains("placeblock")
                || normalized.contains("canbeplaced")
                || normalized.contains("woodenboard")
                || normalized.contains("деревяннаядоска")
                || normalized.contains("ставитьблок")
                || normalized.contains("разместитьблок");
    }

    public static boolean isDoorLike(String value) {
        String normalized = normalize(value);
        return normalized.contains("door") || normalized.contains("trapdoor")
                || normalized.contains("gate") || normalized.contains("двер")
                || normalized.contains("люк") || normalized.contains("ворот");
    }

    public static boolean isBlockRecipeShape(String shape) {
        if (shape == null) return false;
        return switch (shape) {
            case "Door", "Trapdoor", "Fence", "FenceGate", "Chest", "Slab",
                    "Stairs", "Wall", "Block", "Sign", "Ladder", "Bed" -> true;
            default -> false;
        };
    }

    private static String normalize(String value) {
        if (value == null || value.isBlank()) return "";
        String normalized = Normalizer.normalize(value, Normalizer.Form.NFKC)
                .toLowerCase(Locale.ROOT).replace('ё', 'е')
                .replace('_', ' ').replace('-', ' ');
        return normalized.replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
    }
}
