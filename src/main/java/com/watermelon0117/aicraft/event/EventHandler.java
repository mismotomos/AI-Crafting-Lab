package com.watermelon0117.aicraft.event;

import com.watermelon0117.aicraft.AICraftingTable;
import com.watermelon0117.aicraft.blocks.MyCraftingTableBlock;
import com.watermelon0117.aicraft.commands.AICraftDebugCommand;
import com.watermelon0117.aicraft.commands.GenerateCommand;
import com.watermelon0117.aicraft.commands.RemoveItemCommand;
import com.watermelon0117.aicraft.common.AICraftingTableCommonConfigs;
import com.watermelon0117.aicraft.common.BlockTextureStore;
import com.watermelon0117.aicraft.common.FileUtil;
import com.watermelon0117.aicraft.common.RecipeManager;
import com.watermelon0117.aicraft.common.RuntimeSmokeTest;
import com.watermelon0117.aicraft.common.SpecialItemManager;
import com.watermelon0117.aicraft.common.TextureManager;
import com.watermelon0117.aicraft.gpt.opanai.OpenAIChatClient;
import com.watermelon0117.aicraft.gpt.opanai.OpenAIImageClient;
import com.watermelon0117.aicraft.gpt.RuntimeImplementationCatalog;
import com.watermelon0117.aicraft.network.CAddBlockTexturePacket;
import com.watermelon0117.aicraft.network.CSyncRecipesPacket;
import com.watermelon0117.aicraft.network.CSyncSpecialItemsPacket;
import com.watermelon0117.aicraft.network.PacketHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.CommandEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

@EventBusSubscriber(modid = AICraftingTable.MODID)
public class EventHandler {
    @SubscribeEvent
    public static void playerLoggedInEvent(PlayerEvent.PlayerLoggedInEvent event) {}

    @SubscribeEvent
    public static void CommandEvent(CommandEvent event) {}

    @SubscribeEvent
    public static void EntityJoinLevelEvent(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof Player && !event.getEntity().level().isClientSide
                && !AICraftingTableCommonConfigs.useOpenAI) {
            // The UI reports the local-key requirement when the player starts an AI request.
        }
    }

    @SubscribeEvent
    public static void useVanillaCraftingTable(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide || !event.getLevel().getBlockState(event.getPos()).is(Blocks.CRAFTING_TABLE)) return;
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(MyCraftingTableBlock.createMenuProvider(event.getLevel(), event.getPos()), event.getPos());
            serverPlayer.awardStat(Stats.INTERACT_WITH_CRAFTING_TABLE);
            event.setCancellationResult(InteractionResult.CONSUME);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void registerCommands(RegisterCommandsEvent event) {
        RemoveItemCommand.register(event.getDispatcher(), event.getBuildContext());
        GenerateCommand.register(event.getDispatcher());
        AICraftDebugCommand.register(event.getDispatcher());
    }

    @SubscribeEvent
    public static void onServerStart(ServerAboutToStartEvent event) {
        SpecialItemManager.ServerSide.init(event.getServer());
        RecipeManager.ServerSide.init(event.getServer());
        // Build the immutable all-mod Item/Block descriptor index after registration.
        RuntimeImplementationCatalog.refresh();
        String key = AICraftingTableCommonConfigs.OPENAI_API_KEY.get();
        AICraftingTableCommonConfigs.useOpenAI = key != null && !key.isBlank();
        if (AICraftingTableCommonConfigs.useOpenAI) {
            OpenAIChatClient.apiKey = key.trim();
            OpenAIImageClient.apiKey = key.trim();
        }
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        if (RuntimeSmokeTest.enabled()) {
            // Run after registries, commands and the supplied test world are ready.
            event.getServer().execute(() -> RuntimeSmokeTest.run(event.getServer()));
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PacketHandler.sendSpecialItemsToPlayer(SpecialItemManager.ServerSide.data().data, player);
            PacketHandler.sendRecipesToPlayer(RecipeManager.ServerSide.data().recipes, player);
            var server = player.getServer();
            TextureManager.loadFromFileAsync().thenAccept(map -> {
                if (server != null) {
                    server.execute(() -> {
                        if (!player.isRemoved() && player.getServer() == server) {
                            TextureManager.sendToPlayer(player, map);
                        }
                    });
                }
            });
            if (server != null) {
                BlockTextureStore.loadAllAsync(FileUtil.getBlockTextureFolder()).thenAccept(blocks ->
                        server.execute(() -> {
                            if (!player.isRemoved() && player.getServer() == server) {
                                blocks.forEach((id, faces) -> {
                                    try {
                                        PacketHandler.sendToPlayer(new CAddBlockTexturePacket(id, faces), player);
                                    } catch (IllegalArgumentException oversized) {
                                        // An oversized legacy face set is skipped rather than disconnecting a joining player.
                                    }
                                });
                            }
                        }));
            }
        }
    }
}
