package com.watermelon0117.aicraft.gpt;

import com.watermelon0117.aicraft.blocks.AIBlockAttach;
import com.watermelon0117.aicraft.blocks.AIBlockHardness;
import com.watermelon0117.aicraft.blocks.AIBlockLight;
import com.watermelon0117.aicraft.blocks.AIBlockShape;
import com.watermelon0117.aicraft.blocks.AIBlockSound;
import com.watermelon0117.aicraft.blocks.AIBlockTool;
import com.watermelon0117.aicraft.blocks.AIBlockTransparency;
import com.watermelon0117.aicraft.common.BlockFaces;
import com.watermelon0117.aicraft.common.CrossTexture;
import com.watermelon0117.aicraft.common.SpritePixelizer;
import com.watermelon0117.aicraft.gpt.RuntimeImplementationCatalog.BlockDescriptor;
import com.google.gson.Gson;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Recognizes explicit block-output intent independently of which AI provider
 * is configured. The legacy provider is item-oriented, but its existing image
 * response can still seed a fresh AICraft dynamic block.
 */
public final class BlockOutputIntent {
    private static final Pattern BLOCK_WORD = Pattern.compile(
            "(?iu)(?<![\\p{L}\\p{N}])(?:blocks?|блок(?:а|у|и|ов|ом|е|ам|ами|ах)?)(?![\\p{L}\\p{N}])");
    private static final Pattern PLANT_WORD = Pattern.compile(
            "(?iu)(?<![\\p{L}\\p{N}])(?:grass|fern|flower|sapling|mushroom|reed|bush|vine|plant|"
                    + "трава|травы|папоротник|цветок|цветы|росток|саженец|гриб|камыш|куст|лиана)(?![\\p{L}\\p{N}])");
    private static final Pattern SLAB_WORD = Pattern.compile(
            "(?iu)(?<![\\p{L}\\p{N}])(?:slab|slabs|плита|плиты|плит)(?![\\p{L}\\p{N}])");
    private static final Pattern STAIR_WORD = Pattern.compile(
            "(?iu)(?<![\\p{L}\\p{N}])(?:stairs?|staircase|ступеньк[аеиу]|лестниц[ауы])(?![\\p{L}\\p{N}])");
    private static final Pattern FENCE_WORD = Pattern.compile(
            "(?iu)(?<![\\p{L}\\p{N}])(?:fences?|забор|ограждени[еяе])(?![\\p{L}\\p{N}])");
    private static final Pattern WALL_WORD = Pattern.compile(
            "(?iu)(?<![\\p{L}\\p{N}])(?:walls?|стен[ауы])(?:$|[^\\p{L}\\p{N}])");
    private static final Pattern TRANSPARENT_WORD = Pattern.compile(
            "(?iu)(?<![\\p{L}\\p{N}])(?:glass|transparent|see through|стекл[оа]|прозрачн[а-яё]*)(?![\\p{L}\\p{N}])");

    private BlockOutputIntent() {
    }

    /** A block registry ID is authoritative; otherwise require a whole-word block concept. */
    public static boolean requestsBlockOutput(String concept, String requestedBlockId) {
        if (requestedBlockId != null && !requestedBlockId.isBlank()
                && RuntimeImplementationCatalog.findBlock(requestedBlockId.trim()).isPresent()) {
            return true;
        }
        return concept != null && BLOCK_WORD.matcher(concept).find();
    }

    public static AIBlockShape shapeFor(String concept) {
        String value = concept == null ? "" : concept.trim();
        String compact = value.toLowerCase(Locale.ROOT).replace('ё', 'е');
        if ((compact.contains("высок") && compact.contains("трав"))
                || (compact.contains("tall") && compact.contains("grass"))
                || (compact.contains("short") && compact.contains("grass"))
                || PLANT_WORD.matcher(value).find()) {
            return AIBlockShape.CROSS;
        }
        if (SLAB_WORD.matcher(value).find()) return AIBlockShape.SLAB;
        if (STAIR_WORD.matcher(value).find()) return AIBlockShape.STAIRS;
        if (FENCE_WORD.matcher(value).find()) return AIBlockShape.FENCE;
        if (WALL_WORD.matcher(value).find()) return AIBlockShape.WALL;
        return AIBlockShape.CUBE;
    }

    public static boolean keepsTransparency(String concept) {
        return concept != null && TRANSPARENT_WORD.matcher(concept).find();
    }

    /**
     * Uses only an exact requested BLOCK ID, or the known vanilla tall-grass
     * block for a tall-grass concept. It deliberately does not pick an
     * unrelated first result from the catalogue.
     */
    public static String selectTemplateRegistryId(String concept, String requestedBlockId) {
        if (requestedBlockId != null && !requestedBlockId.isBlank()) {
            Optional<BlockDescriptor> exact = RuntimeImplementationCatalog.findBlock(requestedBlockId.trim());
            if (exact.isPresent() && exact.get().generationAllowed()) return exact.get().registryId();
        }
        String compact = concept == null ? "" : concept.toLowerCase(Locale.ROOT).replace('ё', 'е');
        if ((compact.contains("высок") && compact.contains("трав"))
                || (compact.contains("tall") && compact.contains("grass"))) {
            return RuntimeImplementationCatalog.findBlock("minecraft:tall_grass")
                    .filter(BlockDescriptor::generationAllowed)
                    .map(BlockDescriptor::registryId)
                    .orElse("");
        }
        return "";
    }

