package com.watermelon0117.aicraft.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.watermelon0117.aicraft.common.ItemStackArray;
import com.watermelon0117.aicraft.gpt.GeneratedItemClassRegistry;
import com.watermelon0117.aicraft.gpt.ItemMechanicValidator;
import com.watermelon0117.aicraft.gpt.opanai.RecipeShapeMatcher;
import com.watermelon0117.aicraft.menu.AICraftingTableMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import static net.minecraft.commands.Commands.literal;
import static net.minecraft.commands.Commands.argument;

public final class AICraftDebugCommand {
    private AICraftDebugCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        var debug = literal("debug")
                .then(literal("held").executes(context ->
                        inspectHeld(context.getSource().getPlayerOrException())))
                .then(literal("grid").executes(context ->
                        inspectGrid(context.getSource().getPlayerOrException())))
                .then(literal("registry").executes(context ->
                        showRegistry(context.getSource())))
                .then(literal("selftest").executes(context ->
                        runSelfTests(context.getSource())))
                .then(literal("concept")
                        .then(argument("name", StringArgumentType.greedyString())
                                .executes(context -> inspectConcept(
                                        context.getSource(),
                                        StringArgumentType.getString(context, "name")))));

        dispatcher.register(literal("aicraft")
                .requires(sourceStack -> sourceStack.hasPermission(2))
                .then(debug));
    }


    private static int inspectConcept(CommandSourceStack source, String concept) {
        ItemMechanicValidator.IdeaInspection result = ItemMechanicValidator.inspectIdea(concept);
        source.sendSuccess(() -> Component.literal("Concept: " + concept), false);
        source.sendSuccess(() -> Component.literal("Mechanic required: " + result.mechanicRequired()), false);
        source.sendSuccess(() -> Component.literal("Mechanic verified: " + result.mechanicVerified())
                .withStyle(result.mechanicVerified() ? ChatFormatting.GREEN : ChatFormatting.RED), false);
        source.sendSuccess(() -> Component.literal("Details: " + result.description()), false);
        return result.mechanicVerified() ? 1 : 0;
    }

    private static int inspectHeld(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (stack.isEmpty()) {
            player.sendSystemMessage(Component.literal("Main hand is empty.").withStyle(ChatFormatting.YELLOW));
            return 0;
        }

        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        ItemMechanicValidator.Inspection inspection = ItemMechanicValidator.inspect(stack);
        player.sendSystemMessage(Component.literal("Registry ID: " + id));
        player.sendSystemMessage(Component.literal("Java class: " + stack.getItem().getClass().getName()));
        player.sendSystemMessage(Component.literal("Mechanics found: " + inspection.hasMechanics())
                .withStyle(inspection.hasMechanics() ? ChatFormatting.GREEN : ChatFormatting.RED));
        player.sendSystemMessage(Component.literal("Mechanics: " + inspection.description()));
        player.sendSystemMessage(Component.literal("Durability: " + stack.getDamageValue() + "/" + stack.getMaxDamage()));
        player.sendSystemMessage(Component.literal("Components: " + stack.getComponents()));
        player.sendSystemMessage(Component.literal("Custom data: " + stack.getOrDefault(
                net.minecraft.core.component.DataComponents.CUSTOM_DATA,
                net.minecraft.world.item.component.CustomData.EMPTY).copyTag()));
        return 1;
    }

    private static int inspectGrid(ServerPlayer player) {
        if (!(player.containerMenu instanceof AICraftingTableMenu menu)) {
            player.sendSystemMessage(Component.literal("Open the AI Crafting Table first.").withStyle(ChatFormatting.RED));
            return 0;
        }

        ItemStackArray recipe = menu.copyInputGrid();
        String[] names = recipe.getDisplayNames();
        String[] details = recipe.getDetailedDescriptions();
        player.sendSystemMessage(Component.literal("Crafting grid diagnostics:"));
        for (int i = 0; i < 9; i++) {
            player.sendSystemMessage(Component.literal(i + ": " + names[i] + " | " + details[i]));
        }
        RecipeShapeMatcher.Match match = RecipeShapeMatcher.match(recipe);
        player.sendSystemMessage(Component.literal(match == null
                ? "Shape: no known tool/armor pattern"
                : "Shape: " + match.shapeName() + " | materials: " + match.material())
                .withStyle(match == null ? ChatFormatting.GRAY : ChatFormatting.GREEN));
        return 1;
    }

    private static int showRegistry(CommandSourceStack source) {
        int itemCount = BuiltInRegistries.ITEM.size();
        int blockCount = 0;
        for (var block : BuiltInRegistries.BLOCK) {
            if (block.asItem() != Items.AIR) blockCount++;
        }
        final int placeableBlockCount = blockCount;
        source.sendSuccess(() -> Component.literal("Live registry: " + itemCount
                + " items; " + placeableBlockCount + " placeable blocks; "
                + GeneratedItemClassRegistry.getImplementations().size() + " legacy factories."), false);
        return 1;
    }

    private static int runSelfTests(CommandSourceStack source) {
        ItemStack[] mixedPickaxe = {
                new ItemStack(Items.IRON_INGOT), new ItemStack(Items.GOLD_INGOT), new ItemStack(Items.DIAMOND),
                ItemStack.EMPTY, new ItemStack(Items.STICK), ItemStack.EMPTY,
                ItemStack.EMPTY, new ItemStack(Items.BLAZE_ROD), ItemStack.EMPTY
        };
        ItemStack[] wrongHandlePosition = {
                new ItemStack(Items.IRON_INGOT), new ItemStack(Items.GOLD_INGOT), new ItemStack(Items.DIAMOND),
                ItemStack.EMPTY, ItemStack.EMPTY, new ItemStack(Items.STICK),
                ItemStack.EMPTY, new ItemStack(Items.STICK), ItemStack.EMPTY
        };

        RecipeShapeMatcher.Match mixed = RecipeShapeMatcher.match(mixedPickaxe);
        boolean mixedPassed = mixed != null && "Pickaxe".equals(mixed.shapeName());
        boolean wrongPassed = RecipeShapeMatcher.match(wrongHandlePosition) == null;

        ItemMechanicValidator.IdeaInspection decorativeWings =
                ItemMechanicValidator.inspectIdeaOnStack("Decorative Wings", new ItemStack(Items.LEATHER_CHESTPLATE));
        boolean decorativePassed = decorativeWings.mechanicRequired() && !decorativeWings.mechanicVerified();
        ItemMechanicValidator.IdeaInspection functionalWings =
                ItemMechanicValidator.inspectIdeaOnStack("Functional Wings", new ItemStack(Items.ELYTRA));
        boolean functionalPassed = functionalWings.mechanicRequired() && functionalWings.mechanicVerified();
        ItemMechanicValidator.IdeaInspection poweredWings =
                ItemMechanicValidator.inspectIdeaOnStack("Powered Wings", new ItemStack(Items.ELYTRA));
        boolean combinedMechanicsPassed = poweredWings.mechanicRequired() && !poweredWings.mechanicVerified();

        boolean[] checks = {mixedPassed, wrongPassed, decorativePassed, functionalPassed, combinedMechanicsPassed};
        String[] labels = {"Mixed-material ItemStack pickaxe", "Reject handle in wrong slot",
                "Decorative wings are RED", "Elytra-backed functional wings are VERIFIED",
                "Powered wings require flight AND energy on the same stack"};
        int passedCount = 0;
        for (int i = 0; i < checks.length; i++) {
            final boolean passed = checks[i];
            final String label = labels[i];
            if (passed) passedCount++;
            source.sendSuccess(() -> Component.literal(label + ": " + (passed ? "PASS" : "FAIL"))
                    .withStyle(passed ? ChatFormatting.GREEN : ChatFormatting.RED), false);
        }
        final int totalPassed = passedCount;
        source.sendSuccess(() -> Component.literal("Self-test result: " + totalPassed + "/" + checks.length + " PASS")
                .withStyle(totalPassed == checks.length ? ChatFormatting.GREEN : ChatFormatting.RED), false);
        return totalPassed == checks.length ? 1 : 0;
    }
}
