package com.watermelon0117.aicraft.gpt;

import com.watermelon0117.aicraft.common.ItemStackArray;
import com.watermelon0117.aicraft.gpt.opanai.RecipeShapeMatcher;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Prevents an LLM-suggested title from contradicting the authoritative 3x3
 * recipe pattern. The model may provide a variation adjective, but the
 * detected Minecraft shape and material identity determine the base noun.
 */
public final class RecipeNameResolver {
    private static final Set<String> SHAPE_WORDS = Set.of(
            "pickaxe", "axe", "shovel", "hoe", "helmet", "chestplate", "leggings", "boots",
            "door", "trapdoor", "fence", "fencegate", "chest", "slab", "stairs", "sign", "ladder", "block",
            "stake", "post", "pillar", "gate", "grate", "bars", "panel", "platform",
            "кирка", "кирку", "топор", "лопата", "мотыга", "шлем", "нагрудник", "поножи", "ботинки",
            "дверь", "дверца", "люк", "забор", "ворота", "сундук", "плита", "ступени", "табличка",
            "лестница", "блок", "кол", "стойка", "столб", "решетка", "решётка", "перила", "панель", "платформа");
    private static final Set<String> MATERIAL_WORDS = Set.of(
            "wood", "wooden", "oak", "spruce", "birch", "jungle", "acacia", "dark", "mangrove",
            "cherry", "bamboo", "crimson", "warped", "stone", "cobble", "iron", "gold", "golden",
            "diamond", "netherite", "copper", "bronze", "steel", "silver", "tin", "lead", "cobalt",
            "titanium", "platinum", "uranium", "amethyst", "emerald", "ruby", "sapphire", "crystal",
            "желез", "золот", "алмаз", "незерит", "мед", "дерев", "дуб", "ель", "берез", "камен",
            "сталь", "бронз", "серебр", "олов", "кобальт", "титан", "платин", "кристалл");
    private static final Set<String> WRONG_CATEGORY_WORDS = Set.of(
            "scythe", "sword", "staff", "wand", "scepter", "brush", "hoe", "shovel", "axe", "pickaxe",
            "коса", "меч", "посох", "жезл", "кисть", "щетка", "лопата", "топор", "кирка", "мотыга",
            "door", "trapdoor", "fence", "fencegate", "chest", "slab", "stairs", "sign", "ladder",
            "stake", "post", "pillar", "gate", "grate", "bars", "panel", "platform",
            "дверь", "дверца", "люк", "забор", "ворота", "сундук", "плита", "ступени", "табличка",
            "лестница", "кол", "стойка", "столб", "решетка", "решётка", "перила", "панель", "платформа");

    private RecipeNameResolver() {
    }

    public static String resolve(String proposedName, ItemStackArray recipe) {
        RecipeShapeMatcher.Match match = RecipeShapeMatcher.match(recipe);
        if (match == null) return clean(proposedName);
        return resolve(proposedName, match, isRussian(proposedName));
    }

    public static String resolve(String proposedName, RecipeShapeMatcher.Match match, boolean russian) {
        if (match == null) return clean(proposedName);
        String concept = proposedName == null ? "" : proposedName.toLowerCase(Locale.ROOT).replace('ё', 'е');
        if ("Block".equals(match.shapeName())
                && (concept.contains("board") || concept.contains("plank")
                    || concept.contains("доск") || concept.contains("дощеч") || concept.contains("плаш"))) {
            return clean(proposedName);
        }
        String category = match.shapeName();
        String material = materialLabel(match.material());
        boolean mixed = match.material() != null && match.material().contains(" + ");

        String variation = extractVariation(proposedName, category, material);
        String base;
        if (russian) {
            String noun = russianShape(category);
            String prefix = mixed ? "Составная" : russianMaterial(material, category);
            base = prefix.isBlank() ? noun : prefix + " " + noun;
            return variation.isBlank() ? base : variation + " " + base;
        }

        String noun = category;
        if ("Pickaxe".equals(category)) noun = "Pickaxe";
        if ("Axe".equals(category)) noun = "Axe";
        if ("Shovel".equals(category)) noun = "Shovel";
        if ("Hoe".equals(category)) noun = "Hoe";
        if ("Helmet".equals(category)) noun = "Helmet";
        if ("Chestplate".equals(category)) noun = "Chestplate";
        if ("Leggings".equals(category)) noun = "Leggings";
        if ("Boots".equals(category)) noun = "Boots";
        String prefix = mixed ? "Mixed-Material" : material;
        base = prefix.isBlank() ? noun : prefix + " " + noun;
        return variation.isBlank() ? base : variation + " " + base;
    }

