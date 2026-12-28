package com.watermelon0117.aicraft.common;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.logging.LogUtils;
import com.watermelon0117.aicraft.AICraftingTable;
import com.watermelon0117.aicraft.blockentities.AIBlockEntity;
import com.watermelon0117.aicraft.blockentities.AICraftingTableBlockEntity;
import com.watermelon0117.aicraft.blocks.AIPlacedBlock;
import com.watermelon0117.aicraft.gpt.BlockOutputIntent;
import com.watermelon0117.aicraft.gpt.GeneratedBlock;
import com.watermelon0117.aicraft.gpt.GeneratedItem;
import com.watermelon0117.aicraft.gpt.opanai.ItemResult;
import com.watermelon0117.aicraft.init.BlockInit;
import com.watermelon0117.aicraft.init.ItemInit;
import com.watermelon0117.aicraft.items.AIBlockItem;
import com.watermelon0117.aicraft.items.AICraftElytraItem;
import com.watermelon0117.aicraft.items.MainItem;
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
        LOGGER.info("[AICRAFT_EXTENDED_OUTPUT] ENERGY_TRANSFER_CREATE_PASS id={} capacity=1200 stored=760 sourceSlot=1 source=aicraft:main_item template=minecraft:stick",
                MainItem.getID(chest.getItem(3)));

        ItemStack ambiguousEnergy = createAmbiguousEnergyOutput();
        verifyAmbiguousEnergyOutput(ambiguousEnergy);
        chest.setItem(4, ambiguousEnergy.copy());
        chest.setChanged();
        verifyAmbiguousEnergyOutput(chest.getItem(4));
        LOGGER.info("[AICRAFT_EXTENDED_OUTPUT] AMBIGUOUS_ENERGY_UNKNOWN_CREATE_PASS id={} sources=2 outcome=UNKNOWN",
                MainItem.getID(chest.getItem(4)));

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
        LOGGER.info("[AICRAFT_EXTENDED_OUTPUT] ENERGY_TRANSFER_RELOAD_PASS id={} stored=760 capacity=1200 sourceSlot=1 source=aicraft:main_item template=minecraft:stick",
                MainItem.getID(storedEnergy));
        ItemStack storedAmbiguousEnergy = chest.getItem(4);
        verifyAmbiguousEnergyOutput(storedAmbiguousEnergy);
        LOGGER.info("[AICRAFT_EXTENDED_OUTPUT] AMBIGUOUS_ENERGY_UNKNOWN_RELOAD_PASS id={} sources=2 outcome=UNKNOWN",
                MainItem.getID(storedAmbiguousEnergy));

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
                stack, "energy_capacity", "APPLIED", 1, "aicraft:main_item");
        boolean chargeOutcome = hasEnergyOutcome(
                stack, "energy_charge", "APPLIED", 1, "aicraft:main_item");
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
        for (String face : new String[]{"top", "front", "side"}) {
            Path path = folder.resolve(BLOCK_ID + "#" + face + ".png");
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
