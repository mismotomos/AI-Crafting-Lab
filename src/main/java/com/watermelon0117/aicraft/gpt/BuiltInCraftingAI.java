package com.watermelon0117.aicraft.gpt;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.watermelon0117.aicraft.blocks.AIBlockAttach;
import com.watermelon0117.aicraft.blocks.AIBlockHardness;
import com.watermelon0117.aicraft.blocks.AIBlockLight;
import com.watermelon0117.aicraft.blocks.AIBlockShape;
import com.watermelon0117.aicraft.blocks.AIBlockSound;
import com.watermelon0117.aicraft.blocks.AIBlockTool;
import com.watermelon0117.aicraft.blocks.AIBlockTransparency;
import com.watermelon0117.aicraft.common.AICraftingTableCommonConfigs;
import com.watermelon0117.aicraft.common.BlockFaces;
import com.watermelon0117.aicraft.common.ItemStackArray;
import com.watermelon0117.aicraft.gpt.delegate.ItemGenerator;
import com.watermelon0117.aicraft.gpt.opanai.ItemResult;
import com.watermelon0117.aicraft.gpt.opanai.RecipeShapeMatcher;
import com.watermelon0117.aicraft.gpt.RuntimeImplementationCatalog;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.loading.FMLPaths;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Offline crafting planner. It uses the real loaded Minecraft registries and
 * the same server-side mechanic validator as remote providers. It is not a
 * neural network: the built-in policy uses deterministic recipe rules and
 * learns safe implementation preferences from successful local crafts.
 */
public final class BuiltInCraftingAI {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final int MEMORY_LIMIT = 512;
    private static final Map<String, MemoryEntry> MEMORY = new LinkedHashMap<>();
    private static boolean memoryLoaded;

    private BuiltInCraftingAI() {
    }

    public static ItemIdeas generateIdeas(ItemStackArray recipe, String language) {
        ItemIdeas ideas = new ItemIdeas();
        if (recipe == null || recipe.items == null || recipe.items.length != 9) {
            ideas.id = new String[]{"Crafted Item", "Refined Item", "Improved Item"};
            ideas.names = ideas.id.clone();
            return ideas;
        }

        RecipeShapeMatcher.Match shape = RecipeShapeMatcher.match(recipe);
        ItemStack bookTarget = recipe.getBookModifierTarget();
        if (!bookTarget.isEmpty()) {
            String target = compactName(bookTarget.getHoverName().getString());
            boolean special = recipe.hasSpecialBookModifierWithTarget()
                    && ItemStackArray.isBookLike(bookTarget)
                    && !recipe.getTextureSourceIdForBookModifiedResult(bookTarget.getItem()).isBlank();
            if (special) {
                ideas.id = new String[]{"open_book", "seal_book", "preserve_book"};
                ideas.names = russian(language)
                        ? new String[]{"Открыть " + target, "Запечатать " + target, "Сохранить " + target}
                        : new String[]{"Open " + target, "Seal " + target, "Preserve " + target};
            } else if (recipe.hasSpecialBookModifierWithTarget()) {
                ideas.id = new String[]{"preserve_book", "reinforced_book", "restored_book"};
                ideas.names = russian(language)
                        ? new String[]{"Сохранить " + target, "Укрепить " + target, "Восстановить " + target}
                        : new String[]{"Preserve " + target, "Reinforced " + target, "Restored " + target};
            } else {
                ideas.id = new String[]{"enchanted_" + safeId(target), "upgraded_" + safeId(target),
                        "improved_" + safeId(target)};
                ideas.names = russian(language)
                        ? new String[]{"Зачарованный " + target, "Улучшенный " + target, "Усиленный " + target}
                        : new String[]{"Enchanted " + target, "Upgraded " + target, "Improved " + target};
            }
        } else if (shape != null) {
            String tool = shape.shapeName();
            if ("Pickaxe".equals(tool)) {
                ideas.id = new String[]{"reinforced_pickaxe", "balanced_pickaxe", "durable_pickaxe"};
                ideas.names = russian(language)
                        ? new String[]{"Усиленная кирка", "Сбалансированная кирка", "Прочная кирка"}
                        : new String[]{"Reinforced Pickaxe", "Balanced Pickaxe", "Durable Pickaxe"};
            } else if ("Axe".equals(tool)) {
                ideas.id = new String[]{"reinforced_axe", "balanced_axe", "durable_axe"};
                ideas.names = russian(language)
                        ? new String[]{"Усиленный топор", "Сбалансированный топор", "Прочный топор"}
                        : new String[]{"Reinforced Axe", "Balanced Axe", "Durable Axe"};
            } else if ("Shovel".equals(tool)) {
                ideas.id = new String[]{"reinforced_shovel", "balanced_shovel", "durable_shovel"};
                ideas.names = russian(language)
                        ? new String[]{"Усиленная лопата", "Сбалансированная лопата", "Прочная лопата"}
                        : new String[]{"Reinforced Shovel", "Balanced Shovel", "Durable Shovel"};
            } else if ("Hoe".equals(tool)) {
                ideas.id = new String[]{"reinforced_hoe", "balanced_hoe", "durable_hoe"};
                ideas.names = russian(language)
                        ? new String[]{"Усиленная мотыга", "Сбалансированная мотыга", "Прочная мотыга"}
                        : new String[]{"Reinforced Hoe", "Balanced Hoe", "Durable Hoe"};
            } else {
                fillMaterialIdeas(ideas, recipe, language);
            }
        } else {
            fillMaterialIdeas(ideas, recipe, language);
        }

        ideas.analyzeMechanics(recipe);
        return ideas;
    }