    public static void normalizeIdeas(ItemIdeas ideas, ItemStackArray recipe, String language) {
        if (ideas == null) return;
        ideas.id = ensureThree(ideas.id);
        ideas.names = ensureThree(ideas.names);
        RecipeShapeMatcher.Match match = RecipeShapeMatcher.match(recipe);
        boolean russian = language != null && language.toLowerCase(Locale.ROOT).startsWith("ru");
        for (int i = 0; i < 3; i++) {
            String proposedId = match == null ? ideas.id[i] : resolve(ideas.id[i], match, false);
            ideas.id[i] = stableIdentifier(proposedId);
            if (match != null) {
                ideas.names[i] = resolve(ideas.names[i], match, russian);
            }
        }
    }

    /**
     * Stable registry/texture ID, kept separate from the human-readable idea
     * name. Dynamic block registration accepts only lowercase ASCII slugs.
     */
    public static String stableIdentifier(String value) {
        String source = value == null ? "" : value.trim().toLowerCase(Locale.ROOT).replace('ё', 'е');
        StringBuilder slug = new StringBuilder(Math.min(source.length(), 64));
        for (int offset = 0; offset < source.length();) {
            int codePoint = source.codePointAt(offset);
            offset += Character.charCount(codePoint);
            String transliteration = transliterate(codePoint);
            if (!transliteration.isEmpty()) {
                slug.append(transliteration);
            } else if (codePoint == '_' || codePoint >= '0' && codePoint <= '9'
                    || codePoint >= 'a' && codePoint <= 'z') {
                slug.appendCodePoint(codePoint);
            } else if (slug.length() > 0 && slug.charAt(slug.length() - 1) != '_') {
                slug.append('_');
            }
        }

        String normalized = slug.toString().replaceAll("_+", "_")
                .replaceAll("^_+|_+$", "");
        if (normalized.isBlank()) {
            normalized = "generated_" + Integer.toUnsignedString(source.hashCode(), 36);
        }
        if (normalized.length() > 64) {
            String suffix = "_" + Integer.toUnsignedString(source.hashCode(), 36);
            normalized = normalized.substring(0, 64 - suffix.length()) + suffix;
        }
        return normalized;
    }

    private static String transliterate(int codePoint) {
        return switch (codePoint) {
            case 'а' -> "a";
            case 'б' -> "b";
            case 'в' -> "v";
            case 'г' -> "g";
            case 'д' -> "d";
            case 'е' -> "e";
            case 'ё' -> "yo";
            case 'ж' -> "zh";
            case 'з' -> "z";
            case 'и' -> "i";
            case 'й' -> "y";
            case 'к' -> "k";
            case 'л' -> "l";
            case 'м' -> "m";
            case 'н' -> "n";
            case 'о' -> "o";
            case 'п' -> "p";
            case 'р' -> "r";
            case 'с' -> "s";
            case 'т' -> "t";
            case 'у' -> "u";
            case 'ф' -> "f";
            case 'х' -> "kh";
            case 'ц' -> "ts";
            case 'ч' -> "ch";
            case 'ш' -> "sh";
            case 'щ' -> "shch";
            case 'ъ', 'ь' -> "";
            case 'ы' -> "y";
            case 'э' -> "e";
            case 'ю' -> "yu";
            case 'я' -> "ya";
            default -> "";
        };
    }

    private static String[] ensureThree(String[] values) {
        String[] result = new String[3];
        for (int i = 0; i < 3; i++) {
            result[i] = values != null && i < values.length && values[i] != null
                    ? values[i] : "";
        }
        return result;
    }

    public static String requiredIdeaName(RecipeShapeMatcher.Match match, boolean russian) {
        return resolve("", match, russian);
    }

