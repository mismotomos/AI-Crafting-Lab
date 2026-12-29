package com.watermelon0117.aicraft.common;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.logging.LogUtils;
import com.watermelon0117.aicraft.AICraftingTable;
import com.watermelon0117.aicraft.blockentities.AIBlockEntity;
import com.watermelon0117.aicraft.blockentities.AICraftingTableBlockEntity;
import com.watermelon0117.aicraft.blocks.AIPlacedBlock;
import com.watermelon0117.aicraft.blocks.AIBlockShape;
import com.watermelon0117.aicraft.gpt.BlockOutputIntent;
import com.watermelon0117.aicraft.gpt.GeneratedBlock;
import com.watermelon0117.aicraft.gpt.GeneratedItem;
import com.watermelon0117.aicraft.gpt.ItemIdeas;
import com.watermelon0117.aicraft.gpt.opanai.ItemResult;
import com.watermelon0117.aicraft.init.BlockInit;
import com.watermelon0117.aicraft.init.ItemInit;
import com.watermelon0117.aicraft.items.AIBlockItem;
import com.watermelon0117.aicraft.items.AICraftElytraItem;
import com.watermelon0117.aicraft.items.MainItem;
import com.watermelon0117.aicraft.menu.AICraftingTableMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import org.slf4j.Logger;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Opt-in primary-branch integration test. This class is inert during normal
 * gameplay and is enabled only by -Daicraft.runtimeSmokeTest=true.
 *
 * CI runs the same disposable world twice: create writes a real table result,
 * places a generated block through ItemStack.useOn and saves; verify checks the
 * table result, placed BlockEntity and texture files after a second JVM reload.
 * The generated texture is a deterministic fixture, not an external AI result.
 */