    private static void fillMaterialIdeas(ItemIdeas ideas, ItemStackArray recipe, String language) {
        List<String> materials = new ArrayList<>();
        for (ItemStack stack : recipe.items) {
            if (stack == null || stack.isEmpty()) continue;
            String name = compactName(stack.getHoverName().getString());
            if (!materials.contains(name)) materials.add(name);
        }
        String base = materials.isEmpty() ? (russian(language) ? "предмет" : "item") : materials.get(0);
        String second = materials.size() > 1 ? materials.get(1) : base;
        ideas.id = new String[]{
                "crafted_" + safeId(base),
                "reinforced_" + safeId(base),
                "combined_" + safeId(base) + "_" + safeId(second)
        };
        ideas.names = russian(language)
                ? new String[]{"Созданный " + base, "Усиленный " + base, "Комбинированный " + base}
                : new String[]{"Crafted " + base, "Reinforced " + base, "Combined " + base};
    }

    /**
     * Generates a local result without a network request. An evidence-backed
     * candidate is always selected exactly; no model-supplied class is loaded.
     */
    public static com.watermelon0117.aicraft.gpt.GeneratedItem generateResult(
            String id, String name, ItemStackArray recipe, String requiredImplementationId) {
        if (isUnsafeConcept(name)) {
            throw new IllegalArgumentException(
                    "The built-in crafting planner does not generate weapons or explosive items.");
        }

        RecipeShapeMatcher.Match shape = recipe == null ? null : RecipeShapeMatcher.match(recipe);
        ItemStack bookTarget = recipe == null ? ItemStack.EMPTY : recipe.getBookModifierTarget();
        if (!bookTarget.isEmpty()) {
            return generateBookModifiedResult(id, name, recipe, bookTarget);
        }

        if (isBlockConcept(name) && (shape == null || !isToolShape(shape))) {
            String registeredBlockId = "aicraft:ai_block";
            if (!registeredBlockId.isBlank()) {
                ItemResult blockResult = new ItemResult();
                blockResult.visual_description = "Reuse the exact registered mod block implementation.";
                blockResult.implementation_type = "block";
                blockResult.implementation_id = "aicraft:ai_block";
                blockResult.item_class = "aicraft:ai_block";
                blockResult.requires_mechanic = true;
                blockResult.mechanic_description = "Placeable block implementation";
                blockResult.special_book_operation = "none";
                return com.watermelon0117.aicraft.gpt.GeneratedItem.fromJson(
                        blockResult, id, name, null, recipe);
            }
            return new com.watermelon0117.aicraft.gpt.GeneratedItem(
                    ItemStack.EMPTY, null, false, generateBlock(name, recipe));
        }

        ItemResult result = new ItemResult();
        result.visual_description = "Offline Minecraft pixel-art item: " + name;
        result.is_shapeless_crafting = false;
        result.requires_mechanic = mechanicRequested(name, shape);
        result.mechanic_description = result.requires_mechanic
                ? requestedMechanicSummary(name, shape) : "";
        result.special_book_operation = "none";

        if (requiredImplementationId != null && !requiredImplementationId.isBlank()) {
            result.implementation_type = "template";
            result.implementation_id = requiredImplementationId.trim();
            result.item_class = requiredImplementationId.trim();
        } else {
            String namedImplementation = chooseRegisteredItem(name);
            String learned = namedImplementation.isBlank() ? learnedImplementation(recipe) : namedImplementation;
            if (!learned.isBlank()) {
                result.implementation_type = "template";
                result.implementation_id = learned;
                result.item_class = learned;
            } else if (isFoodConcept(name)) {
                result.implementation_type = "legacy";
                result.implementation_id = GeneratedItemClassRegistry.FOOD;
                result.item_class = GeneratedItemClassRegistry.FOOD;
                result.is_edible = true;
                result.nutrition_value = 4;
                result.food_is_solid_or_liquid = "solid";
            } else {
                result.implementation_type = "legacy";
                result.implementation_id = GeneratedItemClassRegistry.STANDARD;
                result.item_class = GeneratedItemClassRegistry.STANDARD;
            }
        }

        applyToolShape(result, shape, recipe);
        ItemStack resolved = GeneratedItemClassRegistry.resolve(result).stack();
        byte[] texture = resolved.getItem() instanceof com.watermelon0117.aicraft.items.MainItem
                ? createSpritePng(name, recipe, AICraftingTableCommonConfigs.localSpriteSize(), false)
                : null;
        return com.watermelon0117.aicraft.gpt.GeneratedItem.fromJson(result, id, name, texture, recipe);
    }

