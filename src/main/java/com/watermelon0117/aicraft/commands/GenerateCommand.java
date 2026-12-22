package com.watermelon0117.aicraft.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.logging.LogUtils;
import com.watermelon0117.aicraft.common.GeneratedInstaller;
import com.watermelon0117.aicraft.common.ItemStackArray;
import com.watermelon0117.aicraft.common.RecipeManager;
import com.watermelon0117.aicraft.common.SpecialItemManager;
import com.watermelon0117.aicraft.gpt.GeneratedBlock;
import com.watermelon0117.aicraft.gpt.GeneratedItem;
import com.watermelon0117.aicraft.gpt.GeneratedResult;
import com.watermelon0117.aicraft.gpt.GenerationException;
import com.watermelon0117.aicraft.gpt.ItemIdSanitizer;
import com.watermelon0117.aicraft.gpt.delegate.ItemGenerator;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;

import java.io.IOException;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

/** Admin commands for generating a result without a crafting recipe, primarily for in-game testing. */
public final class GenerateCommand {
    private static final SimpleCommandExceptionType BAD_NAME =
            new SimpleCommandExceptionType(Component.translatable("error.aicraft.bad_name"));
    private static final SimpleCommandExceptionType IN_PROGRESS =
            new SimpleCommandExceptionType(Component.translatable("error.aicraft.in_progress"));
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final ItemGenerator GENERATOR = new ItemGenerator();
    private static final Set<String> IN_FLIGHT = ConcurrentHashMap.newKeySet();

    @FunctionalInterface
    private interface Request {
        CompletableFuture<GeneratedResult> send(String id, String name, String user);
    }

    private GenerateCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(literal("aicraft")
                .requires(source -> source.hasPermission(2))
                .then(literal("generateBlock")
                        .then(argument("name", StringArgumentType.greedyString())
                                .executes(context -> generate(context.getSource(),
                                        StringArgumentType.getString(context, "name"),
                                        GenerateCommand::requestBlock))))
                .then(literal("generateItem")
                        .then(argument("name", StringArgumentType.greedyString())
                                .executes(context -> generate(context.getSource(),
                                        StringArgumentType.getString(context, "name"),
                                        GenerateCommand::requestItem)))));
    }

    private static CompletableFuture<GeneratedResult> requestBlock(String id, String name, String user) {
        return GENERATOR.generate(id, name, new ItemStackArray(), user)
                .thenApply(GenerateCommand::requireBlock);
    }

    private static CompletableFuture<GeneratedResult> requestItem(String id, String name, String user) {
        return GENERATOR.generate(id, name, new ItemStackArray(), user)
                .thenApply(GenerateCommand::requireItem);
    }

    private static GeneratedBlock requireBlock(GeneratedItem generated) {
        if (generated == null || generated.generatedBlock() == null) {
            throw new GenerationException(Component.translatable("error.aicraft.came_out_item"));
        }
        return generated.generatedBlock();
    }

    private static GeneratedItem requireItem(GeneratedItem generated) {
        if (generated == null || generated.itemStack() == null || generated.itemStack().isEmpty()
                || generated.generatedBlock() != null) {
            throw new GenerationException(Component.literal(
                    "The AI selected a block for generateItem. Use /aicraft generateBlock instead."));
        }
        return generated;
    }

    private static int generate(CommandSourceStack source, String requestedName, Request request)
            throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        MinecraftServer server = player.getServer();
        if (server == null) {
            throw BAD_NAME.create();
        }
        String id = safeFileId(requestedName);
        if (id.isBlank()) {
            throw BAD_NAME.create();
        }
        if (!IN_FLIGHT.add(id)) {
            throw IN_PROGRESS.create();
        }

        try {
            SpecialItemManager items = SpecialItemManager.get(player.level());
            boolean exists = items.hasItem(id);
            String displayName = exists ? items.getItem(id).getHoverName().getString()
                    : requestedName.trim();
            source.sendSuccess(() -> Component.literal((exists ? "Regenerating " : "Generating ")
                    + id + "..."), false);

            request.send(id, displayName, player.getStringUUID())
                    .whenComplete((generated, error) -> {
                        try {
                            server.execute(() -> {
                                IN_FLIGHT.remove(id);
                                apply(server, player.getUUID(), player.getName().getString(),
                                        id, displayName, generated, error);
                            });
                        } catch (RuntimeException stoppedServer) {
                            IN_FLIGHT.remove(id);
                            LOGGER.warn("Could not deliver generated result {} because its server stopped.", id,
                                    stoppedServer);
                        }
                    });
        } catch (RuntimeException error) {
            IN_FLIGHT.remove(id);
            throw error;
        }
        return 1;
    }

    private static String safeFileId(String name) {
        String cleaned = ItemIdSanitizer.sanitize(name);
        if (cleaned == null) return "";
        String id = cleaned.trim().toLowerCase(Locale.ROOT)
                .replaceAll("[ .+\\-]+", "_")
                .replaceAll("_+", "_")
                .replaceAll("^_+|_+$", "");
        return id.length() > 64 ? id.substring(0, 64).replaceAll("_+$", "") : id;
    }

    private static void apply(MinecraftServer server, UUID playerId, String originalPlayerName,
                              String id, String name, GeneratedResult generated, Throwable error) {
        if (error != null) {
            fail(server, playerId, id, error);
            return;
        }

        ServerPlayer player = server.getPlayerList().getPlayer(playerId);
        ItemStack stack;
        try {
            stack = installFor(server, id, name, generated);
        } catch (IOException | RuntimeException installError) {
            fail(server, playerId, id, installError);
            return;
        }

        if (player == null) {
            LOGGER.info("Generated {} for {}, who has left; it remains in the world creative catalogue.",
                    id, originalPlayerName);
            return;
        }

        ItemStack given = stack.copyWithCount(stack.getMaxStackSize());
        if (!player.getInventory().add(given)) {
            player.drop(given, false);
        }
        player.sendSystemMessage(Component.literal("Generated " + id + describe(generated, stack)));
    }

    private static ItemStack installFor(MinecraftServer server, String id, String name,
                                        GeneratedResult generated) throws IOException {
        if (generated == null) {
            throw new IllegalStateException("The generator returned no result.");
        }
        ItemStack stack = GeneratedInstaller.install(id, name, generated);
        SpecialItemManager.get(server.overworld()).put(stack);
        RecipeManager.get().updateItem(stack);
        return stack;
    }

    private static String describe(GeneratedResult generated, ItemStack stack) {
        if (generated instanceof GeneratedBlock block) {
            return " (" + block.shape().name().toLowerCase(Locale.ROOT)
                    + ", " + block.tool().getSerializedName()
                    + ", " + block.hardness().getSerializedName()
                    + ", light " + block.light().getSerializedName()
                    + ", sound " + block.sound().getSerializedName()
                    + (block.flammable() ? ", flammable" : "") + ")";
        }
        if (generated instanceof GeneratedItem item && item.itemStack() != null) {
            return " (" + stack.getHoverName().getString() + ")";
        }
        return "";
    }

    private static void fail(MinecraftServer server, UUID playerId, String id, Throwable error) {
        LOGGER.error("Could not generate {}", id, error);
        ServerPlayer player = server.getPlayerList().getPlayer(playerId);
        if (player != null) {
            player.sendSystemMessage(Component.translatable(
                    "error.aicraft.could_not_generate", id, GenerationException.describe(error))
                    .withStyle(ChatFormatting.RED));
        }
    }
}
