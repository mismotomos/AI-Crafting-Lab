package com.watermelon0117.aicraft.gpt;

import com.watermelon0117.aicraft.common.ItemStackArray;
import com.watermelon0117.aicraft.gpt.opanai.RecipeShapeMatcher;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import javax.imageio.ImageIO;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Locale;

/**
 * Deterministic Minecraft-native pixel-art fallback for the bundled text-only
 * model. It uses recipe structure and registered ingredient IDs to select a
 * recognizable silhouette and material palette. It is not a neural image model.
 */
public final class MinecraftPixelItemArt {
    private static final int TRANSPARENT = 0x00000000;

    private MinecraftPixelItemArt() {
    }

    public static byte[] create(String concept, ItemStackArray recipe, int requestedSize, boolean transparent) {
        int size = requestedSize == 24 || requestedSize == 32 ? requestedSize : 16;
        BufferedImage base = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Palette palette = palette(recipe, concept);
        String normalized = normalize(concept);
        RecipeShapeMatcher.Match shape = RecipeShapeMatcher.match(recipe);

        if (shape != null) {
            switch (shape.shapeName()) {
                case "Pickaxe" -> drawPickaxe(base, palette, 0);
                case "Axe" -> drawAxe(base, palette);
                case "Shovel" -> drawShovel(base, palette);
                case "Hoe" -> drawHoe(base, palette);
                case "Helmet" -> drawHelmet(base, palette);
                case "Chestplate" -> drawChestplate(base, palette);
                case "Leggings" -> drawLeggings(base, palette);
                case "Boots" -> drawBoots(base, palette);
                case "Block", "Door", "Trapdoor", "Fence", "FenceGate", "Chest",
                     "Slab", "Stairs", "Sign", "Ladder", "Wall" -> drawBlockToken(base, palette, normalized);
                default -> drawGeneric(base, palette, normalized);
            }
        } else if (containsAny(normalized, "brush", "archaeology", "кисть", "щет")) {
            drawBrush(base, palette);
        } else if (containsAny(normalized, "book", "книг")) {
            drawBook(base, palette, normalized);
        } else if (containsAny(normalized, "helmet", "шлем")) {
            drawHelmet(base, palette);
        } else if (containsAny(normalized, "chestplate", "нагруд")) {
            drawChestplate(base, palette);
        } else if (containsAny(normalized, "leggings", "понож")) {
            drawLeggings(base, palette);
        } else if (containsAny(normalized, "boots", "ботин")) {
            drawBoots(base, palette);
        } else if (containsAny(normalized, "pickaxe", "кирк")) {
            drawPickaxe(base, palette, 0);
        } else if (containsAny(normalized, "axe", "топор")) {
            drawAxe(base, palette);
        } else if (containsAny(normalized, "shovel", "лопат")) {
            drawShovel(base, palette);
        } else if (containsAny(normalized, "hoe", "мотыг")) {
            drawHoe(base, palette);
        } else if (containsAny(normalized, "board", "boards", "plank", "planks", "timber",
                "доск", "дощеч", "плаш", "планк")) {
            drawBoardBlock(base, palette);
        } else if (containsAny(normalized, "door", "stake", "post", "pillar",
                "двер", "кол", "стойк", "столб")) {
            drawBlockToken(base, palette, normalized);
        } else {
            drawGeneric(base, palette, normalized);
        }

        addMaterialPattern(base, palette, recipe, normalized);
        if (!transparent) addSubtleInventoryShadow(base);

        BufferedImage output = base;
        if (size != 16) {
            output = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
            var graphics = output.createGraphics();
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_OFF);
            graphics.drawImage(base, 0, 0, size, size, null);
            graphics.dispose();
        }
        try (ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            if (!ImageIO.write(output, "png", bytes)) {
                throw new IllegalStateException("PNG encoder is unavailable for local item art.");
            }
            return bytes.toByteArray();
        } catch (IOException error) {
            throw new IllegalStateException("Could not encode local Minecraft pixel art.", error);
        }
    }

    /** Pixel-art regression test for category-specific silhouettes and native sizes. */
    public static boolean selfTest() {
        try {
            byte[] pickaxe = create("Iron Pickaxe", null, 16, true);
            byte[] brush = create("Archaeology Brush", null, 16, true);
            byte[] book = create("Turquoise Book", null, 16, true);
            byte[] door = create("Spruce Door", null, 16, true);
            byte[] larger = create("Iron Pickaxe", null, 32, true);
            BufferedImage pickaxeImage = ImageIO.read(new java.io.ByteArrayInputStream(pickaxe));
            BufferedImage brushImage = ImageIO.read(new java.io.ByteArrayInputStream(brush));
            BufferedImage bookImage = ImageIO.read(new java.io.ByteArrayInputStream(book));
            BufferedImage doorImage = ImageIO.read(new java.io.ByteArrayInputStream(door));
            BufferedImage largerImage = ImageIO.read(new java.io.ByteArrayInputStream(larger));
            if (pickaxeImage == null || brushImage == null || bookImage == null
                    || doorImage == null || largerImage == null) return false;
            if (pickaxeImage.getWidth() != 16 || pickaxeImage.getHeight() != 16
                    || largerImage.getWidth() != 32 || largerImage.getHeight() != 32) return false;
            if (opaquePixels(pickaxeImage) < 24 || opaquePixels(brushImage) < 20
                    || opaquePixels(bookImage) < 24 || opaquePixels(doorImage) < 24) return false;
            return !java.util.Arrays.equals(pickaxe, brush)
                    && !java.util.Arrays.equals(pickaxe, book)
                    && !java.util.Arrays.equals(book, door);
        } catch (IOException | RuntimeException error) {
            return false;
        }
    }

    private static int opaquePixels(BufferedImage image) {
        int count = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if ((image.getRGB(x, y) >>> 24) != 0) count++;
            }
        }
        return count;
    }

    private static void drawPickaxe(BufferedImage image, Palette p, int variant) {
        // Dark outline, wood/metal handle, broad three-point head.
        rect(image, 7, 7, 8, 14, p.outline);
        rect(image, 7, 8, 7, 13, p.handle);
        px(image, 6, 14, p.handleShade());
        rect(image, 2, 3, 13, 5, p.outline);
        rect(image, 3, 2, 12, 4, p.outline);
        rect(image, 4, 2, 11, 3, p.metal);
        rect(image, 2, 3, 4, 4, p.metalShade);
        rect(image, 11, 3, 13, 4, p.highlight);
        px(image, 5, 1, p.outline);
        px(image, 10, 1, p.outline);
        px(image, 5, 2, p.highlight);
        px(image, 10, 2, p.metal);
        if (variant != 0) px(image, 8, 3, p.accent);
    }

    private static void drawAxe(BufferedImage image, Palette p) {
        rect(image, 7, 5, 8, 14, p.outline);
        rect(image, 7, 7, 7, 13, p.handle);
        rect(image, 8, 8, 8, 11, p.handleShade());
        rect(image, 4, 2, 11, 7, p.outline);
        rect(image, 3, 3, 6, 7, p.metalShade);
        rect(image, 5, 2, 10, 5, p.metal);
        rect(image, 4, 4, 5, 6, p.highlight);
        rect(image, 10, 3, 11, 5, p.accent);
    }

    private static void drawShovel(BufferedImage image, Palette p) {
        rect(image, 7, 6, 8, 14, p.outline);
        rect(image, 7, 8, 7, 13, p.handle);
        rect(image, 5, 2, 10, 7, p.outline);
        rect(image, 6, 2, 9, 6, p.metal);
        px(image, 5, 4, p.metalShade);
        px(image, 10, 4, p.metalShade);
        rect(image, 6, 3, 6, 4, p.highlight);
        px(image, 7, 1, p.outline);
        px(image, 8, 1, p.outline);
    }

    private static void drawHoe(BufferedImage image, Palette p) {
        rect(image, 7, 5, 8, 14, p.outline);
        rect(image, 7, 7, 7, 13, p.handle);
        rect(image, 2, 3, 12, 5, p.outline);
        rect(image, 3, 2, 11, 3, p.metal);
        rect(image, 2, 3, 4, 4, p.metalShade);
        rect(image, 10, 3, 12, 4, p.highlight);
        px(image, 5, 4, p.accent);
    }

    private static void drawBrush(BufferedImage image, Palette p) {
        rect(image, 7, 5, 9, 14, p.outline);
        rect(image, 8, 7, 8, 13, p.handle);
        rect(image, 6, 4, 10, 6, p.handleShade());
        rect(image, 4, 1, 11, 4, p.outline);
        rect(image, 5, 1, 10, 3, p.accent);
        px(image, 5, 0, p.highlight);
        px(image, 7, 0, p.highlight);
        px(image, 9, 0, p.highlight);
        px(image, 11, 0, p.highlight);
        px(image, 6, 2, p.metal);
        px(image, 9, 2, p.metal);
    }

    private static void drawBook(BufferedImage image, Palette p, String concept) {
        rect(image, 3, 3, 12, 13, p.outline);
        rect(image, 4, 2, 11, 12, p.cover());
        rect(image, 5, 3, 10, 11, p.page);
        rect(image, 5, 3, 5, 11, p.metalShade);
        rect(image, 6, 4, 9, 4, p.highlight);
        px(image, 10, 5, p.accent);
        rect(image, 4, 12, 11, 13, p.coverShade());
        if (containsAny(concept, "open", "opened", "откры")) {
            rect(image, 7, 3, 8, 11, p.outline);
            rect(image, 6, 4, 6, 10, p.page);
            rect(image, 9, 4, 9, 10, p.page);
        } else if (containsAny(concept, "sealed", "seal", "запечат")) {
            rect(image, 9, 7, 11, 9, p.accent);
        }
    }

    private static void drawHelmet(BufferedImage image, Palette p) {
        rect(image, 3, 3, 12, 10, p.outline);
        rect(image, 4, 2, 11, 8, p.metal);
        rect(image, 5, 1, 10, 3, p.outline);
        rect(image, 4, 8, 5, 10, p.metalShade);
        rect(image, 10, 8, 11, 10, p.metalShade);
        rect(image, 6, 3, 9, 3, p.highlight);
        rect(image, 5, 10, 6, 11, p.outline);
        rect(image, 9, 10, 10, 11, p.outline);
    }

    private static void drawChestplate(BufferedImage image, Palette p) {
        rect(image, 4, 2, 11, 13, p.outline);
        rect(image, 5, 3, 10, 12, p.metal);
        rect(image, 2, 4, 4, 8, p.outline);
        rect(image, 11, 4, 13, 8, p.outline);
        rect(image, 3, 5, 4, 7, p.metalShade);
        rect(image, 11, 5, 12, 7, p.metalShade);
        rect(image, 6, 4, 9, 4, p.highlight);
        rect(image, 7, 7, 8, 9, p.accent);
    }

    private static void drawLeggings(BufferedImage image, Palette p) {
        rect(image, 4, 2, 11, 6, p.outline);
        rect(image, 5, 3, 10, 5, p.metal);
        rect(image, 5, 6, 7, 13, p.outline);
        rect(image, 8, 6, 10, 13, p.outline);
        rect(image, 6, 7, 7, 12, p.metal);
        rect(image, 9, 7, 9, 12, p.metal);
        px(image, 6, 3, p.highlight);
        px(image, 9, 3, p.highlight);
    }

    private static void drawBoots(BufferedImage image, Palette p) {
        rect(image, 3, 4, 7, 12, p.outline);
        rect(image, 8, 4, 12, 12, p.outline);
        rect(image, 4, 5, 6, 10, p.metal);
        rect(image, 9, 5, 11, 10, p.metal);
        rect(image, 3, 11, 7, 13, p.metalShade);
        rect(image, 8, 11, 12, 13, p.metalShade);
        px(image, 5, 6, p.highlight);
        px(image, 10, 6, p.highlight);
    }

    private static void drawBoardBlock(BufferedImage image, Palette p) {
        // Compact wooden block with native Minecraft plank grain and outline.
        rect(image, 3, 3, 12, 12, p.outline);
        rect(image, 4, 4, 11, 11, p.cover());
        rect(image, 5, 5, 10, 10, p.coverShade());
        rect(image, 4, 4, 11, 5, p.highlight);
        rect(image, 4, 8, 11, 8, p.accent);
        rect(image, 4, 11, 11, 11, p.coverShade());
        px(image, 6, 6, p.highlight);
        px(image, 9, 9, p.accent);
    }

    /**
     * Full-coverage 16x16 face texture for the built-in block renderer. Unlike
     * an inventory icon, this fills the entire tile so BlockSheet can safely
     * upscale it to three 512px panels and recover a native 16x16 block face.
     */
    public static BufferedImage createBlockFace(
            String concept, ItemStackArray recipe, int face, boolean seeThrough) {
        Palette p = palette(recipe, concept);
        StringBuilder material = new StringBuilder(normalize(concept));
        if (recipe != null && recipe.items != null) {
            for (ItemStack stack : recipe.items) {
                if (stack == null || stack.isEmpty()) continue;
                ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
                if (key != null) material.append(' ').append(key.getPath());
            }
        }
        boolean wood = containsAny(material.toString(),
                "wood", "plank", "log", "oak", "spruce", "birch", "дерев", "дуб", "ель", "берез");
        int seed = recipeSeed(recipe, concept == null ? "" : concept) + face * 37;
        double brightness = face == 0 ? 1.0 : face == 1 ? 0.90 : 0.80;
        BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        int base = scaleRgb(p.cover(), brightness);
        int shade = scaleRgb(p.coverShade(), brightness);
        int edge = p.outline();
        int highlight = p.highlight;
        int grain = p.handleShade();

        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                boolean border = x == 0 || y == 0 || x == 15 || y == 15;
                int color = border ? edge : base;
                if (wood) {
                    int axis = face == 2 ? x : y;
                    int band = Math.floorMod(axis + face, 5);
                    if (!border && band == 0) color = shade;
                    if (!border && band == 1 && ((x + y + seed) & 7) == 0) color = grain;
                    if (!border && band == 3 && ((x * 3 + y + seed) & 15) == 0) color = highlight;
                } else {
                    int pattern = x * 7 + y * 11 + seed;
                    if (!border && (pattern & 15) == 0) color = highlight;
                    else if (!border && (pattern & 31) == 1) color = shade;
                }
                // BlockSheet stores the median alpha per recovered cell. Half
                // the source pixels must be clear for a true transparent cell.
                if (seeThrough && !border && Math.floorMod(x + y + face, 2) == 0) {
                    color = 0;
                }
                image.setRGB(x, y, color);
            }
        }
        return image;
    }

    private static int scaleRgb(int argb, double factor) {
        int alpha = argb >>> 24 & 0xFF;
        int red = Math.max(0, Math.min(255, (int) Math.round((argb >> 16 & 0xFF) * factor)));
        int green = Math.max(0, Math.min(255, (int) Math.round((argb >> 8 & 0xFF) * factor)));
        int blue = Math.max(0, Math.min(255, (int) Math.round((argb & 0xFF) * factor)));
        return alpha << 24 | red << 16 | green << 8 | blue;
    }

    private static void drawBlockToken(BufferedImage image, Palette p, String concept) {
        if (containsAny(concept, "board", "boards", "plank", "planks", "timber",
                "доск", "дощеч", "плаш", "планк")) {
            drawBoardBlock(image, p);
        } else if (containsAny(concept, "door", "двер")) {
            rect(image, 4, 1, 11, 14, p.outline);
            rect(image, 5, 2, 10, 13, p.cover());
            rect(image, 6, 3, 9, 12, p.coverShade());
            rect(image, 8, 7, 9, 8, p.highlight);
            rect(image, 5, 2, 10, 2, p.accent);
        } else if (containsAny(concept, "stake", "post", "pillar", "кол", "стойк", "столб")) {
            rect(image, 6, 1, 9, 14, p.outline);
            rect(image, 7, 2, 8, 13, p.cover());
            rect(image, 7, 2, 7, 12, p.highlight);
            rect(image, 5, 13, 10, 14, p.coverShade());
        } else {
            rect(image, 3, 3, 12, 12, p.outline);
            rect(image, 4, 4, 11, 11, p.cover());
            rect(image, 5, 5, 10, 10, p.coverShade());
            rect(image, 4, 4, 7, 5, p.highlight);
            px(image, 10, 9, p.accent);
        }
    }

    private static void drawGeneric(BufferedImage image, Palette p, String concept) {
        if (containsAny(concept, "star", "звезд")) {
            px(image, 7, 1, p.highlight);
            px(image, 6, 3, p.outline);
            px(image, 7, 3, p.accent);
            px(image, 8, 3, p.outline);
            rect(image, 4, 5, 11, 8, p.outline);
            rect(image, 5, 6, 10, 7, p.cover());
            px(image, 5, 10, p.accent);
            px(image, 10, 10, p.accent);
        } else {
            rect(image, 4, 3, 11, 12, p.outline);
            rect(image, 5, 4, 10, 11, p.cover());
            rect(image, 6, 5, 9, 10, p.coverShade());
            rect(image, 5, 4, 8, 5, p.highlight);
            px(image, 10, 9, p.accent);
        }
    }

    private static void addMaterialPattern(
            BufferedImage image, Palette p, ItemStackArray recipe, String concept) {
        int seed = recipeSeed(recipe, concept);
        // A few restrained pixels make variants recognizable without breaking
        // the Minecraft inventory silhouette.
        int x = 5 + Math.floorMod(seed, 6);
        int y = 5 + Math.floorMod(seed >>> 4, 6);
        int pixel = image.getRGB(x, y);
        if ((pixel >>> 24) != 0) image.setRGB(x, y, p.accent);
        if (recipe != null && recipe.items != null) {
            for (int i = 0; i < Math.min(9, recipe.items.length); i++) {
                ItemStack stack = recipe.items[i];
                if (stack == null || stack.isEmpty()) continue;
                if (stack.getCount() > 1) {
                    int markX = 4 + (i % 3) * 4;
                    int markY = 4 + (i / 3) * 4;
                    if ((image.getRGB(markX, markY) >>> 24) != 0) {
                        image.setRGB(markX, markY, p.highlight);
                    }
                }
            }
        }
    }

    private static void addSubtleInventoryShadow(BufferedImage image) {
        // Keep transparent background: no flat opaque canvas.
        int bottom = 0x40202020;
        for (int x = 5; x <= 10; x++) {
            if ((image.getRGB(x, 14) >>> 24) == 0) image.setRGB(x, 14, bottom);
        }
    }

    private static Palette palette(ItemStackArray recipe, String concept) {
        StringBuilder ids = new StringBuilder(normalize(concept));
        if (recipe != null && recipe.items != null) {
            for (ItemStack stack : recipe.items) {
                if (stack == null || stack.isEmpty()) continue;
                ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
                if (id != null) ids.append(' ').append(id.getNamespace()).append(' ').append(id.getPath());
            }
        }
        String material = ids.toString();
        if (containsAny(material, "gold", "golden", "золот")) {
            return new Palette(0xFF4D3213, 0xFFFFCF45, 0xFFB77C24, 0xFFFFE58B,
                    0xFF80501A, 0xFFF0B52F, 0xFFFFEFC0);
        }
        if (containsAny(material, "copper", "bronze", "мед", "бронз")) {
            return new Palette(0xFF3D241B, 0xFFCF7947, 0xFF98502F, 0xFFFFB77A,
                    0xFF68402C, 0xFFB9653C, 0xFFFFD3A5);
        }
        if (containsAny(material, "diamond", "amethyst", "emerald", "crystal", "sapphire",
                "алмаз", "аметист", "изумруд", "кристалл")) {
            return new Palette(0xFF17323B, 0xFF54C8CF, 0xFF328B9D, 0xFFB8F8F3,
                    0xFF7040A0, 0xFF3BA8AE, 0xFFE0FFFF);
        }
        if (containsAny(material, "wood", "plank", "log", "oak", "spruce", "birch",
                "дерев", "дуб", "ель", "берез")) {
            return new Palette(0xFF34251B, 0xFF9B6738, 0xFF75472A, 0xFFD8A56B,
                    0xFF5A3825, 0xFFB47A40, 0xFFFFD7A2);
        }
        if (containsAny(material, "iron", "steel", "netherite", "silver", "titanium",
                "желез", "сталь", "серебр", "титан", "незерит")) {
            return new Palette(0xFF242A32, 0xFF9DAAB5, 0xFF64717C, 0xFFE9F2F7,
                    0xFF4A5661, 0xFFBAC6CE, 0xFFFFFFFF);
        }
        if (containsAny(material, "stone", "cobble", "granite", "andesite", "кам", "гранит")) {
            return new Palette(0xFF25282B, 0xFF9A9B96, 0xFF696E70, 0xFFE2E1D9,
                    0xFF4D5356, 0xFFB8B8AD, 0xFFF1F0E7);
        }
        int seed = material.hashCode();
        int hue = Math.floorMod(seed, 360);
        int main = java.awt.Color.HSBtoRGB(hue / 360.0f, 0.48f, 0.76f);
        int shade = java.awt.Color.HSBtoRGB(hue / 360.0f, 0.58f, 0.48f);
        int highlight = java.awt.Color.HSBtoRGB(hue / 360.0f, 0.25f, 0.98f);
        int accent = java.awt.Color.HSBtoRGB((hue + 36) % 360 / 360.0f, 0.68f, 0.86f);
        return new Palette(0xFF252329, main, shade, highlight, 0xFF4A4044, accent, 0xFFFFFFFF);
    }

    private static int recipeSeed(ItemStackArray recipe, String concept) {
        int hash = normalize(concept).hashCode();
        if (recipe != null && recipe.items != null) {
            for (ItemStack stack : recipe.items) {
                if (stack == null || stack.isEmpty()) {
                    hash = hash * 31 + 1;
                    continue;
                }
                ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
                hash = 31 * hash + (id == null ? stack.getItem().getClass().getName() : id.toString()).hashCode();
                hash = 31 * hash + stack.getCount();
            }
        }
        return hash;
    }

    private static void rect(BufferedImage image, int x1, int y1, int x2, int y2, int color) {
        for (int y = y1; y <= y2; y++) {
            for (int x = x1; x <= x2; x++) px(image, x, y, color);
        }
    }

    private static void px(BufferedImage image, int x, int y, int color) {
        if (x >= 0 && x < 16 && y >= 0 && y < 16) image.setRGB(x, y, color);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT).replace('ё', 'е')
                .replace('_', ' ').replace('-', ' ');
    }

    private static boolean containsAny(String value, String... words) {
        for (String word : words) if (value.contains(word)) return true;
        return false;
    }

    private record Palette(
            int outline, int metal, int metalShade, int highlight,
            int handle, int accent, int page) {
        int cover() { return metal; }
        int coverShade() { return metalShade; }
        int handleShade() { return handle; }
    }
}
