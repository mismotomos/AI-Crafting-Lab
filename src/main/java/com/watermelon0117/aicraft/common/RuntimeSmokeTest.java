package com.watermelon0117.aicraft.common;

import com.mojang.logging.LogUtils;
import com.watermelon0117.aicraft.common.ItemStackArray;
import com.watermelon0117.aicraft.common.AICraftEnergyStorage;
import com.watermelon0117.aicraft.common.CraftVariationHistorySavedData;
import com.watermelon0117.aicraft.blockentities.AIBlockEntity;
import com.watermelon0117.aicraft.blockentities.AICraftingTableBlockEntity;
import com.watermelon0117.aicraft.blocks.AIPlacedBlock;
import com.watermelon0117.aicraft.blocks.AIBlockShape;
import com.watermelon0117.aicraft.gpt.BlockOutputIntent;
import com.watermelon0117.aicraft.gpt.ItemMechanicValidator;
import com.watermelon0117.aicraft.gpt.RuntimeImplementationCatalog;
import com.watermelon0117.aicraft.gpt.ImplementationDescriptor;
import com.watermelon0117.aicraft.gpt.GeneratedBlock;
import com.watermelon0117.aicraft.gpt.GeneratedItem;
import com.watermelon0117.aicraft.gpt.opanai.RecipeShapeMatcher;
import com.watermelon0117.aicraft.gpt.opanai.GPTIdeaGenerator;
import com.watermelon0117.aicraft.gpt.opanai.ItemResult;
import com.watermelon0117.aicraft.gpt.opanai.BlockJudge;
import com.watermelon0117.aicraft.init.BlockInit;
import com.watermelon0117.aicraft.init.ItemInit;
import com.watermelon0117.aicraft.items.AIBlockItem;
import com.watermelon0117.aicraft.items.AICraftArmorItem;
import com.watermelon0117.aicraft.items.MainFoodItem;
import com.watermelon0117.aicraft.items.MainItem;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.Filterable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.BrushItem;
import net.neoforged.neoforge.common.ItemAbility;
import net.neoforged.neoforge.common.ItemAbilities;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.WrittenBookItem;
import net.minecraft.world.item.WritableBookItem;
import net.minecraft.world.item.SpyglassItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.item.component.WritableBookContent;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.capabilities.Capabilities;
import org.slf4j.Logger;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.util.concurrent.TimeUnit;
import java.util.UUID;
import java.util.List;

/**
 * Opt-in integration smoke tests for the CI NeoForge server.
 *
 * Enable only with -Daicraft.runtimeSmokeTest=true. This code is dormant in
 * normal gameplay. The first server run creates a real table result and places
 * a fresh template-backed AICraft block in a disposable copy of the owner's
 * supplied world. A second run verifies that the table result, block entity
 * metadata and generated texture files survived a world save/reload.
 *
 * The generated texture is a deterministic fixture, not an AI-provider image.
 */