    private static String extractVariation(String proposedName, String expectedShape, String material) {
        String cleaned = clean(proposedName);
        if (cleaned.isBlank()) return "";
        String normalized = cleaned.toLowerCase(Locale.ROOT).replace('ё', 'е');
        String[] sourceTokens = normalized.split("[^\\p{L}\\p{N}]+");
        for (String wrong : sourceTokens) {
            if (!WRONG_CATEGORY_WORDS.contains(wrong)) continue;
            String wrongShape = shapeForWord(wrong);
            if (!wrongShape.equals(expectedShape)) return "";
        }

        List<String> variation = new ArrayList<>();
        String materialRoot = normalizeMaterial(material);
        for (String token : cleaned.split("\\s+")) {
            String lower = token.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}-]", "");
            if (lower.isBlank() || SHAPE_WORDS.contains(lower) || MATERIAL_WORDS.contains(lower)
                    || isRussianMaterialToken(lower)
                    || lower.equals("mixed") || lower.equals("mixed-material")
                    || lower.equals("составная") || lower.equals("составной")
                    || lower.equals("составное") || lower.equals("material") || lower.equals("crafted")
                    || lower.equals("item") || lower.equals("tool") || lower.equals("new")
                    || lower.equals("source") || lower.equals("original") || lower.equals("base")
                    || lower.equals("из") || lower.equals("разных") || lower.equals("материалов")) {
                continue;
            }
            if (!materialRoot.isBlank() && lower.contains(materialRoot)) continue;
            variation.add(titleCase(token));
            if (variation.size() >= 2) break;
        }
        return String.join(" ", variation);
    }

    private static boolean isRussianMaterialToken(String token) {
        return token.startsWith("желез") || token.startsWith("золот") || token.startsWith("алмаз")
                || token.startsWith("незерит") || token.startsWith("медн") || token.startsWith("дерев")
                || token.startsWith("дубов") || token.startsWith("камен") || token.startsWith("стальн")
                || token.startsWith("бронзов") || token.startsWith("серебр") || token.startsWith("олов");
    }

    private static String shapeForWord(String value) {
        return switch (value) {
            case "pickaxe", "кирка" -> "Pickaxe";
            case "axe", "топор" -> "Axe";
            case "shovel", "лопата" -> "Shovel";
            case "hoe", "мотыга" -> "Hoe";
            case "helmet", "шлем" -> "Helmet";
            case "chestplate", "нагрудник" -> "Chestplate";
            case "leggings", "поножи" -> "Leggings";
            case "boots", "ботинки" -> "Boots";
            case "door", "дверь", "дверца" -> "Door";
            case "trapdoor", "люк" -> "Trapdoor";
            case "fence", "забор" -> "Fence";
            case "fencegate", "gate", "ворота" -> "FenceGate";
            case "chest", "сундук" -> "Chest";
            case "slab", "плита" -> "Slab";
            case "stairs", "stair", "ступени", "лестница" -> "Stairs";
            case "sign", "табличка" -> "Sign";
            case "ladder" -> "Ladder";
            case "block", "блок", "stake", "post", "pillar", "кол", "стойка", "столб" -> "Block";
            default -> "";
        };
    }

    private static List<String> shapeAliases(String shape) {
        return switch (shape) {
            case "Pickaxe" -> List.of("pickaxe", "кирк");
            case "Axe" -> List.of("axe", "топор");
            case "Shovel" -> List.of("shovel", "лопат");
            case "Hoe" -> List.of("hoe", "мотыг");
            case "Helmet" -> List.of("helmet", "шлем");
            case "Chestplate" -> List.of("chestplate", "нагрудник");
            case "Leggings" -> List.of("leggings", "понож");
            case "Boots" -> List.of("boots", "ботин");
            case "Door" -> List.of("door", "двер");
            case "Trapdoor" -> List.of("trapdoor", "люк");
            case "Fence" -> List.of("fence", "забор");
            case "FenceGate" -> List.of("fencegate", "gate", "ворот");
            case "Chest" -> List.of("chest", "сундук");
            case "Slab" -> List.of("slab", "плит");
            case "Stairs" -> List.of("stairs", "stair", "ступен", "лестниц");
            case "Sign" -> List.of("sign", "таблич");
            case "Ladder" -> List.of("ladder", "лестниц");
            case "Block" -> List.of("block", "блок", "stake", "post", "pillar", "кол", "стойк", "столб");
            default -> List.of();
        };
    }

    private static String materialLabel(String materialSummary) {
        if (materialSummary == null || materialSummary.isBlank() || materialSummary.contains(" + ")) return "";
        ResourceLocation id = ResourceLocation.tryParse(materialSummary.trim());
        if (id != null) {
            Item item = BuiltInRegistries.ITEM.getOptional(id).orElse(null);
            if (item != null) {
                String path = id.getPath();
                for (String suffix : List.of("_ingot", "_ore", "_block", "_planks", "_log",
                        "_wood", "_gem", "_dust", "_nugget", "_raw", "_plate", "_material")) {
                    if (path.endsWith(suffix)) {
                        path = path.substring(0, path.length() - suffix.length());
                        break;
                    }
                }
                return titleCase(path.replace('_', ' '));
            }
        }
        String value = materialSummary.trim();
        int colon = value.indexOf(':');
        if (colon >= 0) value = value.substring(colon + 1);
        for (String suffix : List.of("_ingot", "_ore", "_block", "_planks", "_log", "_wood",
                "_gem", "_dust", "_nugget", "_raw", "_plate", "_material")) {
            if (value.endsWith(suffix)) {
                value = value.substring(0, value.length() - suffix.length());
                break;
            }
        }
        return titleCase(value.replace('_', ' '));
    }

    private static String normalizeMaterial(String material) {
        return material == null ? "" : material.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]", "");
    }

    private static String russianMaterial(String material, String shape) {
        String value = material.toLowerCase(Locale.ROOT);
        if (value.contains("iron") || value.contains("желез")) return "Железная";
        if (value.contains("gold") || value.contains("золот")) return "Золотая";
        if (value.contains("diamond") || value.contains("алмаз")) return "Алмазная";
        if (value.contains("netherite") || value.contains("незерит")) return "Незеритовая";
        if (value.contains("copper") || value.contains("мед")) return "Медная";
        if (value.contains("oak") || value.contains("дуб")) return "Дубовая";
        if (value.contains("spruce") || value.contains("ель")) return "Еловая";
        if (value.contains("birch") || value.contains("берез")) return "Березовая";
        if (value.contains("jungle")) return "Тропическая";
        if (value.contains("acacia")) return "Акациевая";
        if (value.contains("cherry")) return "Вишневая";
        if (value.contains("mangrove")) return "Мангровая";
        if (value.contains("bamboo")) return "Бамбуковая";
        if (value.contains("wood") || value.contains("дерев")) return "Деревянная";
        if (value.contains("stone") || value.contains("камен")) return "Каменная";
        if (value.contains("steel") || value.contains("сталь")) return "Стальная";
        if (value.isBlank()) return "";
        return material;
    }

    private static String russianShape(String shape) {
        return switch (shape) {
            case "Pickaxe" -> "кирка";
            case "Axe" -> "топор";
            case "Shovel" -> "лопата";
            case "Hoe" -> "мотыга";
            case "Helmet" -> "шлем";
            case "Chestplate" -> "нагрудник";
            case "Leggings" -> "поножи";
            case "Boots" -> "ботинки";
            case "Door" -> "дверь";
            case "Trapdoor" -> "люк";
            case "Fence" -> "забор";
            case "FenceGate" -> "ворота";
            case "Chest" -> "сундук";
            case "Slab" -> "плита";
            case "Stairs" -> "ступени";
            case "Sign" -> "табличка";
            case "Ladder" -> "лестница";
            case "Block" -> "блок";
            default -> shape;
        };
    }

    private static boolean isRussian(String value) {
        return value != null && value.chars().anyMatch(ch -> ch >= 0x0400 && ch <= 0x04FF);
    }

    private static String titleCase(String value) {
        StringBuilder out = new StringBuilder(value.length());
        boolean upper = true;
        for (char ch : value.toCharArray()) {
            if (Character.isWhitespace(ch) || ch == '-') {
                out.append(ch);
                upper = true;
            } else {
                out.append(upper ? Character.toUpperCase(ch) : ch);
                upper = false;
            }
        }
        return out.toString();
    }

    private static String clean(String value) {
        if (value == null) return "";
        String cleaned = value.replaceAll("[\\r\\n]+", " ").trim();
        if (cleaned.length() > 80) cleaned = cleaned.substring(0, 80).trim();
        return cleaned;
    }
}
