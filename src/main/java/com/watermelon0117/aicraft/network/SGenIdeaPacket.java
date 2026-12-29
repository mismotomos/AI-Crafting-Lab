package com.watermelon0117.aicraft.network;

import com.watermelon0117.aicraft.AICraftingTable;
import com.watermelon0117.aicraft.common.ItemStackArray;
import com.watermelon0117.aicraft.common.RateLimitManager;
import com.watermelon0117.aicraft.gpt.ItemIdeas;
import com.watermelon0117.aicraft.gpt.delegate.IdeaGenerator;
import com.watermelon0117.aicraft.menu.AICraftingTableMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.net.ConnectException;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

public class SGenIdeaPacket implements CustomPacketPayload {
    private static final Set<UUID> ACTIVE_REQUESTS = ConcurrentHashMap.newKeySet();
    public static final Type<SGenIdeaPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(AICraftingTable.MODID, "generate_idea"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SGenIdeaPacket> STREAM_CODEC =
            StreamCodec.ofMember(SGenIdeaPacket::encode, SGenIdeaPacket::new);

    private final BlockPos pos;
    private final ItemStack[] recipe;
    private final String lang;
    private final String requestedOutputKind;

    public SGenIdeaPacket(BlockPos pos, ItemStackArray recipe, String lang) {
        this(pos, recipe, lang, "auto");
    }

    public SGenIdeaPacket(
            BlockPos pos, ItemStackArray recipe, String lang, String requestedOutputKind) {
        this.pos = pos;
        this.recipe = ItemStackArray.deepCopy(recipe).items;
        this.lang = lang;
        String requested = requestedOutputKind == null || requestedOutputKind.isBlank()
                ? "auto" : requestedOutputKind.trim().toLowerCase(java.util.Locale.ROOT);
        this.requestedOutputKind = "auto".equals(requested)
                ? "auto" : ItemIdeas.normalizeOutputKind(requested);
    }

    private SGenIdeaPacket(RegistryFriendlyByteBuf buf) {
        ItemStack[] recipe = new ItemStack[9];
        this.pos = buf.readBlockPos();
        for (int i = 0; i < 9; i++) {
            recipe[i] = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
        }
        this.recipe = recipe;
        this.lang = buf.readUtf(32);
        String requested = buf.readUtf(16).trim().toLowerCase(java.util.Locale.ROOT);
        this.requestedOutputKind = "auto".equals(requested)
                ? "auto" : ItemIdeas.normalizeOutputKind(requested);
    }

    private void encode(RegistryFriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
        for (int i = 0; i < 9; i++) {
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, recipe[i]);
        }
        buf.writeUtf(lang, 32);
        buf.writeUtf(requestedOutputKind, 16);
    }

    public void handle(IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && !player.level().isClientSide) {
            if (!(player.containerMenu instanceof AICraftingTableMenu menu) || !menu.isFor(pos)
                    || !menu.submittedRecipeMatches(recipe)) {
                return;
            }

            ItemStackArray serverRecipe = menu.copyInputGrid();
            int requestID = menu.beginIdeaRequest(serverRecipe);
            MinecraftServer server = player.getServer();
            if (requestID < 0) {
                sendRequestError(player, pos, serverRecipe, "A generation request is already running.");
                return;
            }
            if (server == null) {
                menu.failIdeaRequest(requestID, serverRecipe);
                return;
            }

            UUID playerID = player.getUUID();
            if (!ACTIVE_REQUESTS.add(playerID)) {
                menu.failIdeaRequest(requestID, serverRecipe);
                sendRequestError(player, pos, serverRecipe, "A generation request is already running.");
                return;
            }

            var limitResult = RateLimitManager.tryConsumeIdea(player);
            if (!limitResult.allowed()) {
                ACTIVE_REQUESTS.remove(playerID);
                menu.failIdeaRequest(requestID, serverRecipe);
                PacketHandler.sendToPlayer(CGenIdeaPacket.ideaRateLimit(
                        pos, serverRecipe.items, limitResult.retryAfterMillis()), player);
                return;
            }

            CompletableFuture<ItemIdeas> future;
            try {
                IdeaGenerator generator = new IdeaGenerator();
                future = generator.generate(
                        serverRecipe, lang, player.getStringUUID(), requestedOutputKind);
            } catch (Throwable error) {
                ACTIVE_REQUESTS.remove(playerID);
                if (menu.failIdeaRequest(requestID, serverRecipe)) {
                    sendRequestError(player, pos, serverRecipe, errorMessage(error));
                }
                return;
            }

            future.whenComplete((results, error) -> {
                ACTIVE_REQUESTS.remove(playerID);
                server.execute(() -> {
                    if (error == null) {
                        if (menu.completeIdeaRequest(requestID, serverRecipe, results)) {
                            PacketHandler.sendToPlayer(
                                    new CGenIdeaPacket(pos, serverRecipe.items, results, false, ""), player);
                        }
                    } else {
                        error.printStackTrace();
                        if (menu.failIdeaRequest(requestID, serverRecipe)) {
                            sendRequestError(player, pos, serverRecipe, errorMessage(error));
                        }
                    }
                });
            });
        }
    }

    private static void sendRequestError(ServerPlayer player, BlockPos pos, ItemStackArray recipe, String message) {
        PacketHandler.sendToPlayer(new CGenIdeaPacket(
                pos, recipe.items, new ItemIdeas(), true, message), player);
    }

    private static String errorMessage(Throwable error) {
        Throwable current = error;
        while (current != null) {
            if (current instanceof ConnectException) {
                return "Unable to connect to the server. Please check your internet connection or try again later.";
            }
            if (current.getMessage() != null && !current.getMessage().isBlank()) {
                return current.getMessage();
            }
            current = current.getCause();
        }
        return "Unknown error";
    }

    @Override
    public Type<SGenIdeaPacket> type() {
        return TYPE;
    }
}