    private static com.watermelon0117.aicraft.gpt.GeneratedItem generateBookModifiedResult(
            String id, String name, ItemStackArray recipe, ItemStack target) {
        ItemResult result = new ItemResult();
        ResourceLocation targetId = BuiltInRegistries.ITEM.getKey(target.getItem());
        if (targetId == null) {
            throw new IllegalArgumentException("The book target does not have a registered item ID.");
        }
        String targetTemplateId = GeneratedItemClassRegistry.getTemplateId(target);
        result.implementation_type = "template";
        result.implementation_id = targetTemplateId.isBlank() ? targetId.toString() : targetTemplateId;
        result.item_class = result.implementation_id;
        result.visual_description = "Preserve the exact target item and its original texture.";
        result.is_shapeless_crafting = false;
        result.requires_mechanic = false;
        result.mechanic_description = "";
        result.special_book_operation = "preserve";

        if (recipe.hasSpecialBookModifierWithTarget()
                && ItemStackArray.isBookLike(target)
                && !recipe.getTextureSourceIdForBookModifiedResult(target.getItem()).isBlank()) {
            String normalized = normalize(name);
            if (containsAny(normalized, "open", "откры")) {
                result.special_book_operation = "open_book";
            } else if (containsAny(normalized, "seal", "sealed", "запечат")) {
                result.special_book_operation = "seal_book";
            }
        }
        // GeneratedItem.makeItem copies the real target stack, validates the
        // exact registry identity and merges compatible enchantments if present.
        return com.watermelon0117.aicraft.gpt.GeneratedItem.fromJson(
                result, id, name, null, recipe);
    }

    /**
     * Deterministically resolve an explicitly named safe item class from the complete live mod registry.
     * This lets the offline planner choose real mod items such as brushes instead of always using the generic item.
     */
    private static String chooseRegisteredItem(String concept) {
        List<String> tokens = searchTokens(concept);
        if (tokens.isEmpty()) return "";
        String bestId = "";
        int bestScore = 0;
        for (RuntimeImplementationCatalog.ItemDescriptor descriptor : RuntimeImplementationCatalog.items()) {
            if (!descriptor.generationAllowed() || descriptor.blockItem()) continue;
            String id = normalize(descriptor.registryId());
            String type = normalize(descriptor.javaClass());
            String description = normalize(descriptor.descriptionKey());
            int score = matchScore(tokens, id, type, description);
            if (score > bestScore) {
                bestScore = score;
                bestId = descriptor.registryId();
            }
        }
        return bestScore >= 2 ? bestId : "";
    }

