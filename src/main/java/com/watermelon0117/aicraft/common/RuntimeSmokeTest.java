package com.watermelon0117.aicraft.common;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.logging.LogUtils;
import com.watermelon0117.aicraft.AICraftingTable;
import com.watermelon0117.aicraft.blockentities.AIBlockEntity;
import com.watermelon0117.aicraft.blockentities.AICraftingTableBlockEntity;
import com.watermelon0117.aicraft.blocks.AIBlockHardness;
import com.watermelon0117.aicraft.blocks.AIBlockLight;
import com.watermelon0117.aicraft.blocks.AIBlockShape;
import com.watermelon0117.aicraft.blocks.AIBlockSound;
import com.watermelon0117.aicraft.blocks.AIBlockTool;
import com.watermelon0117.aicraft.blocks.AIBlockTransparency;
import com.watermelon0117.aicraft.gpt.GeneratedBlock;
import com.watermelon0117.aicraft.gpt.GeneratedItem;
import com.watermelon0117.aicraft.gpt.opanai.ItemResult;
import com.watermelon0117.aicraft.init.BlockInit;
import com.watermelon0117.aicraft.items.AIBlockItem;
import com.watermelon0117.aicraft.items.MainItem;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.context.UseOnContext;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import org.slf4j.Logger;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.UUID;

/**
 * Test-only, opt-in primary-source runtime acceptance helper.
 *
 * It is deliberately a new class: the production EventHandler and all existing
 * source files remain unchanged. The listener is inert unless the CI process
 * explicitly supplies -Daicraft.primaryRuntimeSmoke=true.
 */
