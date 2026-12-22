package com.watermelon0117.aicraft.network;

import com.watermelon0117.aicraft.common.RecipeManager;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.HandlerThread;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class PacketHandler {
    // v5 adds bounded source-block face snapshots to the idea-selection payload.
    private static final String PROTOCOL_VERSION = "5";
    private static final int SYNC_ENTRIES_PER_PACKET = 8;

    private PacketHandler() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION)
                .optional()
                .executesOn(HandlerThread.MAIN);

        registrar.playToServer(SSelectIdeaPacket.TYPE, SSelectIdeaPacket.STREAM_CODEC, SSelectIdeaPacket::handle)
                .playToServer(SGenIdeaPacket.TYPE, SGenIdeaPacket.STREAM_CODEC, SGenIdeaPacket::handle)
                .playToClient(CGenIdeaPacket.TYPE, CGenIdeaPacket.STREAM_CODEC, CGenIdeaPacket::handle)
                .playToServer(SPlaceRecipePacket.TYPE, SPlaceRecipePacket.STREAM_CODEC, SPlaceRecipePacket::handle)
                .playToClient(CPlaceGhostRecipePacket.TYPE, CPlaceGhostRecipePacket.STREAM_CODEC, CPlaceGhostRecipePacket::handle)
                .playToClient(CSyncSpecialItemsPacket.TYPE, CSyncSpecialItemsPacket.STREAM_CODEC, CSyncSpecialItemsPacket::handle)
                .playToClient(CSendAllTexturePacket.TYPE, CSendAllTexturePacket.STREAM_CODEC, CSendAllTexturePacket::handle)
                .playToClient(CAddTexturePacket.TYPE, CAddTexturePacket.STREAM_CODEC, CAddTexturePacket::handle)
                .playToClient(CAddBlockTexturePacket.TYPE, CAddBlockTexturePacket.STREAM_CODEC, CAddBlockTexturePacket::handle)
                .playToClient(CSyncRecipesPacket.TYPE, CSyncRecipesPacket.STREAM_CODEC, CSyncRecipesPacket::handle);
    }

    public static void sendToServer(CustomPacketPayload msg) {
        PacketDistributor.sendToServer(msg);
    }

    public static void sendToPlayer(CustomPacketPayload msg, ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, msg);
    }

    public static void sendToAllClients(CustomPacketPayload msg) {
        PacketDistributor.sendToAllPlayers(msg);
    }

    /**
     * Sends recipe data in bounded chunks. The first chunk replaces the
     * client cache; following chunks append to that same snapshot.
     */
    public static void sendRecipesToPlayer(List<RecipeManager.Recipe> recipes, ServerPlayer player) {
        if (recipes.isEmpty()) {
            sendToPlayer(new CSyncRecipesPacket(List.of(), true), player);
            return;
        }
        for (int start = 0; start < recipes.size(); start += SYNC_ENTRIES_PER_PACKET) {
            int end = Math.min(start + SYNC_ENTRIES_PER_PACKET, recipes.size());
            sendToPlayer(new CSyncRecipesPacket(recipes.subList(start, end), start == 0), player);
        }
    }

    public static void sendRecipesToAllClients(List<RecipeManager.Recipe> recipes) {
        if (recipes.isEmpty()) {
            sendToAllClients(new CSyncRecipesPacket(List.of(), true));
            return;
        }
        for (int start = 0; start < recipes.size(); start += SYNC_ENTRIES_PER_PACKET) {
            int end = Math.min(start + SYNC_ENTRIES_PER_PACKET, recipes.size());
            sendToAllClients(new CSyncRecipesPacket(recipes.subList(start, end), start == 0));
        }
    }

    /**
     * Sends special generated items in bounded chunks while preserving a
     * deterministic order for each synchronization batch.
     */
    public static void sendSpecialItemsToPlayer(Map<String, ItemStack> items, ServerPlayer player) {
        List<Map.Entry<String, ItemStack>> entries = new ArrayList<>(items.entrySet());
        if (entries.isEmpty()) {
            sendToPlayer(new CSyncSpecialItemsPacket(Map.of(), true), player);
            return;
        }
        for (int start = 0; start < entries.size(); start += SYNC_ENTRIES_PER_PACKET) {
            int end = Math.min(start + SYNC_ENTRIES_PER_PACKET, entries.size());
            sendToPlayer(new CSyncSpecialItemsPacket(copyEntries(entries, start, end), start == 0), player);
        }
    }

    public static void sendSpecialItemsToAllClients(Map<String, ItemStack> items) {
        List<Map.Entry<String, ItemStack>> entries = new ArrayList<>(items.entrySet());
        if (entries.isEmpty()) {
            sendToAllClients(new CSyncSpecialItemsPacket(Map.of(), true));
            return;
        }
        for (int start = 0; start < entries.size(); start += SYNC_ENTRIES_PER_PACKET) {
            int end = Math.min(start + SYNC_ENTRIES_PER_PACKET, entries.size());
            sendToAllClients(new CSyncSpecialItemsPacket(copyEntries(entries, start, end), start == 0));
        }
    }

    private static Map<String, ItemStack> copyEntries(
            List<Map.Entry<String, ItemStack>> entries, int start, int end) {
        Map<String, ItemStack> chunk = new LinkedHashMap<>();
        for (int index = start; index < end; index++) {
            Map.Entry<String, ItemStack> entry = entries.get(index);
            chunk.put(entry.getKey(), entry.getValue().copy());
        }
        return chunk;
    }
}