    /** Resolve an existing, actually placeable Block implementation by registry ID or class. */
    private static String chooseRegisteredBlock(String concept) {
        List<String> tokens = searchTokens(concept);
        if (tokens.isEmpty()) return "";
        String bestId = "";
        int bestScore = 0;
        for (RuntimeImplementationCatalog.BlockDescriptor descriptor : RuntimeImplementationCatalog.blocks()) {
            if (!descriptor.generationAllowed() || !descriptor.placeable()
                    || descriptor.blockItemId() == null || descriptor.blockItemId().isBlank()) continue;
            String id = normalize(descriptor.registryId());
            String type = normalize(descriptor.javaClass());
            String description = normalize(descriptor.descriptionKey());
            int score = matchScore(tokens, id, type, description);
            if (score > bestScore) {
                bestScore = score;
                bestId = descriptor.registryId();
            }
        }
        return bestScore >= 2 ? bestId : "";
    }

    private static List<String> searchTokens(String concept) {
        List<String> tokens = new ArrayList<>();
        String[] parts = concept == null ? new String[0]
                : concept.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+");
        Set<String> generic = Set.of("new", "item", "block", "crafted", "craft", "reinforced",
                "improved", "durable", "balanced", "functional", "modded", "the", "with", "of",
                "a", "an", "wooden", "stone", "iron", "gold", "golden", "diamond", "netherite");
        for (String part : parts) {
            String token = normalize(part);
            if (token.length() >= 3 && !generic.contains(token) && !tokens.contains(token)) tokens.add(token);
        }
        String value = normalize(concept);
        if (containsAny(value, "brush", "archaeology", "кисть", "щетка", "щётка")) {
            addToken(tokens, "brush");
            addToken(tokens, "archaeology");
        }
        if (containsAny(value, "staff", "wand", "scepter", "посох", "жезл")) {
            addToken(tokens, "staff");
            addToken(tokens, "wand");
            addToken(tokens, "scepter");
        }
        if (containsAny(value, "ведро")) addToken(tokens, "bucket");
        if (containsAny(value, "рюкзак")) addToken(tokens, "backpack");
        if (containsAny(value, "удоч")) addToken(tokens, "fishingrod");
        if (containsAny(value, "фонар")) addToken(tokens, "lantern");
        if (containsAny(value, "кирк")) addToken(tokens, "pickaxe");
        if (containsAny(value, "лопат")) addToken(tokens, "shovel");
        if (containsAny(value, "топор")) addToken(tokens, "axe");
        if (containsAny(value, "мотыг")) addToken(tokens, "hoe");
        if (containsAny(value, "плита")) addToken(tokens, "slab");
        if (containsAny(value, "ступен")) addToken(tokens, "stairs");
        if (containsAny(value, "забор")) addToken(tokens, "fence");
        if (containsAny(value, "стен")) addToken(tokens, "wall");
        return tokens;
    }

    private static void addToken(List<String> tokens, String value) {
        if (!tokens.contains(value)) tokens.add(value);
    }

    private static int matchScore(List<String> tokens, String id, String type, String description) {
        int score = 0;
        for (String token : tokens) {
            if (id.contains(token)) score += 2;
            if (type.contains(token)) score += 3;
            if (description.contains(token)) score += 1;
        }
        return score;
    }
    private static void applyToolShape(ItemResult result, RecipeShapeMatcher.Match shape,
                                       ItemStackArray recipe) {
        if (shape == null) return;
        result.is_tool = true;
        result.requires_mechanic = true;
        switch (shape.shapeName()) {
            case "Pickaxe" -> {
                result.is_suitable_for_breaking_stone = true;
                result.tier = chooseTier(recipe);
                result.mechanic_description = "Functional pickaxe mining";
            }
            case "Axe" -> {
                result.is_suitable_for_breaking_woods = true;
                result.tier = chooseTier(recipe);
                result.mechanic_description = "Functional axe mining";
            }
            case "Shovel" -> {
                result.is_suitable_for_breaking_dirt = true;
                result.tier = chooseTier(recipe);
                result.mechanic_description = "Functional shovel mining";
            }
            case "Hoe" -> {
                result.is_suitable_to_plow = true;
                result.tier = chooseTier(recipe);
                result.mechanic_description = "Functional hoe tilling";
            }
            default -> {
                result.is_tool = false;
                result.requires_mechanic = false;
            }
        }
    }

