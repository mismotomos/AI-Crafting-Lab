package com.watermelon0117.aicraft.gpt;

import com.watermelon0117.aicraft.blocks.AIBlockAttach;
import com.watermelon0117.aicraft.blocks.AIBlockHardness;
import com.watermelon0117.aicraft.blocks.AIBlockLight;
import com.watermelon0117.aicraft.blocks.AIBlockShape;
import com.watermelon0117.aicraft.blocks.AIBlockSound;
import com.watermelon0117.aicraft.blocks.AIBlockTool;
import com.watermelon0117.aicraft.common.ItemStackArray;
import com.watermelon0117.aicraft.blocks.AIBlockTransparency;
import com.watermelon0117.aicraft.common.BlockFaces;
import com.watermelon0117.aicraft.common.CrossTexture;
import com.watermelon0117.aicraft.common.SpritePixelizer;
import com.watermelon0117.aicraft.gpt.RuntimeImplementationCatalog.BlockDescriptor;
import com.watermelon0117.aicraft.gpt.opanai.BlockJudge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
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
            "(?iu)(?<![\\p{L}\\p{N}])(?:fern|flower|sapling|mushroom|reed|bush|vine|plant|"
                    + "папоротник|цветок|цветы|росток|саженец|гриб|камыш|куст|лиана)(?![\\p{L}\\p{N}])");
    private static final Pattern SLAB_WORD = Pattern.compile(
            "(?iu)(?<![\\p{L}\\p{N}])(?:slab|slabs|плита|плиты|плит)(?![\\p{L}\\p{N}])");
    private static final Pattern STAIR_WORD = Pattern.compile(
            "(?iu)(?<![\\p{L}\\p{N}])(?:stairs?|staircase|ступеньк[аеиу]|лестниц[ауы])(?![\\p{L}\\p{N}])");
    private static final Pattern FENCE_WORD = Pattern.compile(
            "(?iu)(?<![\\p{L}\\p{N}])(?:fences?|забор|ограждени[еяе])(?![\\p{L}\\p{N}])");
    private static final Pattern WALL_WORD = Pattern.compile(
            "(?iu)(?<![\\p{L}\\p{N}])(?:walls?|стен[ауы])(?:$|[^\\p{L}\\p{N}])");
    private static final Pattern PILLAR_WORD = Pattern.compile(
            "(?iu)(?<![\\p{L}\\p{N}])(?:pillars?|columns?|posts?|logs?|колонн[ауы]|столб[ауы]|бревн[а-яё]*)(?![\\p{L}\\p{N}])");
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
        AIBlockShape named = namedShape(concept);
        return named == null ? AIBlockShape.CUBE : named;
    }

    private static AIBlockShape namedShape(String concept) {
        String value = concept == null ? "" : concept.trim();
        String compact = value.toLowerCase(Locale.ROOT).replace('ё', 'е');
        if ((compact.contains("высок") && compact.contains("трав"))
                || (compact.contains("низк") && compact.contains("трав"))
                || (compact.contains("tall") && compact.contains("grass"))
                || (compact.contains("short") && compact.contains("grass"))
                || PLANT_WORD.matcher(value).find()) return AIBlockShape.CROSS;
        if (SLAB_WORD.matcher(value).find()) return AIBlockShape.SLAB;
        if (STAIR_WORD.matcher(value).find()) return AIBlockShape.STAIRS;
        if (FENCE_WORD.matcher(value).find()) return AIBlockShape.FENCE;
        if (WALL_WORD.matcher(value).find()) return AIBlockShape.WALL;
        if (PILLAR_WORD.matcher(value).find()) return AIBlockShape.PILLAR;
        return null;
    }

    public static boolean keepsTransparency(String concept) {
        return concept != null && TRANSPARENT_WORD.matcher(concept).find();
    }

    /**
     * Resolves a block template from an exact AI-selected registry ID first,
     * then from the requested concept, and finally from an unambiguous block
     * ingredient. It never falls back to an arbitrary first catalogue entry.
     */
    public static String selectTemplateRegistryId(String concept, String requestedBlockId) {
        return selectTemplateRegistryId(concept, requestedBlockId, null);
    }

    public static String selectTemplateRegistryId(
            String concept, String requestedBlockId, ItemStackArray recipe) {
        if (requestedBlockId != null && !requestedBlockId.isBlank()) {
            Optional<BlockDescriptor> exact = RuntimeImplementationCatalog.findBlock(requestedBlockId.trim());
            if (exact.isPresent()) {
                return exact.get().generationAllowed() && exact.get().placeable()
                        ? exact.get().registryId() : "";
            }
        }

        for (String query : blockSearchQueries(concept)) {
            RuntimeImplementationCatalog.CataloguePage<BlockDescriptor> page =
                    RuntimeImplementationCatalog.searchBlocks(query, 0, 100);
            BlockDescriptor best = null;
            int bestScore = 0;
            for (BlockDescriptor descriptor : page.entries()) {
                if (!descriptor.generationAllowed() || !descriptor.placeable()) continue;
                int score = templateMatchScore(descriptor, query);
                if (score > bestScore) {
                    best = descriptor;
                    bestScore = score;
                }
            }
            if (best != null && bestScore > 0) return best.registryId();
        }

        if (recipe != null) {
            String onlyBlock = null;
            for (ItemStack stack : recipe.items) {
                if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof BlockItem blockItem)) continue;
                String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK
                        .getKey(blockItem.getBlock()).toString();
                Optional<BlockDescriptor> descriptor = RuntimeImplementationCatalog.findBlock(id);
                if (descriptor.isEmpty() || !descriptor.get().generationAllowed()
                        || !descriptor.get().placeable()) continue;
                if (onlyBlock != null && !onlyBlock.equals(id)) return "";
                onlyBlock = id;
            }
            if (onlyBlock != null) return onlyBlock;
        }
        return "";
    }

    /** Resolves whether this block idea has a real, usable registered block template. */
    public static ItemMechanicValidator.IdeaInspection inspectIdea(
            String concept, ItemStackArray recipe) {
        if (!requestsBlockOutput(concept, "")) return null;
        String templateId = selectTemplateRegistryId(concept, "", recipe);
        if (templateId.isBlank()) {
            return new ItemMechanicValidator.IdeaInspection(true, false,
                    "UNKNOWN — this is a block output request, but no exact matching registered BLOCK template "
                            + "could be resolved. A basic AICraft block can still be generated, but template-specific "
                            + "properties are not confirmed.", "");
        }
        BlockDescriptor template = RuntimeImplementationCatalog.findBlock(templateId).orElse(null);
        if (template == null) {
            return new ItemMechanicValidator.IdeaInspection(true, false,
                    "UNKNOWN — the selected BLOCK template is no longer registered: " + templateId, templateId);
        }
        AIBlockShape shape = shapeFor(concept, template);
        String failure = templateCompatibilityFailure(template, shape);
        if (!failure.isBlank()) {
            return new ItemMechanicValidator.IdeaInspection(true, false,
                    failure + " Template: " + template.registryId(), template.registryId());
        }
        return new ItemMechanicValidator.IdeaInspection(true, false,
                "UNKNOWN — exact BLOCK template " + template.registryId()
                        + " is compatible with the supported AICraft block adapter, but mechanics are not green "
                        + "until the fresh output is generated and inspected by the server.",
                template.registryId());
    }

    /**
     * Maps the selected native block's actually supported base properties onto
     * the new AICraft output. AI-generated descriptions/textures never override
     * the exact source BlockState facts.
     */
    public static GeneratedBlock applyTemplateProperties(GeneratedBlock generated, String templateRegistryId) {
        if (generated == null || templateRegistryId == null || templateRegistryId.isBlank()) {
            return generated;
        }
        BlockDescriptor template = RuntimeImplementationCatalog.findBlock(templateRegistryId).orElse(null);
        if (template == null) return generated.withTemplateRegistryId(templateRegistryId);
        BlockState state = template.block().defaultBlockState();
        AIBlockTool tool = AIBlockTool.of(state);
        AIBlockHardness hardness = AIBlockHardness.nearest(
                state.getDestroySpeed(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
        AIBlockLight light = AIBlockLight.nearest(state.getLightEmission());
        AIBlockSound sound = AIBlockSound.of(state.getSoundType());
        boolean flammable = state.getFlammability(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, Direction.UP) > 0;
        // Shape/occlusion is not the same thing as pixel transparency:
        // slabs, stairs and fences do not occlude like cubes but their pixels
        // are still opaque. Keep transparency derived from the actual texture.
        AIBlockTransparency transparency = generated.transparency();
        if (generated.shape() == AIBlockShape.CROSS) transparency = AIBlockTransparency.OPAQUE;
        return new GeneratedBlock(
                generated.shape(), tool, hardness, light, sound, template.registryId(),
                flammable, transparency, generated.count(), generated.shapeless(),
                generated.attach(), generated.faces(), template.registryId(), generated.visualDescription());
    }

    /** Enforces the selected template's structural family before texture generation. */
    public static com.watermelon0117.aicraft.gpt.opanai.BlockJudge.Plan enforceTemplateShape(
            String concept, String templateRegistryId,
            com.watermelon0117.aicraft.gpt.opanai.BlockJudge.Plan plan) {
        if (plan == null || templateRegistryId == null || templateRegistryId.isBlank()) return plan;
        BlockDescriptor template = RuntimeImplementationCatalog.findBlock(templateRegistryId).orElse(null);
        if (template == null) return plan;
        AIBlockShape selectedShape = shapeFor(concept, template);
        String model = switch (selectedShape) {
            case CUBE -> plan.model().startsWith("cube_") ? plan.model() : "cube_material";
            case SLAB -> "slab";
            case STAIRS -> "stairs";
            case FENCE -> "fence";
            case WALL -> "wall";
            case PILLAR -> "pillar";
            case CROSS -> "cross";
        };
        if (model.equals(plan.model())) return plan;
        String kind = switch (selectedShape) {
            case CUBE, SLAB, STAIRS, FENCE, WALL -> "material";
            case PILLAR -> "natural";
            case CROSS -> "plant";
        };
        return new com.watermelon0117.aicraft.gpt.opanai.BlockJudge.Plan(
                model, kind, plan.tool(), plan.hardness(), plan.light(), plan.sound(),
                plan.flammable(), plan.seeThrough(), plan.count(), plan.shapeless(),
                plan.attach(), plan.description(), plan.top(), plan.front(), plan.side());
    }

    /**
     * Returns an evidence-backed compatibility failure for template behavior
     * that the current generic AICraft block adapters do not reproduce.
     */
    public static String templateCompatibilityFailure(BlockDescriptor template, AIBlockShape outputShape) {
        if (template == null) return "UNKNOWN — no exact registered BLOCK template was selected.";
        if (!template.generationAllowed()) {
            return "MISSING — the selected BLOCK template is not allowed by the safe generation catalogue.";
        }
        if (!template.placeable()) {
            return "MISSING — the selected BLOCK template has no registered placeable BlockItem.";
        }
        if (template.hasBlockEntity()) {
            return "MISSING — the selected template uses a BlockEntity; the generic AICraft block does not reproduce its block-entity logic.";
        }

        Block block = template.block();
        if (block instanceof SlabBlock && outputShape != AIBlockShape.SLAB) {
            return "MISSING — the selected template is a slab, but the generated AICraft output is not a slab.";
        }
        if (block instanceof StairBlock && outputShape != AIBlockShape.STAIRS) {
            return "MISSING — the selected template is stairs, but the generated AICraft output is not stairs.";
        }
        if (block instanceof FenceBlock && outputShape != AIBlockShape.FENCE) {
            return "MISSING — the selected template is a fence, but the generated AICraft output is not a fence.";
        }
        if (block instanceof WallBlock && outputShape != AIBlockShape.WALL) {
            return "MISSING — the selected template is a wall, but the generated AICraft output is not a wall.";
        }
        if (block instanceof RotatedPillarBlock && outputShape != AIBlockShape.PILLAR) {
            return "MISSING — the selected template is an axis-aware pillar/log, but the generated AICraft output is not axis-aware.";
        }
        if (block instanceof BushBlock && outputShape != AIBlockShape.CROSS) {
            return "MISSING — the selected template is a plant/cross block, but the generated AICraft output is not a plant.";
        }

        boolean supportedBase = block.getClass() == Block.class
                || block instanceof SlabBlock && outputShape == AIBlockShape.SLAB
                || block instanceof StairBlock && outputShape == AIBlockShape.STAIRS
                || block instanceof FenceBlock && outputShape == AIBlockShape.FENCE
                || block instanceof WallBlock && outputShape == AIBlockShape.WALL
                || block instanceof RotatedPillarBlock && outputShape == AIBlockShape.PILLAR
                || block instanceof BushBlock && outputShape == AIBlockShape.CROSS;
        return supportedBase ? "" : "UNKNOWN — the selected BLOCK uses specialized class behavior ("
                + block.getClass().getName() + ") for which no trusted AICraft block adapter is registered.";
    }

    /** The explicit concept shape wins; otherwise preserve a selected template's native structural family. */
    public static AIBlockShape shapeFor(String concept, BlockDescriptor template) {
        AIBlockShape named = namedShape(concept);
        if (named != null) return named;
        if (template == null) return AIBlockShape.CUBE;
        Block block = template.block();
        if (block instanceof SlabBlock) return AIBlockShape.SLAB;
        if (block instanceof StairBlock) return AIBlockShape.STAIRS;
        if (block instanceof FenceBlock) return AIBlockShape.FENCE;
        if (block instanceof WallBlock) return AIBlockShape.WALL;
        if (block instanceof RotatedPillarBlock) return AIBlockShape.PILLAR;
        if (block instanceof BushBlock) return AIBlockShape.CROSS;
        return AIBlockShape.CUBE;
    }

    private static List<String> blockSearchQueries(String concept) {
        String normalized = concept == null ? "" : concept.toLowerCase(Locale.ROOT).replace('ё', 'е');
        List<String> queries = new java.util.ArrayList<>();
        if ((normalized.contains("высок") && normalized.contains("трав"))
                || (normalized.contains("tall") && normalized.contains("grass"))) {
            queries.add("tall grass");
        } else if ((normalized.contains("низк") && normalized.contains("трав"))
                || (normalized.contains("short") && normalized.contains("grass"))) {
            queries.add("short grass");
        } else {
            if (normalized.contains("стекл")) queries.add("glass");
            if (normalized.contains("камен") || normalized.contains("камн")) queries.add("stone");
            if (normalized.contains("земл")) queries.add("dirt");
            if (normalized.contains("пес")) queries.add("sand");
            if (normalized.contains("обсидиан")) queries.add("obsidian");
            if (normalized.contains("снег")) queries.add("snow");
            if (normalized.contains("кирпич")) queries.add("bricks");
            if (normalized.contains("листв")) queries.add("leaves");
            if (normalized.contains("дуб")) queries.add("oak planks oak log");
            if (normalized.contains("древес") || normalized.contains("деревян")) queries.add("wood planks");
            if (normalized.contains("плита")) queries.add("slab");
            if (normalized.contains("ступен") || normalized.contains("лестниц")) queries.add("stairs");
            if (normalized.contains("забор")) queries.add("fence");
            if (normalized.contains("стен")) queries.add("wall");
            if (normalized.contains("колон") || normalized.contains("столб")) queries.add("pillar");
            if (normalized.contains("бревн") || normalized.contains("сруб")) queries.add("log");
            if (normalized.contains("pillar") || normalized.contains("column")) queries.add("pillar");
        }
        String cleaned = normalized.replaceAll(
                "(?iu)\\b(?:blocks?|блок(?:а|у|и|ов|ом|е|ам|ами|ах)?)\\b", " ")
                .replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
        if (!cleaned.isBlank()) queries.add(cleaned);
        return queries.stream().distinct().toList();
    }

    private static int templateMatchScore(BlockDescriptor block, String query) {
        String corpus = (block.registryId() + " " + block.descriptionKey() + " " + block.javaClass()
                + " " + block.properties() + " " + block.tags() + " " + block.tagIds())
                .toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", " ");
        int score = 0;
        for (String token : query.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", " ").split("\\s+")) {
            if (token.length() >= 3 && corpus.matches("(?s).*\\b" + Pattern.quote(token) + "\\b.*")) {
                score += token.length() >= 6 ? 3 : 1;
            }
        }
        return score;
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
        BlockDescriptor template = templateRegistryId == null || templateRegistryId.isBlank()
                ? null : RuntimeImplementationCatalog.findBlock(templateRegistryId).orElse(null);
        AIBlockShape shape = shapeFor(concept, template);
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
            String textureKind = shape == AIBlockShape.PILLAR ? "natural" : "material";
            faces = BlockFaces.of(textureKind, face, face, face).validated();
        }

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
        GeneratedBlock generated = new GeneratedBlock(shape, tool, hardness, light, sound, soundOf,
                flammable, transparency, 1, shapeless, AIBlockAttach.BELOW, faces,
                template == null ? "" : template.registryId());
        String visualSummary = "Original AICraft " + shape.name().toLowerCase(java.util.Locale.ROOT)
                + " design for " + (concept == null || concept.isBlank() ? "the selected recipe" : concept.trim())
                + (template == null ? "" : "; visual template reference=" + template.registryId())
                + "; the saved texture belongs to the new AICraft output.";
        return applyTemplateProperties(
                generated.withVisualDescription(visualSummary),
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
                    || shapeFor("деревянная колонна") != AIBlockShape.PILLAR
                    || shapeFor("oak log pillar") != AIBlockShape.PILLAR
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
            GeneratedBlock generated = fromProxyImage(
                    "Блок высокой травы", out.toByteArray(), false, "minecraft:tall_grass");
            GeneratedBlock stone = fromProxyImage(
                    "Каменный блок", out.toByteArray(), false, "minecraft:stone");
            GeneratedBlock slab = fromProxyImage(
                    "Блок", out.toByteArray(), false, "minecraft:stone_slab");
            GeneratedBlock pillar = fromProxyImage(
                    "Деревянная колонна", out.toByteArray(), false, "minecraft:oak_log");
            ItemMechanicValidator.IdeaInspection grassIdea = inspectIdea("Блок высокой травы", null);
            BlockJudge.Plan texturePlan = new BlockJudge.Plan(
                    "cube_material", "material", "none", "normal", "none", "stone",
                    false, false, 1, false, "below", "stone texture", "", "", "");
            BlockJudge.Plan enforcedSlab = enforceTemplateShape(
                    "Block", "minecraft:stone_slab", texturePlan);
            BlockJudge.Plan enforcedPillar = enforceTemplateShape(
                    "Бревно-колонна", "minecraft:oak_log", texturePlan);
            BlockDescriptor pillarTemplate = RuntimeImplementationCatalog.findBlock("minecraft:oak_log")
                    .orElseThrow();
            GeneratedBlock mappedStone = applyTemplateProperties(
                    new GeneratedBlock(AIBlockShape.CUBE, AIBlockTool.NONE, AIBlockHardness.SOFT,
                            AIBlockLight.NONE, AIBlockSound.WOOD, null, false,
                            AIBlockTransparency.OPAQUE, 1, false, AIBlockAttach.BELOW,
                            stone.faces(), ""), "minecraft:stone");
            return generated.shape() == AIBlockShape.CROSS
                    && generated.faces().validatedCross() != null
                    && generated.faces().plantBounds() != null
                    && generated.count() == 1
                    && "minecraft:tall_grass".equals(grassIdea.supportingImplementationId())
                    && !grassIdea.mechanicVerified()
                    && grassIdea.description().startsWith("UNKNOWN —")
                    && "minecraft:tall_grass".equals(generated.templateRegistryId())
                    && stone.shape() == AIBlockShape.CUBE
                    && stone.tool() == AIBlockTool.PICKAXE
                    && stone.sound() == AIBlockSound.STONE
                    && "minecraft:stone".equals(stone.templateRegistryId())
                    && mappedStone.tool() == AIBlockTool.PICKAXE
                    && mappedStone.hardness() == AIBlockHardness.NORMAL
                    && mappedStone.sound() == AIBlockSound.STONE
                    && "minecraft:stone".equals(mappedStone.templateRegistryId())
                    && "slab".equals(enforcedSlab.model())
                    && slab.shape() == AIBlockShape.SLAB
                    && "minecraft:stone_slab".equals(slab.templateRegistryId())
                    && "pillar".equals(enforcedPillar.model())
                    && "natural".equals(enforcedPillar.kind())
                    && pillar.shape() == AIBlockShape.PILLAR
                    && "minecraft:oak_log".equals(pillar.templateRegistryId())
                    && templateCompatibilityFailure(pillarTemplate, AIBlockShape.PILLAR).isBlank()
                    && !templateCompatibilityFailure(
                            RuntimeImplementationCatalog.findBlock("minecraft:chest").orElseThrow(),
                            AIBlockShape.CUBE).isBlank();
        } catch (RuntimeException | IOException error) {
            return false;
        }
    }
}
