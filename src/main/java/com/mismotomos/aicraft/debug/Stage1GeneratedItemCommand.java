package com.mismotomos.aicraft.debug;

import com.mismotomos.aicraft.output.Stage1GeneratedItemFactory;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * Permission-gated smoke commands for the neutral Stage 1 output slice.
 * This is a diagnostic route, not a replacement for the crafting-table flow.
 */
@EventBusSubscriber(modid = "aicraft")
public final class Stage1GeneratedItemCommand {
    private Stage1GeneratedItemCommand() {
    }

    @SubscribeEvent
    public static void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("aicraft_stage1_output")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("create").executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    Stage1GeneratedItemFactory.Request request =
                            Stage1GeneratedItemFactory.Request.diagnostic(
                                    "AICraft Generated Item",
                                    "aicraft:diagnostic/manual_create",
                                    "minecraft:paper",
                                    player.serverLevel().getGameTime());
                    Stage1GeneratedItemFactory.GeneratedOutput generated =
                            Stage1GeneratedItemFactory.create(player.serverLevel(), request);

                    ItemStack output = generated.stack();
                    if (!player.getInventory().add(output)) {
                        context.getSource().sendFailure(
                                Component.literal("AICraft output created and verified, but inventory is full."));
                        return 0;
                    }

                    Stage1GeneratedItemFactory.Inspection check = generated.inspection();
                    context.getSource().sendSuccess(() -> Component.literal(
                            "AICraft CREATE+VERIFY PASS: " + check.generatedId()
                                    + " | " + check.templateRegistryId()
                                    + " | " + check.displayName()), false);
                    return 1;
                }))
                .then(Commands.literal("verify").executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    Stage1GeneratedItemFactory.Inspection check =
                            Stage1GeneratedItemFactory.inspect(player.getMainHandItem());
                    if (!check.valid()) {
                        context.getSource().sendFailure(
                                Component.literal("AICraft VERIFY FAIL: " + check.reason()));
                        return 0;
                    }
                    context.getSource().sendSuccess(() -> Component.literal(
                            "AICraft VERIFY PASS: " + check.generatedId()
                                    + " | recipe " + check.recipeId()
                                    + " | template " + check.templateRegistryId()
                                    + " | " + check.displayName()), false);
                    return 1;
                })));
    }
}