    private static String chooseTier(ItemStackArray recipe) {
        if (recipe == null) return "stone";
        boolean diamond = false;
        boolean iron = false;
        boolean gold = false;
        for (ItemStack stack : recipe.items) {
            if (stack == null || stack.isEmpty()) continue;
            ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
            String value = key == null ? "" : key.getPath().toLowerCase(Locale.ROOT);
            diamond |= value.contains("diamond");
            iron |= value.contains("iron") || value.contains("steel");
            gold |= value.contains("gold");
        }
        return diamond ? "diamond" : iron ? "iron" : gold ? "golden" : "stone";
    }

    private static boolean isToolShape(RecipeShapeMatcher.Match shape) {
        return "Pickaxe".equals(shape.shapeName()) || "Axe".equals(shape.shapeName())
                || "Shovel".equals(shape.shapeName()) || "Hoe".equals(shape.shapeName());
    }

    private static boolean mechanicRequested(String name, RecipeShapeMatcher.Match shape) {
        if (isToolShape(shape)) return true;
        String value = normalize(name);
        return containsAny(value, "wing", "wings", "крыл", "flight", "fly", "полет", "летать",
                "battery", "energy", "заряд", "энерг", "storage", "container", "inventory",
                "хранилищ", "контейнер", "рюкзак", "attribute", "attributes", "атрибут",
                "armor", "armour", "брон", "equip", "снаряж",
                "brush", "archaeology", "кисть", "щетка", "щётка",
                "staff", "wand", "scepter", "посох", "жезл");
    }

    private static String requestedMechanicSummary(String name, RecipeShapeMatcher.Match shape) {
        if (isToolShape(shape)) return "Functional " + shape.shapeName() + " behavior";
        return "Requested capability: " + compactName(name);
    }

    private static boolean isFoodConcept(String name) {
        return containsAny(normalize(name), "food", "drink", "edible", "еда", "пить", "съедоб");
    }

    private static boolean isBlockConcept(String name) {
        String value = normalize(name);
        return containsAny(value, "block", "slab", "stairs", "fence", "wall", "plant",
                "блок", "плита", "ступен", "забор", "стена", "растен");
    }

    private static boolean isUnsafeConcept(String name) {
        String value = normalize(name);
        // Keep the built-in planner focused on non-combat crafting and construction.
        return containsAny(value, "weapon", "sword", "bow", "crossbow", "trident", "mace", "shield",
                "gun", "rifle", "pistol", "ammo", "bullet", "explosive", "grenade", "dynamite",
                "bomb", "nuke", "nuclear", "missile", "launcher",
                "боев", "оруж", "меч", "лук", "арбалет", "трезуб", "взрыв", "гранат", "бомб", "ядер");
    }

    /** Local visual fallback used alongside the bundled neural planner. */
    public static String generateLocalSpriteBase64(String concept, ItemStackArray recipe, boolean transparent) {
        byte[] image = createSpritePng(concept == null ? "crafted item" : concept,
                recipe, AICraftingTableCommonConfigs.localSpriteSize(), transparent);
        return java.util.Base64.getEncoder().encodeToString(image);
    }

    /** Creates the existing safe block-face payload after the neural planner selects the block adapter. */
    public static GeneratedBlock generateBlockForNeural(String name, ItemStackArray recipe) {
        return generateBlock(name, recipe);
    }

