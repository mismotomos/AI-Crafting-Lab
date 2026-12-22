package com.watermelon0117.aicraft.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.watermelon0117.aicraft.common.ItemStackArray;
import com.watermelon0117.aicraft.common.BlockFaces;
import com.watermelon0117.aicraft.common.BlockTextureStore;
import com.watermelon0117.aicraft.common.FileUtil;
import com.watermelon0117.aicraft.blocks.AIBlockShape;
import com.watermelon0117.aicraft.init.BlockInit;
import com.watermelon0117.aicraft.items.AIBlockItem;
import com.watermelon0117.aicraft.gpt.GeneratedItemClassRegistry;
import com.watermelon0117.aicraft.gpt.ItemMechanicValidator;
import com.watermelon0117.aicraft.gpt.opanai.RecipeShapeMatcher;
import com.watermelon0117.aicraft.menu.AICraftingTableMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.Items;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.Map;

import static net.minecraft.commands.Commands.literal;
import static net.minecraft.commands.Commands.argument;

public final class AICraftDebugCommand {
    private AICraftDebugCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        var debug = literal("debug")
                .then(literal("held").executes(context ->
                        inspectHeld(context.getSource().getPlayerOrException())))
                .then(literal("specialbook").executes(context ->
                        inspectSpecialBook(context.getSource().getPlayerOrException())))
                .then(literal("grid").executes(context ->
                        inspectGrid(context.getSource().getPlayerOrException())))
                .then(literal("registry").executes(context ->
                        showRegistry(context.getSource())))
                .then(literal("implementation")
                        .then(argument("id", StringArgumentType.greedyString())
                                .executes(context -> inspectImplementation(
                                        context.getSource(),
                                        StringArgumentType.getString(context, "id")))))
                .then(literal("selftest").executes(context ->
                        runSelfTests(context.getSource())))
                .then(literal("blockselftest").executes(context ->
                        runBlockSelfTests(context.getSource())))
                .then(literal("blocktextures").executes(context ->
                        inspectBlockTextures(context.getSource())))
                .then(literal("blockheld").executes(context ->
                        inspectHeldBlock(context.getSource().getPlayerOrException())))
                .then(literal("concept")
                        .then(argument("name", StringArgumentType.greedyString())
                                .executes(context -> inspectConcept(
                                        context.getSource(),
                                        StringArgumentType.getString(context, "name")))));