    /**
     * Builds a fresh AICraft block from the already returned legacy-provider
     * image. No vanilla/mod BlockItem is returned or copied into the result.
     */
    public static GeneratedBlock fromProxyImage(
            String concept, byte[] imageBytes, boolean shapeless, String templateRegistryId) throws IOException {
        if (imageBytes == null || imageBytes.length == 0) {
            throw new IllegalArgumentException(
                    "The legacy provider returned no block image. A block cannot be created from item JSON alone.");
        }
        AIBlockShape shape = shapeFor(concept);
        BlockFaces faces;
        if (shape == AIBlockShape.CROSS) {
            faces = BlockFaces.ofCross(CrossTexture.process(imageBytes, false, false)).validatedCross();
        } else {
            BufferedImage source = ImageIO.read(new ByteArrayInputStream(imageBytes));
            if (source == null) throw new IllegalArgumentException("The legacy provider's block image is unreadable.");
            BufferedImage icon = SpritePixelizer.pixelizeGuaranteed(source, 16);
            if (!keepsTransparency(concept)) makeOpaque(icon);
            ByteArrayOutputStream png = new ByteArrayOutputStream();
            if (!ImageIO.write(icon, "png", png)) {
                throw new IOException("Could not encode the legacy provider's block texture.");
            }
            byte[] face = png.toByteArray();
            faces = BlockFaces.of("material", face, face, face).validated();
        }

        BlockDescriptor template = templateRegistryId == null || templateRegistryId.isBlank()
                ? null : RuntimeImplementationCatalog.findBlock(templateRegistryId).orElse(null);
        AIBlockTool tool = shape == AIBlockShape.CROSS ? AIBlockTool.NONE : AIBlockTool.PICKAXE;
        AIBlockHardness hardness = shape == AIBlockShape.CROSS
                ? AIBlockHardness.INSTANT : AIBlockHardness.NORMAL;
        AIBlockLight light = AIBlockLight.NONE;
        AIBlockSound sound = shape == AIBlockShape.CROSS ? AIBlockSound.GRASS : AIBlockSound.STONE;
        String soundOf = null;
        boolean flammable = false;
        if (template != null) {
            BlockState state = template.block().defaultBlockState();
            tool = AIBlockTool.of(state);
            hardness = AIBlockHardness.nearest(state.getDestroySpeed(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
            light = AIBlockLight.nearest(state.getLightEmission());
            sound = AIBlockSound.of(state.getSoundType());
            soundOf = template.registryId();
            flammable = state.getFlammability(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, Direction.UP) > 0;
        }
        AIBlockTransparency transparency = shape == AIBlockShape.CROSS
                ? AIBlockTransparency.OPAQUE : faces.transparency();
        return new GeneratedBlock(shape, tool, hardness, light, sound, soundOf,
                flammable, transparency, 1, shapeless, AIBlockAttach.BELOW, faces,
                template == null ? "" : template.registryId());
    }

    /** Deterministic guard: fill empty icon background cells for ordinary solid cubes. */
    private static void makeOpaque(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        int[] original = image.getRGB(0, 0, width, height, null, 0, width);
        int[] output = original.clone();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int index = y * width + x;
                if ((original[index] >>> 24) == 255) continue;
                int replacement = nearestOpaque(original, width, height, x, y);
                output[index] = replacement | 0xFF000000;
            }
        }
        image.setRGB(0, 0, width, height, output, 0, width);
    }

    private static int nearestOpaque(int[] pixels, int width, int height, int x, int y) {
        for (int radius = 1; radius < Math.max(width, height); radius++) {
            for (int dy = -radius; dy <= radius; dy++) {
                int dx = radius - Math.abs(dy);
                int leftX = x - dx, rightX = x + dx, rowY = y + dy;
                if (rowY < 0 || rowY >= height) continue;
                if (leftX >= 0 && leftX < width) {
                    int p = pixels[rowY * width + leftX];
                    if ((p >>> 24) > 0) return p & 0xFFFFFF;
                }
                if (dx != 0 && rightX >= 0 && rightX < width) {
                    int p = pixels[rowY * width + rightX];
                    if ((p >>> 24) > 0) return p & 0xFFFFFF;
                }
            }
        }
        return 0xFF777777;
    }

    /** Source-level and image-fixture regression checks for the legacy block route. */
    public static boolean selfTest() {
        try {
            if (!requestsBlockOutput("Блок высокой травы", "")
                    || !requestsBlockOutput("Tall Grass Block", "")
                    || requestsBlockOutput("Блокнот", "")
                    || shapeFor("Блок высокой травы") != AIBlockShape.CROSS
                    || shapeFor("Tall Grass Block") != AIBlockShape.CROSS
                    || shapeFor("обычный предмет") != AIBlockShape.CUBE) {
                return false;
            }
            BufferedImage plant = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
            for (int y = 12; y < 60; y++) {
                int x = 32 - (y - 12) / 8;
                plant.setRGB(x, y, 0xFF4C9B45);
                if (x + 1 < 64) plant.setRGB(x + 1, y, 0xFF4C9B45);
            }
            for (int x = 20; x < 34; x++) plant.setRGB(x, 24, 0xFF5BAA4E);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            if (!ImageIO.write(plant, "png", out)) return false;
            GeneratedBlock generated = fromProxyImage("Блок высокой травы", out.toByteArray(), false, "");
            return generated.shape() == AIBlockShape.CROSS
                    && generated.faces().validatedCross() != null
                    && generated.faces().plantBounds() != null
                    && generated.count() == 1;
        } catch (RuntimeException | IOException error) {
            return false;
        }
    }
}