    private static GeneratedBlock generateBlock(String name, ItemStackArray recipe) {
        String normalized = normalize(name);
        AIBlockShape shape = normalized.contains("slab") || normalized.contains("плит")
                ? AIBlockShape.SLAB
                : normalized.contains("stairs") || normalized.contains("ступен")
                    ? AIBlockShape.STAIRS
                : normalized.contains("fence") || normalized.contains("забор")
                    ? AIBlockShape.FENCE
                : normalized.contains("wall") || normalized.contains("стен")
                    ? AIBlockShape.WALL
                : normalized.contains("plant") || normalized.contains("растен")
                    ? AIBlockShape.CROSS : AIBlockShape.CUBE;

        int base = paletteSeed(recipe, name);
        byte[] top = solidFace(base, 0);
        byte[] front = solidFace(base, 1);
        byte[] side = solidFace(base, 2);
        BlockFaces faces = shape == AIBlockShape.CROSS
                ? BlockFaces.ofCross(createSpritePng(name, recipe, 16, true)).validatedCross()
                : BlockFaces.of("material", top, front, side).validated();
        AIBlockTool tool = containsAny(normalized, "stone", "ore", "metal", "кам", "руд")
                ? AIBlockTool.PICKAXE : AIBlockTool.NONE;
        return new GeneratedBlock(shape, tool, AIBlockHardness.NORMAL, AIBlockLight.NONE,
                AIBlockSound.STONE, null, false, faces.transparency(), 1, false,
                AIBlockAttach.BELOW, faces);
    }