        dispatcher.register(literal("aicraft")
                .requires(sourceStack -> sourceStack.hasPermission(2))
                .then(debug));
    }



    private static int inspectImplementation(CommandSourceStack source, String rawId) {
        ResourceLocation id = ResourceLocation.tryParse(rawId);
        if (id == null) {
            source.sendFailure(Component.literal("Invalid namespaced ID: " + rawId));
            return 0;
        }

        ItemStack itemStack = BuiltInRegistries.ITEM.getOptional(id)
                .map(ItemStack::new).orElse(ItemStack.EMPTY);
        if (!itemStack.isEmpty()) {
            Item item = itemStack.getItem();
            boolean allowed = GeneratedItemClassRegistry.isAllowedItemImplementation(item);
            ItemMechanicValidator.Inspection inspection = ItemMechanicValidator.inspect(itemStack);
            source.sendSuccess(() -> Component.literal("ITEM " + id + " | safe candidate=" + allowed)
                    .withStyle(allowed ? ChatFormatting.GREEN : ChatFormatting.RED), false);
            source.sendSuccess(() -> Component.literal("Class: " + item.getClass().getName()), false);
            source.sendSuccess(() -> Component.literal("Components: " + itemStack.getComponents()), false);
            source.sendSuccess(() -> Component.literal("Effective attributes: " + itemStack.getAttributeModifiers()), false);
            source.sendSuccess(() -> Component.literal("Mechanics: " + inspection.description()), false);
            return allowed ? 1 : 0;
        }

        var block = BuiltInRegistries.BLOCK.getOptional(id).orElse(null);
        if (block != null) {
            boolean allowed = GeneratedItemClassRegistry.isAllowedBlockImplementation(block);
            var state = block.defaultBlockState();
            source.sendSuccess(() -> Component.literal("BLOCK " + id + " | safe candidate=" + allowed)
                    .withStyle(allowed ? ChatFormatting.GREEN : ChatFormatting.RED), false);
            source.sendSuccess(() -> Component.literal("Class: " + block.getClass().getName()), false);
            source.sendSuccess(() -> Component.literal("Properties: " + state.getValues()), false);
            source.sendSuccess(() -> Component.literal("Placeable: " + (block.asItem() != Items.AIR)), false);
            return allowed ? 1 : 0;
        }

        source.sendFailure(Component.literal("No registered item or block with ID: " + id));
        return 0;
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
        player.sendSystemMessage(Component.literal("Effective attributes: " + stack.getAttributeModifiers()));
        player.sendSystemMessage(Component.literal("Special book modifier tag: "
                + stack.is(ItemStackArray.SPECIAL_BOOK_MODIFIERS))
                .withStyle(stack.is(ItemStackArray.SPECIAL_BOOK_MODIFIERS)
                        ? ChatFormatting.AQUA : ChatFormatting.GRAY));
        player.sendSystemMessage(Component.literal("Active enchantments: "
                + stack.getOrDefault(net.minecraft.core.component.DataComponents.ENCHANTMENTS,
                net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY)));
        player.sendSystemMessage(Component.literal("Stored enchantments: "
                + stack.getOrDefault(net.minecraft.core.component.DataComponents.STORED_ENCHANTMENTS,
                net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY)));
        try {
            var energy = stack.getCapability(net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.ITEM);
            player.sendSystemMessage(Component.literal(energy == null
                    ? "Energy state: NO_ENERGY_CAPABILITY"
                    : "Energy state: " + (energy.getEnergyStored() > 0 ? "CHARGED" : "EMPTY")
                    + " (" + energy.getEnergyStored() + "/" + energy.getMaxEnergyStored() + ")"));
        } catch (RuntimeException error) {
            player.sendSystemMessage(Component.literal("Energy state: UNKNOWN (" + error.getClass().getSimpleName() + ")")
                    .withStyle(ChatFormatting.YELLOW));
        }
        player.sendSystemMessage(Component.literal("Custom data: " + stack.getOrDefault(
                net.minecraft.core.component.DataComponents.CUSTOM_DATA,
                net.minecraft.world.item.component.CustomData.EMPTY).copyTag()));
        return 1;
    }


    private static int inspectSpecialBook(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (stack.isEmpty()) {
            player.sendSystemMessage(Component.literal("Hold the exact turquoise modifier book in your main hand.")
                    .withStyle(ChatFormatting.YELLOW));
            return 0;
        }
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        boolean tagged = stack.is(ItemStackArray.SPECIAL_BOOK_MODIFIERS);
        player.sendSystemMessage(Component.literal("Held registry ID: " + id));
        player.sendSystemMessage(Component.literal("Special-book marker: " + (tagged ? "REGISTERED" : "NOT REGISTERED"))
                .withStyle(tagged ? ChatFormatting.GREEN : ChatFormatting.RED));
        if (!tagged) {
            player.sendSystemMessage(Component.literal(
                    "Add \"" + id + "\" to data/aicraft/tags/item/special_book_modifiers.json in a datapack/modpack, then reload tags.")
                    .withStyle(ChatFormatting.YELLOW));
        }
        return tagged ? 1 : 0;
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

        ItemStack attributedUtilityItem = new ItemStack(Items.STICK);
        attributedUtilityItem.set(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS,
                ItemAttributeModifiers.builder().add(Attributes.MOVEMENT_SPEED,
                        new AttributeModifier(ResourceLocation.fromNamespaceAndPath("aicraft", "debug_speed"),
                                0.05, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND).build());
        ItemMechanicValidator.IdeaInspection attributeIdea =
                ItemMechanicValidator.inspectIdeaOnStack("Movement speed attributes", attributedUtilityItem);
        boolean attributePassed = attributeIdea.mechanicRequired() && attributeIdea.mechanicVerified();

        boolean[] checks = {mixedPassed, wrongPassed, decorativePassed, functionalPassed,
                combinedMechanicsPassed, attributePassed};
        String[] labels = {"Mixed-material ItemStack pickaxe", "Reject handle in wrong slot",
                "Decorative wings are RED", "Elytra-backed functional wings are VERIFIED",
                "Powered wings require flight AND energy on the same stack",
                "Active movement attribute is detected from the real ItemStack component"};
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
    private static int inspectHeldBlock(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        String id = AIBlockItem.getGeneratedId(stack);
        if (id == null) {
            player.sendSystemMessage(Component.literal("Main hand is not a generated AI block item.")
                    .withStyle(ChatFormatting.YELLOW));
            return 0;
        }
        player.sendSystemMessage(Component.literal("Generated block ID: " + id).withStyle(ChatFormatting.GREEN));
        player.sendSystemMessage(Component.literal("Registered block item: "
                + BuiltInRegistries.ITEM.getKey(stack.getItem())));
        player.sendSystemMessage(Component.literal("Implementation class: "
                + stack.getItem().getClass().getName()));
        player.sendSystemMessage(Component.literal("Custom data: " + stack.getOrDefault(
                net.minecraft.core.component.DataComponents.CUSTOM_DATA,
                net.minecraft.world.item.component.CustomData.EMPTY).copyTag()));
        try {
            BlockFaces faces = BlockTextureStore.load(FileUtil.getBlockTextureFolder(), id);
            player.sendSystemMessage(Component.literal("Saved faces: top=" + faces.top().length
                    + "B, front=" + faces.front().length + "B, side=" + faces.side().length + "B")
                    .withStyle(ChatFormatting.GREEN));
        } catch (Exception error) {
            player.sendSystemMessage(Component.literal("Texture load FAILED: " + error.getMessage())
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
        return 1;
    }

    private static int inspectBlockTextures(CommandSourceStack source) {
        try {
            Map<String, BlockFaces> all = BlockTextureStore.loadAll(FileUtil.getBlockTextureFolder());
            source.sendSuccess(() -> Component.literal("Saved generated block texture sets: " + all.size())
                    .withStyle(ChatFormatting.GREEN), false);
            all.entrySet().stream().limit(12).forEach(entry -> source.sendSuccess(
                    () -> Component.literal(entry.getKey() + " | " + entry.getValue().byteSize() + " bytes"),
                    false));
            return 1;
        } catch (Exception error) {
            source.sendFailure(Component.literal("Block texture scan FAILED: " + error.getMessage()));
            return 0;
        }
    }

    private static int runBlockSelfTests(CommandSourceStack source) {
        boolean pngPassed;
        boolean facePassed = false;
        boolean crossPassed = false;
        boolean batchPassed = false;
        boolean variantsPassed = false;
        try {
            BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) image.setRGB(x, y, 0xFF55AA55);
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            pngPassed = ImageIO.write(image, "png", out);
            byte[] png = out.toByteArray();
            BlockFaces faces = BlockFaces.of("material", png, png, png).validated();
            facePassed = faces.byteSize() == png.length * 3 && faces.transparency()
                    == com.watermelon0117.aicraft.blocks.AIBlockTransparency.OPAQUE;
            crossPassed = BlockFaces.ofCross(png).validatedCross().plantBounds() != null;
            batchPassed = BlockTextureStore.batches(Map.of("selftest", faces), 1).size() == 1;
            variantsPassed = BlockInit.itemFor(AIBlockShape.CUBE) != null
                    && BlockInit.itemFor(AIBlockShape.SLAB) != null
                    && BlockInit.itemFor(AIBlockShape.STAIRS) != null
                    && BlockInit.itemFor(AIBlockShape.FENCE) != null
                    && BlockInit.itemFor(AIBlockShape.WALL) != null
                    && BlockInit.itemFor(AIBlockShape.CROSS) != null;
        } catch (Exception error) {
            source.sendFailure(Component.literal("Block self-test threw: " + error.getMessage()));
            return 0;
        }

        boolean[] checks = {pngPassed, facePassed, crossPassed, batchPassed, variantsPassed};
        String[] labels = {"PNG fixture encoding", "Three 16x16 faces validate as opaque block",
                "Cross sprite and plant bounds validate", "Texture batching keeps one oversized first entry",
                "Cube/slab/stairs/fence/wall/cross items are registered"};
        int passed = 0;
        for (int i = 0; i < checks.length; i++) {
            boolean ok = checks[i];
            if (ok) passed++;
            String label = labels[i];
            source.sendSuccess(() -> Component.literal(label + ": " + (ok ? "PASS" : "FAIL"))
                    .withStyle(ok ? ChatFormatting.GREEN : ChatFormatting.RED), false);
        }
        final int result = passed;
        source.sendSuccess(() -> Component.literal("Block self-test: " + result + "/" + checks.length + " PASS")
                .withStyle(result == checks.length ? ChatFormatting.GREEN : ChatFormatting.RED), false);
        return result == checks.length ? 1 : 0;
    }

}
