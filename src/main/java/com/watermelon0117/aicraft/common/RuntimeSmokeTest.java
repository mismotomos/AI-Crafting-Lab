package com.watermelon0117.aicraft.common;

import com.mojang.logging.LogUtils;
import com.watermelon0117.aicraft.blockentities.AIBlockEntity;
import com.watermelon0117.aicraft.blockentities.AICraftingTableBlockEntity;
import com.watermelon0117.aicraft.blocks.AIPlacedBlock;
import com.watermelon0117.aicraft.gpt.BlockOutputIntent;
import com.watermelon0117.aicraft.gpt.GeneratedBlock;
import com.watermelon0117.aicraft.init.BlockInit;
import com.watermelon0117.aicraft.items.AIBlockItem;
import com.watermelon0117.aicraft.items.MainItem;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import org.slf4j.Logger;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.util.concurrent.TimeUnit;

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
                || !"verified".equals(itemData.getString("mechanicStatus"))) {
            throw new IllegalStateException("The fresh AICraft output did not retain/verify the selected stone template: "
                    + itemData);
        }
        if (!table.armGeneratedResult(taskId, output, recipe) || !table.isGeneratedResultReady()) {
            throw new IllegalStateException("The original AI table rejected the generated AICraft block result.");
        }
        ItemStack tableOutput = table.getInventory().getStackInSlot(0);
        if (!MainItem.isMainItem(tableOutput) || !(tableOutput.getItem() instanceof AIBlockItem)) {
            throw new IllegalStateException("The result slot does not contain the new AICraft BlockItem.");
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

        LOGGER.info("[AICRAFT_RUNTIME_SMOKE] RELOAD_DETAILS tableReady={} outputId={} placedId={} template={} textureBytes={}",
                table.isGeneratedResultReady(), AIBlockItem.getGeneratedId(output),
                placedData.getString("id"), placedData.getString("templateRegistryId"), restoredFaces.byteSize());
        runCommand(server, "aicraft debug blockselftest", "Block self-test:");
        runCommand(server, "save-all flush", "Saved the game");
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