    private static byte[] solidFace(int seed, int face) {
        BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        int base = shade(seed, face == 0 ? 1.12 : face == 1 ? 0.88 : 0.76);
        int edge = shade(seed, 0.55);
        int highlight = shade(seed, 1.28);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int color = (x == 0 || y == 0 || x == 15 || y == 15) ? edge : base;
                if (((x * 7 + y * 11 + face * 13 + seed) & 15) == 0) color = highlight;
                image.setRGB(x, y, color);
            }
        }
        return png(image);
    }

    private static byte[] createSpritePng(String concept, ItemStackArray recipe, int size, boolean transparent) {
        int side = Math.max(16, Math.min(32, size));
        if (side != 16 && side != 24 && side != 32) side = 16;
        BufferedImage image = new BufferedImage(side, side, BufferedImage.TYPE_INT_ARGB);
        int seed = paletteSeed(recipe, concept);
        int fill = shade(seed, 1.0);
        int outline = shade(seed, 0.48);
        int shine = shade(seed, 1.42);
        String value = normalize(concept);
        boolean book = containsAny(value, "book", "книг");
        boolean tool = containsAny(value, "pickaxe", "axe", "shovel", "hoe",
                "кирк", "топор", "лопат", "мотыг");
        int scale = side / 16;

        for (int y = 2 * scale; y < 14 * scale; y++) {
            for (int x = 2 * scale; x < 14 * scale; x++) {
                boolean pixel;
                if (book) {
                    int localX = x / scale;
                    int localY = y / scale;
                    pixel = localY >= 4 && localY <= 12
                            && localX >= 3 && localX <= 12;
                } else if (tool) {
                    int localX = x / scale;
                    int localY = y / scale;
                    pixel = (localY >= 9 && localX >= 7 && localX <= 8)
                            || (localY >= 4 && localY <= 7 && localX >= 3 && localX <= 12)
                            || (localY == 8 && localX >= 5 && localX <= 10);
                } else {
                    int cx = side / 2;
                    int cy = side / 2;
                    pixel = Math.abs(x - cx) + Math.abs(y - cy) <= side / 2 - 2 * scale;
                }
                if (!pixel) continue;
                boolean border = x < 3 * scale || x >= 13 * scale
                        || y < 3 * scale || y >= 13 * scale;
                image.setRGB(x, y, border ? outline : fill);
            }
        }
        for (int i = 4 * scale; i < 8 * scale; i++) {
            if (i < side - scale) image.setRGB(i, 4 * scale, shine);
        }
        if (!transparent) {
            for (int y = 0; y < side; y++) {
                for (int x = 0; x < side; x++) {
                    if ((image.getRGB(x, y) >>> 24) == 0) image.setRGB(x, y, 0x00000000);
                }
            }
        }
        return png(image);
    }

    private static int paletteSeed(ItemStackArray recipe, String concept) {
        int hash = normalize(concept).hashCode();
        if (recipe != null) {
            for (ItemStack stack : recipe.items) {
                if (stack == null || stack.isEmpty()) continue;
                ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
                hash = 31 * hash + (key == null ? stack.getItem().getClass().getName() : key.toString()).hashCode();
            }
        }
        return hash;
    }

    private static int shade(int seed, double factor) {
        int hue = Math.floorMod(seed, 360);
        float[] hsb = java.awt.Color.RGBtoHSB(
                java.awt.Color.HSBtoRGB(hue / 360.0f, 0.58f, 0.78f) >>> 16 & 0xFF,
                java.awt.Color.HSBtoRGB(hue / 360.0f, 0.58f, 0.78f) >>> 8 & 0xFF,
                java.awt.Color.HSBtoRGB(hue / 360.0f, 0.58f, 0.78f) & 0xFF, null);
        int rgb = java.awt.Color.HSBtoRGB(hue / 360.0f, 0.58f, (float) Math.max(0.18, Math.min(1.0, hsb[2] * factor)));
        return 0xFF000000 | (rgb & 0x00FFFFFF);
    }

    private static byte[] png(BufferedImage image) {
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            if (!ImageIO.write(image, "png", output)) {
                throw new IllegalStateException("PNG encoder is unavailable.");
            }
            return output.toByteArray();
        } catch (IOException error) {
            throw new IllegalStateException("Could not encode local pixel art.", error);
        }
    }

    public static synchronized int memoryCount() {
        loadMemory();
        return MEMORY.size();
    }

    /** Pure pixel-art regression check used by the local-AI debug command. */
    public static boolean selfTest() {
        try {
            for (int size : new int[]{16, 24, 32}) {
                byte[] png = createSpritePng("test item", null, size, false);
                BufferedImage decoded = ImageIO.read(new java.io.ByteArrayInputStream(png));
                if (decoded == null || decoded.getWidth() != size || decoded.getHeight() != size) return false;
            }
            List<String> brushTokens = searchTokens("Modded Brush");
            if (!brushTokens.contains("brush")
                    || matchScore(brushTokens, "examplemod:brush", "examplemod.BrushItem", "") < 2) return false;
            List<String> staffTokens = searchTokens("Magic Staff");
            if (!staffTokens.contains("staff")
                    || matchScore(staffTokens, "examplemod:staff", "examplemod.MagicStaffItem", "") < 2) return false;
            List<String> blockTokens = searchTokens("Crystal Block");
            if (matchScore(blockTokens, "examplemod:crystal_block", "examplemod.CrystalBlock", "") < 2) return false;
            return true;
        } catch (IOException | RuntimeException error) {
            return false;
        }
    }
    /** Persist only safe implementation preferences, never ingredient NBT or player data. */
    public static synchronized void learn(ItemStackArray recipe, ItemStack successfulResult) {
        if (!AICraftingTableCommonConfigs.AI_ADAPTIVE_LEARNING.get()
                || recipe == null || successfulResult == null || successfulResult.isEmpty()
                || recipe.hasSpecialBookModifierWithTarget()) return;
        String templateId = GeneratedItemClassRegistry.getTemplateId(successfulResult);
        ResourceLocation key = ResourceLocation.tryParse(templateId);
        if (key == null || "aicraft".equals(key.getNamespace())) return;
        Item template = GeneratedItemClassRegistry.getTemplateItem(templateId);
        if (template == null || !GeneratedItemClassRegistry.isAllowedItemImplementation(template)) return;
        String fingerprint = fingerprint(recipe);
        if (fingerprint.isBlank()) return;
        loadMemory();
        MemoryEntry previous = MEMORY.get(fingerprint);
        MEMORY.put(fingerprint, new MemoryEntry(templateId, previous == null ? 1 : previous.uses() + 1));
        while (MEMORY.size() > MEMORY_LIMIT) {
            String first = MEMORY.keySet().iterator().next();
            MEMORY.remove(first);
        }
        saveMemory();
    }

    private static synchronized String learnedImplementation(ItemStackArray recipe) {
        if (recipe == null || !AICraftingTableCommonConfigs.AI_ADAPTIVE_LEARNING.get()) return "";
        loadMemory();
        MemoryEntry entry = MEMORY.get(fingerprint(recipe));
        if (entry == null) return "";
        ResourceLocation id = ResourceLocation.tryParse(entry.implementationId());
        if (id == null) return "";
        var item = GeneratedItemClassRegistry.getTemplateItem(id.toString());
        return item != null && GeneratedItemClassRegistry.isAllowedItemImplementation(item)
                ? id.toString() : "";
    }

    private static String fingerprint(ItemStackArray recipe) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            StringBuilder value = new StringBuilder(256);
            for (int i = 0; i < 9; i++) {
                ItemStack stack = recipe.items[i];
                ResourceLocation id = stack == null || stack.isEmpty()
                        ? null : BuiltInRegistries.ITEM.getKey(stack.getItem());
                value.append(i).append('=').append(id == null ? "empty" : id.toString())
                        .append('#').append(stack == null || stack.isEmpty() ? 0 : stack.getCount()).append(';');
            }
            RecipeShapeMatcher.Match shape = RecipeShapeMatcher.match(recipe);
            value.append("shape=").append(shape == null ? "none" : shape.shapeName());
            return HexFormat.of().formatHex(digest.digest(value.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        } catch (Exception error) {
            return "";
        }
    }

    private static void loadMemory() {
        if (memoryLoaded) return;
        memoryLoaded = true;
        Path file = memoryFile();
        if (!Files.isRegularFile(file)) return;
        try {
            JsonObject root = GSON.fromJson(Files.readString(file), JsonObject.class);
            if (root == null || !root.has("recipes") || !root.get("recipes").isJsonObject()) return;
            for (Map.Entry<String, JsonElement> entry : root.getAsJsonObject("recipes").entrySet()) {
                if (!entry.getValue().isJsonObject()) continue;
                JsonObject row = entry.getValue().getAsJsonObject();
                String output = row.has("implementation") ? row.get("implementation").getAsString() : "";
                int uses = row.has("uses") ? Math.max(1, row.get("uses").getAsInt()) : 1;
                if (!output.isBlank()) MEMORY.put(entry.getKey(), new MemoryEntry(output, uses));
            }
        } catch (Exception error) {
            System.err.println("[AICraft] Local AI memory could not be loaded: " + error.getClass().getSimpleName());
        }
    }

    private static void saveMemory() {
        JsonObject root = new JsonObject();
        root.addProperty("version", 1);
        JsonObject rows = new JsonObject();
        for (Map.Entry<String, MemoryEntry> entry : MEMORY.entrySet()) {
            JsonObject row = new JsonObject();
            row.addProperty("implementation", entry.getValue().implementationId());
            row.addProperty("uses", entry.getValue().uses());
            rows.add(entry.getKey(), row);
        }
        root.add("recipes", rows);
        try {
            Files.createDirectories(memoryFile().getParent());
            Files.writeString(memoryFile(), GSON.toJson(root));
        } catch (IOException error) {
            System.err.println("[AICraft] Local AI memory could not be saved: " + error.getClass().getSimpleName());
        }
    }

    private static Path memoryFile() {
        return FMLPaths.CONFIGDIR.get().resolve("aicraft-local-ai-memory.json");
    }

    private static String compactName(String value) {
        if (value == null || value.isBlank()) return "Item";
        String clean = value.replaceAll("[\\r\\n\\t]", " ").trim();
        return clean.length() > 40 ? clean.substring(0, 37) + "..." : clean;
    }

    private static String safeId(String value) {
        String clean = normalize(value).replaceAll("[^a-z0-9]+", "_");
        clean = clean.replaceAll("^_+|_+$", "");
        if (clean.isBlank()) clean = "item";
        return clean.length() > 48 ? clean.substring(0, 48) : clean;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}]+", "");
    }

    private static boolean containsAny(String value, String... needles) {
        for (String needle : needles) if (value.contains(needle)) return true;
        return false;
    }

    private static boolean russian(String language) {
        return language != null && language.toLowerCase(Locale.ROOT).startsWith("ru");
    }

    private record MemoryEntry(String implementationId, int uses) {
    }
}
