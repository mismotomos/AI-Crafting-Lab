package com.watermelon0117.aicraft.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.watermelon0117.aicraft.gpt.GeneratedItemClassRegistry;
import com.watermelon0117.aicraft.gpt.opanai.RecipeShapeMatcher;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

public final class AICraftingDebugCommand {
    private AICraftingDebugCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(literal("aicraft")
                .then(literal("debug").requires(source -> source.hasPermission(2))
                        .then(literal("selftest").executes(context -> selfTest(context.getSource())))
                        .then(literal("catalogue").executes(context -> catalogue(context.getSource())))
                        .then(literal("inspect").executes(context -> inspect(context.getSource())))
                        .then(literal("mechanic")
                                .then(argument("concept", StringArgumentType.greedyString())
                                        .executes(context -> mechanic(
                                                context.getSource(),
                                                StringArgumentType.getString(context, "concept")))))));
    }

    private static int selfTest(CommandSourceStack source) {
        java.util.List<String> tests = RecipeShapeMatcher.runSelfTests();
        int passed = 0;
        for (String result : tests) {
            boolean ok = result.endsWith("PASS");
            if (ok) passed++;
            source.sendSuccess(() -> Component.literal("[AI Crafting] " + result)
                    .withStyle(ok ? ChatFormatting.GREEN : ChatFormatting.RED), false);
        }
        final int passedCount = passed;
        final int total = tests.size();
        source.sendSuccess(() -> Component.literal("Recipe-shape self-test: " + passedCount + "/" + total)
                .withStyle(passedCount == total ? ChatFormatting.GREEN : ChatFormatting.RED), false);
        return passedCount == total ? 1 : 0;
    }

    private static int catalogue(CommandSourceStack source) {
        int items = BuiltInRegistries.ITEM.size();
        int blocks = BuiltInRegistries.BLOCK.size();
        source.sendSuccess(() -> Component.literal("Loaded registry catalogue: "
                + items + " items; " + blocks + " blocks with live registration discovery.")
                .withStyle(ChatFormatting.AQUA), false);
        return items + blocks;
    }

    private static int inspect(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ItemStack stack = player.getMainHandItem();
        String description = GeneratedItemClassRegistry.describeStack(stack, 0);
        source.sendSuccess(() -> Component.literal(description).withStyle(ChatFormatting.GRAY), false);
        return stack.isEmpty() ? 0 : 1;
    }

    private static int mechanic(CommandSourceStack source, String concept) {
        GeneratedItemClassRegistry.MechanicCheck result =
                GeneratedItemClassRegistry.checkConceptMechanic(concept);
        source.sendSuccess(() -> Component.literal(result.description())
                .withStyle(result.available() ? ChatFormatting.GREEN : ChatFormatting.RED), false);
        return result.available() ? 1 : 0;
    }
}