@EventBusSubscriber(modid = AICraftingTable.MODID)
public final class RuntimeSmokeTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String BLOCK_ID = "runtime_primary_smoke_block";
    private static final String BLOCK_NAME = "Runtime Primary Smoke Block";
    private static final String ITEM_ID = "runtime_primary_smoke_item";
    private static final String ITEM_NAME = "Runtime Primary Smoke Item";

    private RuntimeSmokeTest() {
    }

    private record Positions(BlockPos table, BlockPos support, BlockPos chest) {
        BlockPos placedBlock() {
            return support.above();
        }
    }

    public static boolean enabled() {
        return Boolean.getBoolean("aicraft.primaryRuntimeSmoke");
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        if (enabled()) {
            event.getServer().execute(() -> run(event.getServer()));
        }
    }

    private static void run(MinecraftServer server) {
        String mode = System.getProperty("aicraft.primaryRuntimeSmoke.mode", "create")
                .trim().toLowerCase(java.util.Locale.ROOT);
        try {
            int audit = runCommandResult(server, "aicraft debug audit");
            if (audit > 0) {
                LOGGER.info("[AICRAFT_PRIMARY_RUNTIME] AUDIT_PASS result={}", audit);
            } else {
                LOGGER.error("[AICRAFT_PRIMARY_RUNTIME] AUDIT_FAIL result={}", audit);
            }

            int blockSelfTest = runCommandResult(server, "aicraft debug blockselftest");
            if (blockSelfTest > 0) {
                LOGGER.info("[AICRAFT_PRIMARY_RUNTIME] BLOCK_SELFTEST_PASS result={}", blockSelfTest);
            } else {
                LOGGER.error("[AICRAFT_PRIMARY_RUNTIME] BLOCK_SELFTEST_FAIL result={}", blockSelfTest);
            }

            if ("create".equals(mode)) {
                create(server);
                LOGGER.info("[AICRAFT_PRIMARY_RUNTIME] CREATE_PASS");
            } else if ("verify".equals(mode)) {
                verify(server);
                LOGGER.info("[AICRAFT_PRIMARY_RUNTIME] VERIFY_PASS");
            } else {
                throw new IllegalArgumentException("Unknown aicraft.primaryRuntimeSmoke.mode: " + mode);
            }
        } catch (Throwable error) {
            LOGGER.error("[AICRAFT_PRIMARY_RUNTIME] FAIL mode={}", mode, error);
        } finally {
            try {
                server.getCommands().performPrefixedCommand(
                        server.createCommandSourceStack(), "save-all flush");
            } catch (Throwable saveError) {
                LOGGER.error("[AICRAFT_PRIMARY_RUNTIME] SAVE_FAILED", saveError);
            }
            try {
                server.getCommands().performPrefixedCommand(
                        server.createCommandSourceStack(), "stop");
            } catch (Throwable stopError) {
                LOGGER.error("[AICRAFT_PRIMARY_RUNTIME] STOP_FAILED", stopError);
            }
        }
    }

    private static void create(MinecraftServer server) throws Exception {
        ServerLevel level = server.overworld();
        Positions positions = positions(level);
        level.getChunkAt(positions.table());
        level.getChunkAt(positions.support());
        level.getChunkAt(positions.chest());

        level.setBlock(positions.table(), BlockInit.AI_CRAFTING_TABLE.get().defaultBlockState(), Block.UPDATE_ALL);
        if (!(level.getBlockEntity(positions.table()) instanceof AICraftingTableBlockEntity table)) {
            throw new IllegalStateException("The primary AICraft crafting-table BlockEntity was not created.");
        }

        ItemStack[] inputs = new ItemStack[9];
        for (int i = 0; i < inputs.length; i++) inputs[i] = ItemStack.EMPTY;
        inputs[4] = new ItemStack(Items.COBBLESTONE);
        for (int slot = 0; slot < inputs.length; slot++) {
            table.getInventory().setStackInSlot(slot + 1, inputs[slot].copy());
        }
        ItemStackArray recipe = new ItemStackArray(inputs);
        int taskId = table.beginGeneration(recipe);
        if (taskId < 0) {
            throw new IllegalStateException("The primary AICraft table rejected a non-empty 3x3 recipe snapshot.");
        }

        ItemResult itemDesign = new ItemResult();
        itemDesign.implementation_type = "item";
        itemDesign.implementation_id = "minecraft:stick";
        itemDesign.special_book_operation = "none";
        itemDesign.visual_description = "Deterministic runtime fixture; no external AI provider was called.";
        ItemStack generatedItem = GeneratedItem.makeItem(
                itemDesign, ITEM_ID, ITEM_NAME, recipe);
        if (generatedItem.isEmpty() || !MainItem.isMainItem(generatedItem)
                || Items.STICK == generatedItem.getItem()
                || !ITEM_ID.equals(MainItem.getID(generatedItem))) {
            throw new IllegalStateException("The primary item adapter did not produce a fresh, identified AICraft item.");
        }

        level.setBlock(positions.chest(), Blocks.CHEST.defaultBlockState(), Block.UPDATE_ALL);
        if (!(level.getBlockEntity(positions.chest()) instanceof ChestBlockEntity chest)) {
            throw new IllegalStateException("The primary runtime fixture chest could not be created.");
        }
        chest.setItem(0, generatedItem.copy());
        chest.setChanged();
        LOGGER.info("[AICRAFT_PRIMARY_RUNTIME] ITEM_OUTPUT_CREATE_PASS id={} registry={}",
                MainItem.getID(generatedItem), net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(generatedItem.getItem()));

        BlockFaces faces = createTextureFixture();
        GeneratedBlock plan = new GeneratedBlock(
                AIBlockShape.CUBE,
                AIBlockTool.NONE,
                AIBlockHardness.NORMAL,
                AIBlockLight.NONE,
                AIBlockSound.STONE,
                null,
                false,
                AIBlockTransparency.OPAQUE,
                1,
                false,
                null,
                faces,
                "minecraft:stone");
        ItemStack blockOutput = AIBlockInstaller.install(BLOCK_ID, BLOCK_NAME, plan);
        if (!(blockOutput.getItem() instanceof AIBlockItem blockItem)
                || !BLOCK_ID.equals(AIBlockItem.getGeneratedId(blockOutput))
                || !MainItem.isMainItem(blockOutput)) {
            throw new IllegalStateException("The primary block adapter did not create a fresh, identified AICraft BlockItem.");
        }
        if (!table.armGeneratedResult(taskId, blockOutput, recipe) || !table.isGeneratedResultReady()) {
            throw new IllegalStateException("The primary AICraft table rejected the generated block result.");
        }
        ItemStack tableOutput = table.getInventory().getStackInSlot(0);
        if (!(tableOutput.getItem() instanceof AIBlockItem)
                || !BLOCK_ID.equals(AIBlockItem.getGeneratedId(tableOutput))) {
            throw new IllegalStateException("The table result slot does not contain the accepted AICraft block output.");
        }
        LOGGER.info("[AICRAFT_PRIMARY_RUNTIME] TABLE_CREATE_PASS task={} progress={} resultId={}",
                taskId, table.getProgress(), AIBlockItem.getGeneratedId(tableOutput));

        level.setBlock(positions.support(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        FakePlayer fakePlayer = FakePlayerFactory.get(level,
                new GameProfile(UUID.fromString("6b5412d1-ae95-4fac-a4c4-b1bb90a9e31a"), "AICraftPrimaryRuntime"));
        fakePlayer.setPos(
                positions.support().getX() + 0.5,
                positions.support().getY() + 1.0,
                positions.support().getZ() + 0.5);
        ItemStack placementStack = blockOutput.copy();
        fakePlayer.setItemInHand(InteractionHand.MAIN_HAND, placementStack);
        BlockHitResult hit = new BlockHitResult(
                Vec3.atCenterOf(positions.support()), Direction.UP, positions.support(), false);
        InteractionResult placement = placementStack.useOn(
                new UseOnContext(fakePlayer, InteractionHand.MAIN_HAND, hit));
        if (!placement.consumesAction()
                || level.getBlockState(positions.placedBlock()).getBlock() != blockItem.getBlock()) {
            throw new IllegalStateException("The primary AICraft BlockItem failed its real world placement path: " + placement);
        }
        if (!(level.getBlockEntity(positions.placedBlock()) instanceof AIBlockEntity placedEntity)
                || !BLOCK_ID.equals(placedEntity.getTextureId())) {
            throw new IllegalStateException("The placed AICraft block did not initialize its persistent AIBlockEntity metadata.");
        }
        CompoundTag placedData = placedEntity.getAicraftTag();
        if (!"minecraft:stone".equals(placedData.getString("templateRegistryId"))) {
            throw new IllegalStateException("The placed block lost its exact source template provenance: " + placedData);
        }
        LOGGER.info("[AICRAFT_PRIMARY_RUNTIME] BLOCK_PLACE_CREATE_PASS id={} template={} mechanicStatus={}",
                placedEntity.getTextureId(), placedData.getString("templateRegistryId"),
                placedData.getString("mechanicStatus"));
        LOGGER.info("[AICRAFT_PRIMARY_RUNTIME] BLOCK_TEXTURE_CREATE_PASS id={}", BLOCK_ID);
        runCommandRequired(server, "save-all flush");
    }

    private static void verify(MinecraftServer server) throws Exception {
        ServerLevel level = server.overworld();
        Positions positions = positions(level);

        if (!(level.getBlockEntity(positions.table()) instanceof AICraftingTableBlockEntity table)
                || !table.isGeneratedResultReady()) {
            throw new IllegalStateException("The primary table's authorized result and input snapshot did not survive restart.");
        }
        ItemStack tableOutput = table.getInventory().getStackInSlot(0);
        if (!(tableOutput.getItem() instanceof AIBlockItem)
                || !BLOCK_ID.equals(AIBlockItem.getGeneratedId(tableOutput))) {
            throw new IllegalStateException("The primary table result identity did not survive save/reload.");
        }
        LOGGER.info("[AICRAFT_PRIMARY_RUNTIME] TABLE_RESULT_VERIFY_PASS id={} progress={}",
                AIBlockItem.getGeneratedId(tableOutput), table.getProgress());

        if (!(level.getBlockEntity(positions.chest()) instanceof ChestBlockEntity chest)) {
            throw new IllegalStateException("The primary generated-item fixture chest did not survive restart.");
        }
        ItemStack itemOutput = chest.getItem(0);
        if (!MainItem.isMainItem(itemOutput) || !ITEM_ID.equals(MainItem.getID(itemOutput))) {
            throw new IllegalStateException("The fresh AICraft item identity did not survive chest/world save-reload.");
        }
        LOGGER.info("[AICRAFT_PRIMARY_RUNTIME] ITEM_OUTPUT_VERIFY_PASS id={}", MainItem.getID(itemOutput));

        if (!(level.getBlockEntity(positions.placedBlock()) instanceof AIBlockEntity placedEntity)) {
            throw new IllegalStateException("The placed primary generated block entity did not survive restart.");
        }
        CompoundTag placedData = placedEntity.getAicraftTag();
        if (!BLOCK_ID.equals(placedData.getString("id"))
                || !"minecraft:stone".equals(placedData.getString("templateRegistryId"))) {
            throw new IllegalStateException("The placed block's AICraft identity/template did not survive restart: " + placedData);
        }
        BlockFaces restoredFaces = BlockTextureStore.load(FileUtil.getBlockTextureFolder(), BLOCK_ID).validated();
        if (restoredFaces.byteSize() <= 0) {
            throw new IllegalStateException("The generated block texture set was empty after save/reload.");
        }
        LOGGER.info("[AICRAFT_PRIMARY_RUNTIME] BLOCK_RELOAD_VERIFY_PASS id={} template={} textureBytes={}",
                placedData.getString("id"), placedData.getString("templateRegistryId"), restoredFaces.byteSize());
        runCommandRequired(server, "save-all flush");
    }

    private static Positions positions(ServerLevel level) {
        BlockPos spawn = level.getSharedSpawnPos();
        int y = Math.max(level.getMinBuildHeight() + 5,
                Math.min(spawn.getY(), level.getMaxBuildHeight() - 6));
        return new Positions(
                new BlockPos(spawn.getX() + 8, y, spawn.getZ() + 8),
                new BlockPos(spawn.getX() + 12, y, spawn.getZ() + 8),
                new BlockPos(spawn.getX() + 20, y, spawn.getZ() + 8));
    }

    private static BlockFaces createTextureFixture() throws Exception {
        BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int shade = ((x / 4) + (y / 4)) % 2 == 0 ? 0xFF777777 : 0xFF999999;
                image.setRGB(x, y, shade);
            }
        }
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        if (!ImageIO.write(image, "png", bytes)) {
            throw new IllegalStateException("Could not encode the deterministic 16x16 block texture fixture.");
        }
        return BlockFaces.of("material", bytes.toByteArray(),
                bytes.toByteArray(), bytes.toByteArray()).validated();
    }

    private static int runCommandResult(MinecraftServer server, String command) {
        try {
            var dispatcher = server.getCommands().getDispatcher();
            return dispatcher.execute(dispatcher.parse(command, server.createCommandSourceStack()));
        } catch (CommandSyntaxException error) {
            throw new IllegalStateException("Primary runtime debug command failed to parse: " + command, error);
        }
    }

    private static void runCommandRequired(MinecraftServer server, String command) {
        int result = runCommandResult(server, command);
        if (result < 1) throw new IllegalStateException("Primary runtime command failed: " + command);
        LOGGER.info("[AICRAFT_PRIMARY_RUNTIME] COMMAND_PASS command={} result={}", command, result);
    }
}