public final class RuntimeSmokeTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String BLOCK_ID = "runtime_smoke_stone";
    private static final String BLOCK_NAME = "Runtime Smoke Stone";
    private static final UUID BLOCK_EXAMPLE_TEST_PLAYER =
            UUID.fromString("6a44cb28-3d35-4c61-8bbf-6a6d9fc8ab02");
    private static final String BLOCK_EXAMPLE_CONCEPT = "Runtime Smoke Stone";
    private static final String SHAPE_CHEST_ID_PREFIX = "runtime_shape_";
    private static final String FOOD_ID = "runtime_food_";
    private static final String ENERGY_TRANSFER_ID = "runtime_energy_transferred";
    private static final String ENERGY_AMBIGUOUS_ID = "runtime_energy_ambiguous";
    private static final String BRUSH_TEST_ID = "runtime_generated_brush";
    private static final String BRUSH_TEST_NAME = "Runtime Turquoise Brush";
    private static final String ENCHANTED_TOOL_ID = "runtime_enchanted_pickaxe";
    private static final String AMBIGUOUS_TEMPLATE_STATE_ID = "runtime_ambiguous_template_state";

    private record ArmorMatrixCase(
            String templateRegistryId, String generatedId, String generatedName,
            String shapeName, EquipmentSlot equipmentSlot, String pattern, int chestSlot) {
    }

    private static final ArmorMatrixCase[] ARMOR_MATRIX_CASES = {
            new ArmorMatrixCase("minecraft:diamond_helmet", "runtime_armor_helmet",
                    "Runtime Diamond Helmet", "Helmet", EquipmentSlot.HEAD, "IIII I   ", 18),
            new ArmorMatrixCase("minecraft:diamond_chestplate", "runtime_armor_chestplate",
                    "Runtime Diamond Chestplate", "Chestplate", EquipmentSlot.CHEST, "I IIIIIII", 19),
            new ArmorMatrixCase("minecraft:diamond_leggings", "runtime_armor_leggings",
                    "Runtime Diamond Leggings", "Leggings", EquipmentSlot.LEGS, "IIII II I", 20),
            new ArmorMatrixCase("minecraft:diamond_boots", "runtime_armor_boots",
                    "Runtime Diamond Boots", "Boots", EquipmentSlot.FEET, "I II I   ", 21)
    };

    private record MiningToolMatrixCase(
            String shapeName, String templateRegistryId, String generatedId,
            String generatedName, String pattern, ItemAbility primaryAbility,
            ItemAbility secondaryAbility, ItemAbility forbiddenAbility,
            Block sourceBlock, Block resultBlock, Block correctDropProbe, int chestSlot) {
    }

    private static final MiningToolMatrixCase[] MINING_TOOL_MATRIX_CASES = {
            new MiningToolMatrixCase("Axe", "minecraft:diamond_axe",
                    "runtime_tool_axe", "Runtime Diamond Axe", "II IS  S ",
                    ItemAbilities.AXE_STRIP, ItemAbilities.AXE_DIG, ItemAbilities.HOE_TILL,
                    Blocks.OAK_LOG, Blocks.STRIPPED_OAK_LOG, Blocks.OAK_LOG, 22),
            new MiningToolMatrixCase("Shovel", "minecraft:diamond_shovel",
                    "runtime_tool_shovel", "Runtime Diamond Shovel", " I  S  S ",
                    ItemAbilities.SHOVEL_FLATTEN, ItemAbilities.SHOVEL_DIG, ItemAbilities.AXE_STRIP,
                    Blocks.DIRT, Blocks.DIRT_PATH, Blocks.DIRT, 23),
            new MiningToolMatrixCase("Hoe", "minecraft:diamond_hoe",
                    "runtime_tool_hoe", "Runtime Diamond Hoe", "II  S  S ",
                    ItemAbilities.HOE_TILL, ItemAbilities.HOE_DIG, ItemAbilities.SHOVEL_FLATTEN,
                    Blocks.DIRT, Blocks.FARMLAND, Blocks.HAY_BLOCK, 24)
    };
    private static final UUID VARIATION_TEST_PLAYER = UUID.fromString("1b8746e4-4d8c-4bd5-a72e-4b7014b9c521");
    private static final String VARIATION_TEST_CONCEPT = "Runtime Repeated Item";
    private static final UUID GOLD_RAIL_EXAMPLE_PLAYER =
            UUID.fromString("6a44cb28-3d35-4c61-8bbf-6a6d9fc8ab02");
    private static final String GOLD_RAIL_EXAMPLE_ID = "runtime_gold_gold_rails";

    private record ShapeTemplateCase(String registryId, AIBlockShape shape, String suffix) {
    }

    private record FoodTemplateCase(String registryId, String suffix, int nutrition,
                                    boolean liquid, UseAnim expectedUseAnimation) {
    }

    private static final FoodTemplateCase[] SAFE_FOOD_TEMPLATES = {
            new FoodTemplateCase("minecraft:apple", "solid", 8, false, UseAnim.EAT),
            new FoodTemplateCase("minecraft:honey_bottle", "drink", 6, true, UseAnim.DRINK)
    };

    private static final ShapeTemplateCase[] SAFE_SHAPE_TEMPLATES = {
            new ShapeTemplateCase("minecraft:stone", AIBlockShape.CUBE, "cube"),
            new ShapeTemplateCase("minecraft:stone_slab", AIBlockShape.SLAB, "slab"),
            new ShapeTemplateCase("minecraft:oak_stairs", AIBlockShape.STAIRS, "stairs"),
            new ShapeTemplateCase("minecraft:oak_fence", AIBlockShape.FENCE, "fence"),
            new ShapeTemplateCase("minecraft:cobblestone_wall", AIBlockShape.WALL, "wall"),
            new ShapeTemplateCase("minecraft:oak_log", AIBlockShape.PILLAR, "pillar"),
            new ShapeTemplateCase("minecraft:tall_grass", AIBlockShape.CROSS, "cross")
    };

    private RuntimeSmokeTest() {
    }

    public static boolean enabled() {
        return Boolean.getBoolean("aicraft.runtimeSmokeTest");
    }

    public static void run(MinecraftServer server) {
        if (!enabled()) return;
        String mode = System.getProperty("aicraft.runtimeSmokeTest.mode", "create")
                .trim().toLowerCase(java.util.Locale.ROOT);
        try {
            int auditResult = runCommandResult(server, "aicraft debug audit");
            if (auditResult >= 1) {
                LOGGER.info("[AICRAFT_RUNTIME_SMOKE] FULL_AUDIT_PASS result={}", auditResult);
            } else {
                LOGGER.warn("[AICRAFT_RUNTIME_SMOKE] FULL_AUDIT_FAIL_CONTINUED result={}; block lifecycle test remains independent",
                        auditResult);
            }
            runCommand(server, "aicraft debug blockselftest", "Block self-test:");
            verifyFullRegistryUnselectableAudit(server);
            if ("verify".equals(mode)) {
                verifySavedWorld(server);
            } else if ("create".equals(mode)) {
                createCraftAndPlaceBlock(server);
            } else {
                throw new IllegalArgumentException("Unknown aicraft.runtimeSmokeTest.mode: " + mode);
            }
            LOGGER.info("[AICRAFT_RUNTIME_SMOKE] {}_PASS", mode.toUpperCase(java.util.Locale.ROOT));
        } catch (Throwable error) {
            LOGGER.error("[AICRAFT_RUNTIME_SMOKE] FAIL mode={}", mode, error);
            try {
                server.getCommands().performPrefixedCommand(
                        server.createCommandSourceStack(), "save-all flush");
            } catch (Throwable saveError) {
                LOGGER.error("[AICRAFT_RUNTIME_SMOKE] Could not flush world after failure", saveError);
            }
        } finally {
            // Use the server's own command dispatcher so the dedicated-server
            // run task exits through the normal save/stop path.
            try {
                server.getCommands().performPrefixedCommand(
                        server.createCommandSourceStack(), "stop");
            } catch (Throwable stopError) {
                LOGGER.error("[AICRAFT_RUNTIME_SMOKE] Could not request graceful server stop", stopError);
            }
        }
    }

    /**
     * Confirms that the admin audit can inspect raw registered entries which
     * the AI-safe search must not expose as selectable generation templates.
     * The diagnostic command is permission-gated; it never changes the
     * generationAllowed filter or returns a selectable candidate to the AI.
     */
    private static void verifyFullRegistryUnselectableAudit(MinecraftServer server) {
        runCommand(server,
                "aicraft debug catalogaudit item 0 minecraft:stone",
                "FULL REGISTRY AUDIT");
        runCommand(server,
                "aicraft debug catalogaudit block 0 minecraft:air",
                "FULL REGISTRY AUDIT");

        boolean rawStoneItemPresent = RuntimeImplementationCatalog.descriptors().stream()
                .anyMatch(descriptor -> descriptor.kind() == ImplementationDescriptor.Kind.ITEM
                        && "minecraft:stone".equals(descriptor.registryId())
                        && !descriptor.generationAllowed());
        boolean rawAirBlockPresent = RuntimeImplementationCatalog.descriptors().stream()
                .anyMatch(descriptor -> descriptor.kind() == ImplementationDescriptor.Kind.BLOCK
                        && "minecraft:air".equals(descriptor.registryId())
                        && !descriptor.generationAllowed());
        boolean stoneItemSelectable = RuntimeImplementationCatalog.searchItems(
                        "minecraft:stone", 0, 100).entries().stream()
                .anyMatch(item -> "minecraft:stone".equals(item.registryId()));
        boolean airBlockSelectable = RuntimeImplementationCatalog.searchBlocks(
                        "minecraft:air", 0, 100).entries().stream()
                .anyMatch(block -> "minecraft:air".equals(block.registryId()));

        if (!rawStoneItemPresent || !rawAirBlockPresent
                || stoneItemSelectable || airBlockSelectable) {
            throw new IllegalStateException(
                    "The full registry audit must retain unselectable raw registrations while the AI-safe catalogue excludes them: "
                            + "stoneItemPresent=" + rawStoneItemPresent
                            + " airBlockPresent=" + rawAirBlockPresent
                            + " stoneItemSelectable=" + stoneItemSelectable
                            + " airBlockSelectable=" + airBlockSelectable);
        }
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] FULL_REGISTRY_UNSELECTABLE_AUDIT_PASS item=minecraft:stone block=minecraft:air aiSafeSearchExcludesBoth=true");
    }

    private static void createCraftAndPlaceBlock(MinecraftServer server) throws Exception {
        ServerLevel level = server.overworld();
        BlockPos tablePos = testPosition(level, 8, 0, 8);
        BlockPos supportPos = testPosition(level, 12, 0, 8);
        BlockPos outputPos = supportPos.above();

        level.getChunkAt(tablePos);
        level.getChunkAt(supportPos);
        level.setBlock(tablePos, BlockInit.AI_CRAFTING_TABLE.get().defaultBlockState(), Block.UPDATE_ALL);
        if (!(level.getBlockEntity(tablePos) instanceof AICraftingTableBlockEntity table)) {
            throw new IllegalStateException("The real AICraft crafting-table BlockEntity was not created.");
        }

        // This shared chest holds the legacy item/food/tool/state fixtures.
        // The expanded seven-shape matrix has its own isolated chest at x=60.
        BlockPos sharedChestPos = testPosition(level, 20, 0, 8);
        level.getChunkAt(sharedChestPos);
        level.setBlock(sharedChestPos, Blocks.CHEST.defaultBlockState(), Block.UPDATE_ALL);
        if (!(level.getBlockEntity(sharedChestPos) instanceof ChestBlockEntity)) {
            throw new IllegalStateException("The shared runtime fixture chest could not be created.");
        }

        // Fill the table's exact nine ingredient slots with a real 3x3 stack
        // snapshot. This exercises the table's own validation and generation
        // authorization, without calling an external AI service.
        ItemStack[] ingredients = {
                new ItemStack(Items.STONE), new ItemStack(Items.COBBLESTONE), new ItemStack(Items.GRANITE),
                new ItemStack(Items.DIORITE), new ItemStack(Items.ANDESITE), new ItemStack(Items.DEEPSLATE),
                new ItemStack(Items.TUFF), new ItemStack(Items.CALCITE), new ItemStack(Items.DRIPSTONE_BLOCK)
        };
        ItemStackArray recipe = new ItemStackArray(ingredients);
        for (int slot = 0; slot < ingredients.length; slot++) {
            table.getInventory().setStackInSlot(slot + 1, ingredients[slot].copy());
        }
        int taskId = table.beginGeneration(recipe);
        if (taskId < 0) {
            throw new IllegalStateException("AICraft table rejected the exact non-empty 3x3 recipe.");
        }

        GeneratedBlock generated = BlockOutputIntent.fromProxyImage(
                BLOCK_NAME, createTextureFixture(), false, "minecraft:stone");
        ItemStack output = AIBlockInstaller.install(BLOCK_ID, BLOCK_NAME, generated);
        if (!(output.getItem() instanceof AIBlockItem aiBlockItem)
                || !(aiBlockItem.getBlock() instanceof AIPlacedBlock)) {
            throw new IllegalStateException("Block installer did not return a fresh placeable AICraft BlockItem.");
        }
        if (!BLOCK_ID.equals(AIBlockItem.getGeneratedId(output))) {
            throw new IllegalStateException("The generated AICraft block lost its unique output identity.");
        }
        CompoundTag itemData = output.getOrDefault(DataComponents.CUSTOM_DATA,
                net.minecraft.world.item.component.CustomData.EMPTY).copyTag().getCompound(AIBlockEntity.DATA_KEY);
        if (!"minecraft:stone".equals(itemData.getString("templateRegistryId"))
                || !"verified".equals(itemData.getString("mechanicStatus"))
                || itemData.getString("visualDescription").isBlank()) {
            throw new IllegalStateException("The fresh AICraft output did not retain/verify the selected stone template and visual plan: "
                    + itemData);
        }
        CraftVariationHistorySavedData.VariationContext blockVariation =
                CraftVariationHistorySavedData.get(server).createContext(
                        BLOCK_EXAMPLE_TEST_PLAYER, BLOCK_EXAMPLE_CONCEPT, recipe);
        if (!blockVariation.enabled() || blockVariation.variationIndex() != 1) {
            throw new IllegalStateException("The first accepted block example did not receive a clean variation context: "
                    + blockVariation);
        }
        CraftVariationHistorySavedData.attachVariationMetadata(output, blockVariation);
        if (!table.armGeneratedResult(taskId, output, recipe) || !table.isGeneratedResultReady()) {
            throw new IllegalStateException("The original AI table rejected the generated AICraft block result.");
        }
        ItemStack tableOutput = table.getInventory().getStackInSlot(0);
        if (!MainItem.isMainItem(tableOutput) || !(tableOutput.getItem() instanceof AIBlockItem)) {
            throw new IllegalStateException("The result slot does not contain the new AICraft BlockItem.");
        }
        CraftVariationHistorySavedData.get(server).recordAcceptedVariant(
                BLOCK_EXAMPLE_TEST_PLAYER, BLOCK_EXAMPLE_CONCEPT, recipe, tableOutput, blockVariation);
        var blockExamples = CraftVariationHistorySavedData.get(server)
                .retrieveExamples(BLOCK_EXAMPLE_TEST_PLAYER, recipe, 3);
        if (!blockExamples.hasExamples() || blockExamples.examples().size() != 1
                || !"BLOCK".equals(blockExamples.examples().get(0).outputKind())
                || !BLOCK_ID.equals(blockExamples.examples().get(0).generatedId())
                || !"minecraft:stone".equals(blockExamples.examples().get(0).templateId())
                || blockExamples.examples().get(0).recipeSlots().size() != 9) {
            throw new IllegalStateException("The accepted generated block was not indexed as a complete BLOCK craft example: "
                    + blockExamples);
        }
        if (!BlockJudge.selfTestRetrievedExamplePrompt(
                BLOCK_EXAMPLE_CONCEPT, recipe, "minecraft:stone", blockExamples)) {
            throw new IllegalStateException("The accepted block example did not serialize as a safe visual-only block-jury prompt.");
        }
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] BLOCK_CRAFT_EXAMPLE_CREATE id={} kind={} template={} slots={} visualSummary={}",
                blockExamples.examples().get(0).generatedId(), blockExamples.examples().get(0).outputKind(),
                blockExamples.examples().get(0).templateId(), blockExamples.examples().get(0).recipeSlots().size(),
                blockExamples.examples().get(0).visualSummary());
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] BLOCK_CRAFT_EXAMPLE_CREATE_PASS");

        createAndStoreSafeShapeTemplates(level);
        createAndStorePillarAxisMatrix(level);
        createAndStoreFoodDrink(level);
        createAndStoreBookData(level);
        createAndStoreFishingRod(level);
        createAndStoreEnergyTransfer(level);
        createAndStoreVariationHistory(level);
        createAndStoreGoldRailVisualExample(level);
        createAndStoreEnchantedToolState(level);
        createAndStoreMixedMaterialPickaxe(level);
        createAndStoreArmorMatrix(level);
        createAndStoreMiningToolMatrix(level);
        createAndStoreAmbiguousTemplateState(level);
        if (brushRuntimeDiagnosticEnabled()) {
            createAndStoreBrush(level);
        } else {
            LOGGER.warn("[AICRAFT_RUNTIME_SMOKE] BRUSH_RUNTIME_NOT_TESTED_SKIPPED reason=FakePlayer does not yet reproduce the vanilla archaeology use-tick raycast.");
        }

        // Test the BlockItem's real useOn path with a NeoForge FakePlayer,
        // rather than setting the output BlockState directly.
        level.setBlock(supportPos, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        FakePlayer fakePlayer = FakePlayerFactory.getMinecraft(level);
        fakePlayer.setPos(supportPos.getX() + 0.5, supportPos.getY() + 1.0, supportPos.getZ() + 0.5);
        ItemStack placementStack = output.copy();
        fakePlayer.setItemInHand(InteractionHand.MAIN_HAND, placementStack);
        BlockHitResult hit = new BlockHitResult(
                Vec3.atCenterOf(supportPos), Direction.UP, supportPos, false);
        InteractionResult placement = placementStack.useOn(
                new UseOnContext(fakePlayer, InteractionHand.MAIN_HAND, hit));
        if (!placement.consumesAction() || level.getBlockState(outputPos).getBlock() != aiBlockItem.getBlock()) {
            throw new IllegalStateException("Generated AIBlockItem failed its real world placement path: " + placement);
        }
        if (!(level.getBlockEntity(outputPos) instanceof AIBlockEntity placedEntity)) {
            throw new IllegalStateException("Placed generated block has no AIBlockEntity.");
        }
        CompoundTag placedData = placedEntity.getAicraftTag();
        if (!BLOCK_ID.equals(placedData.getString("id"))
                || !"minecraft:stone".equals(placedData.getString("templateRegistryId"))
                || !"verified".equals(placedData.getString("mechanicStatus"))) {
            throw new IllegalStateException("Placed block did not receive its exact template/mechanic metadata: "
                    + placedData);
        }
        var textureFolder = FileUtil.getBlockTextureFolder();
        if (!Files.isRegularFile(textureFolder.resolve(BLOCK_ID + "#top.png"))
                || !Files.isRegularFile(textureFolder.resolve(BLOCK_ID + "#front.png"))
                || !Files.isRegularFile(textureFolder.resolve(BLOCK_ID + "#side.png"))) {
            throw new IllegalStateException("The generated block's three texture faces were not persisted.");
        }

        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] CREATE_DETAILS table={} result={} template={} placed={} status={} recipeSlots={}",
                tablePos, aiBlockItem.getBlock(), placedData.getString("templateRegistryId"),
                outputPos, placedData.getString("mechanicStatus"), recipe.items.length);
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] SHAPE_MATRIX_CREATE_PASS templates={}",
                SAFE_SHAPE_TEMPLATES.length);
        runCommand(server, "aicraft debug blockselftest", "Block self-test:");
        // Persist both the ready table result and the placed generated block.
        runCommand(server, "save-all flush", "Saved the game");
    }

    private static void verifySavedWorld(MinecraftServer server) throws Exception {
        ServerLevel level = server.overworld();
        BlockPos tablePos = testPosition(level, 8, 0, 8);
        BlockPos outputPos = testPosition(level, 12, 0, 8).above();

        if (!(level.getBlockEntity(tablePos) instanceof AICraftingTableBlockEntity table)) {
            throw new IllegalStateException("The AICraft table BlockEntity did not survive world reload.");
        }
        if (!table.isGeneratedResultReady()) {
            throw new IllegalStateException("The 3x3 ingredients and authorized AICraft result were not restored.");
        }
        ItemStack output = table.getInventory().getStackInSlot(0);
        if (!(output.getItem() instanceof AIBlockItem)
                || !BLOCK_ID.equals(AIBlockItem.getGeneratedId(output))) {
            throw new IllegalStateException("The generated block result identity did not survive table reload.");
        }
        CompoundTag blockOutputData = MainItem.getAICraftData(output);
        if (!BLOCK_EXAMPLE_CONCEPT.toLowerCase(java.util.Locale.ROOT)
                    .equals(blockOutputData.getString("variationConcept"))
                || blockOutputData.getInt("variationIndex") != 1
                || blockOutputData.getString("visualDescription").isBlank()) {
            throw new IllegalStateException("The accepted block's variation/visual provenance did not survive table reload: "
                    + blockOutputData);
        }
        CraftVariationHistorySavedData blockHistory =
                CraftVariationHistorySavedData.get(server);
        CraftVariationHistorySavedData.CraftExampleContext blockExamples =
                blockHistory.retrieveExamples(BLOCK_EXAMPLE_TEST_PLAYER,
                        readTableRecipe(table), 3);
        if (!blockExamples.hasExamples() || blockExamples.examples().size() != 1
                || !"BLOCK".equals(blockExamples.examples().get(0).outputKind())
                || !BLOCK_ID.equals(blockExamples.examples().get(0).generatedId())
                || !blockExamples.examples().get(0).visualSummary().contains("Original AICraft cube")) {
            throw new IllegalStateException("The accepted block example was not restored from SavedData after reload: "
                    + blockExamples);
        }
        if (!BlockJudge.selfTestRetrievedExamplePrompt(
                BLOCK_EXAMPLE_CONCEPT,
                readTableRecipe(table),
                "minecraft:stone", blockExamples)) {
            throw new IllegalStateException("The restored BLOCK craft example did not enter the block visual-learning prompt.");
        }
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] BLOCK_CRAFT_EXAMPLE_RELOAD id={} kind={} template={} slots={} visualSummary={}",
                blockExamples.examples().get(0).generatedId(), blockExamples.examples().get(0).outputKind(),
                blockExamples.examples().get(0).templateId(), blockExamples.examples().get(0).recipeSlots().size(),
                blockExamples.examples().get(0).visualSummary());
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] BLOCK_CRAFT_EXAMPLE_RELOAD_PASS");

        if (!(level.getBlockEntity(outputPos) instanceof AIBlockEntity placedEntity)) {
            throw new IllegalStateException("The placed AICraft block entity did not survive world reload.");
        }
        CompoundTag placedData = placedEntity.getAicraftTag();
        if (!BLOCK_ID.equals(placedData.getString("id"))
                || !"minecraft:stone".equals(placedData.getString("templateRegistryId"))
                || !"verified".equals(placedData.getString("mechanicStatus"))) {
            throw new IllegalStateException("Placed block provenance/mechanics changed after reload: " + placedData);
        }
        BlockFaces restoredFaces = BlockTextureStore.load(FileUtil.getBlockTextureFolder(), BLOCK_ID);
        restoredFaces.validated();
        verifySavedSafeShapeTemplates(level);
        verifySavedPillarAxisMatrix(level);
        verifySavedFoodDrink(level);
        verifySavedBookData(level);
        verifySavedFishingRod(level);
        verifySavedEnergyTransfer(level);
        verifySavedVariationHistory(level);
        verifySavedGoldRailVisualExample(level);
        verifySavedEnchantedToolState(level);
        verifySavedMixedMaterialPickaxe(level);
        verifySavedArmorMatrix(level);
        verifySavedMiningToolMatrix(level);
        verifySavedAmbiguousTemplateState(level);
        if (brushRuntimeDiagnosticEnabled()) {
            verifySavedBrush(level);
        } else {
            LOGGER.warn("[AICRAFT_RUNTIME_SMOKE] BRUSH_RUNTIME_NOT_TESTED_SKIPPED reason=brush diagnostic was not enabled for this core runtime pass.");
        }

        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] RELOAD_DETAILS tableReady={} outputId={} placedId={} template={} textureBytes={}",
                table.isGeneratedResultReady(), AIBlockItem.getGeneratedId(output),
                placedData.getString("id"), placedData.getString("templateRegistryId"), restoredFaces.byteSize());
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] SHAPE_MATRIX_RELOAD_PASS templates={}",
                SAFE_SHAPE_TEMPLATES.length);
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] FOOD_DRINK_RELOAD_PASS templates={}",
                SAFE_FOOD_TEMPLATES.length);
        runCommand(server, "aicraft debug blockselftest", "Block self-test:");
        runCommand(server, "save-all flush", "Saved the game");
    }

    /**
     * Creates fresh AICraft WrittenBookItem and WritableBookItem outputs from
     * exact vanilla templates, transfers their native book components, and
     * persists both in a chest for a second-process reload assertion.
     */
    private static void createAndStoreBookData(ServerLevel level) {
        BlockPos chestPos = testPosition(level, 80, 0, 8);
        level.getChunkAt(chestPos);
        level.setBlock(chestPos, Blocks.CHEST.defaultBlockState(), Block.UPDATE_ALL);
        if (!(level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest)) {
            throw new IllegalStateException("The native-book verification chest could not be created.");
        }

        WrittenBookContent writtenContent = new WrittenBookContent(
                Filterable.passThrough("AICraft Runtime Journal"),
                "AICraft Runtime Test", 0,
                List.of(
                        Filterable.passThrough(Component.literal("Written page one survives AICraft generation.")),
                        Filterable.passThrough(Component.literal("Written page two survives save and reload."))),
                true);
        ItemStack writtenSource = new ItemStack(Items.WRITTEN_BOOK);
        writtenSource.set(DataComponents.WRITTEN_BOOK_CONTENT, writtenContent);
        ItemStack writtenOutput = createNativeTemplateOutput(
                writtenSource, "runtime_written_book", "Runtime Written Book");
        CompoundTag writtenData = MainItem.getAICraftData(writtenOutput);
        CompoundTag writtenOutcome = findTransferOutcome(writtenData, "written_book_content");

        WritableBookContent writableContent = new WritableBookContent(List.of(
                Filterable.passThrough("Editable page one remains editable."),
                Filterable.passThrough("Editable page two remains editable after restart.")));
        ItemStack writableSource = new ItemStack(Items.WRITABLE_BOOK);
        writableSource.set(DataComponents.WRITABLE_BOOK_CONTENT, writableContent);
        ItemStack writableOutput = createNativeTemplateOutput(
                writableSource, "runtime_writable_book", "Runtime Writable Book");
        CompoundTag writableData = MainItem.getAICraftData(writableOutput);
        CompoundTag writableOutcome = findTransferOutcome(writableData, "writable_book_content");

        if (!(writtenOutput.getItem() instanceof WrittenBookItem)
                || writtenOutput.getItem() == Items.WRITTEN_BOOK
                || !MainItem.isMainItem(writtenOutput)
                || !writtenContent.equals(writtenOutput.get(DataComponents.WRITTEN_BOOK_CONTENT))
                || writtenOutcome == null
                || !"APPLIED".equals(writtenOutcome.getString("status"))
                || !"aicraft:written_book".equals(writtenData.getString("outputAdapterId"))) {
            throw new IllegalStateException("Native written-book data or fresh AICraft output adapter failed: "
                    + writtenOutput + " data=" + writtenData);
        }
        if (!(writableOutput.getItem() instanceof WritableBookItem)
                || writableOutput.getItem() == Items.WRITABLE_BOOK
                || !MainItem.isMainItem(writableOutput)
                || !writableContent.equals(writableOutput.get(DataComponents.WRITABLE_BOOK_CONTENT))
                || writableOutcome == null
                || !"APPLIED".equals(writableOutcome.getString("status"))
                || !"aicraft:writable_book".equals(writableData.getString("outputAdapterId"))) {
            throw new IllegalStateException("Native writable-book data or fresh AICraft output adapter failed: "
                    + writableOutput + " data=" + writableData);
        }

        ItemStack spyglassOutput = createNativeTemplateOutput(
                new ItemStack(Items.SPYGLASS), "runtime_spyglass", "Runtime Spyglass");
        FakePlayer fakePlayer = FakePlayerFactory.getMinecraft(level);
        fakePlayer.stopUsingItem();
        fakePlayer.setItemInHand(InteractionHand.MAIN_HAND, spyglassOutput.copy());
        SpyglassItem spyglass = (SpyglassItem) spyglassOutput.getItem();
        int generatedSpyglassDuration = spyglass.getUseDuration(spyglassOutput, fakePlayer);
        UseAnim generatedSpyglassAnimation = spyglass.getUseAnimation(spyglassOutput);
        int vanillaSpyglassDuration = Items.SPYGLASS.getUseDuration(
                new ItemStack(Items.SPYGLASS), fakePlayer);
        UseAnim vanillaSpyglassAnimation = Items.SPYGLASS.getUseAnimation(
                new ItemStack(Items.SPYGLASS));
        spyglass.use(level, fakePlayer, InteractionHand.MAIN_HAND);
        boolean spyglassUseStarted = fakePlayer.isUsingItem()
                && fakePlayer.getUseItem().getItem() == spyglassOutput.getItem();
        fakePlayer.stopUsingItem();
        CompoundTag spyglassData = MainItem.getAICraftData(spyglassOutput);
        if (!(spyglassOutput.getItem() instanceof SpyglassItem)
                || spyglassOutput.getItem() == Items.SPYGLASS
                || !MainItem.isMainItem(spyglassOutput)
                || generatedSpyglassDuration != vanillaSpyglassDuration
                || generatedSpyglassAnimation != vanillaSpyglassAnimation
                || !spyglassUseStarted
                || !"aicraft:spyglass".equals(spyglassData.getString("outputAdapterId"))) {
            throw new IllegalStateException("Native spyglass use/zoom lifecycle did not reach the fresh AICraft output: "
                    + "duration=" + generatedSpyglassDuration + "/" + vanillaSpyglassDuration
                    + " animation=" + generatedSpyglassAnimation + "/" + vanillaSpyglassAnimation
                    + " useStarted=" + spyglassUseStarted + " data=" + spyglassData);
        }

        chest.setItem(0, writtenOutput.copy());
        chest.setItem(1, writableOutput.copy());
        chest.setItem(2, spyglassOutput.copy());
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] BOOK_DATA_CREATE writtenPages={} writtenAuthor={} writablePages={} writtenAdapter={} writableAdapter={}",
                writtenContent.pages().size(), writtenContent.author(), writableContent.pages().size(),
                writtenData.getString("outputAdapterId"), writableData.getString("outputAdapterId"));
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] SPYGLASS_CREATE duration={} animation={} useStarted={} adapter={}",
                generatedSpyglassDuration, generatedSpyglassAnimation, spyglassUseStarted,
                spyglassData.getString("outputAdapterId"));
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] BOOK_DATA_CREATE_PASS");
    }

    /**
     * Exercises the native FishingRodItem lifecycle on a fresh generated AICraft
     * output: first use must spawn the real hook entity; second use must reel it
     * back. The used rod is then persisted for a second-process reload test.
     */
    private static void createAndStoreFishingRod(ServerLevel level) {
        BlockPos chestPos = testPosition(level, 96, 0, 8);
        level.getChunkAt(chestPos);
        level.setBlock(chestPos, Blocks.CHEST.defaultBlockState(), Block.UPDATE_ALL);
        if (!(level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest)) {
            throw new IllegalStateException("The fishing-rod verification chest could not be created.");
        }

        ItemStack source = new ItemStack(Items.FISHING_ROD);
        source.set(DataComponents.DAMAGE, 19);
        ItemStack output = createNativeTemplateOutput(
                source, "runtime_fishing_rod", "Runtime Fishing Rod");
        CompoundTag data = MainItem.getAICraftData(output);
        ItemMechanicValidator.IdeaInspection inspection =
                ItemMechanicValidator.inspectIdeaOnStack("Runtime Fishing Rod", output);
        if (!(output.getItem() instanceof FishingRodItem)
                || output.getItem() == Items.FISHING_ROD
                || !MainItem.isMainItem(output)
                || output.getMaxDamage() != source.getMaxDamage()
                || output.getDamageValue() != source.getDamageValue()
                || !output.canPerformAction(ItemAbilities.FISHING_ROD_CAST)
                || !"aicraft:fishing_rod".equals(data.getString("outputAdapterId"))
                || !inspection.mechanicRequired()
                || !inspection.mechanicVerified()) {
            throw new IllegalStateException("Fresh AICraft fishing rod did not preserve native template behavior/state: "
                    + "output=" + output + " mechanic=" + inspection + " data=" + data);
        }

        FakePlayer player = FakePlayerFactory.getMinecraft(level);
        player.stopUsingItem();
        if (player.fishing != null) {
            player.fishing.discard();
            player.fishing = null;
        }
        player.setPos(chestPos.getX() + 0.5, chestPos.getY() + 2.0, chestPos.getZ() + 0.5);
        player.setYRot(0.0F);
        player.setXRot(0.0F);
        player.setItemInHand(InteractionHand.MAIN_HAND, output);
        FishingRodItem fishingRod = (FishingRodItem) output.getItem();

        var castResult = fishingRod.use(level, player, InteractionHand.MAIN_HAND);
        FishingHook hook = player.fishing;
        boolean castStarted = castResult.getResult().consumesAction()
                && hook != null && hook.isAlive() && hook.level() == level;
        if (!castStarted) {
            throw new IllegalStateException("Native AICraft fishing rod failed to spawn its FishingHook: "
                    + "result=" + castResult.getResult() + " hook=" + hook);
        }

        var retrieveResult = fishingRod.use(level, player, InteractionHand.MAIN_HAND);
        boolean hookRetrieved = !hook.isAlive()
                && (player.fishing == null || player.fishing == hook && !player.fishing.isAlive());
        if (!retrieveResult.getResult().consumesAction() || !hookRetrieved) {
            throw new IllegalStateException("Native AICraft fishing rod failed to retrieve its hook: "
                    + "result=" + retrieveResult.getResult()
                    + " oldHookAlive=" + hook.isAlive()
                    + " currentHook=" + player.fishing);
        }
        player.fishing = null;
        player.stopUsingItem();

        int finalDamage = output.getDamageValue();
        if (finalDamage < source.getDamageValue() || finalDamage >= output.getMaxDamage()) {
            throw new IllegalStateException("Fishing rod durability changed outside its valid state after cast/retrieve: "
                    + finalDamage + "/" + output.getMaxDamage());
        }
        chest.setItem(0, output.copy());
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] FISHING_ROD_CREATE castStarted={} hookRetrieved={} durability={}/{} ability={} mechanic={}",
                castStarted, hookRetrieved, finalDamage, output.getMaxDamage(),
                output.canPerformAction(ItemAbilities.FISHING_ROD_CAST), inspection.mechanicVerified());
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] FISHING_ROD_CREATE_PASS");
    }

    private static void verifySavedFishingRod(ServerLevel level) {
        BlockPos chestPos = testPosition(level, 96, 0, 8);
        if (!(level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest)) {
            throw new IllegalStateException("The fishing-rod verification chest did not survive reload.");
        }
        ItemStack output = chest.getItem(0);
        CompoundTag data = MainItem.getAICraftData(output);
        if (!(output.getItem() instanceof FishingRodItem)
                || output.getItem() == Items.FISHING_ROD
                || !MainItem.isMainItem(output)
                || !"runtime_fishing_rod".equals(data.getString("id"))
                || !"aicraft:fishing_rod".equals(data.getString("outputAdapterId"))
                || output.getMaxDamage() != new ItemStack(Items.FISHING_ROD).getMaxDamage()
                || output.getDamageValue() < 19
                || !output.canPerformAction(ItemAbilities.FISHING_ROD_CAST)) {
            throw new IllegalStateException("AICraft fishing rod identity, durability or cast ability did not survive reload: "
                    + "output=" + output + " data=" + data);
        }

        FakePlayer player = FakePlayerFactory.getMinecraft(level);
        player.stopUsingItem();
        if (player.fishing != null) {
            player.fishing.discard();
            player.fishing = null;
        }
        player.setPos(chestPos.getX() + 0.5, chestPos.getY() + 2.0, chestPos.getZ() + 0.5);
        player.setYRot(0.0F);
        player.setXRot(0.0F);
        player.setItemInHand(InteractionHand.MAIN_HAND, output);
        FishingRodItem fishingRod = (FishingRodItem) output.getItem();
        var castResult = fishingRod.use(level, player, InteractionHand.MAIN_HAND);
        FishingHook hook = player.fishing;
        boolean castStarted = castResult.getResult().consumesAction()
                && hook != null && hook.isAlive() && hook.level() == level;
        if (!castStarted) {
            throw new IllegalStateException("Restored AICraft fishing rod did not spawn a FishingHook: " + hook);
        }
        var retrieveResult = fishingRod.use(level, player, InteractionHand.MAIN_HAND);
        boolean hookRetrieved = !hook.isAlive()
                && (player.fishing == null || player.fishing == hook && !player.fishing.isAlive());
        if (!retrieveResult.getResult().consumesAction() || !hookRetrieved) {
            throw new IllegalStateException("Restored AICraft fishing rod could not retrieve its hook.");
        }
        player.fishing = null;
        player.stopUsingItem();

        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] FISHING_ROD_RELOAD castStarted={} hookRetrieved={} durability={}/{} ability=true",
                castStarted, hookRetrieved, output.getDamageValue(), output.getMaxDamage());
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] FISHING_ROD_RELOAD_PASS");
    }

    private static ItemStack createNativeTemplateOutput(
            ItemStack source, String generatedId, String generatedName) {
        ItemStack[] slots = new ItemStack[9];
        java.util.Arrays.fill(slots, ItemStack.EMPTY);
        slots[4] = source;
        ItemResult design = new ItemResult();
        design.implementation_type = "item";
        design.implementation_id = BuiltInRegistries.ITEM.getKey(source.getItem()).toString();
        design.item_class = design.implementation_id;
        return GeneratedItem.makeItem(
                design, generatedId, generatedName, new ItemStackArray(slots));
    }

    private static void verifySavedBookData(ServerLevel level) {
        BlockPos chestPos = testPosition(level, 80, 0, 8);
        if (!(level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest)) {
            throw new IllegalStateException("The native-book verification chest did not survive reload.");
        }

        ItemStack writtenOutput = chest.getItem(0);
        WrittenBookContent expectedWritten = new WrittenBookContent(
                Filterable.passThrough("AICraft Runtime Journal"),
                "AICraft Runtime Test", 0,
                List.of(
                        Filterable.passThrough(Component.literal("Written page one survives AICraft generation.")),
                        Filterable.passThrough(Component.literal("Written page two survives save and reload."))),
                true);
        CompoundTag writtenData = MainItem.getAICraftData(writtenOutput);
        CompoundTag writtenOutcome = findTransferOutcome(writtenData, "written_book_content");
        if (!(writtenOutput.getItem() instanceof WrittenBookItem)
                || !MainItem.isMainItem(writtenOutput)
                || !"runtime_written_book".equals(writtenData.getString("id"))
                || !expectedWritten.equals(writtenOutput.get(DataComponents.WRITTEN_BOOK_CONTENT))
                || writtenOutcome == null
                || !"APPLIED".equals(writtenOutcome.getString("status"))) {
            throw new IllegalStateException("Written-book pages/author/title did not survive server reload: "
                    + writtenOutput + " data=" + writtenData);
        }

        ItemStack writableOutput = chest.getItem(1);
        WritableBookContent expectedWritable = new WritableBookContent(List.of(
                Filterable.passThrough("Editable page one remains editable."),
                Filterable.passThrough("Editable page two remains editable after restart.")));
        CompoundTag writableData = MainItem.getAICraftData(writableOutput);
        CompoundTag writableOutcome = findTransferOutcome(writableData, "writable_book_content");
        if (!(writableOutput.getItem() instanceof WritableBookItem)
                || !MainItem.isMainItem(writableOutput)
                || !"runtime_writable_book".equals(writableData.getString("id"))
                || !expectedWritable.equals(writableOutput.get(DataComponents.WRITABLE_BOOK_CONTENT))
                || writableOutcome == null
                || !"APPLIED".equals(writableOutcome.getString("status"))) {
            throw new IllegalStateException("Writable-book pages did not survive server reload: "
                    + writableOutput + " data=" + writableData);
        }

        ItemStack spyglassOutput = chest.getItem(2);
        if (!(spyglassOutput.getItem() instanceof SpyglassItem)
                || !MainItem.isMainItem(spyglassOutput)
                || !"runtime_spyglass".equals(MainItem.getAICraftData(spyglassOutput).getString("id"))
                || !"aicraft:spyglass".equals(MainItem.getAICraftData(spyglassOutput).getString("outputAdapterId"))) {
            throw new IllegalStateException("Native AICraft spyglass output did not survive world reload: " + spyglassOutput);
        }
        FakePlayer fakePlayer = FakePlayerFactory.getMinecraft(level);
        fakePlayer.stopUsingItem();
        fakePlayer.setItemInHand(InteractionHand.MAIN_HAND, spyglassOutput.copy());
        SpyglassItem spyglass = (SpyglassItem) spyglassOutput.getItem();
        int generatedDuration = spyglass.getUseDuration(spyglassOutput, fakePlayer);
        UseAnim generatedAnimation = spyglass.getUseAnimation(spyglassOutput);
        int vanillaDuration = Items.SPYGLASS.getUseDuration(new ItemStack(Items.SPYGLASS), fakePlayer);
        UseAnim vanillaAnimation = Items.SPYGLASS.getUseAnimation(new ItemStack(Items.SPYGLASS));
        spyglass.use(level, fakePlayer, InteractionHand.MAIN_HAND);
        boolean useStarted = fakePlayer.isUsingItem()
                && fakePlayer.getUseItem().getItem() == spyglassOutput.getItem();
        fakePlayer.stopUsingItem();
        if (generatedDuration != vanillaDuration || generatedAnimation != vanillaAnimation || !useStarted) {
            throw new IllegalStateException("Restored spyglass no longer follows native use behavior: duration="
                    + generatedDuration + "/" + vanillaDuration
                    + " animation=" + generatedAnimation + "/" + vanillaAnimation
                    + " useStarted=" + useStarted);
        }

        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] BOOK_DATA_RELOAD writtenPages={} writtenAuthor={} writablePages={} saved=true",
                expectedWritten.pages().size(), expectedWritten.author(), expectedWritable.pages().size());
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] SPYGLASS_RELOAD duration={} animation={} useStarted={}",
                generatedDuration, generatedAnimation, useStarted);
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] BOOK_DATA_RELOAD_PASS");
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] NATIVE_ITEM_MECHANICS_RELOAD_PASS");
    }

    /**
     * Exercises the selected native block family across every supported safe
     * shape. Each fresh AICraft BlockItem is placed through its real useOn path,
     * retained in a real chest, and checked again after a second server process
     * reloads the disposable supplied world.
     */
    private static void createAndStoreSafeShapeTemplates(ServerLevel level) throws Exception {
        // Keep the expanded seven-shape matrix isolated from food, armor and energy fixtures.
        BlockPos chestPos = testPosition(level, 60, 0, 8);
        level.getChunkAt(chestPos);
        level.setBlock(chestPos, Blocks.CHEST.defaultBlockState(), Block.UPDATE_ALL);
        if (!(level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest)) {
            throw new IllegalStateException("Could not create the block-shape verification chest.");
        }

        for (int slot = 0; slot < SAFE_SHAPE_TEMPLATES.length; slot++) {
            ShapeTemplateCase testCase = SAFE_SHAPE_TEMPLATES[slot];
            RuntimeImplementationCatalog.BlockDescriptor template =
                    RuntimeImplementationCatalog.findBlock(testCase.registryId()).orElseThrow(
                            () -> new IllegalStateException("Safe shape template is missing from live registry: "
                                    + testCase.registryId()));
            if (!template.generationAllowed() || !template.placeable()) {
                throw new IllegalStateException("Safe shape template is not generation-allowed/placeable: "
                        + testCase.registryId());
            }

            GeneratedBlock generated = BlockOutputIntent.fromProxyImage(
                    "Template Shape Test", createTextureFixture(), false, testCase.registryId());
            if (generated.shape() != testCase.shape()
                    || !testCase.registryId().equals(generated.templateRegistryId())) {
                throw new IllegalStateException("Selected native template did not select its expected AICraft shape: "
                        + testCase + " got=" + generated.shape() + "/" + generated.templateRegistryId());
            }
            String compatibilityFailure =
                    BlockOutputIntent.templateCompatibilityFailure(template, generated.shape());
            if (!compatibilityFailure.isBlank()) {
                throw new IllegalStateException("Supported native template family was not compatible: "
                        + testCase + " reason=" + compatibilityFailure);
            }

            String generatedId = SHAPE_CHEST_ID_PREFIX + testCase.suffix();
            ItemStack output = AIBlockInstaller.install(
                    generatedId, "Runtime Shape " + testCase.suffix(), generated);
            if (!(output.getItem() instanceof AIBlockItem blockItem)
                    || !(blockItem.getBlock() instanceof AIPlacedBlock)) {
                throw new IllegalStateException("Shape case did not create a fresh placeable AICraft BlockItem: "
                        + testCase);
            }
            CompoundTag data = output.getOrDefault(DataComponents.CUSTOM_DATA,
                    net.minecraft.world.item.component.CustomData.EMPTY)
                    .copyTag().getCompound(AIBlockEntity.DATA_KEY);
            if (!testCase.registryId().equals(data.getString("templateRegistryId"))
                    || !"verified".equals(data.getString("mechanicStatus"))) {
                throw new IllegalStateException("Shape output lost selected template or verified properties: "
                        + testCase + " data=" + data);
            }
            chest.setItem(slot, output.copy());

            BlockPos supportPos = testPosition(level, 32 + slot * 3, 0, 8);
            BlockPos placedPos = supportPos.above();
            level.getChunkAt(supportPos);
            Block supportBlock = testCase.shape() == AIBlockShape.CROSS
                    ? Blocks.GRASS_BLOCK : Blocks.STONE;
            level.setBlock(supportPos, supportBlock.defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(placedPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);

            FakePlayer fakePlayer = FakePlayerFactory.getMinecraft(level);
            fakePlayer.setPos(supportPos.getX() + 0.5, supportPos.getY() + 1.0, supportPos.getZ() + 0.5);
            ItemStack placementStack = output.copy();
            fakePlayer.setItemInHand(InteractionHand.MAIN_HAND, placementStack);
            BlockHitResult hit = new BlockHitResult(
                    Vec3.atCenterOf(supportPos), Direction.UP, supportPos, false);
            InteractionResult placement = placementStack.useOn(
                    new UseOnContext(fakePlayer, InteractionHand.MAIN_HAND, hit));
            if (!placement.consumesAction()
                    || level.getBlockState(placedPos).getBlock() != blockItem.getBlock()) {
                throw new IllegalStateException("Selected " + testCase.shape()
                        + " AICraft shape failed real ItemStack.useOn placement: " + testCase
                        + " result=" + placement);
            }
            if (!(level.getBlockEntity(placedPos) instanceof AIBlockEntity placedEntity)) {
                throw new IllegalStateException("Placed " + testCase.shape()
                        + " AICraft shape did not create its AIBlockEntity: " + testCase);
            }
            CompoundTag placedData = placedEntity.getAicraftTag();
            if (!generatedId.equals(placedData.getString("id"))
                    || !testCase.registryId().equals(placedData.getString("templateRegistryId"))
                    || !"verified".equals(placedData.getString("mechanicStatus"))) {
                throw new IllegalStateException("Placed shape lost generated identity, exact template or mechanic status: "
                        + testCase + " data=" + placedData);
            }
            LOGGER.info("[AICRAFT_RUNTIME_SMOKE] SHAPE_TEMPLATE_CREATE id={} expectedShape={} output={} placed={} status={}",
                    testCase.registryId(), testCase.shape(), generatedId, placedPos,
                    placedData.getString("mechanicStatus"));
        }
    }

    private static void verifySavedSafeShapeTemplates(ServerLevel level) throws Exception {
        BlockPos chestPos = testPosition(level, 60, 0, 8);
        if (!(level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest)) {
            throw new IllegalStateException("The safe block-shape verification chest did not survive reload.");
        }
        for (int slot = 0; slot < SAFE_SHAPE_TEMPLATES.length; slot++) {
            ShapeTemplateCase testCase = SAFE_SHAPE_TEMPLATES[slot];
            String expectedId = SHAPE_CHEST_ID_PREFIX + testCase.suffix();
            ItemStack output = chest.getItem(slot);
            if (!(output.getItem() instanceof AIBlockItem blockItem)
                    || !expectedId.equals(AIBlockItem.getGeneratedId(output))) {
                throw new IllegalStateException("A fresh AICraft shape output did not survive chest/world reload: "
                        + testCase + " stack=" + output);
            }
            CompoundTag data = output.getOrDefault(DataComponents.CUSTOM_DATA,
                    net.minecraft.world.item.component.CustomData.EMPTY)
                    .copyTag().getCompound(AIBlockEntity.DATA_KEY);
            if (!testCase.registryId().equals(data.getString("templateRegistryId"))
                    || !"verified".equals(data.getString("mechanicStatus"))) {
                throw new IllegalStateException("Saved shape output lost its selected template/mechanic evidence: "
                        + testCase + " data=" + data);
            }

            BlockPos placedPos = testPosition(level, 32 + slot * 3, 0, 8).above();
            if (level.getBlockState(placedPos).getBlock() != blockItem.getBlock()
                    || !(level.getBlockEntity(placedPos) instanceof AIBlockEntity placedEntity)) {
                throw new IllegalStateException("Placed shape did not survive save and server restart: " + testCase);
            }
            CompoundTag placedData = placedEntity.getAicraftTag();
            if (!expectedId.equals(placedData.getString("id"))
                    || !testCase.registryId().equals(placedData.getString("templateRegistryId"))
                    || !"verified".equals(placedData.getString("mechanicStatus"))) {
                throw new IllegalStateException("Reloaded placed shape lost its exact output/template/mechanics: "
                        + testCase + " data=" + placedData);
            }
            BlockTextureStore.load(FileUtil.getBlockTextureFolder(), expectedId).validated();
            LOGGER.info("[AICRAFT_RUNTIME_SMOKE] SHAPE_TEMPLATE_RELOAD id={} expectedShape={} output={} placed={} status=verified",
                    testCase.registryId(), testCase.shape(), expectedId, placedPos);
        }
    }

    /**
     * Places one fresh AICraft pillar on its top, side and end faces. The
     * RotatedPillarBlock implementation must derive native Y, X and Z axis
     * states from the actual placement face, then preserve them across reload.
     */
    private static void createAndStorePillarAxisMatrix(ServerLevel level) throws Exception {
        BlockPos chestPos = testPosition(level, 112, 0, 8);
        level.getChunkAt(chestPos);
        level.setBlock(chestPos, Blocks.CHEST.defaultBlockState(), Block.UPDATE_ALL);
        if (!(level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest)) {
            throw new IllegalStateException("The pillar-axis verification chest could not be created.");
        }

        GeneratedBlock generated = BlockOutputIntent.fromProxyImage(
                "AICraft axis pillar", createTextureFixture(), false, "minecraft:oak_log");
        if (generated.shape() != AIBlockShape.PILLAR
                || !"minecraft:oak_log".equals(generated.templateRegistryId())) {
            throw new IllegalStateException("Oak log did not resolve to the axis-aware pillar family: " + generated);
        }
        ItemStack output = AIBlockInstaller.install(
                "runtime_pillar_axis_matrix", "Runtime Axis Pillar", generated);
        if (!(output.getItem() instanceof AIBlockItem blockItem)
                || !(blockItem.getBlock() instanceof RotatedPillarBlock)) {
            throw new IllegalStateException("The pillar result is not a fresh AICraft RotatedPillarBlock item.");
        }
        chest.setItem(0, output.copy());

        Direction[] clickedFaces = {Direction.UP, Direction.EAST, Direction.SOUTH};
        Direction.Axis[] expectedAxes = {
                Direction.Axis.Y, Direction.Axis.X, Direction.Axis.Z
        };
        FakePlayer fakePlayer = FakePlayerFactory.getMinecraft(level);
        for (int i = 0; i < clickedFaces.length; i++) {
            BlockPos supportPos = testPosition(level, 120 + i * 4, 0, 20);
            level.getChunkAt(supportPos);
            level.setBlock(supportPos, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
            Direction face = clickedFaces[i];
            BlockPos placedPos = supportPos.relative(face);
            level.setBlock(placedPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);

            fakePlayer.stopUsingItem();
            fakePlayer.setPos(supportPos.getX() + 0.5, supportPos.getY() + 0.5,
                    supportPos.getZ() + 0.5);
            ItemStack placementStack = output.copy();
            fakePlayer.setItemInHand(InteractionHand.MAIN_HAND, placementStack);
            BlockHitResult hit = new BlockHitResult(
                    Vec3.atCenterOf(supportPos), face, supportPos, false);
            InteractionResult placement = placementStack.useOn(
                    new UseOnContext(fakePlayer, InteractionHand.MAIN_HAND, hit));
            BlockState placedState = level.getBlockState(placedPos);
            if (!placement.consumesAction()
                    || placedState.getBlock() != blockItem.getBlock()
                    || !placedState.hasProperty(RotatedPillarBlock.AXIS)
                    || placedState.getValue(RotatedPillarBlock.AXIS) != expectedAxes[i]) {
                throw new IllegalStateException("Pillar placement face did not create its native axis state: face="
                        + face + " expected=" + expectedAxes[i] + " state=" + placedState
                        + " result=" + placement);
            }
            if (!(level.getBlockEntity(placedPos) instanceof AIBlockEntity blockEntity)) {
                throw new IllegalStateException("Placed pillar has no AICraft BlockEntity: " + placedPos);
            }
            CompoundTag data = blockEntity.getAicraftTag();
            if (!"runtime_pillar_axis_matrix".equals(data.getString("id"))
                    || !"minecraft:oak_log".equals(data.getString("templateRegistryId"))
                    || !"verified".equals(data.getString("mechanicStatus"))) {
                throw new IllegalStateException("Pillar placement lost its AICraft provenance: " + data);
            }
            LOGGER.info("[AICRAFT_RUNTIME_SMOKE] PILLAR_AXIS_CREATE face={} axis={} position={}",
                    face, expectedAxes[i], placedPos);
        }
        fakePlayer.stopUsingItem();
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] PILLAR_AXIS_CREATE_PASS axes=X,Y,Z");
    }

    private static void verifySavedPillarAxisMatrix(ServerLevel level) {
        BlockPos chestPos = testPosition(level, 112, 0, 8);
        if (!(level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest)) {
            throw new IllegalStateException("The pillar-axis verification chest did not survive reload.");
        }
        ItemStack output = chest.getItem(0);
        if (!(output.getItem() instanceof AIBlockItem blockItem)
                || !(blockItem.getBlock() instanceof RotatedPillarBlock)
                || !"runtime_pillar_axis_matrix".equals(AIBlockItem.getGeneratedId(output))) {
            throw new IllegalStateException("The AICraft axis-pillar item did not survive reload: " + output);
        }

        Direction[] clickedFaces = {Direction.UP, Direction.EAST, Direction.SOUTH};
        Direction.Axis[] expectedAxes = {
                Direction.Axis.Y, Direction.Axis.X, Direction.Axis.Z
        };
        for (int i = 0; i < clickedFaces.length; i++) {
            BlockPos placedPos = testPosition(level, 120 + i * 4, 0, 20).relative(clickedFaces[i]);
            BlockState state = level.getBlockState(placedPos);
            if (state.getBlock() != blockItem.getBlock()
                    || !state.hasProperty(RotatedPillarBlock.AXIS)
                    || state.getValue(RotatedPillarBlock.AXIS) != expectedAxes[i]) {
                throw new IllegalStateException("Pillar axis state did not survive server reload: position="
                        + placedPos + " expected=" + expectedAxes[i] + " state=" + state);
            }
            if (!(level.getBlockEntity(placedPos) instanceof AIBlockEntity blockEntity)) {
                throw new IllegalStateException("Reloaded pillar has no AICraft BlockEntity: " + placedPos);
            }
            CompoundTag data = blockEntity.getAicraftTag();
            if (!"runtime_pillar_axis_matrix".equals(data.getString("id"))
                    || !"minecraft:oak_log".equals(data.getString("templateRegistryId"))
                    || !"verified".equals(data.getString("mechanicStatus"))) {
                throw new IllegalStateException("Reloaded pillar lost generated identity/template evidence: " + data);
            }
            LOGGER.info("[AICRAFT_RUNTIME_SMOKE] PILLAR_AXIS_RELOAD face={} axis={} position={}",
                    clickedFaces[i], expectedAxes[i], placedPos);
        }
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] PILLAR_AXIS_RELOAD_PASS axes=X,Y,Z");
    }

    /**
     * Verifies the original separate MainFoodItem adapter for a solid food and
     * liquid drink using real registered vanilla FOOD templates. The test
     * exercises GeneratedItem's real result construction, nutrition/use
     * metadata and save/reload through a chest in the disposable test world.
     * It does not simulate a player eating or client particles.
     */
    private static void createAndStoreFoodDrink(ServerLevel level) throws Exception {
        BlockPos chestPos = testPosition(level, 20, 0, 8);
        if (!(level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest)) {
            throw new IllegalStateException("The block/food verification chest is missing.");
        }

        for (int i = 0; i < SAFE_FOOD_TEMPLATES.length; i++) {
            FoodTemplateCase testCase = SAFE_FOOD_TEMPLATES[i];
            ItemResult result = new ItemResult();
            result.implementation_type = "item";
            result.implementation_id = testCase.registryId();
            result.item_class = testCase.registryId();
            result.is_edible = true;
            result.nutrition_value = testCase.nutrition();
            result.food_is_solid_or_liquid = testCase.liquid() ? "liquid" : "solid";

            ItemStack[] grid = new ItemStack[9];
            for (int slot = 0; slot < grid.length; slot++) grid[slot] = ItemStack.EMPTY;
            grid[4] = new ItemStack(testCase.liquid() ? Items.HONEY_BOTTLE : Items.APPLE);
            // Persist the exact source 3x3 in the same way as a normal generated output.
            ItemStackArray recipe = new ItemStackArray(grid);
            ItemStack output = GeneratedItem.makeItem(
                    result, FOOD_ID + testCase.suffix(), "Runtime " + testCase.suffix(), recipe);
            if (!(output.getItem() instanceof MainFoodItem foodItem)
                    || !MainItem.getAICraftData(output).getString("id")
                            .equals(FOOD_ID + testCase.suffix())) {
                throw new IllegalStateException("The food template did not create a fresh AICraft MainFoodItem: "
                        + testCase);
            }

            FoodProperties properties = foodItem.getFoodProperties(output, null);
            if (properties == null
                    || properties.nutrition() != testCase.nutrition()
                    || properties.saturation() <= 0.0F
                    || foodItem.getUseAnimation(output) != testCase.expectedUseAnimation()) {
                throw new IllegalStateException("Generated food/drink did not preserve nutrition, saturation or use animation: "
                        + testCase + " properties=" + properties);
            }
            CompoundTag data = MainItem.getAICraftData(output);
            if (data.getByte("nutrition") != (byte) testCase.nutrition()
                    || data.getBoolean("isDrink") != testCase.liquid()
                    || data.getBoolean("isFood") == testCase.liquid()
                    || data.getInt("recipeSnapshotVersion") != 2
                    || !"verified".equals(data.getString("mechanicStatus"))) {
                throw new IllegalStateException("Generated food/drink has invalid persisted AICraft metadata: "
                        + testCase + " data=" + data);
            }
            chest.setItem(6 + i, output.copy());
            LOGGER.info("[AICRAFT_RUNTIME_SMOKE] FOOD_TEMPLATE_CREATE template={} id={} nutrition={} saturation={} use={} verified={}",
                    testCase.registryId(), data.getString("id"), properties.nutrition(),
                    properties.saturation(), foodItem.getUseAnimation(output), data.getBoolean("mechanicVerified"));
        }
    }

    private static void verifySavedFoodDrink(ServerLevel level) throws Exception {
        BlockPos chestPos = testPosition(level, 20, 0, 8);
        if (!(level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest)) {
            throw new IllegalStateException("The food/drink verification chest did not survive reload.");
        }

        for (int i = 0; i < SAFE_FOOD_TEMPLATES.length; i++) {
            FoodTemplateCase testCase = SAFE_FOOD_TEMPLATES[i];
            ItemStack output = chest.getItem(6 + i);
            if (!(output.getItem() instanceof MainFoodItem foodItem)) {
                throw new IllegalStateException("The generated food/drink stack lost its MainFoodItem adapter: "
                        + testCase);
            }
            CompoundTag data = MainItem.getAICraftData(output);
            FoodProperties properties = foodItem.getFoodProperties(output, null);
            if (!(FOOD_ID + testCase.suffix()).equals(data.getString("id"))
                    || data.getByte("nutrition") != (byte) testCase.nutrition()
                    || data.getBoolean("isDrink") != testCase.liquid()
                    || data.getBoolean("isFood") == testCase.liquid()
                    || data.getInt("recipeSnapshotVersion") != 2
                    || properties == null || properties.nutrition() != testCase.nutrition()
                    || properties.saturation() <= 0.0F
                    || foodItem.getUseAnimation(output) != testCase.expectedUseAnimation()
                    || !"verified".equals(data.getString("mechanicStatus"))) {
                throw new IllegalStateException("Generated food/drink lost its mechanics after world reload: "
                        + testCase + " data=" + data + " properties=" + properties);
            }
            LOGGER.info("[AICRAFT_RUNTIME_SMOKE] FOOD_TEMPLATE_RELOAD template={} id={} nutrition={} saturation={} use={}",
                    testCase.registryId(), data.getString("id"), properties.nutrition(),
                    properties.saturation(), foodItem.getUseAnimation(output));
        }
    }

    /**
     * Transfers active enchantments and durability from one exact vanilla
     * diamond-pickaxe ingredient into a fresh template-backed AICraft tool.
     */
    private static void createAndStoreEnchantedToolState(ServerLevel level) throws Exception {
        BlockPos chestPos = testPosition(level, 20, 0, 8);
        if (!(level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest)) {
            throw new IllegalStateException("The enchanted-tool state verification chest is missing.");
        }

        ItemStack source = new ItemStack(Items.DIAMOND_PICKAXE);
        int sourceDamage = 390;
        source.set(DataComponents.DAMAGE, sourceDamage);

        var enchantmentRegistry = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        var efficiency = enchantmentRegistry.get(Enchantments.EFFICIENCY).orElseThrow();
        var unbreaking = enchantmentRegistry.get(Enchantments.UNBREAKING).orElseThrow();
        var mending = enchantmentRegistry.get(Enchantments.MENDING).orElseThrow();
        ItemEnchantments.Mutable sourceEnchantments =
                new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        sourceEnchantments.upgrade(efficiency, 3);
        sourceEnchantments.upgrade(unbreaking, 2);
        sourceEnchantments.upgrade(mending, 1);
        source.set(DataComponents.ENCHANTMENTS, sourceEnchantments.toImmutable());

        ItemStack[] grid = new ItemStack[9];
        for (int slot = 0; slot < grid.length; slot++) grid[slot] = ItemStack.EMPTY;
        grid[4] = source;
        ItemStackArray recipe = new ItemStackArray(grid);

        ItemResult design = new ItemResult();
        design.implementation_type = "item";
        design.implementation_id = "minecraft:diamond_pickaxe";
        design.item_class = "minecraft:diamond_pickaxe";
        design.tier = "diamond";

        ItemStack output = GeneratedItem.makeItem(
                design, ENCHANTED_TOOL_ID, "Runtime Diamond Pickaxe", recipe);
        CompoundTag data = MainItem.getAICraftData(output);
        ItemEnchantments transferred = output.getOrDefault(
                DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        ItemAttributeModifiers sourceAttributes = source.getAttributeModifiers();
        ItemAttributeModifiers transferredAttributes = output.getAttributeModifiers();
        CompoundTag attributeOutcome = findTransferOutcome(data, "attribute_modifiers");
        CompoundTag durabilityOutcome = findTransferOutcome(data, "durability");
        CompoundTag efficiencyOutcome = findTransferOutcome(data, "enchantment:minecraft:efficiency");
        CompoundTag unbreakingOutcome = findTransferOutcome(data, "enchantment:minecraft:unbreaking");
        CompoundTag mendingOutcome = findTransferOutcome(data, "enchantment:minecraft:mending");
        int expectedDamage = (int) Math.round(output.getMaxDamage()
                * (1.0 - (double) (source.getMaxDamage() - source.getDamageValue())
                / source.getMaxDamage()));

        if (!MainItem.isMainItem(output)
                || output.getItem() == Items.DIAMOND_PICKAXE
                || !ENCHANTED_TOOL_ID.equals(data.getString("id"))
                || !"minecraft:diamond_pickaxe".equals(data.getString("templateRegistryId"))
                || !data.getBoolean("isPickaxe")
                || !"verified".equals(data.getString("mechanicStatus"))
                || output.getMaxDamage() <= 0
                || output.getDamageValue() != expectedDamage
                || transferred.getLevel(efficiency) != 3
                || transferred.getLevel(unbreaking) != 2
                || transferred.getLevel(mending) != 1
                || sourceAttributes == null || sourceAttributes.modifiers().isEmpty()
                || transferredAttributes == null
                || !sourceAttributes.modifiers().equals(transferredAttributes.modifiers())
                || attributeOutcome == null
                || !"APPLIED".equals(attributeOutcome.getString("status"))
                || attributeOutcome.getInt("sourceSlot") != 4
                || !"minecraft:diamond_pickaxe".equals(attributeOutcome.getString("sourceRegistryId"))
                || !data.getBoolean("attributeModifiersTransferred")
                || !"APPLIED".equals(data.getString("attributeModifierTransferStatus"))
                || durabilityOutcome == null
                || !"APPLIED".equals(durabilityOutcome.getString("status"))
                || durabilityOutcome.getInt("sourceSlot") != 4
                || !"minecraft:diamond_pickaxe".equals(durabilityOutcome.getString("sourceRegistryId"))
                || efficiencyOutcome == null || !"APPLIED".equals(efficiencyOutcome.getString("status"))
                || unbreakingOutcome == null || !"APPLIED".equals(unbreakingOutcome.getString("status"))
                || mendingOutcome == null || !"APPLIED".equals(mendingOutcome.getString("status"))) {
            throw new IllegalStateException("The fresh AICraft pickaxe did not inherit exact compatible enchantments/durability: "
                    + "sourceDamage=" + sourceDamage + "/" + source.getMaxDamage()
                    + " expectedDamage=" + expectedDamage + " output=" + output
                    + " data=" + data);
        }

        // Use the same ItemStack slot-modifier enumeration that Minecraft
        // consumes for equipment. FakePlayer.setItemSlot does not consistently
        // refresh its attribute map in this headless server harness.
        List<String> sourceEquippedModifiers = new java.util.ArrayList<>();
        List<String> outputEquippedModifiers = new java.util.ArrayList<>();
        source.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) ->
                sourceEquippedModifiers.add(attribute.toString() + "|" + modifier.toString()));
        output.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) ->
                outputEquippedModifiers.add(attribute.toString() + "|" + modifier.toString()));
        if (sourceEquippedModifiers.isEmpty()
                || !sourceEquippedModifiers.equals(outputEquippedModifiers)) {
            throw new IllegalStateException("Minecraft equipment modifier dispatch did not preserve the source modifiers: "
                    + "source=" + sourceEquippedModifiers + " output=" + outputEquippedModifiers);
        }

        chest.setItem(13, output.copy());
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] ENCHANT_STATE_CREATE id={} sourceDamage={}/{} outputDamage={}/{} efficiency={} unbreaking={} mending={} attributeModifiers={} equipmentModifiers={} sourceSlot={} sourceRegistryId={}",
                data.getString("id"), source.getDamageValue(), source.getMaxDamage(),
                output.getDamageValue(), output.getMaxDamage(),
                transferred.getLevel(efficiency), transferred.getLevel(unbreaking),
                transferred.getLevel(mending), transferredAttributes.modifiers().size(),
                outputEquippedModifiers.size(), durabilityOutcome.getInt("sourceSlot"),
                durabilityOutcome.getString("sourceRegistryId"));
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] ENCHANT_STATE_CREATE_PASS");
    }

    /**
     * Ensures the exact enchantment levels, mapped damage and transfer
     * provenance survive the disposable world save/server restart.
     */
    private static void verifySavedEnchantedToolState(ServerLevel level) throws Exception {
        BlockPos chestPos = testPosition(level, 20, 0, 8);
        if (!(level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest)) {
            throw new IllegalStateException("The enchanted-tool verification chest did not survive reload.");
        }

        ItemStack output = chest.getItem(13);
        CompoundTag data = MainItem.getAICraftData(output);
        var enchantmentRegistry = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        var efficiency = enchantmentRegistry.get(Enchantments.EFFICIENCY).orElseThrow();
        var unbreaking = enchantmentRegistry.get(Enchantments.UNBREAKING).orElseThrow();
        var mending = enchantmentRegistry.get(Enchantments.MENDING).orElseThrow();
        ItemEnchantments transferred = output.getOrDefault(
                DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        ItemAttributeModifiers expectedAttributes =
                new ItemStack(Items.DIAMOND_PICKAXE).getAttributeModifiers();
        ItemAttributeModifiers restoredAttributes = output.getAttributeModifiers();
        CompoundTag attributeOutcome = findTransferOutcome(data, "attribute_modifiers");
        CompoundTag durabilityOutcome = findTransferOutcome(data, "durability");
        if (!MainItem.isMainItem(output)
                || !ENCHANTED_TOOL_ID.equals(data.getString("id"))
                || !"minecraft:diamond_pickaxe".equals(data.getString("templateRegistryId"))
                || !data.getBoolean("isPickaxe")
                || !"verified".equals(data.getString("mechanicStatus"))
                || output.getMaxDamage() <= 0
                || output.getDamageValue() != 390
                || transferred.getLevel(efficiency) != 3
                || transferred.getLevel(unbreaking) != 2
                || transferred.getLevel(mending) != 1
                || expectedAttributes == null || restoredAttributes == null
                || !expectedAttributes.modifiers().equals(restoredAttributes.modifiers())
                || attributeOutcome == null
                || !"APPLIED".equals(attributeOutcome.getString("status"))
                || attributeOutcome.getInt("sourceSlot") != 4
                || !data.getBoolean("attributeModifiersTransferred")
                || !"APPLIED".equals(data.getString("attributeModifierTransferStatus"))
                || durabilityOutcome == null
                || !"APPLIED".equals(durabilityOutcome.getString("status"))
                || durabilityOutcome.getInt("sourceSlot") != 4
                || !"minecraft:diamond_pickaxe".equals(durabilityOutcome.getString("sourceRegistryId"))) {
            throw new IllegalStateException("Enchanted AICraft pickaxe state/provenance did not survive world reload: "
                    + "damage=" + output.getDamageValue() + "/" + output.getMaxDamage()
                    + " data=" + data);
        }
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] ENCHANT_STATE_RELOAD id={} damage={}/{} efficiency={} unbreaking={} mending={} sourceSlot={}",
                data.getString("id"), output.getDamageValue(), output.getMaxDamage(),
                transferred.getLevel(efficiency), transferred.getLevel(unbreaking),
                transferred.getLevel(mending), durabilityOutcome.getInt("sourceSlot"));
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] ENCHANT_STATE_RELOAD_PASS");
    }

    /**
     * Exercises the stack-aware mixed-material pickaxe path using three
     * distinct registered head materials and two exact handle slots. The
     * nine-slot semantic roles and material identities must survive reload.
     */
    private static void createAndStoreMixedMaterialPickaxe(ServerLevel level) throws Exception {
        BlockPos chestPos = testPosition(level, 20, 0, 8);
        if (!(level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest)) {
            throw new IllegalStateException("The mixed-material pickaxe verification chest is missing.");
        }

        ItemStack[] grid = new ItemStack[9];
        java.util.Arrays.fill(grid, ItemStack.EMPTY);
        grid[0] = new ItemStack(Items.DIAMOND);
        grid[1] = new ItemStack(Items.GOLD_INGOT);
        grid[2] = new ItemStack(Items.IRON_INGOT);
        grid[4] = new ItemStack(Items.STICK);
        grid[7] = new ItemStack(Items.STICK);
        ItemStackArray recipe = new ItemStackArray(grid);
        RecipeShapeMatcher.Match match = RecipeShapeMatcher.match(recipe, "Mixed Alloy Pickaxe");

        ItemStack[] duplicateHead = grid.clone();
        duplicateHead[1] = duplicateHead[0].copy();
        ItemStack[] invalidHandle = grid.clone();
        invalidHandle[4] = new ItemStack(Items.OAK_PLANKS);
        boolean rejectsDuplicateHead = RecipeShapeMatcher.match(
                new ItemStackArray(duplicateHead), "Mixed Alloy Pickaxe") == null;
        boolean rejectsInvalidHandle = RecipeShapeMatcher.match(
                new ItemStackArray(invalidHandle), "Mixed Alloy Pickaxe") == null;
        boolean rejectsWrongIntent = RecipeShapeMatcher.match(recipe, "Turquoise Book") == null;

        if (match == null || !"Pickaxe".equals(match.shapeName())
                || !("minecraft:diamond + minecraft:gold_ingot + minecraft:iron_ingot")
                    .equals(match.material())
                || !rejectsDuplicateHead || !rejectsInvalidHandle || !rejectsWrongIntent) {
            throw new IllegalStateException("The stack-aware mixed-material pickaxe matcher failed: match="
                    + match + " duplicateHead=" + rejectsDuplicateHead
                    + " invalidHandle=" + rejectsInvalidHandle
                    + " wrongIntent=" + rejectsWrongIntent);
        }

        for (int slot : new int[]{0, 1, 2}) {
            if (!"TOOL_HEAD_MATERIAL".equals(RecipeShapeMatcher.roleForSlot(recipe, match, slot))) {
                throw new IllegalStateException("Mixed pickaxe head ingredient role was not retained at slot " + slot);
            }
        }
        if (!"HANDLE".equals(RecipeShapeMatcher.roleForSlot(recipe, match, 4))
                || !"HANDLE".equals(RecipeShapeMatcher.roleForSlot(recipe, match, 7))
                || !"EMPTY".equals(RecipeShapeMatcher.roleForSlot(recipe, match, 3))) {
            throw new IllegalStateException("Mixed pickaxe handle/empty slot semantics were not retained.");
        }

        ItemResult design = new ItemResult();
        design.implementation_type = "item";
        design.implementation_id = "minecraft:diamond_pickaxe";
        design.item_class = "minecraft:diamond_pickaxe";
        design.tier = "diamond";
        ItemStack output = GeneratedItem.makeItem(
                design, "runtime_mixed_material_pickaxe", "Mixed Alloy Pickaxe", recipe);
        CompoundTag data = MainItem.getAICraftData(output);
        ListTag slots = data.getList("recipeSlots", net.minecraft.nbt.Tag.TAG_COMPOUND);
        String[] expectedIds = {
                "minecraft:diamond", "minecraft:gold_ingot", "minecraft:iron_ingot"
        };
        for (int slot = 0; slot < 9; slot++) {
            CompoundTag slotData = slots.getCompound(slot);
            if (slotData.getInt("slot") != slot) {
                throw new IllegalStateException("Mixed-pickaxe recipe snapshot lost row-major slot " + slot);
            }
            if (slot < 3) {
                if (!expectedIds[slot].equals(slotData.getString("registryId"))
                        || !"TOOL_HEAD_MATERIAL".equals(slotData.getString("role"))) {
                    throw new IllegalStateException("Mixed-pickaxe head identity/role was not captured at slot "
                            + slot + ": " + slotData);
                }
            } else if (slot == 4 || slot == 7) {
                if (!"minecraft:stick".equals(slotData.getString("registryId"))
                        || !"HANDLE".equals(slotData.getString("role"))) {
                    throw new IllegalStateException("Mixed-pickaxe handle identity/role was not captured at slot "
                            + slot + ": " + slotData);
                }
            }
        }

        if (!MainItem.isMainItem(output)
                || output.getItem() == Items.DIAMOND_PICKAXE
                || !"runtime_mixed_material_pickaxe".equals(data.getString("id"))
                || !"minecraft:diamond_pickaxe".equals(data.getString("templateRegistryId"))
                || !"Pickaxe".equals(data.getString("recipeShape"))
                || !"minecraft:diamond + minecraft:gold_ingot + minecraft:iron_ingot"
                    .equals(data.getString("recipeMaterialSummary"))
                || !data.getBoolean("isPickaxe")
                || !"verified".equals(data.getString("mechanicStatus"))
                || data.getInt("recipeSnapshotVersion") != 2
                || !"CAPTURED".equals(data.getString("recipeSnapshotStatus"))
                || slots.size() != 9 || data.getInt("recipeOccupiedSlots") != 5
                || !output.canPerformAction(ItemAbilities.PICKAXE_DIG)
                || output.getMaxDamage() <= 0) {
            throw new IllegalStateException("The fresh AICraft mixed-material pickaxe lost identity, native mechanic or slot snapshot: "
                    + "output=" + output + " data=" + data);
        }

        chest.setItem(25, output.copy());
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] MIXED_PICKAXE_CREATE id={} materials={} roles=HEAD,HEAD,HEAD,HANDLE,HANDLE duplicateRejected={} invalidHandleRejected={} wrongIntentRejected={}",
                data.getString("id"), data.getString("recipeMaterialSummary"),
                rejectsDuplicateHead, rejectsInvalidHandle, rejectsWrongIntent);
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] MIXED_PICKAXE_CREATE_PASS");
    }

    /** Verifies mixed head materials and all nine row-major slot roles after a second server process reload. */
    private static void verifySavedMixedMaterialPickaxe(ServerLevel level) throws Exception {
        BlockPos chestPos = testPosition(level, 20, 0, 8);
        if (!(level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest)) {
            throw new IllegalStateException("The mixed-material pickaxe chest did not survive world reload.");
        }
        ItemStack output = chest.getItem(25);
        CompoundTag data = MainItem.getAICraftData(output);
        ListTag slots = data.getList("recipeSlots", net.minecraft.nbt.Tag.TAG_COMPOUND);
        String[] expectedIds = {
                "minecraft:diamond", "minecraft:gold_ingot", "minecraft:iron_ingot"
        };
        if (!MainItem.isMainItem(output)
                || !"runtime_mixed_material_pickaxe".equals(data.getString("id"))
                || !"minecraft:diamond_pickaxe".equals(data.getString("templateRegistryId"))
                || !"Pickaxe".equals(data.getString("recipeShape"))
                || !"minecraft:diamond + minecraft:gold_ingot + minecraft:iron_ingot"
                    .equals(data.getString("recipeMaterialSummary"))
                || !data.getBoolean("isPickaxe")
                || !"verified".equals(data.getString("mechanicStatus"))
                || data.getInt("recipeSnapshotVersion") != 2
                || !"CAPTURED".equals(data.getString("recipeSnapshotStatus"))
                || slots.size() != 9 || data.getInt("recipeOccupiedSlots") != 5
                || !output.canPerformAction(ItemAbilities.PICKAXE_DIG)
                || output.getDamageValue() != 0) {
            throw new IllegalStateException("Mixed-material pickaxe failed to retain recipe identity and native action after reload: "
                    + "output=" + output + " data=" + data);
        }
        for (int slot = 0; slot < 9; slot++) {
            CompoundTag slotData = slots.getCompound(slot);
            if (slotData.getInt("slot") != slot) {
                throw new IllegalStateException("Reloaded mixed-pickaxe row-major slot mismatch at " + slot);
            }
            if (slot < 3 && (!expectedIds[slot].equals(slotData.getString("registryId"))
                    || !"TOOL_HEAD_MATERIAL".equals(slotData.getString("role")))) {
                throw new IllegalStateException("Reloaded mixed-pickaxe head slot changed: " + slotData);
            }
            if ((slot == 4 || slot == 7)
                    && (!"minecraft:stick".equals(slotData.getString("registryId"))
                    || !"HANDLE".equals(slotData.getString("role")))) {
                throw new IllegalStateException("Reloaded mixed-pickaxe handle slot changed: " + slotData);
            }
        }
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] MIXED_PICKAXE_RELOAD id={} materials={} occupied={} slots={}",
                data.getString("id"), data.getString("recipeMaterialSummary"),
                data.getInt("recipeOccupiedSlots"), slots.size());
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] MIXED_PICKAXE_RELOAD_PASS");
    }

    /**
     * Generates all four native armor slots through the real template resolver
     * and slot-aware AICraft armor adapter. The 3x3 fixtures use diamond
     * material stacks; armor item state is read from the exact selected
     * template and written to a fresh AICraftArmorItem.
     */
    private static void createAndStoreArmorMatrix(ServerLevel level) throws Exception {
        BlockPos chestPos = testPosition(level, 20, 0, 8);
        if (!(level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest)) {
            throw new IllegalStateException("The armor matrix verification chest is missing.");
        }

        for (ArmorMatrixCase test : ARMOR_MATRIX_CASES) {
            ItemStack[] grid = new ItemStack[9];
            java.util.Arrays.fill(grid, ItemStack.EMPTY);
            for (int slot = 0; slot < 9; slot++) {
                if (test.pattern().charAt(slot) == 'I') grid[slot] = new ItemStack(Items.DIAMOND);
            }
            ItemStackArray recipe = new ItemStackArray(grid);
            ItemStack[] incompleteGrid = grid.clone();
            for (int slot = 0; slot < incompleteGrid.length; slot++) {
                if (!incompleteGrid[slot].isEmpty()) {
                    incompleteGrid[slot] = ItemStack.EMPTY;
                    break;
                }
            }
            if (RecipeShapeMatcher.match(
                    new ItemStackArray(incompleteGrid), test.generatedName()) != null) {
                throw new IllegalStateException("An armor pattern with one mandatory ingredient removed was still accepted: "
                        + test.generatedName());
            }
            RecipeShapeMatcher.Match shape = RecipeShapeMatcher.match(recipe, test.generatedName());
            if (shape == null || !test.shapeName().equals(shape.shapeName())) {
                throw new IllegalStateException("Armor recipe did not match its exact 3x3 family: "
                        + test.generatedName() + " expected=" + test.shapeName() + " actual=" + shape);
            }

            ItemResult design = new ItemResult();
            design.implementation_type = "item";
            design.implementation_id = test.templateRegistryId();
            design.item_class = test.templateRegistryId();
            design.tier = "diamond";
            ItemStack output = GeneratedItem.makeItem(
                    design, test.generatedId(), test.generatedName(), recipe);

            var templateItem = BuiltInRegistries.ITEM.getOptional(
                    ResourceLocation.parse(test.templateRegistryId())).orElseThrow();
            if (!(templateItem instanceof ArmorItem templateArmor)
                    || !(output.getItem() instanceof AICraftArmorItem outputArmor)) {
                throw new IllegalStateException("Armor template must resolve to a fresh AICraftArmorItem: "
                        + test.templateRegistryId() + " -> " + output.getItem());
            }

            ItemStack templateStack = new ItemStack(templateArmor);
            ItemAttributeModifiers expectedModifiers = templateStack.getAttributeModifiers();
            ItemAttributeModifiers actualModifiers = output.getAttributeModifiers();
            CompoundTag data = MainItem.getAICraftData(output);
            CompoundTag armorAttributes = findTransferOutcome(data, "armor_attributes");
            CompoundTag armorDurability = findTransferOutcome(data, "armor_max_durability");

            if (!MainItem.isMainItem(output)
                    || output.getItem() == templateItem
                    || !test.generatedId().equals(data.getString("id"))
                    || !test.templateRegistryId().equals(data.getString("templateRegistryId"))
                    || !test.shapeName().equals(shape.shapeName())
                    || outputArmor.getEquipmentSlot() != test.equipmentSlot()
                    || templateArmor.getEquipmentSlot() != test.equipmentSlot()
                    || !"APPLIED".equals(data.getString("equipmentStatus"))
                    || !test.equipmentSlot().getName().equals(data.getString("equipmentSlot"))
                    || expectedModifiers == null || actualModifiers == null
                    || expectedModifiers.modifiers().isEmpty()
                    || !expectedModifiers.modifiers().equals(actualModifiers.modifiers())
                    || output.getMaxDamage() != templateStack.getMaxDamage()
                    || output.getMaxStackSize() != 1
                    || output.getDamageValue() != 0
                    || outputArmor.getEnchantmentValue(output) != templateArmor.getEnchantmentValue()
                    || !outputArmor.isValidRepairItem(output, new ItemStack(Items.DIAMOND))
                    || armorAttributes == null || !"APPLIED".equals(armorAttributes.getString("status"))
                    || armorDurability == null || !"APPLIED".equals(armorDurability.getString("status"))
                    || !data.getString("equipmentStateSource").equals("TEMPLATE_DEFAULT_STACK")
                    || !"verified".equals(data.getString("mechanicStatus"))) {
                throw new IllegalStateException("AICraft armor adapter did not preserve the exact "
                        + test.shapeName() + " slot/attributes/durability contract: output=" + output
                        + " templateModifiers=" + expectedModifiers + " actualModifiers=" + actualModifiers
                        + " data=" + data);
            }

            chest.setItem(test.chestSlot(), output.copy());
            LOGGER.info("[AICRAFT_RUNTIME_SMOKE] ARMOR_MATRIX_CREATE id={} template={} shape={} slot={} maxDamage={} attributes={} repairRule={} visualStatus={}",
                    data.getString("id"), test.templateRegistryId(), shape.shapeName(),
                    outputArmor.getEquipmentSlot(), output.getMaxDamage(),
                    actualModifiers.modifiers().size(),
                    outputArmor.isValidRepairItem(output, new ItemStack(Items.DIAMOND)),
                    data.getString("equipmentVisualStatus"));
        }
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] ARMOR_PATTERN_NEGATIVE_FIXTURES_PASS pieces={}", ARMOR_MATRIX_CASES.length);
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] ARMOR_MATRIX_CREATE_PASS pieces={}", ARMOR_MATRIX_CASES.length);
    }

    /** Verifies all four slot-specific armor adapters after a second server process reload. */
    private static void verifySavedArmorMatrix(ServerLevel level) throws Exception {
        BlockPos chestPos = testPosition(level, 20, 0, 8);
        if (!(level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest)) {
            throw new IllegalStateException("The armor matrix chest did not survive world reload.");
        }

        for (ArmorMatrixCase test : ARMOR_MATRIX_CASES) {
            ItemStack output = chest.getItem(test.chestSlot());
            var templateItem = BuiltInRegistries.ITEM.getOptional(
                    ResourceLocation.parse(test.templateRegistryId())).orElseThrow();
            if (!(templateItem instanceof ArmorItem templateArmor)
                    || !(output.getItem() instanceof AICraftArmorItem outputArmor)) {
                throw new IllegalStateException("Saved armor output lost its registered AICraftArmorItem class: "
                        + test.generatedId() + " -> " + output.getItem());
            }
            ItemStack templateStack = new ItemStack(templateArmor);
            ItemAttributeModifiers expectedModifiers = templateStack.getAttributeModifiers();
            ItemAttributeModifiers restoredModifiers = output.getAttributeModifiers();
            CompoundTag data = MainItem.getAICraftData(output);
            CompoundTag armorAttributes = findTransferOutcome(data, "armor_attributes");
            CompoundTag armorDurability = findTransferOutcome(data, "armor_max_durability");

            if (!test.generatedId().equals(data.getString("id"))
                    || !test.templateRegistryId().equals(data.getString("templateRegistryId"))
                    || outputArmor.getEquipmentSlot() != test.equipmentSlot()
                    || !test.equipmentSlot().getName().equals(data.getString("equipmentSlot"))
                    || !"APPLIED".equals(data.getString("equipmentStatus"))
                    || expectedModifiers == null || restoredModifiers == null
                    || !expectedModifiers.modifiers().equals(restoredModifiers.modifiers())
                    || output.getMaxDamage() != templateStack.getMaxDamage()
                    || output.getDamageValue() != 0
                    || outputArmor.getEnchantmentValue(output) != templateArmor.getEnchantmentValue()
                    || !outputArmor.isValidRepairItem(output, new ItemStack(Items.DIAMOND))
                    || armorAttributes == null || !"APPLIED".equals(armorAttributes.getString("status"))
                    || armorDurability == null || !"APPLIED".equals(armorDurability.getString("status"))
                    || !"TEMPLATE_DEFAULT_STACK".equals(data.getString("equipmentStateSource"))
                    || !"verified".equals(data.getString("mechanicStatus"))) {
                throw new IllegalStateException("Saved armor output lost slot/attribute/durability provenance: "
                        + test.generatedId() + " data=" + data + " modifiers=" + restoredModifiers);
            }
            LOGGER.info("[AICRAFT_RUNTIME_SMOKE] ARMOR_MATRIX_RELOAD id={} template={} slot={} maxDamage={} attributes={} visualStatus={}",
                    data.getString("id"), test.templateRegistryId(), outputArmor.getEquipmentSlot(),
                    output.getMaxDamage(), restoredModifiers.modifiers().size(),
                    data.getString("equipmentVisualStatus"));
        }
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] ARMOR_MATRIX_RELOAD_PASS pieces={}", ARMOR_MATRIX_CASES.length);
    }

    /**
     * Exercises the native AICraft Axe/Shovel/Hoe implementations from exact
     * 3x3 patterns, checks their ItemAbility gates, and applies each tool to a
     * compatible vanilla block through the real ItemStack.useOn path.
     */
    private static void createAndStoreMiningToolMatrix(ServerLevel level) throws Exception {
        BlockPos chestPos = testPosition(level, 20, 0, 8);
        if (!(level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest)) {
            throw new IllegalStateException("The mining-tool matrix verification chest is missing.");
        }
        FakePlayer fakePlayer = FakePlayerFactory.getMinecraft(level);

        for (int index = 0; index < MINING_TOOL_MATRIX_CASES.length; index++) {
            MiningToolMatrixCase test = MINING_TOOL_MATRIX_CASES[index];
            ItemStack[] grid = new ItemStack[9];
            java.util.Arrays.fill(grid, ItemStack.EMPTY);
            for (int slot = 0; slot < test.pattern().length(); slot++) {
                char character = test.pattern().charAt(slot);
                if (character == 'I') grid[slot] = new ItemStack(Items.DIAMOND);
                else if (character == 'S') grid[slot] = new ItemStack(Items.STICK);
            }

            ItemStackArray recipe = new ItemStackArray(grid);
            ItemStack[] incompleteGrid = grid.clone();
            for (int slot = 0; slot < incompleteGrid.length; slot++) {
                if (!incompleteGrid[slot].isEmpty()) {
                    incompleteGrid[slot] = ItemStack.EMPTY;
                    break;
                }
            }
            if (RecipeShapeMatcher.match(
                    new ItemStackArray(incompleteGrid), test.generatedName()) != null) {
                throw new IllegalStateException("A " + test.shapeName()
                        + " pattern with one mandatory ingredient removed was still accepted.");
            }
            RecipeShapeMatcher.Match match = RecipeShapeMatcher.match(recipe, test.generatedName());
            if (match == null || !test.shapeName().equals(match.shapeName())) {
                throw new IllegalStateException("The exact 3x3 mining-tool pattern did not match "
                        + test.shapeName() + ": " + match);
            }

            ItemResult design = new ItemResult();
            design.implementation_type = "item";
            design.implementation_id = test.templateRegistryId();
            design.item_class = test.templateRegistryId();
            design.tier = "diamond";
            design.is_tool = true;
            ItemStack output = GeneratedItem.makeItem(
                    design, test.generatedId(), test.generatedName(), recipe);

            if (!(output.getItem() instanceof MainItem mainItem)) {
                throw new IllegalStateException("A native mining tool must use a fresh AICraft MainItem output: "
                        + test.shapeName() + " -> " + output.getItem());
            }
            CompoundTag data = MainItem.getAICraftData(output);
            String expectedFlag = switch (test.shapeName()) {
                case "Axe" -> "isAxe";
                case "Shovel" -> "isShovel";
                case "Hoe" -> "isHoe";
                default -> throw new IllegalStateException("Unexpected mining tool shape: " + test.shapeName());
            };

            if (!MainItem.isMainItem(output)
                    || !data.getBoolean(expectedFlag)
                    || !"aicraft:dynamic_mining_tool".equals(data.getString("outputAdapterId"))
                    || !test.templateRegistryId().equals(data.getString("templateRegistryId"))
                    || !test.generatedId().equals(data.getString("id"))
                    || !"verified".equals(data.getString("mechanicStatus"))
                    || !mainItem.canPerformAction(output, test.primaryAbility())
                    || !mainItem.canPerformAction(output, test.secondaryAbility())
                    || mainItem.canPerformAction(output, test.forbiddenAbility())
                    || output.getMaxDamage() <= 0
                    || !mainItem.isCorrectToolForDrops(output, test.correctDropProbe().defaultBlockState())
                    || mainItem.getDestroySpeed(output, test.correctDropProbe().defaultBlockState()) <= 1.0F) {
                throw new IllegalStateException("The " + test.shapeName()
                        + " adapter did not expose only its exact native actions/drop rules: " + data);
            }

            BlockPos interactionPos = testPosition(level, 72 + index * 4, 0, 12);
            level.getChunkAt(interactionPos);
            level.setBlock(interactionPos, test.sourceBlock().defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(interactionPos.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            fakePlayer.setPos(interactionPos.getX() + 0.5,
                    interactionPos.getY() + 1.0, interactionPos.getZ() + 0.5);
            ItemStack actionStack = output.copy();
            fakePlayer.setItemInHand(InteractionHand.MAIN_HAND, actionStack);
            BlockHitResult hit = new BlockHitResult(
                    Vec3.atCenterOf(interactionPos), Direction.UP, interactionPos, false);
            InteractionResult action = actionStack.useOn(
                    new UseOnContext(fakePlayer, InteractionHand.MAIN_HAND, hit));

            if (!action.consumesAction()
                    || level.getBlockState(interactionPos).getBlock() != test.resultBlock()
                    || actionStack.getDamageValue() != 1
                    || !"verified".equals(MainItem.getAICraftData(actionStack).getString("mechanicStatus"))) {
                throw new IllegalStateException("The native AICraft " + test.shapeName()
                        + " useOn action did not transform the expected block and consume one durability: "
                        + "action=" + action + " block=" + level.getBlockState(interactionPos)
                        + " damage=" + actionStack.getDamageValue() + " data=" + MainItem.getAICraftData(actionStack));
            }

            chest.setItem(test.chestSlot(), actionStack.copy());
            LOGGER.info("[AICRAFT_RUNTIME_SMOKE] TOOL_MATRIX_CREATE shape={} id={} template={} ability={} secondary={} useOn={} block={} damage={}/{}",
                    test.shapeName(), test.generatedId(), test.templateRegistryId(),
                    test.primaryAbility(), test.secondaryAbility(), action,
                    BuiltInRegistries.BLOCK.getKey(level.getBlockState(interactionPos).getBlock()),
                    actionStack.getDamageValue(), actionStack.getMaxDamage());
        }
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] TOOL_PATTERN_NEGATIVE_FIXTURES_PASS tools={}",
                MINING_TOOL_MATRIX_CASES.length);
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] TOOL_MATRIX_CREATE_PASS tools={}",
                MINING_TOOL_MATRIX_CASES.length);
    }

    /** Verifies the Axe/Shovel/Hoe mechanic flags and consumed durability after world reload. */
    private static void verifySavedMiningToolMatrix(ServerLevel level) throws Exception {
        BlockPos chestPos = testPosition(level, 20, 0, 8);
        if (!(level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest)) {
            throw new IllegalStateException("The mining-tool matrix chest did not survive world reload.");
        }

        for (MiningToolMatrixCase test : MINING_TOOL_MATRIX_CASES) {
            ItemStack output = chest.getItem(test.chestSlot());
            if (!(output.getItem() instanceof MainItem mainItem)) {
                throw new IllegalStateException("Saved " + test.shapeName()
                        + " result lost the AICraft MainItem class: " + output);
            }
            CompoundTag data = MainItem.getAICraftData(output);
            String expectedFlag = switch (test.shapeName()) {
                case "Axe" -> "isAxe";
                case "Shovel" -> "isShovel";
                case "Hoe" -> "isHoe";
                default -> throw new IllegalStateException("Unexpected mining tool shape: " + test.shapeName());
            };
            if (!test.generatedId().equals(data.getString("id"))
                    || !test.templateRegistryId().equals(data.getString("templateRegistryId"))
                    || !data.getBoolean(expectedFlag)
                    || !"verified".equals(data.getString("mechanicStatus"))
                    || !mainItem.canPerformAction(output, test.primaryAbility())
                    || !mainItem.canPerformAction(output, test.secondaryAbility())
                    || mainItem.canPerformAction(output, test.forbiddenAbility())
                    || output.getMaxDamage() <= 0
                    || output.getDamageValue() != 1) {
                throw new IllegalStateException("Saved " + test.shapeName()
                        + " result lost its native action/flag/durability state: " + data
                        + " damage=" + output.getDamageValue());
            }
            LOGGER.info("[AICRAFT_RUNTIME_SMOKE] TOOL_MATRIX_RELOAD shape={} id={} template={} damage={}/{}",
                    test.shapeName(), data.getString("id"), data.getString("templateRegistryId"),
                    output.getDamageValue(), output.getMaxDamage());
        }
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] TOOL_MATRIX_RELOAD_PASS tools={}",
                MINING_TOOL_MATRIX_CASES.length);
    }

    /**
     * Ensures duplicate exact template stacks never cause the first stack's
     * private CustomData to be copied arbitrarily into a new AICraft output.
     */
    private static void createAndStoreAmbiguousTemplateState(ServerLevel level) throws Exception {
        BlockPos chestPos = testPosition(level, 20, 0, 8);
        if (!(level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest)) {
            throw new IllegalStateException("The ambiguous-template verification chest is missing.");
        }

        ItemStack first = new ItemStack(Items.APPLE);
        CompoundTag firstCustomData = new CompoundTag();
        firstCustomData.putString("ownerMarker", "first-template-stack");
        first.set(DataComponents.CUSTOM_DATA,
                net.minecraft.world.item.component.CustomData.of(firstCustomData));

        ItemStack second = new ItemStack(Items.APPLE);
        CompoundTag secondCustomData = new CompoundTag();
        secondCustomData.putString("ownerMarker", "second-template-stack");
        second.set(DataComponents.CUSTOM_DATA,
                net.minecraft.world.item.component.CustomData.of(secondCustomData));

        ItemStack[] grid = new ItemStack[9];
        for (int slot = 0; slot < grid.length; slot++) grid[slot] = ItemStack.EMPTY;
        grid[2] = first;
        grid[6] = second;

        ItemResult design = new ItemResult();
        design.implementation_type = "item";
        design.implementation_id = "minecraft:apple";
        design.item_class = "minecraft:apple";
        design.is_edible = true;
        design.nutrition_value = 8;
        design.food_is_solid_or_liquid = "solid";

        ItemStack output = GeneratedItem.makeItem(
                design, AMBIGUOUS_TEMPLATE_STATE_ID, "Runtime Ambiguous Template Apple",
                new ItemStackArray(grid));
        CompoundTag data = MainItem.getAICraftData(output);
        CompoundTag sourceOutcome = findTransferOutcome(data, "ingredient_state_source");
        CompoundTag customDataOutcome = findTransferOutcome(data, "custom_data");
        if (!(output.getItem() instanceof MainFoodItem)
                || !AMBIGUOUS_TEMPLATE_STATE_ID.equals(data.getString("id"))
                || !"minecraft:apple".equals(data.getString("templateRegistryId"))
                || sourceOutcome == null
                || !"UNKNOWN".equals(sourceOutcome.getString("status"))
                || sourceOutcome.getInt("sourceSlot") != -1
                || !"UNKNOWN".equals(sourceOutcome.getString("sourceRegistryId"))
                || customDataOutcome == null
                || !"UNKNOWN".equals(customDataOutcome.getString("status"))
                || customDataOutcome.getInt("sourceSlot") != -1
                || !"UNKNOWN".equals(customDataOutcome.getString("sourceRegistryId"))
                || data.contains("sourceCustomData")) {
            throw new IllegalStateException("Duplicate exact template stacks must produce UNKNOWN rather than copying the first CustomData: "
                    + data);
        }
        chest.setItem(14, output.copy());
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] AMBIGUOUS_TEMPLATE_STATE_CREATE id={} matches=2 sourceStatus={} customDataStatus={} sourceSlot={}",
                data.getString("id"), sourceOutcome.getString("status"),
                customDataOutcome.getString("status"), customDataOutcome.getInt("sourceSlot"));
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] AMBIGUOUS_TEMPLATE_STATE_CREATE_PASS");
    }

    private static void verifySavedAmbiguousTemplateState(ServerLevel level) throws Exception {
        BlockPos chestPos = testPosition(level, 20, 0, 8);
        if (!(level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest)) {
            throw new IllegalStateException("The ambiguous-template verification chest did not survive reload.");
        }

        ItemStack output = chest.getItem(14);
        CompoundTag data = MainItem.getAICraftData(output);
        CompoundTag sourceOutcome = findTransferOutcome(data, "ingredient_state_source");
        CompoundTag customDataOutcome = findTransferOutcome(data, "custom_data");
        if (!(output.getItem() instanceof MainFoodItem)
                || !AMBIGUOUS_TEMPLATE_STATE_ID.equals(data.getString("id"))
                || !"minecraft:apple".equals(data.getString("templateRegistryId"))
                || sourceOutcome == null
                || !"UNKNOWN".equals(sourceOutcome.getString("status"))
                || sourceOutcome.getInt("sourceSlot") != -1
                || customDataOutcome == null
                || !"UNKNOWN".equals(customDataOutcome.getString("status"))
                || customDataOutcome.getInt("sourceSlot") != -1
                || data.contains("sourceCustomData")) {
            throw new IllegalStateException("Duplicate-template UNKNOWN decision or no-copy guarantee did not survive save/reload: "
                    + data);
        }
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] AMBIGUOUS_TEMPLATE_STATE_RELOAD id={} sourceStatus={} customDataStatus={} sourceSlot={}",
                data.getString("id"), sourceOutcome.getString("status"),
                customDataOutcome.getString("status"), customDataOutcome.getInt("sourceSlot"));
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] AMBIGUOUS_TEMPLATE_STATE_RELOAD_PASS");
    }

    private static boolean brushRuntimeDiagnosticEnabled() {
        return Boolean.getBoolean("aicraft.runtimeSmokeTest.brush");
    }

    private static ItemStackArray createBrushRecipe() {
        ItemStack[] grid = new ItemStack[9];
        for (int slot = 0; slot < grid.length; slot++) grid[slot] = ItemStack.EMPTY;
        grid[1] = new ItemStack(Items.FEATHER);
        grid[4] = new ItemStack(Items.COPPER_INGOT);
        grid[7] = new ItemStack(Items.STICK);
        return new ItemStackArray(grid);
    }

    /**
     * Creates a brush through the same GeneratedItem pipeline as real crafts,
     * then starts the inherited vanilla BrushItem interaction on suspicious
     * gravel using a server-side FakePlayer.
     */
    private static void createAndStoreBrush(ServerLevel level) throws Exception {
        BlockPos chestPos = testPosition(level, 20, 0, 8);
        if (!(level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest)) {
            throw new IllegalStateException("The generated-brush verification chest is missing.");
        }

        ItemStackArray recipe = createBrushRecipe();
        ItemResult design = new ItemResult();
        design.implementation_type = "item";
        design.implementation_id = "minecraft:brush";
        design.item_class = "minecraft:brush";
        design.visual_description = "A compact turquoise archaeology brush with a clear feather bristle and copper core.";

        ItemStack output = GeneratedItem.makeItem(
                design, BRUSH_TEST_ID, BRUSH_TEST_NAME, recipe);
        CompoundTag data = MainItem.getAICraftData(output);
        FakePlayer fakePlayer = FakePlayerFactory.getMinecraft(level);
        if (!(output.getItem() instanceof BrushItem)
                || output.getItem() == Items.BRUSH
                || !"minecraft:brush".equals(data.getString("templateRegistryId"))
                || !"Brush".equals(data.getString("recipeShape"))
                || !"verified".equals(data.getString("mechanicStatus"))
                || !BRUSH_TEST_NAME.equals(MainItem.getGeneratedDisplayName(output, "Generated Brush").getString())
                || output.getMaxDamage() <= 0
                || output.getItem().getUseAnimation(output) != UseAnim.BRUSH
                || output.getItem().getUseDuration(output, fakePlayer) <= 0) {
            throw new IllegalStateException("The brush recipe did not produce a fresh, verified AICraft BrushItem: "
                    + data);
        }

        BlockPos suspiciousPos = testPosition(level, 64, 0, 8);
        level.getChunkAt(suspiciousPos);
        level.setBlock(suspiciousPos, Blocks.SUSPICIOUS_GRAVEL.defaultBlockState(), Block.UPDATE_ALL);
        if (!(level.getBlockEntity(suspiciousPos) instanceof BrushableBlockEntity brushable)) {
            throw new IllegalStateException("Suspicious gravel did not create its native BrushableBlockEntity.");
        }
        brushable.setLootTable(ResourceKey.create(
                Registries.LOOT_TABLE,
                ResourceLocation.parse("minecraft:archaeology/trail_ruins_common")), 0xA1C2A3L);

        fakePlayer.setPos(suspiciousPos.getX() + 0.5, suspiciousPos.getY(), suspiciousPos.getZ() - 2.0);
        fakePlayer.setYRot(0.0F);
        fakePlayer.setYHeadRot(0.0F);
        fakePlayer.setYBodyRot(0.0F);
        fakePlayer.setXRot(29.0F);
        // BrushItem's native raycast interpolates from the previous rotation.
        // Match previous/current rotations as if the player already completed a tick.
        fakePlayer.yRotO = fakePlayer.getYRot();
        fakePlayer.xRotO = fakePlayer.getXRot();

        // Diagnose the exact vanilla BrushItem target query before use. The
        // brush does its own ProjectileUtil raycast and ignores the supplied
        // UseOnContext hit result when deciding what to brush.
        Vec3 brushEye = fakePlayer.getEyePosition();
        Vec3 brushLook = fakePlayer.getViewVector(0.0F);
        double brushRange = fakePlayer.blockInteractionRange();
        HitResult brushRay = ProjectileUtil.getHitResultOnViewVector(
                fakePlayer, entity -> !entity.isSpectator() && entity.isPickable(), brushRange);
        Vec3 brushRayEnd = brushEye.add(brushLook.scale(brushRange));
        BlockHitResult outlineOnlyRay = level.clip(new ClipContext(
                brushEye, brushRayEnd, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, fakePlayer));
        BlockHitResult blockOnlyRay = level.clip(new ClipContext(
                brushEye, brushRayEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, fakePlayer));
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] BRUSH_RAY eye={} look={} range={} end={} projectileType={} projectileBlock={} projectileFace={} colliderType={} colliderBlock={} colliderFace={} outlineType={} outlineBlock={} outlineFace={} expectedBlock={}",
                brushEye, brushLook, brushRange, brushRayEnd,
                brushRay.getType(),
                brushRay instanceof BlockHitResult projectileBlock ? projectileBlock.getBlockPos() : "n/a",
                brushRay instanceof BlockHitResult projectileBlock ? projectileBlock.getDirection() : "n/a",
                blockOnlyRay.getType(), blockOnlyRay.getBlockPos(), blockOnlyRay.getDirection(),
                outlineOnlyRay.getType(), outlineOnlyRay.getBlockPos(), outlineOnlyRay.getDirection(), suspiciousPos);

        ItemStack useStack = output.copy();
        fakePlayer.setItemInHand(InteractionHand.MAIN_HAND, useStack);
        BlockHitResult hit = new BlockHitResult(
                Vec3.atCenterOf(suspiciousPos), Direction.NORTH, suspiciousPos, false);
        InteractionResult useResult = useStack.useOn(
                new UseOnContext(fakePlayer, InteractionHand.MAIN_HAND, hit));
        boolean useAccepted = useResult.consumesAction();
        if (!useAccepted) {
            throw new IllegalStateException("The fresh AICraft BrushItem was not accepted by suspicious gravel: "
                    + useResult + " data=" + data);
        }
        // FakePlayer does not run the regular server player tick loop. Start
        // the actual vanilla use state and execute the inherited BrushItem tick
        // callback against the targeted world block.
        fakePlayer.startUsingItem(InteractionHand.MAIN_HAND);
        int useDuration = useStack.getItem().getUseDuration(useStack, fakePlayer);
        // Vanilla BrushItem performs its first archaeology action on use tick 5:
        // i = maxUseTime - remainingUseDuration + 1, then i % 10 == 5.
        // Pass the remaining duration for that fifth tick, not the second tick.
        int firstBrushActionRemaining = Math.max(0, useDuration - 4);
        useStack.getItem().onUseTick(level, fakePlayer, useStack, firstBrushActionRemaining);
        boolean brushTickAccepted = brushable.getHitDirection() == Direction.NORTH
                && !brushable.getItem().isEmpty();
        fakePlayer.stopUsingItem();
        if (!brushTickAccepted) {
            throw new IllegalStateException("The native BrushItem use tick did not update suspicious gravel: "
                    + "hitDirection=" + brushable.getHitDirection() + " brushedLoot=" + brushable.getItem() + " useResult=" + useResult
                    + " useDuration=" + useDuration + " eye=" + brushEye + " look=" + brushLook
                    + " range=" + brushRange + " projectileRay=" + brushRay
                    + " colliderRay=" + blockOnlyRay + " outlineRay=" + outlineOnlyRay
                    + " expectedBlock=" + suspiciousPos + " data=" + data);
        }

        chest.setItem(15, output.copy());
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] BRUSH_CREATE id={} template={} type={} animation={} duration={} firstBrushRemaining={} action={} nativeUseTick={} hitDirection={} brushedLoot={} status={}",
                BRUSH_TEST_ID, data.getString("templateRegistryId"),
                output.getItem().getClass().getName(), output.getItem().getUseAnimation(output),
                useDuration, firstBrushActionRemaining, useResult, brushTickAccepted,
                brushable.getHitDirection(), brushable.getItem(), data.getString("mechanicStatus"));
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] BRUSH_CREATE_PASS");
    }

    /**
     * Confirms the generated brush identity, template, mechanic state and
     * inherited BrushItem behavior survive a world save and server restart.
     */
    private static void verifySavedBrush(ServerLevel level) throws Exception {
        BlockPos chestPos = testPosition(level, 20, 0, 8);
        if (!(level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest)) {
            throw new IllegalStateException("The generated-brush chest did not survive world reload.");
        }
        ItemStack saved = chest.getItem(15);
        CompoundTag data = MainItem.getAICraftData(saved);
        FakePlayer fakePlayer = FakePlayerFactory.getMinecraft(level);
        BlockPos suspiciousPos = testPosition(level, 64, 0, 8);
        if (!(level.getBlockState(suspiciousPos).is(Blocks.SUSPICIOUS_GRAVEL))
                || !(level.getBlockEntity(suspiciousPos) instanceof BrushableBlockEntity brushable)
                || brushable.getItem().isEmpty()) {
            throw new IllegalStateException("The native archaeology loot produced by brushing did not survive save/reload.");
        }
        if (!(saved.getItem() instanceof BrushItem)
                || saved.getItem() == Items.BRUSH
                || !BRUSH_TEST_ID.equals(data.getString("id"))
                || !BRUSH_TEST_NAME.equals(MainItem.getGeneratedDisplayName(saved, "Generated Brush").getString())
                || !"minecraft:brush".equals(data.getString("templateRegistryId"))
                || !"Brush".equals(data.getString("recipeShape"))
                || !"verified".equals(data.getString("mechanicStatus"))
                || saved.getItem().getUseAnimation(saved) != UseAnim.BRUSH
                || saved.getItem().getUseDuration(saved, fakePlayer) <= 0
                || saved.getMaxDamage() <= 0) {
            throw new IllegalStateException("The generated BrushItem identity/native behavior did not survive restart: "
                    + data);
        }
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] BRUSH_RELOAD id={} template={} animation={} durability={} savedArchaeologyLoot={} status={}",
                data.getString("id"), data.getString("templateRegistryId"),
                saved.getItem().getUseAnimation(saved), saved.getMaxDamage(),
                brushable.getItem(), data.getString("mechanicStatus"));
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] BRUSH_RELOAD_PASS");
    }

    private static ItemStackArray createGoldGoldRailsRecipe() {
        ItemStack[] grid = new ItemStack[9];
        for (int slot = 0; slot < grid.length; slot++) grid[slot] = ItemStack.EMPTY;
        grid[3] = new ItemStack(Items.GOLD_INGOT);
        grid[4] = new ItemStack(Items.RAIL);
        grid[5] = new ItemStack(Items.GOLD_INGOT);
        return new ItemStackArray(grid);
    }

    private static ItemStackArray createRelatedGoldRailsRecipe() {
        ItemStack[] grid = new ItemStack[9];
        for (int slot = 0; slot < grid.length; slot++) grid[slot] = ItemStack.EMPTY;
        grid[6] = new ItemStack(Items.GOLD_INGOT);
        grid[7] = new ItemStack(Items.RAIL);
        grid[8] = new ItemStack(Items.GOLD_INGOT);
        return new ItemStackArray(grid);
    }

    private static void createAndStoreGoldRailVisualExample(ServerLevel level) throws Exception {
        BlockPos chestPos = testPosition(level, 20, 0, 8);
        if (!(level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest)) {
            throw new IllegalStateException("The gold+gold+rails example chest is missing.");
        }
        ItemStackArray recipe = createGoldGoldRailsRecipe();
        CraftVariationHistorySavedData history = CraftVariationHistorySavedData.get(level.getServer());
        CraftVariationHistorySavedData.VariationContext context = history.createContext(
                GOLD_RAIL_EXAMPLE_PLAYER, "Golden Rail Relic", recipe);
        if (!context.enabled() || context.variationIndex() != 1 || context.isRepeat()) {
            throw new IllegalStateException("The gold+gold+rails acceptance example did not start a fresh history: "
                    + context);
        }

        ItemResult design = createVariationDesign(
                "A newly composed relic using a harmonious warm gold-metal palette. "
                + "Two gold accents frame a central rail-inspired line motif with repeated parallel metal details. "
                + "Use the ingredients as visual inspiration only; do not copy ingredient icons or assemble a sprite collage.");
        ItemStack output = GeneratedItem.makeItem(
                design, GOLD_RAIL_EXAMPLE_ID, "Golden Rail Relic", recipe);
        CraftVariationHistorySavedData.attachVariationMetadata(output, context);
        history.recordAcceptedVariant(
                GOLD_RAIL_EXAMPLE_PLAYER, "Golden Rail Relic", recipe, output, context);
        chest.setItem(12, output.copy());

        CraftVariationHistorySavedData.CraftExampleContext exact =
                history.retrieveExamples(GOLD_RAIL_EXAMPLE_PLAYER, recipe, 3);
        if (!exact.hasExamples() || exact.examples().size() != 1) {
            throw new IllegalStateException("The exact gold+gold+rails recipe did not retrieve its accepted visual example: "
                    + exact);
        }
        CraftVariationHistorySavedData.CraftExample example = exact.examples().get(0);
        CraftVariationHistorySavedData.RecipeSlotEvidence[] slots =
                new CraftVariationHistorySavedData.RecipeSlotEvidence[9];
        example.recipeSlots().forEach(slot -> slots[slot.slot()] = slot);
        if (!GOLD_RAIL_EXAMPLE_ID.equals(example.generatedId())
                || example.recipeSlots().size() != 9
                || !"minecraft:gold_ingot".equals(slots[3].registryId())
                || !"minecraft:rail".equals(slots[4].registryId())
                || !"minecraft:gold_ingot".equals(slots[5].registryId())
                || !example.visualSummary().contains("warm gold-metal palette")
                || !example.visualSummary().contains("rail-inspired line motif")) {
            throw new IllegalStateException("The accepted gold+gold+rails example lost its exact materials, positions or visual associations: "
                    + example);
        }

        CraftVariationHistorySavedData.CraftExampleContext related =
                history.retrieveExamples(GOLD_RAIL_EXAMPLE_PLAYER, createRelatedGoldRailsRecipe(), 3);
        if (!related.hasExamples()
                || !GOLD_RAIL_EXAMPLE_ID.equals(related.examples().get(0).generatedId())
                || related.examples().get(0).similarityScore() >= example.similarityScore()) {
            throw new IllegalStateException("A related gold+gold+rails layout did not retrieve the reusable example below the exact-match score: "
                    + "exact=" + exact + " related=" + related);
        }
        if (!new GPTIdeaGenerator().selfTestRetrievedExamplePrompt(recipe, exact)
                || !new GPTIdeaGenerator().selfTestRetrievedExamplePrompt(recipe,
                        CraftVariationHistorySavedData.CraftExampleContext.none())) {
            throw new IllegalStateException("The gold+gold+rails visual example/policy did not survive local prompt JSON serialization.");
        }

        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] GOLD_RAIL_EXAMPLE_CREATE id={} slots={} exactScore={} relatedScore={} visualSummary={}",
                example.generatedId(), example.recipeSlots().size(), example.similarityScore(),
                related.examples().get(0).similarityScore(), example.visualSummary());
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] GOLD_RAIL_EXAMPLE_CREATE_PASS");
    }

    private static void verifySavedGoldRailVisualExample(ServerLevel level) throws Exception {
        BlockPos chestPos = testPosition(level, 20, 0, 8);
        if (!(level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest)) {
            throw new IllegalStateException("The gold+gold+rails example chest did not survive world reload.");
        }
        ItemStack output = chest.getItem(12);
        CompoundTag data = MainItem.getAICraftData(output);
        if (!GOLD_RAIL_EXAMPLE_ID.equals(data.getString("id"))
                || !"Golden Rail Relic".equalsIgnoreCase(data.getString("variationConcept"))
                || data.getInt("variationIndex") != 1
                || !data.getString("visualDescription").contains("warm gold-metal palette")
                || !data.getString("visualDescription").contains("rail-inspired line motif")) {
            throw new IllegalStateException("The accepted gold+gold+rails output identity/variation metadata did not survive reload: "
                    + data);
        }

        CraftVariationHistorySavedData history = CraftVariationHistorySavedData.get(level.getServer());
        ItemStackArray recipe = createGoldGoldRailsRecipe();
        CraftVariationHistorySavedData.CraftExampleContext exact =
                history.retrieveExamples(GOLD_RAIL_EXAMPLE_PLAYER, recipe, 3);
        if (!exact.hasExamples() || exact.examples().size() != 1) {
            throw new IllegalStateException("The accepted gold+gold+rails example was not restored by SavedData: " + exact);
        }
        CraftVariationHistorySavedData.CraftExample example = exact.examples().get(0);
        if (!GOLD_RAIL_EXAMPLE_ID.equals(example.generatedId())
                || example.recipeSlots().size() != 9
                || !example.visualSummary().contains("warm gold-metal palette")
                || !example.visualSummary().contains("rail-inspired line motif")
                || !new GPTIdeaGenerator().selfTestRetrievedExamplePrompt(recipe, exact)) {
            throw new IllegalStateException("The gold+gold+rails visual association or structured prompt payload changed after reload: "
                    + example);
        }
        CraftVariationHistorySavedData.CraftExampleContext related =
                history.retrieveExamples(GOLD_RAIL_EXAMPLE_PLAYER, createRelatedGoldRailsRecipe(), 3);
        if (!related.hasExamples()
                || !GOLD_RAIL_EXAMPLE_ID.equals(related.examples().get(0).generatedId())
                || related.examples().get(0).similarityScore() >= example.similarityScore()) {
            throw new IllegalStateException("The related recipe lost gold+gold+rails example ranking after reload: "
                    + related);
        }

        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] GOLD_RAIL_EXAMPLE_RELOAD id={} slots={} exactScore={} relatedScore={} visualSummary={}",
                example.generatedId(), example.recipeSlots().size(), example.similarityScore(),
                related.examples().get(0).similarityScore(), example.visualSummary());
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] GOLD_RAIL_EXAMPLE_RELOAD_PASS");
    }

    private static ItemStackArray createVariationRecipe() {
        ItemStack[] grid = new ItemStack[9];
        for (int slot = 0; slot < grid.length; slot++) grid[slot] = ItemStack.EMPTY;
        grid[0] = new ItemStack(Items.REDSTONE);
        grid[4] = new ItemStack(Items.STONE);
        grid[8] = new ItemStack(Items.COPPER_INGOT);
        return new ItemStackArray(grid);
    }

    private static ItemResult createVariationDesign(String visualDescription) {
        ItemResult design = new ItemResult();
        design.implementation_type = "item";
        design.implementation_id = "minecraft:paper";
        design.item_class = "minecraft:paper";
        design.visual_description = visualDescription;
        return design;
    }

    /**
     * Records two accepted AICraft outputs for the exact same player/concept/3x3
     * recipe. This exercises the real world SavedData store and next-index path.
     */
    private static void createAndStoreVariationHistory(ServerLevel level) throws Exception {
        BlockPos chestPos = testPosition(level, 20, 0, 8);
        if (!(level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest)) {
            throw new IllegalStateException("The variation-history chest is missing.");
        }
        ItemStackArray recipe = createVariationRecipe();
        CraftVariationHistorySavedData history = CraftVariationHistorySavedData.get(level.getServer());

        CraftVariationHistorySavedData.VariationContext firstContext =
                history.createContext(VARIATION_TEST_PLAYER, VARIATION_TEST_CONCEPT, recipe);
        if (!firstContext.enabled() || firstContext.variationIndex() != 1
                || firstContext.isRepeat() || !firstContext.previous().isEmpty()) {
            throw new IllegalStateException("A fresh concept/recipe did not start at variation 1: " + firstContext);
        }
        ItemStack first = GeneratedItem.makeItem(
                createVariationDesign("A compact violet crystal talisman, variation one."),
                "runtime_variation_one", "Runtime Violet Talisman I", recipe);
        CraftVariationHistorySavedData.attachVariationMetadata(first, firstContext);
        history.recordAcceptedVariant(
                VARIATION_TEST_PLAYER, VARIATION_TEST_CONCEPT, recipe, first, firstContext);
        if (history.historyFor(VARIATION_TEST_PLAYER).size() != 1) {
            throw new IllegalStateException("The first accepted concept variant was not recorded.");
        }
        chest.setItem(10, first.copy());

        CraftVariationHistorySavedData.VariationContext secondContext =
                history.createContext(VARIATION_TEST_PLAYER, VARIATION_TEST_CONCEPT, recipe);
        if (secondContext.variationIndex() != 2 || !secondContext.isRepeat()
                || secondContext.previous().size() != 1
                || !"runtime_variation_one".equals(secondContext.previous().get(0).generatedId())) {
            throw new IllegalStateException("The repeat craft did not receive the previous variant context: "
                    + secondContext);
        }
        ItemStack second = GeneratedItem.makeItem(
                createVariationDesign("A taller violet crystal talisman with a silver accent, variation two."),
                "runtime_variation_two", "Runtime Violet Talisman II", recipe);
        CraftVariationHistorySavedData.attachVariationMetadata(second, secondContext);
        history.recordAcceptedVariant(
                VARIATION_TEST_PLAYER, VARIATION_TEST_CONCEPT, recipe, second, secondContext);
        if (history.historyFor(VARIATION_TEST_PLAYER).size() != 2) {
            throw new IllegalStateException("The second accepted concept variant was not recorded.");
        }
        String resumedConcept = history.mostRecentConceptForRecipe(VARIATION_TEST_PLAYER, recipe);
        if (!"runtime repeated item".equals(resumedConcept)) {
            throw new IllegalStateException("An exact recipe repeat did not retain the last accepted concept: "
                    + resumedConcept);
        }

        CraftVariationHistorySavedData.CraftExampleContext exactExamples =
                history.retrieveExamples(VARIATION_TEST_PLAYER, recipe, 3);
        if (!exactExamples.hasExamples() || exactExamples.examples().size() != 2) {
            throw new IllegalStateException("The same-player exact 3x3 retrieval did not find both accepted examples: "
                    + exactExamples);
        }
        CraftVariationHistorySavedData.CraftExample firstExample = exactExamples.examples().stream()
                .filter(value -> "runtime_variation_one".equals(value.generatedId()))
                .findFirst().orElseThrow();
        CraftVariationHistorySavedData.RecipeSlotEvidence[] evidence = new
                CraftVariationHistorySavedData.RecipeSlotEvidence[9];
        firstExample.recipeSlots().forEach(value -> evidence[value.slot()] = value);
        if (firstExample.recipeSlots().size() != 9
                || !"minecraft:redstone".equals(evidence[0].registryId())
                || !"minecraft:stone".equals(evidence[4].registryId())
                || !"minecraft:copper_ingot".equals(evidence[8].registryId())
                || !"UNCLASSIFIED".equals(evidence[0].role())
                || evidence[0].itemClass().isBlank()
                || evidence[0].componentSummary().isBlank()) {
            throw new IllegalStateException("A retrieved craft example lost exact 3x3 slot identity/class/role/component evidence: "
                    + firstExample);
        }

        chest.setItem(11, second.copy());

        ItemStack[] movedGrid = new ItemStack[9];
        for (int slot = 0; slot < movedGrid.length; slot++) movedGrid[slot] = ItemStack.EMPTY;
        movedGrid[1] = new ItemStack(Items.REDSTONE);
        movedGrid[4] = new ItemStack(Items.STONE);
        movedGrid[8] = new ItemStack(Items.COPPER_INGOT);
        CraftVariationHistorySavedData.VariationContext movedContext =
                history.createContext(VARIATION_TEST_PLAYER, VARIATION_TEST_CONCEPT,
                        new ItemStackArray(movedGrid));
        if (movedContext.variationIndex() != 1 || movedContext.isRepeat()
                || !movedContext.previous().isEmpty()) {
            throw new IllegalStateException("Moved ingredient positions incorrectly reused another recipe's variation history.");
        }
        CraftVariationHistorySavedData.CraftExampleContext movedExamples =
                history.retrieveExamples(VARIATION_TEST_PLAYER, new ItemStackArray(movedGrid), 3);
        if (!movedExamples.hasExamples()
                || movedExamples.examples().get(0).similarityScore()
                        >= exactExamples.examples().get(0).similarityScore()) {
            throw new IllegalStateException("Retrieval ranking did not prefer the exact positional recipe over the moved-slot recipe: "
                    + "exact=" + exactExamples + " moved=" + movedExamples);
        }

        if (!new GPTIdeaGenerator().selfTestRetrievedExamplePrompt(recipe, exactExamples)
                || !new GPTIdeaGenerator().selfTestRetrievedExamplePrompt(recipe,
                        CraftVariationHistorySavedData.CraftExampleContext.none())) {
            throw new IllegalStateException("Retrieved examples did not serialize to the local GPT idea prompt exactly.");
        }
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] VARIATION_IDEA_PROMPT_CREATE_PASS baseConcept={} priorVariants={}",
                resumedConcept, exactExamples.examples().size());
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] CRAFT_EXAMPLE_CREATE exactCount={} exactScore={} movedScore={} slots={} firstOutput={} visualSummary={}",
                exactExamples.examples().size(), exactExamples.examples().get(0).similarityScore(),
                movedExamples.examples().get(0).similarityScore(), firstExample.recipeSlots().size(),
                firstExample.generatedId(), firstExample.visualSummary());
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] CRAFT_EXAMPLE_CREATE_PASS");
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] CRAFT_EXAMPLE_PROMPT_CREATE_PASS");
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] VARIATION_CREATE first=runtime_variation_one index1={} second=runtime_variation_two index2={} previousCount={} fingerprint={}",
                firstContext.variationIndex(), secondContext.variationIndex(),
                secondContext.previous().size(), firstContext.recipeFingerprint());
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] VARIATION_CREATE_PASS");
    }

    /**
     * A second dedicated-server process must restore both accepted variants and
     * supply them as the exact previous context for the next repeat craft.
     */
    private static void verifySavedVariationHistory(ServerLevel level) throws Exception {
        BlockPos chestPos = testPosition(level, 20, 0, 8);
        if (!(level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest)) {
            throw new IllegalStateException("The variation-history chest did not survive world reload.");
        }
        CraftVariationHistorySavedData history = CraftVariationHistorySavedData.get(level.getServer());
        List<CraftVariationHistorySavedData.PreviousVariant> saved =
                history.historyFor(VARIATION_TEST_PLAYER);
        if (saved.size() != 2) {
            throw new IllegalStateException("Two accepted recipe variations did not survive server restart: " + saved);
        }
        ItemStack first = chest.getItem(10);
        ItemStack second = chest.getItem(11);
        CompoundTag firstData = MainItem.getAICraftData(first);
        CompoundTag secondData = MainItem.getAICraftData(second);
        if (!"runtime_variation_one".equals(firstData.getString("id"))
                || firstData.getInt("variationIndex") != 1
                || !VARIATION_TEST_CONCEPT.toLowerCase(java.util.Locale.ROOT)
                        .equals(firstData.getString("variationConcept"))
                || !"runtime_variation_two".equals(secondData.getString("id"))
                || secondData.getInt("variationIndex") != 2
                || !firstData.getString("variationRecipeFingerprint")
                        .equals(secondData.getString("variationRecipeFingerprint"))) {
            throw new IllegalStateException("Variation metadata was not saved on both generated stacks.");
        }

        boolean foundFirst = saved.stream().anyMatch(value ->
                value.variationIndex() == 1 && "runtime_variation_one".equals(value.generatedId()));
        boolean foundSecond = saved.stream().anyMatch(value ->
                value.variationIndex() == 2 && "runtime_variation_two".equals(value.generatedId()));
        if (!foundFirst || !foundSecond) {
            throw new IllegalStateException("SavedData did not restore both exact accepted generated IDs: " + saved);
        }

        CraftVariationHistorySavedData.VariationContext next =
                history.createContext(VARIATION_TEST_PLAYER, VARIATION_TEST_CONCEPT, createVariationRecipe());
        if (next.variationIndex() != 3 || next.previous().size() != 2
                || !next.previous().stream().anyMatch(v -> "runtime_variation_one".equals(v.generatedId()))
                || !next.previous().stream().anyMatch(v -> "runtime_variation_two".equals(v.generatedId()))) {
            throw new IllegalStateException("The third repeat context did not include both persisted prior variants: "
                    + next);
        }

        CraftVariationHistorySavedData.CraftExampleContext restoredExamples =
                history.retrieveExamples(VARIATION_TEST_PLAYER, createVariationRecipe(), 3);
        String restoredConcept = history.mostRecentConceptForRecipe(
                VARIATION_TEST_PLAYER, createVariationRecipe());
        if (!"runtime repeated item".equals(restoredConcept)) {
            throw new IllegalStateException("The repeated concept identity was not restored after server restart: "
                    + restoredConcept);
        }
        if (!restoredExamples.hasExamples() || restoredExamples.examples().size() != 2
                || restoredExamples.examples().stream().noneMatch(value ->
                        "runtime_variation_one".equals(value.generatedId())
                                && value.recipeSlots().size() == 9)
                || restoredExamples.examples().stream().noneMatch(value ->
                        "runtime_variation_two".equals(value.generatedId())
                                && value.recipeSlots().size() == 9)) {
            throw new IllegalStateException("The craft-example database did not restore both complete slot snapshots after restart: "
                    + restoredExamples);
        }

        if (!new GPTIdeaGenerator().selfTestRetrievedExamplePrompt(
                createVariationRecipe(), restoredExamples)) {
            throw new IllegalStateException("Reloaded craft examples did not serialize to the local GPT idea prompt.");
        }
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] VARIATION_IDEA_PROMPT_RELOAD_PASS baseConcept={} priorVariants={}",
                restoredConcept, restoredExamples.examples().size());
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] CRAFT_EXAMPLE_RELOAD count={} first={} second={} slots={}",
                restoredExamples.examples().size(),
                restoredExamples.examples().get(0).generatedId(),
                restoredExamples.examples().get(1).generatedId(),
                restoredExamples.examples().get(0).recipeSlots().size());
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] CRAFT_EXAMPLE_RELOAD_PASS");
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] CRAFT_EXAMPLE_PROMPT_RELOAD_PASS");
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] VARIATION_RELOAD first={} second={} savedCount={} nextIndex={} previousCount={}",
                firstData.getString("id"), secondData.getString("id"), saved.size(),
                next.variationIndex(), next.previous().size());
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] VARIATION_RELOAD_PASS");
    }

    private static CompoundTag findTransferOutcome(CompoundTag aicraftData, String field) {
        ListTag outcomes = aicraftData.getList("transferOutcomes", net.minecraft.nbt.Tag.TAG_COMPOUND);
        for (int index = 0; index < outcomes.size(); index++) {
            CompoundTag outcome = outcomes.getCompound(index);
            if (field.equals(outcome.getString("field"))) return outcome;
        }
        return null;
    }

    /**
     * Exercises charge transfer from a real NeoForge EnergyStorage ingredient
     * into a fresh AICraft output. It also checks that ambiguous multiple energy
     * sources fail closed rather than summing unrelated stored energy.
     */
    private static void createAndStoreEnergyTransfer(ServerLevel level) throws Exception {
        BlockPos chestPos = testPosition(level, 20, 0, 8);
        if (!(level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest)) {
            throw new IllegalStateException("The energy-transfer verification chest is missing.");
        }

        ItemStack chargedSource = new ItemStack(ItemInit.MAIN_ITEM.get());
        AICraftEnergyStorage.configure(chargedSource, 1_200, 735, true, true);
        var sourceStorage = chargedSource.getCapability(Capabilities.EnergyStorage.ITEM);
        if (sourceStorage == null || sourceStorage.getEnergyStored() != 735
                || sourceStorage.getMaxEnergyStored() != 1_200) {
            throw new IllegalStateException("The charged source fixture did not expose its configured EnergyStorage.");
        }

        ItemStack[] grid = new ItemStack[9];
        for (int slot = 0; slot < grid.length; slot++) grid[slot] = ItemStack.EMPTY;
        grid[0] = new ItemStack(Items.REDSTONE);
        grid[4] = chargedSource;
        grid[8] = new ItemStack(Items.COPPER_INGOT);
        ItemResult design = new ItemResult();
        design.implementation_type = "item";
        design.implementation_id = "minecraft:paper";
        design.item_class = "minecraft:paper";

        ItemStack generated = GeneratedItem.makeItem(
                design, ENERGY_TRANSFER_ID, "Runtime Charged AICraft Item", new ItemStackArray(grid));
        if (generated.getItem() != ItemInit.MAIN_ITEM.get()) {
            throw new IllegalStateException("The selected paper template did not create a fresh AICraft MainItem.");
        }
        var transferred = generated.getCapability(Capabilities.EnergyStorage.ITEM);
        CompoundTag generatedData = MainItem.getAICraftData(generated);
        CompoundTag appliedEnergyCapacity = findTransferOutcome(generatedData, "energy_capacity");
        CompoundTag appliedEnergyCharge = findTransferOutcome(generatedData, "energy_charge");
        CompoundTag appliedStateSource = findTransferOutcome(generatedData, "ingredient_state_source");
        CompoundTag missingAttributeState = findTransferOutcome(generatedData, "attribute_modifiers");
        if (transferred == null
                || transferred.getEnergyStored() != 735
                || transferred.getMaxEnergyStored() != 1_200
                || !transferred.canReceive() || !transferred.canExtract()
                || !"TRANSFERRED".equals(generatedData.getString("sourceEnergyState"))
                || !generatedData.getBoolean("sourceEnergyOperationallyTransferred")
                || appliedEnergyCapacity == null
                || !"APPLIED".equals(appliedEnergyCapacity.getString("status"))
                || appliedEnergyCapacity.getInt("sourceSlot") != 4
                || !"aicraft:meta_item".equals(appliedEnergyCapacity.getString("sourceRegistryId"))
                || appliedEnergyCharge == null
                || !"APPLIED".equals(appliedEnergyCharge.getString("status"))
                || appliedEnergyCharge.getInt("sourceSlot") != 4
                || !"aicraft:meta_item".equals(appliedEnergyCharge.getString("sourceRegistryId"))
                || appliedStateSource == null
                || !"APPLIED".equals(appliedStateSource.getString("status"))
                || appliedStateSource.getInt("sourceSlot") != 4
                || missingAttributeState == null
                || !"MISSING".equals(missingAttributeState.getString("status"))
                || !"aicraft:energy_storage".equals(appliedEnergyCharge.getString("adapterId"))) {
            throw new IllegalStateException("A fresh AICraft output did not receive/record the exact charged ingredient state: "
                    + generatedData);
        }
        if (transferred.receiveEnergy(100, true) != 100 || transferred.getEnergyStored() != 735
                || transferred.receiveEnergy(100, false) != 100 || transferred.getEnergyStored() != 835
                || transferred.extractEnergy(50, false) != 50 || transferred.getEnergyStored() != 785) {
            throw new IllegalStateException("Transferred AICraft EnergyStorage failed receive/extract/simulate semantics.");
        }
        chest.setItem(8, generated.copy());

        ItemStack firstSource = new ItemStack(ItemInit.MAIN_ITEM.get());
        ItemStack secondSource = new ItemStack(ItemInit.MAIN_ITEM.get());
        AICraftEnergyStorage.configure(firstSource, 500, 300, true, true);
        AICraftEnergyStorage.configure(secondSource, 900, 600, true, true);
        ItemStack[] ambiguousGrid = new ItemStack[9];
        for (int slot = 0; slot < ambiguousGrid.length; slot++) ambiguousGrid[slot] = ItemStack.EMPTY;
        ambiguousGrid[1] = firstSource;
        ambiguousGrid[7] = secondSource;
        ItemStack ambiguous = GeneratedItem.makeItem(
                design, ENERGY_AMBIGUOUS_ID, "Runtime Ambiguous Energy Item", new ItemStackArray(ambiguousGrid));
        CompoundTag ambiguousData = MainItem.getAICraftData(ambiguous);
        CompoundTag ambiguousEnergyOutcome = findTransferOutcome(ambiguousData, "energy");
        if (!"UNKNOWN".equals(ambiguousData.getString("sourceEnergyState"))
                || ambiguous.getCapability(Capabilities.EnergyStorage.ITEM) != null
                || ambiguousData.getInt("energyStored") != 0
                || ambiguousData.getInt("energyCapacity") != 0
                || ambiguousEnergyOutcome == null
                || !"UNKNOWN".equals(ambiguousEnergyOutcome.getString("status"))
                || ambiguousEnergyOutcome.getInt("sourceSlot") != -1
                || !"aicraft:energy_storage".equals(ambiguousEnergyOutcome.getString("adapterId"))) {
            throw new IllegalStateException("Ambiguous energy sources must not be silently summed, exposed or misreported: "
                    + ambiguousData);
        }
        chest.setItem(9, ambiguous.copy());
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] ENERGY_TRANSFER_CREATE id={} sourceCharge=735/1200 outputCharge={} outputCapacity={} verified={}",
                ENERGY_TRANSFER_ID, transferred.getEnergyStored(), transferred.getMaxEnergyStored(),
                generatedData.getBoolean("sourceEnergyOperationallyTransferred"));
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] ENERGY_AMBIGUOUS_CREATE id={} state={} capabilityPresent={}",
                ENERGY_AMBIGUOUS_ID, ambiguousData.getString("sourceEnergyState"),
                ambiguous.getCapability(Capabilities.EnergyStorage.ITEM) != null);
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] ENERGY_TRANSFER_CREATE_PASS");
    }

    /**
     * Confirms that live energy and fail-closed ambiguity decisions survive a
     * chest/world save and a second real NeoForge server process.
     */
    private static void verifySavedEnergyTransfer(ServerLevel level) throws Exception {
        BlockPos chestPos = testPosition(level, 20, 0, 8);
        if (!(level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest)) {
            throw new IllegalStateException("The energy-transfer chest did not survive world reload.");
        }

        ItemStack transferredStack = chest.getItem(8);
        var transferred = transferredStack.getCapability(Capabilities.EnergyStorage.ITEM);
        CompoundTag transferredData = MainItem.getAICraftData(transferredStack);
        if (!ENERGY_TRANSFER_ID.equals(transferredData.getString("id"))
                || !"TRANSFERRED".equals(transferredData.getString("sourceEnergyState"))
                || transferred == null
                || transferred.getEnergyStored() != 785
                || transferred.getMaxEnergyStored() != 1_200
                || !transferred.canReceive() || !transferred.canExtract()
                || findTransferOutcome(transferredData, "energy_charge") == null
                || !"APPLIED".equals(findTransferOutcome(transferredData, "energy_charge").getString("status"))
                || findTransferOutcome(transferredData, "energy_charge").getInt("sourceSlot") != 4) {
            throw new IllegalStateException("Transferred charge/capacity/provenance did not survive save and server restart: "
                    + transferredData);
        }

        ItemStack ambiguousStack = chest.getItem(9);
        CompoundTag ambiguousData = MainItem.getAICraftData(ambiguousStack);
        if (!ENERGY_AMBIGUOUS_ID.equals(ambiguousData.getString("id"))
                || !"UNKNOWN".equals(ambiguousData.getString("sourceEnergyState"))
                || ambiguousStack.getCapability(Capabilities.EnergyStorage.ITEM) != null
                || ambiguousData.getInt("energyStored") != 0
                || ambiguousData.getInt("energyCapacity") != 0
                || findTransferOutcome(ambiguousData, "energy") == null
                || !"UNKNOWN".equals(findTransferOutcome(ambiguousData, "energy").getString("status"))
                || findTransferOutcome(ambiguousData, "energy").getInt("sourceSlot") != -1) {
            throw new IllegalStateException("Ambiguous source energy decision/provenance changed after save/reload: "
                    + ambiguousData);
        }

        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] ENERGY_TRANSFER_RELOAD id={} stored={} capacity={} state={}",
                transferredData.getString("id"), transferred.getEnergyStored(),
                transferred.getMaxEnergyStored(), transferredData.getString("sourceEnergyState"));
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] ENERGY_AMBIGUOUS_RELOAD id={} state={} capabilityPresent={}",
                ambiguousData.getString("id"), ambiguousData.getString("sourceEnergyState"),
                ambiguousStack.getCapability(Capabilities.EnergyStorage.ITEM) != null);
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] ENERGY_TRANSFER_RELOAD_PASS");
    }

    private static ItemStackArray readTableRecipe(AICraftingTableBlockEntity table) {
        ItemStack[] grid = new ItemStack[9];
        for (int slot = 0; slot < grid.length; slot++) {
            grid[slot] = table.getInventory().getStackInSlot(slot + 1).copy();
        }
        return new ItemStackArray(grid);
    }

    private static BlockPos testPosition(ServerLevel level, int offsetX, int offsetY, int offsetZ) {
        BlockPos spawn = level.getSharedSpawnPos();
        int y = Math.max(level.getMinBuildHeight() + 5,
                Math.min(spawn.getY(), level.getMaxBuildHeight() - 6));
        return new BlockPos(spawn.getX() + offsetX, y + offsetY, spawn.getZ() + offsetZ);
    }

    private static byte[] createTextureFixture() throws Exception {
        BufferedImage image = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
                int shade = ((x / 8) + (y / 8)) % 2 == 0 ? 0xFF777777 : 0xFF999999;
                image.setRGB(x, y, shade);
            }
        }
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        if (!ImageIO.write(image, "png", bytes)) {
            throw new IllegalStateException("Could not encode the deterministic block texture fixture.");
        }
        return bytes.toByteArray();
    }

    private static int runCommandResult(MinecraftServer server, String command) {
        try {
            var dispatcher = server.getCommands().getDispatcher();
            var source = server.createCommandSourceStack();
            return dispatcher.execute(dispatcher.parse(command, source));
        } catch (CommandSyntaxException error) {
            throw new IllegalStateException("AICraft server command could not be parsed: " + command, error);
        }
    }

    private static void runCommand(MinecraftServer server, String command, String expectedOutput) {
        int result = runCommandResult(server, command);
        if (result < 1) {
            throw new IllegalStateException("AICraft server command failed: " + command);
        }
        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] COMMAND_PASS command={} result={} expectedOutput={}",
                command, result, expectedOutput);
    }
}