@EventBusSubscriber(modid = AICraftingTable.MODID)
public final class RuntimeSmokeTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String BLOCK_ID = "primary_runtime_smoke_stone";
    private static final String BLOCK_NAME = "Primary Runtime Smoke Stone";
    private static final String ELYTRA_ID = "primary_runtime_smoke_elytra";
    private static final String ELYTRA_NAME = "Primary Runtime Smoke Elytra";
    private static final String UTILITY_ATTRIBUTE_ID = "primary_runtime_smoke_utility_attributes";
    private static final String UTILITY_ATTRIBUTE_NAME = "Primary Runtime Smoke Utility Attributes";
    private static final String ENERGY_TRANSFER_ID = "primary_runtime_smoke_energy_transfer";
    private static final String AMBIGUOUS_ENERGY_ID = "primary_runtime_smoke_ambiguous_energy";
    private static final BlockShapeFixture[] BLOCK_SHAPE_FIXTURES = {
            new BlockShapeFixture("primary_runtime_smoke_slab", "Primary Runtime Smoke Slab",
                    AIBlockShape.SLAB, "minecraft:stone_slab", 5, 22),
            new BlockShapeFixture("primary_runtime_smoke_stairs", "Primary Runtime Smoke Stairs",
                    AIBlockShape.STAIRS, "minecraft:stone_stairs", 6, 26),
            new BlockShapeFixture("primary_runtime_smoke_fence", "Primary Runtime Smoke Fence",
                    AIBlockShape.FENCE, "minecraft:oak_fence", 7, 30),
            new BlockShapeFixture("primary_runtime_smoke_wall", "Primary Runtime Smoke Wall",
                    AIBlockShape.WALL, "minecraft:cobblestone_wall", 8, 34),
            new BlockShapeFixture("primary_runtime_smoke_plant", "Primary Runtime Smoke Plant",
                    AIBlockShape.CROSS, "minecraft:fern", 9, 38)
    };

    private record BlockShapeFixture(
            String id, String name, AIBlockShape shape,
            String templateRegistryId, int chestSlot, int offsetX) {
    }

    private RuntimeSmokeTest() {
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        if (!Boolean.getBoolean("aicraft.runtimeSmokeTest")) {
            return;
        }
        event.getServer().execute(() -> run(event.getServer()));
    }

    private static void run(MinecraftServer server) {
        String mode = System.getProperty("aicraft.runtimeSmokeTest.mode", "create")
                .trim().toLowerCase(java.util.Locale.ROOT);
        boolean passed = false;
        try {
            int auditResult = runCommandResult(server, "aicraft debug audit");
            LOGGER.info("[AICRAFT_PRIMARY_RUNTIME] BASELINE_DEBUG_AUDIT_RESULT={} (0 means the primary baseline audit has red checks; it does not skip the independent block lifecycle test)", auditResult);

            int blockSelfTest = runCommandResult(server, "aicraft debug blockselftest");
            if (blockSelfTest < 1) {
                throw new IllegalStateException("The existing AICraft block self-test failed; see its individual checks above.");
            }
            LOGGER.info("[AICRAFT_PRIMARY_RUNTIME] BLOCK_SELFTEST_PASS");
            verifyWorkbenchIdeaRouting();

            if ("create".equals(mode)) {
                create(server);
            } else if ("verify".equals(mode)) {
                verify(server);
            } else {
                throw new IllegalArgumentException("Unknown aicraft.runtimeSmokeTest.mode: " + mode);
            }
            LOGGER.info("[AICRAFT_PRIMARY_RUNTIME] {}_FEATURE_PASS", mode.toUpperCase(java.util.Locale.ROOT));

            int saveResult = runCommandResult(server, "save-all flush");
            if (saveResult < 1) {
                throw new IllegalStateException("Minecraft save-all flush returned a failure result.");
            }
            LOGGER.info("[AICRAFT_PRIMARY_RUNTIME] SAVE_PASS mode={}", mode);
            passed = true;
        } catch (Throwable error) {
            LOGGER.error("[AICRAFT_PRIMARY_RUNTIME] FAIL mode={}", mode, error);
            try {
                runCommandResult(server, "save-all flush");
            } catch (Throwable saveError) {
                LOGGER.error("[AICRAFT_PRIMARY_RUNTIME] Recovery save failed", saveError);
            }
        } finally {
            if (passed) {
                LOGGER.info("[AICRAFT_PRIMARY_RUNTIME] {}_PASS", mode.toUpperCase(java.util.Locale.ROOT));
            }
            try {
                runCommandResult(server, "stop");
            } catch (Throwable stopError) {
                LOGGER.error("[AICRAFT_PRIMARY_RUNTIME] Graceful stop request failed", stopError);
            }
        }
    }

    private static void create(MinecraftServer server) throws Exception {
        ServerLevel level = server.overworld();
        BlockPos tablePos = testPosition(level, 8, 0, 8);
        BlockPos supportPos = testPosition(level, 12, 0, 8);
        BlockPos outputPos = supportPos.above();

        level.getChunkAt(tablePos);
        level.getChunkAt(supportPos);
        level.setBlock(tablePos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(supportPos, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(outputPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(tablePos, BlockInit.AI_CRAFTING_TABLE.get().defaultBlockState(), Block.UPDATE_ALL);

        if (!(level.getBlockEntity(tablePos) instanceof AICraftingTableBlockEntity table)) {
            throw new IllegalStateException("The registered AICraft crafting-table BlockEntity was not created.");
        }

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
            throw new IllegalStateException("The AICraft table rejected the exact non-empty 3x3 ingredient grid.");
        }

        GeneratedBlock generated = BlockOutputIntent.fromProxyImage(
                BLOCK_NAME, createTextureFixture(), false, "minecraft:stone");
        ItemStack output = AIBlockInstaller.install(BLOCK_ID, BLOCK_NAME, generated);
        if (!(output.getItem() instanceof AIBlockItem aiBlockItem)
                || !(aiBlockItem.getBlock() instanceof AIPlacedBlock)) {
            throw new IllegalStateException("AIBlockInstaller did not return a fresh registered placeable AICraft BlockItem.");
        }
        if (!BLOCK_ID.equals(AIBlockItem.getGeneratedId(output)) || !MainItem.isMainItem(output)) {
            throw new IllegalStateException("The generated item identity/MainItem contract is missing.");
        }

        CompoundTag itemData = MainItem.getAICraftData(output);
        if (!"minecraft:stone".equals(itemData.getString("templateRegistryId"))
                || !"verified".equals(itemData.getString("mechanicStatus"))) {
            throw new IllegalStateException("Selected native template/mechanic evidence did not reach the fresh output: " + itemData);
        }

        if (!table.armGeneratedResult(taskId, output, recipe) || !table.isGeneratedResultReady()) {
            throw new IllegalStateException("The real AICraft table refused to arm the generated result.");
        }
        ItemStack tableOutput = table.getInventory().getStackInSlot(0);
        if (!(tableOutput.getItem() instanceof AIBlockItem)
                || !BLOCK_ID.equals(AIBlockItem.getGeneratedId(tableOutput))) {
            throw new IllegalStateException("The table output slot did not contain the exact generated AICraft BlockItem.");
        }
        LOGGER.info("[AICRAFT_PRIMARY_RUNTIME] TABLE_RESULT_CREATE_PASS task={} output={} slots={}",
                taskId, BLOCK_ID, recipe.items.length);

        FakePlayer fakePlayer = FakePlayerFactory.getMinecraft(level);
        fakePlayer.setPos(supportPos.getX() + 0.5, supportPos.getY() + 1.0, supportPos.getZ() + 0.5);
        ItemStack placementStack = output.copy();
        fakePlayer.setItemInHand(InteractionHand.MAIN_HAND, placementStack);
        BlockHitResult hit = new BlockHitResult(
                Vec3.atCenterOf(supportPos), Direction.UP, supportPos, false);
        InteractionResult placement = placementStack.useOn(
                new UseOnContext(fakePlayer, InteractionHand.MAIN_HAND, hit));
        if (!placement.consumesAction()
                || level.getBlockState(outputPos).getBlock() != aiBlockItem.getBlock()) {
            throw new IllegalStateException("Generated AIBlockItem failed its real world ItemStack.useOn placement path: " + placement);
        }

        if (!(level.getBlockEntity(outputPos) instanceof AIBlockEntity placedEntity)) {
            throw new IllegalStateException("Placed generated block has no AIBlockEntity.");
        }
        CompoundTag placedData = placedEntity.getAicraftTag();
        verifyBlockData(placedData, "placed block immediately after ItemStack.useOn");
        verifyTextureFiles(FileUtil.getBlockTextureFolder());
        LOGGER.info("[AICRAFT_PRIMARY_RUNTIME] BLOCK_ITEM_USE_ON_CREATE_PASS block={} template={} mechanicStatus={} position={}",
                BLOCK_ID, placedData.getString("templateRegistryId"),
                placedData.getString("mechanicStatus"), outputPos);

        BlockPos chestPos = testPosition(level, 16, 0, 8);
        level.setBlock(chestPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(chestPos, Blocks.CHEST.defaultBlockState(), Block.UPDATE_ALL);
        if (!(level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest)) {
            throw new IllegalStateException("The persistent generated-result chest BlockEntity was not created.");
        }
        chest.setItem(0, output.copy());
        chest.setChanged();
        ItemStack storedOutput = chest.getItem(0);
        if (!BLOCK_ID.equals(AIBlockItem.getGeneratedId(storedOutput))
                || !MainItem.isMainItem(storedOutput)) {
            throw new IllegalStateException("The generated AICraft BlockItem was not stored in the persistent chest.");
        }
        verifyBlockData(MainItem.getAICraftData(storedOutput), "chest-stored generated block immediately after creation");
        ItemStack generatedElytra = createElytraOutput();
        verifyElytraOutput(generatedElytra, level, true);
        chest.setItem(1, generatedElytra.copy());
        chest.setChanged();
        ItemStack storedElytra = chest.getItem(1);
        verifyElytraOutput(storedElytra, level, false);
        LOGGER.info("[AICRAFT_PRIMARY_RUNTIME] ELYTRA_CREATE_PASS id={} template={} damage={}/{} slot=1",
                MainItem.getID(storedElytra),
                MainItem.getAICraftData(storedElytra).getString("templateRegistryId"),
                storedElytra.getDamageValue(), storedElytra.getMaxDamage());

        ItemStack utilityAttributeOutput = createUtilityAttributeOutput();
        verifyUtilityAttributeOutput(utilityAttributeOutput);
        chest.setItem(2, utilityAttributeOutput.copy());
        chest.setChanged();
        ItemStack storedUtilityAttributes = chest.getItem(2);
        verifyUtilityAttributeOutput(storedUtilityAttributes);
        LOGGER.info("[AICRAFT_EXTENDED_OUTPUT] UTILITY_ATTRIBUTE_TRANSFER_CREATE_PASS id={} template={} slot=2 source=minecraft:stick modifier=minecraft:generic.movement_speed",
                MainItem.getID(storedUtilityAttributes),
                MainItem.getAICraftData(storedUtilityAttributes).getString("templateRegistryId"));

        ItemStack energyOutput = createEnergyTransferOutput();
        verifyEnergyTransferOutput(energyOutput, 735);
        IEnergyStorage energy = energyOutput.getCapability(Capabilities.EnergyStorage.ITEM);
        if (energy == null
                || energy.receiveEnergy(50, true) != 50 || energy.getEnergyStored() != 735
                || energy.receiveEnergy(50, false) != 50 || energy.getEnergyStored() != 785
                || energy.extractEnergy(25, true) != 25 || energy.getEnergyStored() != 785
                || energy.extractEnergy(25, false) != 25 || energy.getEnergyStored() != 760) {
            throw new IllegalStateException("The generated AICraft energy output failed simulation/receive/extract semantics.");
        }
        chest.setItem(3, energyOutput.copy());
        chest.setChanged();
        verifyEnergyTransferOutput(chest.getItem(3), 760);
        LOGGER.info("[AICRAFT_EXTENDED_OUTPUT] ENERGY_TRANSFER_CREATE_PASS id={} capacity=1200 stored=760 sourceSlot=1 source=aicraft:meta_item template=minecraft:stick",
                MainItem.getID(chest.getItem(3)));

        ItemStack ambiguousEnergy = createAmbiguousEnergyOutput();
        verifyAmbiguousEnergyOutput(ambiguousEnergy);
        chest.setItem(4, ambiguousEnergy.copy());
        chest.setChanged();
        verifyAmbiguousEnergyOutput(chest.getItem(4));
        LOGGER.info("[AICRAFT_EXTENDED_OUTPUT] AMBIGUOUS_ENERGY_UNKNOWN_CREATE_PASS id={} sources=2 outcome=UNKNOWN",
                MainItem.getID(chest.getItem(4)));

        ItemStack decorativeFirework = createDecorativeFireworkOutput();
        verifyDecorativeFireworkOutput(decorativeFirework);
        chest.setItem(17, decorativeFirework.copy());
        chest.setChanged();
        FakePlayer fireworksPlayer = FakePlayerFactory.getMinecraft(level);
        fireworksPlayer.getAbilities().instabuild = false;
        fireworksPlayer.setItemInHand(InteractionHand.MAIN_HAND, decorativeFirework.copy());
        var fireworkUse = ItemInit.MAIN_ITEM.get().use(
                level, fireworksPlayer, InteractionHand.MAIN_HAND);
        if (!fireworkUse.getResult().consumesAction()
                || !fireworksPlayer.getItemInHand(InteractionHand.MAIN_HAND).isEmpty()) {
            throw new IllegalStateException(
                    "Decorative AICraft firework did not execute its one-use non-projectile particle effect.");
        }
        LOGGER.info("[AICRAFT_PRIMARY_RUNTIME] DECORATIVE_FIREWORK_USE_PASS template=minecraft:firework_rocket projectile=false damage=false");

        testWorkbenchOutputFamilies(level, chest);
        createBlockShapeFixtures(level, chest);
        LOGGER.info("[AICRAFT_PRIMARY_RUNTIME] CONTAINER_ITEM_CREATE_PASS block={} container={} slot=0",
                BLOCK_ID, chestPos);
    }

    private static void verify(MinecraftServer server) throws Exception {
        ServerLevel level = server.overworld();
        BlockPos tablePos = testPosition(level, 8, 0, 8);
        BlockPos supportPos = testPosition(level, 12, 0, 8);
        BlockPos outputPos = supportPos.above();

        if (!(level.getBlockEntity(tablePos) instanceof AICraftingTableBlockEntity table)) {
            throw new IllegalStateException("The AICraft table BlockEntity did not survive second-process reload.");
        }
        if (!table.isGeneratedResultReady()) {
            throw new IllegalStateException("The authorized AICraft table result/3x3 input recipe did not survive reload.");
        }
        ItemStack output = table.getInventory().getStackInSlot(0);
        if (!(output.getItem() instanceof AIBlockItem)
                || !BLOCK_ID.equals(AIBlockItem.getGeneratedId(output))) {
            throw new IllegalStateException("The exact generated AICraft table result did not survive reload.");
        }
        verifyBlockData(MainItem.getAICraftData(output), "table output after reload");

        if (!(level.getBlockEntity(outputPos) instanceof AIBlockEntity placedEntity)) {
            throw new IllegalStateException("Placed AICraft BlockEntity did not survive second-process reload.");
        }
        CompoundTag placedData = placedEntity.getAicraftTag();
        verifyBlockData(placedData, "placed block after reload");
        verifyTextureFiles(FileUtil.getBlockTextureFolder());

        BlockPos chestPos = testPosition(level, 16, 0, 8);
        if (!(level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest)) {
            throw new IllegalStateException("The generated-result chest did not survive second-process reload.");
        }
        ItemStack storedOutput = chest.getItem(0);
        if (!MainItem.isMainItem(storedOutput)
                || !BLOCK_ID.equals(AIBlockItem.getGeneratedId(storedOutput))) {
            throw new IllegalStateException("The generated AICraft BlockItem did not survive inside the chest after reload.");
        }
        verifyBlockData(MainItem.getAICraftData(storedOutput), "chest-stored generated block after reload");
        ItemStack storedElytra = chest.getItem(1);
        verifyElytraOutput(storedElytra, level, false);
        if (!ELYTRA_ID.equals(MainItem.getID(storedElytra)) || storedElytra.getDamageValue() != 1) {
            throw new IllegalStateException("The generated AICraft Elytra identity/durability did not survive second-process reload.");
        }
        ItemStack storedUtilityAttributes = chest.getItem(2);
        verifyUtilityAttributeOutput(storedUtilityAttributes);
        LOGGER.info("[AICRAFT_EXTENDED_OUTPUT] UTILITY_ATTRIBUTE_TRANSFER_RELOAD_PASS id={} template={} slot=2 source=minecraft:stick modifier=minecraft:generic.movement_speed",
                MainItem.getID(storedUtilityAttributes),
                MainItem.getAICraftData(storedUtilityAttributes).getString("templateRegistryId"));
        ItemStack storedEnergy = chest.getItem(3);
        verifyEnergyTransferOutput(storedEnergy, 760);
        LOGGER.info("[AICRAFT_EXTENDED_OUTPUT] ENERGY_TRANSFER_RELOAD_PASS id={} stored=760 capacity=1200 sourceSlot=1 source=aicraft:meta_item template=minecraft:stick",
                MainItem.getID(storedEnergy));
        ItemStack storedAmbiguousEnergy = chest.getItem(4);
        verifyAmbiguousEnergyOutput(storedAmbiguousEnergy);
        verifyDecorativeFireworkOutput(chest.getItem(17));
        LOGGER.info("[AICRAFT_PRIMARY_RUNTIME] DECORATIVE_FIREWORK_RELOAD_PASS slot=17 template=minecraft:firework_rocket");
        LOGGER.info("[AICRAFT_EXTENDED_OUTPUT] AMBIGUOUS_ENERGY_UNKNOWN_RELOAD_PASS id={} sources=2 outcome=UNKNOWN",
                MainItem.getID(storedAmbiguousEnergy));
        verifyWorkbenchOutputFamilies(chest);
        verifyBlockShapeFixtures(level, chest);

        BlockFaces restoredFaces = BlockTextureStore.load(FileUtil.getBlockTextureFolder(), BLOCK_ID);
        restoredFaces.validated();
        if (restoredFaces.byteSize() <= 0) {
            throw new IllegalStateException("Persisted block texture faces were empty after reload.");
        }
        LOGGER.info("[AICRAFT_PRIMARY_RUNTIME] TABLE_RESULT_RELOAD_PASS output={} ready={}",
                BLOCK_ID, table.isGeneratedResultReady());
        LOGGER.info("[AICRAFT_PRIMARY_RUNTIME] BLOCK_ENTITY_RELOAD_PASS block={} template={} mechanicStatus={} textureBytes={}",
                BLOCK_ID, placedData.getString("templateRegistryId"),
                placedData.getString("mechanicStatus"), restoredFaces.byteSize());
        LOGGER.info("[AICRAFT_PRIMARY_RUNTIME] ELYTRA_RELOAD_PASS id={} template={} damage={}/{} slot=1",
                MainItem.getID(storedElytra),
                MainItem.getAICraftData(storedElytra).getString("templateRegistryId"),
                storedElytra.getDamageValue(), storedElytra.getMaxDamage());
        LOGGER.info("[AICRAFT_PRIMARY_RUNTIME] CONTAINER_ITEM_RELOAD_PASS block={} container={} slot=0",
                BLOCK_ID, chestPos);
    }

    /**
     * Places each non-cube native AICraft block implementation through the
     * real BlockItem.useOn path. Items and BlockEntities are also written into
     * the persistent test chest so the second server process can prove reload.
     */
    /**
     * Verifies that a user-selected output family influences the same
     * server-side implementation search used by the idea-selection flow.
     */
    private static void verifyWorkbenchIdeaRouting() {
        for (String kind : WORKBENCH_OUTPUT_FAMILIES) {
            ItemIdeas ideas = new ItemIdeas();
            ideas.id[0] = "workbench_family_" + kind;
            ideas.names[0] = switch (kind) {
                case "item" -> "Workbench Item";
                case "block" -> "Workbench Block";
                case "food" -> "Workbench Food";
                case "brush" -> "Workbench Brush";
                case "armor" -> "Workbench Helmet";
                case "tool" -> "Workbench Pickaxe";
                case "elytra" -> "Workbench Elytra";
                default -> throw new IllegalArgumentException("Unknown output-family route: " + kind);
            };
            ideas.applyOutputKindOverride(kind);
            ideas.analyzeMechanics(workbenchRecipe(kind));
            if (!ideas.hasOutputKind(kind)) {
                throw new IllegalStateException("The selected " + kind + " family was not preserved across all three ideas.");
            }
            String candidate = ideas.candidateImplementationIds[0] == null
                    ? "" : ideas.candidateImplementationIds[0];
            boolean needsExactCandidate = java.util.Set.of(
                    "food", "brush", "armor", "tool", "elytra").contains(kind);
            if (needsExactCandidate && (candidate.isBlank() || !ideas.mechanicVerified[0])) {
                throw new IllegalStateException("The " + kind
                        + " family did not resolve one verified exact template: candidate=" + candidate
                        + ", description=" + ideas.mechanicDescriptions[0]);
            }
            LOGGER.info("[AICRAFT_WORKBENCH] OUTPUT_KIND_ROUTING_PASS kind={} candidate={} mechanicRequired={} verified={}",
                    kind, candidate, ideas.mechanicRequired[0], ideas.mechanicVerified[0]);
        }
        LOGGER.info("[AICRAFT_WORKBENCH] ALL_OUTPUT_KIND_ROUTES_PASS count={}",
                WORKBENCH_OUTPUT_FAMILIES.length);

        ItemIdeas unsupported = new ItemIdeas();
        unsupported.outputKinds = new String[]{"armor", "tool", "brush"};
        ItemStack[] simpleGrid = new ItemStack[9];
        java.util.Arrays.fill(simpleGrid, ItemStack.EMPTY);
        simpleGrid[0] = new ItemStack(Items.STICK);
        unsupported.enforceRecipeSupportedOutputFamilies(new ItemStackArray(simpleGrid));
        if (!unsupported.hasOutputKind("item")) {
            throw new IllegalStateException(
                    "Automatic classification kept armor/tool/brush despite no matching 3x3 recipe shape.");
        }
        LOGGER.info("[AICRAFT_WORKBENCH] AUTO_FAMILY_REJECTION_PASS unsupported=armor,tool,brush result=item");

        ItemStack firework = createDecorativeFireworkOutput();
        verifyDecorativeFireworkOutput(firework);
        if (!GeneratedItemClassRegistry.isAllowedItemImplementation(Items.FIREWORK_ROCKET)
                || !GeneratedItemClassRegistry.templateOutputAdapterIdsFor(Items.FIREWORK_ROCKET)
                        .contains("aicraft:decorative_firework")) {
            throw new IllegalStateException(
                    "The registered firework template is not available through its trusted AICraft adapter.");
        }
        LOGGER.info("[AICRAFT_WORKBENCH] DECORATIVE_FIREWORK_TEMPLATE_PASS template=minecraft:firework_rocket adapter=aicraft:decorative_firework");
    }

    private static final String[] WORKBENCH_OUTPUT_FAMILIES = {
            "item", "block", "food", "brush", "armor", "tool", "elytra"
    };

    private record WorkbenchFamilyFixture(
            String kind, String id, String name, String templateId,
            ItemStack output, ItemStackArray recipe, int offsetX, int chestSlot) {
    }

    /**
     * Exercises the actual AICraft menu/result-slot lifecycle with a server
     * FakePlayer: the result must be authorized, mayPickup must pass, the full
     * output must be extracted, onTake must consume one ingredient per occupied
     * slot, and the same generated implementation must survive chest save/reload.
     */
    private static void testWorkbenchOutputFamilies(ServerLevel level, ChestBlockEntity chest) throws Exception {
        FakePlayer fakePlayer = FakePlayerFactory.getMinecraft(level);
        for (int index = 0; index < WORKBENCH_OUTPUT_FAMILIES.length; index++) {
            String kind = WORKBENCH_OUTPUT_FAMILIES[index];
            WorkbenchFamilyFixture fixture = createWorkbenchFamilyFixture(kind, 24 + index * 6, 10 + index);
            BlockPos tablePos = testPosition(level, fixture.offsetX(), 0, 44);
            level.getChunkAt(tablePos);
            level.setBlock(tablePos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(tablePos, BlockInit.AI_CRAFTING_TABLE.get().defaultBlockState(), Block.UPDATE_ALL);
            if (!(level.getBlockEntity(tablePos) instanceof AICraftingTableBlockEntity table)) {
                throw new IllegalStateException("Workbench family " + kind + " did not create its real BlockEntity.");
            }

            for (int slot = 0; slot < 9; slot++) {
                ItemStack ingredient = fixture.recipe().items[slot];
                table.getInventory().setStackInSlot(slot + 1,
                        ingredient == null ? ItemStack.EMPTY : ingredient.copy());
            }
            int taskId = table.beginGeneration(fixture.recipe());
            if (taskId < 0 || !table.armGeneratedResult(taskId, fixture.output(), fixture.recipe())
                    || !table.isGeneratedResultReady()) {
                throw new IllegalStateException("Workbench rejected the authorized " + kind + " output.");
            }

            fakePlayer.setPos(tablePos.getX() + 0.5, tablePos.getY() + 0.5, tablePos.getZ() + 0.5);
            AICraftingTableMenu menu = new AICraftingTableMenu(
                    200 + index, fakePlayer.getInventory(), table);
            fakePlayer.containerMenu = menu;
            var resultSlot = menu.getSlot(AICraftingTableMenu.RESULT_SLOT);
            if (!resultSlot.mayPickup(fakePlayer)) {
                throw new IllegalStateException("The real workbench result slot refused mayPickup for family " + kind
                        + "; output=" + fixture.output() + ", progress=" + table.getProgress());
            }

            ItemStack taken = resultSlot.remove(fixture.output().getCount());
            if (taken.isEmpty() || !ItemStack.matches(taken, fixture.output())) {
                throw new IllegalStateException("The real workbench result slot did not return the exact " + kind + " output.");
            }
            resultSlot.onTake(fakePlayer, taken);
            if (table.getProgress() != 0 || !table.getInventory().getStackInSlot(0).isEmpty()) {
                throw new IllegalStateException("The real workbench did not finish and clear the " + kind + " result slot.");
            }
            for (int slot = 0; slot < 9; slot++) {
                if (!fixture.recipe().items[slot].isEmpty()
                        && !table.getInventory().getStackInSlot(slot + 1).isEmpty()) {
                    throw new IllegalStateException("The real workbench failed to consume ingredient slot "
                            + slot + " for family " + kind + ".");
                }
            }

            verifyWorkbenchFamilyOutput(taken, fixture.kind(), fixture.id(), fixture.templateId(),
                    "immediately after ResultSlotItemHandler.onTake");
            chest.setItem(fixture.chestSlot(), taken.copy());
            chest.setChanged();
            verifyWorkbenchFamilyOutput(chest.getItem(fixture.chestSlot()), fixture.kind(),
                    fixture.id(), fixture.templateId(), "after chest insertion");
            LOGGER.info("[AICRAFT_WORKBENCH] RESULT_SLOT_TAKE_PASS kind={} id={} template={} chestSlot={} task={}",
                    kind, fixture.id(), fixture.templateId(), fixture.chestSlot(), taskId);
        }
        LOGGER.info("[AICRAFT_WORKBENCH] ALL_OUTPUT_FAMILIES_TAKE_PASS count={}",
                WORKBENCH_OUTPUT_FAMILIES.length);
    }

    private static WorkbenchFamilyFixture createWorkbenchFamilyFixture(
            String kind, int offsetX, int chestSlot) throws Exception {
        String id = "workbench_family_" + kind;
        String name = switch (kind) {
            case "item" -> "Workbench Item";
            case "block" -> "Workbench Block";
            case "food" -> "Workbench Food";
            case "brush" -> "Workbench Brush";
            case "armor" -> "Workbench Helmet";
            case "tool" -> "Workbench Pickaxe";
            case "elytra" -> "Workbench Elytra";
            default -> throw new IllegalArgumentException("Unknown workbench output family: " + kind);
        };

        if ("block".equals(kind)) {
            BlockShapeFixture blockFixture = new BlockShapeFixture(
                    id, name, AIBlockShape.CUBE, "minecraft:stone", chestSlot, offsetX);
            GeneratedBlock generated = createShapeFixtureBlock(blockFixture);
            ItemStack output = AIBlockInstaller.install(id, name, generated);
            return new WorkbenchFamilyFixture(kind, id, name, "minecraft:stone",
                    output, workbenchRecipe(kind), offsetX, chestSlot);
        }

        String templateId = switch (kind) {
            case "item" -> "minecraft:stick";
            case "food" -> "minecraft:apple";
            case "brush" -> "minecraft:brush";
            case "armor" -> "minecraft:iron_helmet";
            case "tool" -> "minecraft:iron_pickaxe";
            case "elytra" -> "minecraft:elytra";
            default -> throw new IllegalArgumentException("Unknown item output family: " + kind);
        };
        ItemStackArray recipe = workbenchRecipe(kind);
        ItemResult design = new ItemResult();
        design.implementation_type = "item";
        design.implementation_id = templateId;
        design.output_kind = kind;
        design.special_book_operation = "none";
        design.texture_resolution = 16;
        design.texture_resolution_reason = "Default Minecraft inventory-scale 16x16 icon.";
        if (!"item".equals(kind)) {
            design.requires_mechanic = true;
            design.mechanic_description = switch (kind) {
                case "food" -> "edible food consumable";
                case "brush" -> "archaeology brush";
                case "armor" -> "armor equipment";
                case "tool" -> "pickaxe mining tool";
                case "elytra" -> "flight";
                default -> "";
            };
        }
        if ("food".equals(kind)) {
            design.is_edible = true;
            design.nutrition_value = 4;
            design.food_is_solid_or_liquid = "solid";
        } else if ("tool".equals(kind)) {
            design.is_tool = true;
            design.is_suitable_for_breaking_stone = true;
            design.tier = "iron";
        }
        ItemStack output = GeneratedItem.makeItem(design, id, name, recipe);
        return new WorkbenchFamilyFixture(
                kind, id, name, templateId, output, recipe, offsetX, chestSlot);
    }

    private static ItemStackArray workbenchRecipe(String kind) {
        ItemStack[] grid = new ItemStack[9];
        java.util.Arrays.fill(grid, ItemStack.EMPTY);
        switch (kind) {
            case "item" -> grid[0] = new ItemStack(Items.STICK);
            case "block" -> {
                grid[0] = new ItemStack(Items.STONE);
                grid[1] = new ItemStack(Items.COBBLESTONE);
                grid[2] = new ItemStack(Items.GRANITE);
                grid[3] = new ItemStack(Items.DIORITE);
                grid[4] = new ItemStack(Items.ANDESITE);
                grid[5] = new ItemStack(Items.DEEPSLATE);
                grid[6] = new ItemStack(Items.TUFF);
                grid[7] = new ItemStack(Items.CALCITE);
                grid[8] = new ItemStack(Items.DRIPSTONE_BLOCK);
            }
            case "food" -> grid[0] = new ItemStack(Items.APPLE);
            case "brush" -> {
                grid[1] = new ItemStack(Items.FEATHER);
                grid[4] = new ItemStack(Items.IRON_INGOT);
                grid[7] = new ItemStack(Items.STICK);
            }
            case "armor" -> {
                grid[0] = new ItemStack(Items.IRON_INGOT);
                grid[1] = new ItemStack(Items.IRON_INGOT);
                grid[2] = new ItemStack(Items.IRON_INGOT);
                grid[3] = new ItemStack(Items.IRON_INGOT);
                grid[5] = new ItemStack(Items.IRON_INGOT);
            }
            case "tool" -> {
                grid[0] = new ItemStack(Items.IRON_INGOT);
                grid[1] = new ItemStack(Items.IRON_INGOT);
                grid[2] = new ItemStack(Items.IRON_INGOT);
                grid[4] = new ItemStack(Items.STICK);
                grid[7] = new ItemStack(Items.STICK);
            }
            case "elytra" -> grid[0] = new ItemStack(Items.FEATHER);
            default -> throw new IllegalArgumentException("Unknown workbench recipe family: " + kind);
        }
        return new ItemStackArray(grid);
    }

    private static void verifyWorkbenchOutputFamilies(ChestBlockEntity chest) {
        int[] chestSlots = {10, 11, 12, 13, 14, 15, 16};
        String[] templateIds = {
                "minecraft:stick", "minecraft:stone", "minecraft:apple",
                "minecraft:brush", "minecraft:iron_helmet", "minecraft:iron_pickaxe",
                "minecraft:elytra"
        };
        for (int index = 0; index < WORKBENCH_OUTPUT_FAMILIES.length; index++) {
            String kind = WORKBENCH_OUTPUT_FAMILIES[index];
            String id = "workbench_family_" + kind;
            verifyWorkbenchFamilyOutput(chest.getItem(chestSlots[index]), kind, id,
                    templateIds[index], "after second-process world reload");
            LOGGER.info("[AICRAFT_WORKBENCH] RESULT_SLOT_TAKE_RELOAD_PASS kind={} id={} chestSlot={}",
                    kind, id, chestSlots[index]);
        }
        LOGGER.info("[AICRAFT_WORKBENCH] ALL_OUTPUT_FAMILIES_RELOAD_PASS count={}",
                WORKBENCH_OUTPUT_FAMILIES.length);
    }

    private static void verifyWorkbenchFamilyOutput(
            ItemStack stack, String kind, String id, String templateId, String context) {
        if (stack == null || stack.isEmpty() || !MainItem.isMainItem(stack)
                || !id.equals(MainItem.getID(stack))) {
            throw new IllegalStateException("The " + kind + " workbench result is not the exact generated AICraft output "
                    + context + ": " + stack);
        }
        CompoundTag data = MainItem.getAICraftData(stack);
        if (!kind.equals(data.getString("outputKind"))
                || !templateId.equals(data.getString("templateRegistryId"))) {
            throw new IllegalStateException("The " + kind + " output lost its exact family/template metadata "
                    + context + ": " + data);
        }
        boolean correctImplementation = switch (kind) {
            case "item", "tool" -> stack.getItem() == ItemInit.MAIN_ITEM.get();
            case "block" -> stack.getItem() instanceof AIBlockItem
                    && id.equals(AIBlockItem.getGeneratedId(stack));
            case "food" -> stack.getItem() == ItemInit.MAIN_FOOD_ITEM.get();
            case "brush" -> stack.getItem() == ItemInit.MAIN_BRUSH_ITEM.get();
            case "armor" -> stack.getItem() == ItemInit.MAIN_HELMET.get();
            case "elytra" -> stack.getItem() == ItemInit.MAIN_ELYTRA.get();
            default -> false;
        };
        if (!correctImplementation) {
            throw new IllegalStateException("The " + kind + " workbench result resolved to the wrong AICraft implementation "
                    + context + ": " + stack.getItem());
        }
        if ("tool".equals(kind) && !data.getBoolean("isPickaxe")) {
            throw new IllegalStateException("The tool family did not retain the verified pickaxe behavior " + context + ".");
        }
    }

    private static void createBlockShapeFixtures(ServerLevel level, ChestBlockEntity chest) throws Exception {
        FakePlayer fakePlayer = FakePlayerFactory.getMinecraft(level);
        for (BlockShapeFixture fixture : BLOCK_SHAPE_FIXTURES) {
            BlockPos supportPos = testPosition(level, fixture.offsetX(), 0, 16);
            BlockPos outputPos = supportPos.above();
            level.getChunkAt(supportPos);
            level.setBlock(supportPos, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(outputPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);

            String selectedTemplate = BlockOutputIntent.selectTemplateRegistryId(
                    fixture.name(), fixture.templateRegistryId(), null);
            if (!fixture.templateRegistryId().equals(selectedTemplate)) {
                throw new IllegalStateException("The exact registered BLOCK template is not selectable: expected "
                        + fixture.templateRegistryId() + ", got " + selectedTemplate);
            }
            GeneratedBlock generated = createShapeFixtureBlock(fixture);
            ItemStack output = AIBlockInstaller.install(fixture.id(), fixture.name(), generated);
            verifyShapeBlockStack(output, fixture);

            fakePlayer.setPos(supportPos.getX() + 0.5,
                    supportPos.getY() + 1.0, supportPos.getZ() + 0.5);
            ItemStack placementStack = output.copy();
            fakePlayer.setItemInHand(InteractionHand.MAIN_HAND, placementStack);
            BlockHitResult hit = new BlockHitResult(
                    Vec3.atCenterOf(supportPos), Direction.UP, supportPos, false);
            InteractionResult placement = placementStack.useOn(
                    new UseOnContext(fakePlayer, InteractionHand.MAIN_HAND, hit));
            AIBlockItem blockItem = (AIBlockItem) output.getItem();
            if (!placement.consumesAction()
                    || level.getBlockState(outputPos).getBlock() != blockItem.getBlock()
                    || !matchesShapeClass(level.getBlockState(outputPos).getBlock(), fixture.shape())) {
                throw new IllegalStateException("Generated " + fixture.shape()
                        + " AICraft block failed real ItemStack.useOn placement: " + placement);
            }
            if (!(level.getBlockEntity(outputPos) instanceof AIBlockEntity blockEntity)) {
                throw new IllegalStateException("Placed " + fixture.shape() + " has no AIBlockEntity.");
            }
            verifyShapeBlockEntity(blockEntity, fixture, "immediately after placement");
            verifyTextureFiles(FileUtil.getBlockTextureFolder(), fixture.id());

            chest.setItem(fixture.chestSlot(), output.copy());
            chest.setChanged();
            verifyShapeBlockStack(chest.getItem(fixture.chestSlot()), fixture);
            LOGGER.info("[AICRAFT_EXTENDED_OUTPUT] BLOCK_SHAPE_CREATE_PASS id={} shape={} template={} slot={} position={}",
                    fixture.id(), fixture.shape(), fixture.templateRegistryId(),
                    fixture.chestSlot(), outputPos);
        }
        LOGGER.info("[AICRAFT_EXTENDED_OUTPUT] BLOCK_SHAPES_CREATE_PASS count={}",
                BLOCK_SHAPE_FIXTURES.length);
    }

    private static GeneratedBlock createShapeFixtureBlock(BlockShapeFixture fixture) throws Exception {
        byte[] face = createBlockFaceFixture();
        BlockFaces faces = fixture.shape() == AIBlockShape.CROSS
                ? BlockFaces.ofCross(createCrossTextureFixture()).validatedCross()
                : BlockFaces.ofShaped(face, face, face).validated();
        GeneratedBlock generated = new GeneratedBlock(
                fixture.shape(),
                com.watermelon0117.aicraft.blocks.AIBlockTool.NONE,
                com.watermelon0117.aicraft.blocks.AIBlockHardness.NORMAL,
                com.watermelon0117.aicraft.blocks.AIBlockLight.NONE,
                com.watermelon0117.aicraft.blocks.AIBlockSound.STONE,
                null, false,
                com.watermelon0117.aicraft.blocks.AIBlockTransparency.OPAQUE,
                1, false,
                fixture.shape() == AIBlockShape.CROSS
                        ? com.watermelon0117.aicraft.blocks.AIBlockAttach.BELOW : null,
                faces, fixture.templateRegistryId());
        return BlockOutputIntent.applyTemplateProperties(generated, fixture.templateRegistryId());
    }

    private static byte[] createBlockFaceFixture() throws Exception {
        BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int shade = ((x / 4) + (y / 4)) % 2 == 0 ? 0xFF658A54 : 0xFF8FAD69;
                image.setRGB(x, y, shade);
            }
        }
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        if (!ImageIO.write(image, "png", bytes)) {
            throw new IllegalStateException("Could not encode the 16x16 native block-face fixture.");
        }
        return bytes.toByteArray();
    }

    private static byte[] createCrossTextureFixture() throws Exception {
        BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 1; y < 15; y++) {
            for (int x = 1; x < 15; x++) {
                if (Math.abs(x - y) <= 2 || Math.abs((15 - x) - y) <= 2) {
                    image.setRGB(x, y, 0xFF5F9B47);
                }
            }
        }
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        if (!ImageIO.write(image, "png", bytes)) {
            throw new IllegalStateException("Could not encode the 16x16 cross/plant fixture.");
        }
        return bytes.toByteArray();
    }

    private static void verifyBlockShapeFixtures(ServerLevel level, ChestBlockEntity chest) throws Exception {
        for (BlockShapeFixture fixture : BLOCK_SHAPE_FIXTURES) {
            BlockPos supportPos = testPosition(level, fixture.offsetX(), 0, 16);
            BlockPos outputPos = supportPos.above();
            level.getChunkAt(outputPos);
            ItemStack stored = chest.getItem(fixture.chestSlot());
            verifyShapeBlockStack(stored, fixture);
            if (!(stored.getItem() instanceof AIBlockItem blockItem)
                    || level.getBlockState(outputPos).getBlock() != blockItem.getBlock()
                    || !matchesShapeClass(level.getBlockState(outputPos).getBlock(), fixture.shape())) {
                throw new IllegalStateException("The " + fixture.shape()
                        + " AICraft block did not retain its registered shape after reload.");
            }
            if (!(level.getBlockEntity(outputPos) instanceof AIBlockEntity blockEntity)) {
                throw new IllegalStateException("The " + fixture.shape()
                        + " BlockEntity did not survive second-process reload.");
            }
            verifyShapeBlockEntity(blockEntity, fixture, "after second-process reload");
            verifyTextureFiles(FileUtil.getBlockTextureFolder(), fixture.id());
            LOGGER.info("[AICRAFT_EXTENDED_OUTPUT] BLOCK_SHAPE_RELOAD_PASS id={} shape={} template={} slot={} position={}",
                    fixture.id(), fixture.shape(), fixture.templateRegistryId(),
                    fixture.chestSlot(), outputPos);
        }
        LOGGER.info("[AICRAFT_EXTENDED_OUTPUT] BLOCK_SHAPES_RELOAD_PASS count={}",
                BLOCK_SHAPE_FIXTURES.length);
    }

    private static void verifyShapeBlockStack(ItemStack stack, BlockShapeFixture fixture) {
        if (stack == null || stack.isEmpty()
                || !(stack.getItem() instanceof AIBlockItem blockItem)
                || blockItem.getBlock() != BlockInit.itemFor(fixture.shape()).getBlock()
                || !MainItem.isMainItem(stack)
                || !fixture.id().equals(AIBlockItem.getGeneratedId(stack))) {
            throw new IllegalStateException("The stored " + fixture.shape()
                    + " output is not the exact fresh AICraft BlockItem.");
        }
        CompoundTag data = MainItem.getAICraftData(stack);
        if (!fixture.templateRegistryId().equals(data.getString("templateRegistryId"))
                || !"block".equals(data.getString("outputKind"))
                || !"verified".equals(data.getString("mechanicStatus"))) {
            throw new IllegalStateException("The " + fixture.shape()
                    + " item lost exact template/output/mechanic metadata: " + data);
        }
    }

    private static void verifyShapeBlockEntity(
            AIBlockEntity blockEntity, BlockShapeFixture fixture, String context) {
        CompoundTag data = blockEntity.getAicraftTag();
        if (!fixture.id().equals(data.getString("id"))
                || !fixture.templateRegistryId().equals(data.getString("templateRegistryId"))
                || !"block".equals(data.getString("outputKind"))
                || !"verified".equals(data.getString("mechanicStatus"))) {
            throw new IllegalStateException("The " + fixture.shape()
                    + " BlockEntity metadata mismatch " + context + ": " + data);
        }
        if (fixture.shape() == AIBlockShape.CROSS
                && com.watermelon0117.aicraft.blocks.PlantBounds.fromTag(
                        data.getIntArray(AIBlockEntity.PLANT_BOUNDS_KEY)) == null) {
            throw new IllegalStateException("The cross/plant BlockEntity lost its image-derived bounds " + context + ".");
        }
    }

    private static boolean matchesShapeClass(Block block, AIBlockShape shape) {
        return switch (shape) {
            case CUBE -> block instanceof com.watermelon0117.aicraft.blocks.AIBlock;
            case SLAB -> block instanceof com.watermelon0117.aicraft.blocks.AISlabBlock;
            case STAIRS -> block instanceof com.watermelon0117.aicraft.blocks.AIStairBlock;
            case FENCE -> block instanceof com.watermelon0117.aicraft.blocks.AIFenceBlock;
            case WALL -> block instanceof com.watermelon0117.aicraft.blocks.AIWallBlock;
            case CROSS -> block instanceof com.watermelon0117.aicraft.blocks.AICrossBlock;
        };
    }

    private static ItemStack createDecorativeFireworkOutput() {
        ItemResult design = new ItemResult();
        design.implementation_type = "item";
        design.implementation_id = "minecraft:firework_rocket";
        design.output_adapter_id = "aicraft:decorative_firework";
        design.output_kind = "item";
        design.special_book_operation = "none";
        design.requires_mechanic = true;
        design.mechanic_description = "harmless decorative firework particle burst";
        design.texture_resolution = 16;
        design.texture_resolution_reason = "Default Minecraft inventory-scale 16x16 icon.";
        return GeneratedItem.makeItem(
                design, "runtime_decorative_firework", "Runtime Decorative Firework", null);
    }

    private static void verifyDecorativeFireworkOutput(ItemStack stack) {
        if (stack == null || stack.isEmpty()
                || stack.getItem() != ItemInit.MAIN_ITEM.get()
                || !MainItem.isMainItem(stack)
                || !"runtime_decorative_firework".equals(MainItem.getID(stack))) {
            throw new IllegalStateException(
                    "Firework template did not create a fresh AICraft MainItem output: " + stack);
        }
        CompoundTag data = MainItem.getAICraftData(stack);
        if (!"minecraft:firework_rocket".equals(data.getString("templateRegistryId"))
                || !"trusted_output:aicraft:decorative_firework".equals(data.getString("outputAdapterId"))
                || !data.getBoolean("isDecorativeFirework")
                || data.getBoolean("fireworkHasProjectile")
                || data.getBoolean("fireworkCanDamage")
                || !"verified".equals(data.getString("mechanicStatus"))) {
            throw new IllegalStateException(
                    "Decorative firework adapter metadata/mechanics were not verified: " + data);
        }
    }

    private static ItemStack createUtilityAttributeOutput() {
        ItemStack stick = new ItemStack(Items.STICK);
        stick.set(DataComponents.ATTRIBUTE_MODIFIERS, runtimeUtilityAttributeModifiers());
        ItemStackArray ingredients = new ItemStackArray();
        ingredients.items[0] = stick;

        ItemResult design = new ItemResult();
        design.implementation_type = "item";
        design.implementation_id = "minecraft:stick";
        design.output_kind = "item";
        design.special_book_operation = "none";
        return GeneratedItem.makeItem(
                design, UTILITY_ATTRIBUTE_ID, UTILITY_ATTRIBUTE_NAME, ingredients);
    }

    private static ItemAttributeModifiers runtimeUtilityAttributeModifiers() {
        return ItemAttributeModifiers.builder()
                .add(Attributes.MOVEMENT_SPEED,
                        new AttributeModifier(ResourceLocation.fromNamespaceAndPath(
                                "aicraft", "runtime_smoke_movement_speed"),
                                0.125, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .build();
    }

    private static void verifyUtilityAttributeOutput(ItemStack stack) {
        if (stack == null || stack.isEmpty()
                || !MainItem.isMainItem(stack)
                || !UTILITY_ATTRIBUTE_ID.equals(MainItem.getID(stack))
                || stack.getItem() == Items.STICK) {
            throw new IllegalStateException("The utility attribute test result is not a fresh AICraft output.");
        }
        CompoundTag data = MainItem.getAICraftData(stack);
        if (!"minecraft:stick".equals(data.getString("templateRegistryId"))
                || !"item".equals(data.getString("outputKind"))) {
            throw new IllegalStateException("The utility attribute output lost its exact selected template or output family: " + data);
        }
        ItemAttributeModifiers expected = runtimeUtilityAttributeModifiers();
        ItemAttributeModifiers actual = stack.getAttributeModifiers();
        if (actual == null || !actual.modifiers().containsAll(expected.modifiers())) {
            throw new IllegalStateException("The exact-template movement modifier is absent from the fresh AICraft output.");
        }

        ListTag outcomes = data.getList("transferOutcomes", net.minecraft.nbt.Tag.TAG_COMPOUND);
        boolean applied = false;
        for (int i = 0; i < outcomes.size(); i++) {
            CompoundTag outcome = outcomes.getCompound(i);
            if ("attribute_modifiers".equals(outcome.getString("field"))
                    && "APPLIED".equals(outcome.getString("status"))
                    && outcome.getInt("sourceSlot") == 0
                    && "minecraft:stick".equals(outcome.getString("sourceRegistryId"))) {
                applied = true;
                break;
            }
        }
        if (!applied) {
            throw new IllegalStateException("The transfer ledger does not prove APPLIED from exact minecraft:stick slot 0: " + outcomes);
        }
    }

    /**
     * A charged AICraft stack is used as the actual energy-bearing recipe
     * ingredient. The selected stick template supplies the output's base
     * identity; the sole energy-capable ingredient supplies charge/capacity.
     */
    private static ItemStack createEnergyTransferOutput() {
        ItemStack stick = new ItemStack(Items.STICK);
        ItemStack chargedSource = new ItemStack(ItemInit.MAIN_ITEM.get());
        AICraftEnergyStorage.configure(chargedSource, 1_200, 735, true, true);
        ItemStackArray ingredients = new ItemStackArray();
        ingredients.items[0] = stick;
        ingredients.items[1] = chargedSource;

        ItemResult design = new ItemResult();
        design.implementation_type = "item";
        design.implementation_id = "minecraft:stick";
        design.output_kind = "item";
        design.special_book_operation = "none";
        return GeneratedItem.makeItem(
                design, ENERGY_TRANSFER_ID, "AICraft Energy Transfer Test", ingredients);
    }

    private static ItemStack createAmbiguousEnergyOutput() {
        ItemStack stick = new ItemStack(Items.STICK);
        ItemStack firstSource = new ItemStack(ItemInit.MAIN_ITEM.get());
        ItemStack secondSource = new ItemStack(ItemInit.MAIN_ITEM.get());
        AICraftEnergyStorage.configure(firstSource, 1_200, 300, true, true);
        AICraftEnergyStorage.configure(secondSource, 2_400, 900, true, true);
        ItemStackArray ingredients = new ItemStackArray();
        ingredients.items[0] = stick;
        ingredients.items[1] = firstSource;
        ingredients.items[2] = secondSource;

        ItemResult design = new ItemResult();
        design.implementation_type = "item";
        design.implementation_id = "minecraft:stick";
        design.output_kind = "item";
        design.special_book_operation = "none";
        return GeneratedItem.makeItem(
                design, AMBIGUOUS_ENERGY_ID, "AICraft Ambiguous Energy Test", ingredients);
    }

    private static void verifyEnergyTransferOutput(ItemStack stack, int expectedStored) {
        if (stack == null || stack.isEmpty() || !MainItem.isMainItem(stack)
                || !ENERGY_TRANSFER_ID.equals(MainItem.getID(stack))) {
            throw new IllegalStateException("The energy result is not the exact fresh AICraft output.");
        }
        CompoundTag data = MainItem.getAICraftData(stack);
        if (!"minecraft:stick".equals(data.getString("templateRegistryId"))
                || !"TRANSFERRED".equals(data.getString("sourceEnergyState"))
                || !data.getBoolean("sourceEnergyOperationallyTransferred")) {
            throw new IllegalStateException("The energy output lost exact template or operational transfer provenance: " + data);
        }
        IEnergyStorage storage = stack.getCapability(Capabilities.EnergyStorage.ITEM);
        if (storage == null || !AICraftEnergyStorage.isEnabled(stack)
                || storage.getMaxEnergyStored() != 1_200
                || storage.getEnergyStored() != expectedStored
                || !storage.canReceive() || !storage.canExtract()) {
            throw new IllegalStateException("The fresh AICraft output does not expose the expected working energy storage: "
                    + (storage == null ? "NO_CAPABILITY" : storage.getEnergyStored() + "/" + storage.getMaxEnergyStored()));
        }
        boolean capacityOutcome = hasEnergyOutcome(
                stack, "energy_capacity", "APPLIED", 1, "aicraft:meta_item");
        boolean chargeOutcome = hasEnergyOutcome(
                stack, "energy_charge", "APPLIED", 1, "aicraft:meta_item");
        if (!capacityOutcome || !chargeOutcome) {
            throw new IllegalStateException("Energy ledger mismatch: capacityOutcome=" + capacityOutcome
                    + ", chargeOutcome=" + chargeOutcome + ", sourceEnergyState="
                    + data.getString("sourceEnergyState") + ", outcomes="
                    + data.getList("transferOutcomes", net.minecraft.nbt.Tag.TAG_COMPOUND));
        }
    }

    private static void verifyAmbiguousEnergyOutput(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !MainItem.isMainItem(stack)
                || !AMBIGUOUS_ENERGY_ID.equals(MainItem.getID(stack))) {
            throw new IllegalStateException("The ambiguous-energy result is not a fresh AICraft output.");
        }
        CompoundTag data = MainItem.getAICraftData(stack);
        IEnergyStorage storage = stack.getCapability(Capabilities.EnergyStorage.ITEM);
        if (!"UNKNOWN".equals(data.getString("sourceEnergyState"))
                || data.getBoolean("sourceEnergyOperationallyTransferred")
                || AICraftEnergyStorage.isEnabled(stack)
                || storage != null) {
            throw new IllegalStateException("Ambiguous energy sources must not activate or merge into the new output.");
        }
        if (!hasEnergyOutcome(stack, "energy", "UNKNOWN", -1, "UNKNOWN")) {
            throw new IllegalStateException("The ambiguous energy outcome was not recorded as UNKNOWN.");
        }
    }

    private static boolean hasEnergyOutcome(
            ItemStack stack, String field, String status, int sourceSlot, String sourceRegistryId) {
        ListTag outcomes = MainItem.getAICraftData(stack)
                .getList("transferOutcomes", net.minecraft.nbt.Tag.TAG_COMPOUND);
        for (int i = 0; i < outcomes.size(); i++) {
            CompoundTag outcome = outcomes.getCompound(i);
            if (field.equals(outcome.getString("field"))
                    && status.equals(outcome.getString("status"))
                    && sourceSlot == outcome.getInt("sourceSlot")
                    && sourceRegistryId.equals(outcome.getString("sourceRegistryId"))) {
                return true;
            }
        }
        return false;
    }

    private static ItemStack createElytraOutput() {
        ItemResult design = new ItemResult();
        design.implementation_type = "item";
        design.implementation_id = "minecraft:elytra";
        design.output_kind = "elytra";
        design.requires_mechanic = true;
        design.mechanic_description = "flight";
        return GeneratedItem.makeItem(design, ELYTRA_ID, ELYTRA_NAME, null);
    }

    /**
     * Exercises the exact fresh AICraft Elytra output on a real dedicated
     * server FakePlayer. CREATE verifies the 20-tick durability cost; VERIFY
     * confirms the persisted stack still exposes native flight behavior.
     */
    private static void verifyElytraOutput(ItemStack stack, ServerLevel level, boolean applyDurabilityTick) {
        if (!(stack.getItem() instanceof AICraftElytraItem elytra)
                || !MainItem.isMainItem(stack)
                || !ELYTRA_ID.equals(MainItem.getID(stack))) {
            throw new IllegalStateException("The Elytra result is not the exact fresh AICraftElytraItem output.");
        }
        CompoundTag data = MainItem.getAICraftData(stack);
        if (!"minecraft:elytra".equals(data.getString("templateRegistryId"))
                || !"aicraft:elytra".equals(data.getString("outputAdapterId"))
                || !"elytra".equals(data.getString("outputKind"))
                || !data.getBoolean("mechanicRequired")
                || !data.getBoolean("mechanicVerified")
                || elytra.getEquipmentSlot() != net.minecraft.world.entity.EquipmentSlot.CHEST
                || stack.getMaxDamage() != AICraftElytraItem.VANILLA_MAX_DURABILITY) {
            throw new IllegalStateException("AICraft Elytra template identity, chest slot, durability or mechanic evidence is incomplete: " + data);
        }
        ItemLore lore = stack.getOrDefault(DataComponents.LORE, ItemLore.EMPTY);
        boolean activationLore = lore.lines().stream()
                .anyMatch(line -> line.getString().contains("Can activate elytra flight"));
        boolean tickLore = lore.lines().stream()
                .anyMatch(line -> line.getString().contains("Can continue elytra flight"));
        if (!activationLore || !tickLore) {
            throw new IllegalStateException("Verified AICraft Elytra lore is missing the native flight hook evidence: " + lore.lines());
        }

        FakePlayer fakePlayer = FakePlayerFactory.getMinecraft(level);
        fakePlayer.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, stack);
        if (!elytra.canElytraFly(stack, fakePlayer)) {
            throw new IllegalStateException("The fresh AICraft Elytra did not activate native flight for a server FakePlayer wearing it in the chest slot.");
        }
        int damageBefore = stack.getDamageValue();
        // flightTicks is zero-based: vanilla applies the first durability point
        // when the twentieth airborne tick arrives at index 19.
        int tick = applyDurabilityTick ? 19 : 20;
        if (!elytra.elytraFlightTick(stack, fakePlayer, tick)) {
            throw new IllegalStateException("The fresh AICraft Elytra native flight-tick hook returned false.");
        }
        int expectedDamage = damageBefore + (applyDurabilityTick ? 1 : 0);
        if (stack.getDamageValue() != expectedDamage) {
            throw new IllegalStateException("The fresh AICraft Elytra native durability tick was incorrect: expected "
                    + expectedDamage + ", got " + stack.getDamageValue());
        }
    }

    private static void verifyBlockData(CompoundTag data, String context) {
        if (!BLOCK_ID.equals(data.getString("id"))
                || !"minecraft:stone".equals(data.getString("templateRegistryId"))
                || !"verified".equals(data.getString("mechanicStatus"))) {
            throw new IllegalStateException("Generated block identity/template/mechanic status mismatch " + context + ": " + data);
        }
    }

    private static void verifyTextureFiles(Path folder) throws Exception {
        verifyTextureFiles(folder, BLOCK_ID);
    }

    private static void verifyTextureFiles(Path folder, String id) throws Exception {
        for (String face : new String[]{"top", "front", "side"}) {
            Path path = folder.resolve(id + "#" + face + ".png");
            if (!Files.isRegularFile(path) || Files.size(path) == 0) {
                throw new IllegalStateException("Generated block face did not persist: " + path);
            }
        }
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
            return dispatcher.execute(dispatcher.parse(command, server.createCommandSourceStack()));
        } catch (CommandSyntaxException error) {
            throw new IllegalStateException("Could not dispatch AICraft runtime smoke command: " + command, error);
        }
    }
}
