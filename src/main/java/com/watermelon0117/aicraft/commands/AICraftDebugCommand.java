package com.watermelon0117.aicraft.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.google.gson.JsonParser;
import com.watermelon0117.aicraft.common.ItemStackArray;
import com.watermelon0117.aicraft.common.SpecialBookRegistry;
import com.watermelon0117.aicraft.blockentities.AIBlockEntity;
import com.watermelon0117.aicraft.gpt.GeneratedItem;
import com.watermelon0117.aicraft.gpt.ItemIdeas;
import com.watermelon0117.aicraft.gpt.delegate.IdeaGenerator;
import com.watermelon0117.aicraft.gpt.BuiltInCraftingAI;
import com.watermelon0117.aicraft.gpt.BundledNeuralAI;
import com.watermelon0117.aicraft.gpt.opanai.ItemResult;
import com.watermelon0117.aicraft.common.LegacyModEncoder;
import com.watermelon0117.aicraft.common.SpritePixelizer;
import com.watermelon0117.aicraft.common.SpritePipeline;
import com.watermelon0117.aicraft.common.TextureManager;
import com.watermelon0117.aicraft.common.BlockFaces;
import com.watermelon0117.aicraft.common.ShapedBlockRecipe;
import com.watermelon0117.aicraft.common.AIBlockInstaller;
import com.watermelon0117.aicraft.common.BlockTextureStore;
import com.watermelon0117.aicraft.common.FileUtil;
import com.watermelon0117.aicraft.blocks.AIBlockShape;
import com.watermelon0117.aicraft.init.BlockInit;
import com.watermelon0117.aicraft.items.AIBlockItem;
import com.watermelon0117.aicraft.items.MainItem;
import com.watermelon0117.aicraft.gpt.GeneratedItemClassRegistry;
import com.watermelon0117.aicraft.gpt.ItemMechanicValidator;
import com.watermelon0117.aicraft.gpt.RuntimeImplementationCatalog;
import com.watermelon0117.aicraft.gpt.TemplateItemRuntime;
import com.watermelon0117.aicraft.gpt.RecipeNameResolver;
import com.watermelon0117.aicraft.gpt.CraftIntentClassifier;
import com.watermelon0117.aicraft.gpt.CraftingKnowledgeBase;
import com.watermelon0117.aicraft.gpt.MinecraftPixelItemArt;
import com.watermelon0117.aicraft.menu.AICraftingTableMenu;
import net.minecraft.world.item.crafting.RecipeType;
import com.watermelon0117.aicraft.gpt.ImplementationDescriptor;
import com.watermelon0117.aicraft.gpt.opanai.RecipeShapeMatcher;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.FriendlyByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.List;

import static net.minecraft.commands.Commands.literal;
import static net.minecraft.commands.Commands.argument;

public final class AICraftDebugCommand {
    private AICraftDebugCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        var debug = literal("debug")
                .then(literal("held").executes(context ->
                        inspectHeld(context.getSource().getPlayerOrException())))
                .then(literal("localai").executes(context -> inspectLocalAI(context.getSource())))
                .then(literal("ai").executes(context ->
                        testConfiguredAI(context.getSource().getPlayerOrException())))
                .then(literal("unlimited").executes(context -> inspectUnlimitedGeneration(context.getSource())))
                .then(literal("specialbook")
                        .executes(context -> inspectSpecialBook(context.getSource().getPlayerOrException()))
                        .then(literal("register").executes(context ->
                                registerSpecialBook(context.getSource().getPlayerOrException())))
                        .then(literal("unregister").executes(context ->
                                unregisterSpecialBook(context.getSource().getPlayerOrException())))
                        .then(literal("target-register").executes(context ->
                                registerSpecialBookTarget(context.getSource().getPlayerOrException())))
                        .then(literal("target-unregister").executes(context ->
                                unregisterSpecialBookTarget(context.getSource().getPlayerOrException())))
                        .then(literal("targets").executes(context ->
                                listSpecialBookTargets(context.getSource())))
                        .then(literal("list").executes(context ->
                                listSpecialBooks(context.getSource()))))
                .then(literal("grid").executes(context ->
                        inspectGrid(context.getSource().getPlayerOrException())))
                .then(literal("registry").executes(context ->
                        showRegistry(context.getSource())))
                .then(literal("implementation")
                        .then(argument("id", StringArgumentType.greedyString())
                                .executes(context -> inspectImplementation(
                                        context.getSource(),
                                        StringArgumentType.getString(context, "id")))))
                .then(literal("descriptors").executes(context ->
                        listImplementationDescriptors(context.getSource())))
                .then(literal("templates")
                        .executes(context -> listTemplates(context.getSource(), ""))
                        .then(argument("query", StringArgumentType.greedyString())
                                .executes(context -> listTemplates(context.getSource(),
                                        StringArgumentType.getString(context, "query")))))
                .then(literal("templateheld")
                        .executes(context -> inspectHeldTemplate(
                                context.getSource().getPlayerOrException(), ""))
                        .then(argument("concept", StringArgumentType.greedyString())
                                .executes(context -> inspectHeldTemplate(
                                        context.getSource().getPlayerOrException(),
                                        StringArgumentType.getString(context, "concept")))))
                .then(literal("craftknowledge").executes(context ->
                        inspectCraftKnowledge(context.getSource().getPlayerOrException())))
                .then(literal("catalogrefresh").executes(context ->
                        refreshImplementationCatalog(context.getSource())))
                .then(literal("stackmechanic")
                        .then(argument("concept", StringArgumentType.greedyString())
                                .executes(context -> inspectHeldMechanic(
                                        context.getSource().getPlayerOrException(),
                                        StringArgumentType.getString(context, "concept")))))
                .then(literal("selftest").executes(context ->
                        runSelfTests(context.getSource())))
                .then(literal("audit").executes(context ->
                        runFullAudit(context.getSource())))
                .then(literal("resourceaudit").executes(context ->
                        runResourceAudit(context.getSource())))
                .then(literal("placedblock").executes(context ->
                        inspectPlacedBlock(context.getSource().getPlayerOrException())))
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





    private static int inspectLocalAI(CommandSourceStack source) {
        boolean localSelfTest = BuiltInCraftingAI.selfTest();
        boolean bundled = com.watermelon0117.aicraft.common.AICraftingTableCommonConfigs.usesBuiltInAI();
        String neuralStatus = bundled ? BundledNeuralAI.status() : "NOT_SELECTED";
        ChatFormatting neuralColor = "READY".equals(neuralStatus) ? ChatFormatting.GREEN
                : "STARTING".equals(neuralStatus) ? ChatFormatting.YELLOW
                : bundled ? ChatFormatting.RED : ChatFormatting.GRAY;
        source.sendSuccess(() -> Component.literal(
                "AI provider: " + com.watermelon0117.aicraft.common.AICraftingTableCommonConfigs.provider()
                        + " | detail: " + com.watermelon0117.aicraft.common.AICraftingTableCommonConfigs.detailLevel()
                        + " | adaptive preference memory: " + BuiltInCraftingAI.memoryCount() + " recipes")
                .withStyle(ChatFormatting.AQUA), false);
        source.sendSuccess(() -> Component.literal(
                "Neural model: " + (bundled ? BundledNeuralAI.MODEL_ID : com.watermelon0117.aicraft.common.AICraftingTableCommonConfigs.chatModel("gpt-4.1"))
                        + " | status: " + neuralStatus
                        + (bundled ? " | model bytes: " + BundledNeuralAI.modelSizeBytes() : ""))
                .withStyle(neuralColor), false);
        source.sendSuccess(() -> Component.literal(
                "Local pixel-art fallback selftest: " + (localSelfTest ? "PASS" : "FAIL"))
                .withStyle(localSelfTest ? ChatFormatting.GREEN : ChatFormatting.RED), false);
        source.sendSuccess(() -> Component.literal(
                "Optional trusted adapters: " + RuntimeImplementationCatalog.itemAdapterCount()
                        + " item / " + RuntimeImplementationCatalog.blockAdapterCount()
                        + " block | registry scanning covers " + RuntimeImplementationCatalog.items().size()
                        + " items / " + RuntimeImplementationCatalog.blocks().size() + " blocks"), false);
        return localSelfTest && (!bundled || "READY".equals(neuralStatus)) ? 1 : 0;
    }

    /**
     * Runs a real end-to-end idea-generation request through the configured
     * provider (the bundled Qwen3 model when AI Provider=BUILTIN).
     * This is a smoke test of actual model inference, not the deterministic self-test.
     */
    private static int testConfiguredAI(ServerPlayer player) {
        ItemStackArray recipe = new ItemStackArray(new ItemStack[]{
                new ItemStack(Items.COPPER_INGOT),
                new ItemStack(Items.IRON_INGOT),
                new ItemStack(Items.GOLD_INGOT),
                ItemStack.EMPTY,
                new ItemStack(Items.STICK),
                ItemStack.EMPTY,
                ItemStack.EMPTY,
                new ItemStack(Items.STICK),
                ItemStack.EMPTY
        });
        String provider = com.watermelon0117.aicraft.common.AICraftingTableCommonConfigs.provider();
        player.sendSystemMessage(Component.literal(
                "AI smoke test started using provider " + provider
                        + ". The test asks the configured model for three mixed-material pickaxe ideas.")
                .withStyle(ChatFormatting.AQUA));

        var server = player.getServer();
        if (server == null) {
            player.sendSystemMessage(Component.literal("No active server is available.")
                    .withStyle(ChatFormatting.RED));
            return 0;
        }

        new IdeaGenerator().generate(recipe, "en_us", player.getStringUUID(), player.serverLevel(),
                "Generate three distinct Minecraft pickaxe variations. Preserve the top-row materials and the two-stick handle.")
                .whenComplete((ideas, error) -> {
                    try {
                        server.execute(() -> {
                            if (error != null) {
                                player.sendSystemMessage(Component.literal(
                                        "AI smoke test FAILED: " + errorMessage(error))
                                        .withStyle(ChatFormatting.RED));
                                return;
                            }
                            if (ideas == null || ideas.names == null || ideas.names.length != 3
                                    || ideas.id == null || ideas.id.length != 3) {
                                player.sendSystemMessage(Component.literal(
                                        "AI smoke test FAILED: the model did not return three complete ideas.")
                                        .withStyle(ChatFormatting.RED));
                                return;
                            }
                            player.sendSystemMessage(Component.literal("AI idea stage PASSED. Model ideas:")
                                    .withStyle(ChatFormatting.GREEN));
                            for (int i = 0; i < 3; i++) {
                                boolean required = ideas.mechanicRequired[i];
                                boolean verified = ideas.mechanicVerified[i];
                                ChatFormatting color = !required ? ChatFormatting.WHITE
                                        : verified ? ChatFormatting.GREEN : ChatFormatting.RED;
                                String status = !required ? "BASIC"
                                        : verified ? "VERIFIED" : "MISSING/UNKNOWN";
                                player.sendSystemMessage(Component.literal(
                                        (i + 1) + ". " + ideas.names[i] + " [" + status + "] "
                                                + (ideas.mechanicDescriptions[i] == null
                                                    ? "" : ideas.mechanicDescriptions[i]))
                                        .withStyle(color));
                            }

                            // Run the selected idea through the full item/block generation
                            // pipeline (including sprite generation), but never install it
                            // into the world or give it to the player.
                            String selectedId = ideas.id[0];
                            String selectedName = ideas.names[0];
                            String templateId = ideas.candidateImplementationIds == null
                                    || ideas.candidateImplementationIds.length == 0
                                    || ideas.candidateImplementationIds[0] == null
                                    ? "" : ideas.candidateImplementationIds[0];
                            new com.watermelon0117.aicraft.gpt.delegate.ItemGenerator().generate(
                                    selectedId, selectedName, recipe, player.getStringUUID(), templateId,
                                    player.serverLevel(),
                                    "AI smoke test: create a functional Minecraft result from the supplied recipe.")
                                    .whenComplete((generated, generationError) -> {
                                        try {
                                            server.execute(() -> {
                                                if (generationError != null) {
                                                    player.sendSystemMessage(Component.literal(
                                                            "AI result/texture stage FAILED: " + errorMessage(generationError))
                                                            .withStyle(ChatFormatting.RED));
                                                    return;
                                                }
                                                if (generated == null) {
                                                    player.sendSystemMessage(Component.literal(
                                                            "AI result stage FAILED: no generated result was returned.")
                                                            .withStyle(ChatFormatting.RED));
                                                    return;
                                                }
                                                if (generated.generatedBlock() != null) {
                                                    player.sendSystemMessage(Component.literal(
                                                            "AI result stage PASSED: generated AICraft block plan "
                                                                    + generated.generatedBlock().shape().name()
                                                                    + " with its own face textures.")
                                                            .withStyle(ChatFormatting.GREEN));
                                                    return;
                                                }
                                                ItemStack output = generated.itemStack();
                                                ResourceLocation outputId = output == null || output.isEmpty() ? null
                                                        : BuiltInRegistries.ITEM.getKey(output.getItem());
                                                boolean newAICraftOutput = outputId != null
                                                        && "aicraft".equals(outputId.getNamespace());
                                                boolean hasTexture = generated.rawTexture() != null
                                                        && generated.rawTexture().length > 0;
                                                if (newAICraftOutput && hasTexture) {
                                                    player.sendSystemMessage(Component.literal(
                                                            "AI result/texture stage PASSED: " + outputId
                                                                    + " | texture bytes=" + generated.rawTexture().length
                                                                    + " | selected template=" + templateId)
                                                            .withStyle(ChatFormatting.GREEN));
                                                } else {
                                                    player.sendSystemMessage(Component.literal(
                                                            "AI result/texture stage FAILED: output=" + outputId
                                                                    + " | new AICraft identity=" + newAICraftOutput
                                                                    + " | generated texture=" + hasTexture)
                                                            .withStyle(ChatFormatting.RED));
                                                }
                                            });
                                        } catch (RuntimeException stoppedServer) {
                                            // The server may stop while the model or image stage is completing.
                                        }
                                    });
                        });
                    } catch (RuntimeException stoppedServer) {
                        // The server may stop while the model is completing its inference.
                    }
                });
        return 1;
    }

    private static int inspectUnlimitedGeneration(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal(
                "AI idea requests: UNLIMITED | AI item crafts: UNLIMITED | cooldown: DISABLED. "
                        + "Only simultaneous requests from one player are serialized to protect model memory.")
                .withStyle(ChatFormatting.GREEN), false);
        return 1;
    }

    private static String errorMessage(Throwable error) {
        Throwable current = error;
        while (current != null) {
            if (current.getMessage() != null && !current.getMessage().isBlank()) {
                return current.getMessage();
            }
            current = current.getCause();
        }
        return "Unknown model error";
    }

    private static int refreshImplementationCatalog(CommandSourceStack source) {
        RuntimeImplementationCatalog.refresh();
        source.sendSuccess(() -> Component.literal(
                "Rebuilt registry descriptor index generation "
                        + RuntimeImplementationCatalog.generation()
                        + ": " + RuntimeImplementationCatalog.itemCount() + " items; "
                        + RuntimeImplementationCatalog.blockCount() + " blocks")
                .withStyle(ChatFormatting.AQUA), true);
        return 1;
    }

    private static int listImplementationDescriptors(CommandSourceStack source) {
        List<ImplementationDescriptor> descriptors = RuntimeImplementationCatalog.descriptors();
        source.sendSuccess(() -> Component.literal(
                "Registry descriptor index generation " + RuntimeImplementationCatalog.generation()
                        + ": " + RuntimeImplementationCatalog.itemDescriptors().size()
                        + " items; " + RuntimeImplementationCatalog.blockDescriptors().size()
                        + " blocks; trusted adapters: " + RuntimeImplementationCatalog.itemAdapterCount()
                        + " item / " + RuntimeImplementationCatalog.blockAdapterCount() + " block")
                .withStyle(ChatFormatting.AQUA), false);
        descriptors.stream().filter(ImplementationDescriptor::generationAllowed).limit(20)
                .forEach(descriptor -> source.sendSuccess(() -> Component.literal(
                        descriptor.kind() + " " + descriptor.registryId()
                                + " | mod=" + descriptor.modId()
                                + " | class=" + descriptor.javaClass()
                                + " | evidence=" + descriptor.staticEvidence().size()), false));
        return descriptors.isEmpty() ? 0 : 1;
    }

    private static int inspectCraftKnowledge(ServerPlayer player) {
        int total = player.serverLevel().getRecipeManager()
                .getAllRecipesFor(RecipeType.CRAFTING).size();
        player.sendSystemMessage(Component.literal(
                "Loaded crafting recipes (vanilla + mods + datapacks): " + total)
                .withStyle(ChatFormatting.AQUA));
        if (!(player.containerMenu instanceof AICraftingTableMenu menu)) {
            player.sendSystemMessage(Component.literal(
                    "Open the AICraftingTable and place the 3x3 ingredients to inspect exact matches.")
                    .withStyle(ChatFormatting.YELLOW));
            return 1;
        }
        String report = CraftingKnowledgeBase.describe(player.serverLevel(), menu.copyInputGrid());
        for (String line : report.split("\\R")) {
            if (!line.isBlank()) player.sendSystemMessage(Component.literal(line));
        }
        return 1;
    }

    private static int listTemplates(CommandSourceStack source, String query) {
        String normalized = query == null ? "" : query.trim().toLowerCase(java.util.Locale.ROOT);
        List<ImplementationDescriptor> candidates = RuntimeImplementationCatalog.descriptors().stream()
                .filter(ImplementationDescriptor::generationAllowed)
                .filter(descriptor -> descriptor.kind() == ImplementationDescriptor.Kind.ITEM)
                .filter(descriptor -> !descriptor.registryId().startsWith("aicraft:"))
                .filter(descriptor -> normalized.isBlank()
                        || (descriptor.registryId() + " " + descriptor.javaClass() + " "
                        + descriptor.modId() + " " + String.join(" ", descriptor.classHierarchy()))
                        .toLowerCase(java.util.Locale.ROOT).contains(normalized))
                .limit(30)
                .toList();

        source.sendSuccess(() -> Component.literal(
                "Behavior templates: " + candidates.size() + " shown / "
                        + RuntimeImplementationCatalog.items().size() + " total registered items scanned"
                        + (normalized.isBlank() ? "" : " | query=" + query))
                .withStyle(ChatFormatting.AQUA), false);
        for (ImplementationDescriptor descriptor : candidates) {
            Item template = GeneratedItemClassRegistry.getTemplateItem(descriptor.registryId());
            if (template == null) continue;
            ItemMechanicValidator.Inspection inspection =
                    ItemMechanicValidator.inspect(new ItemStack(template));
            boolean interaction = TemplateItemRuntime.hasUseHook(template);
            source.sendSuccess(() -> Component.literal(
                    descriptor.registryId() + " | mod=" + descriptor.modId()
                            + " | class=" + descriptor.javaClass()
                            + " | use/useOn=" + interaction
                            + " | evidence=" + (inspection.features().isEmpty()
                                ? "none" : String.join(", ", inspection.features())))
                    .withStyle(interaction || inspection.hasMechanics()
                            ? ChatFormatting.GREEN : ChatFormatting.YELLOW), false);
        }
        return candidates.isEmpty() ? 0 : candidates.size();
    }

    private static int inspectHeldTemplate(ServerPlayer player, String concept) {
        ItemStack stack = player.getMainHandItem();
        if (stack.isEmpty()) {
            player.sendSystemMessage(Component.literal("Main hand is empty.")
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
        String templateId = GeneratedItemClassRegistry.getTemplateId(stack);
        if (templateId.isBlank()) {
            player.sendSystemMessage(Component.literal(
                    "Held item has no persisted behavior template ID. It may be a raw source item or a legacy output.")
                    .withStyle(ChatFormatting.YELLOW));
            return 0;
        }
        Item template = GeneratedItemClassRegistry.getTemplateItem(templateId);
        player.sendSystemMessage(Component.literal("Generated output: "
                + BuiltInRegistries.ITEM.getKey(stack.getItem())
                + " | output class=" + stack.getItem().getClass().getName())
                .withStyle(ChatFormatting.GREEN));
        player.sendSystemMessage(Component.literal("Behavior template: " + templateId
                + " | source class=" + (template == null ? "MISSING" : template.getClass().getName()))
                .withStyle(template == null ? ChatFormatting.RED : ChatFormatting.AQUA));
        player.sendSystemMessage(Component.literal("Template hook delegation: use/useOn="
                + TemplateItemRuntime.hasUseHook(stack)
                + ", useOn=" + TemplateItemRuntime.hasUseOnHook(stack)
                + ", use-in-air=" + TemplateItemRuntime.hasUseInAirHook(stack)));
        player.sendSystemMessage(Component.literal("Stored AICraft data: "
                + MainItem.getAICraftData(stack)));
        if (!concept.isBlank()) {
            ItemMechanicValidator.IdeaInspection inspection =
                    ItemMechanicValidator.inspectIdeaOnStack(concept, stack);
            player.sendSystemMessage(Component.literal("Requested concept: " + concept));
            player.sendSystemMessage(Component.literal("Mechanic status: "
                    + (inspection.mechanicRequired()
                        ? inspection.mechanicVerified() ? "VERIFIED" : "MISSING/UNKNOWN"
                        : "NOT_REQUIRED"))
                    .withStyle(inspection.mechanicVerified()
                            ? ChatFormatting.GREEN : ChatFormatting.RED));
            player.sendSystemMessage(Component.literal(inspection.description()));
        }
        return template == null ? 0 : 1;
    }

    private static int inspectHeldMechanic(ServerPlayer player, String concept) {
        ItemStack stack = player.getMainHandItem();
        if (stack.isEmpty()) {
            player.sendSystemMessage(Component.literal("Hold the exact item stack to inspect.")
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (id == null) {
            player.sendSystemMessage(Component.literal("Held item has no registered registry ID.")
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
        RuntimeImplementationCatalog.CandidateAssessment assessment =
                RuntimeImplementationCatalog.assessItem(id.toString(), concept, stack);
        player.sendSystemMessage(Component.literal(
                "Exact candidate: " + assessment.registryId()
                        + " | mechanic required=" + assessment.mechanicRequired()
                        + " | all verified=" + assessment.allRequiredMechanicsVerified())
                .withStyle(assessment.allRequiredMechanicsVerified()
                        ? ChatFormatting.GREEN : ChatFormatting.RED));
        for (var evidence : assessment.evidence()) {
            ChatFormatting color = switch (evidence.state()) {
                case VERIFIED -> ChatFormatting.GREEN;
                case MISSING -> ChatFormatting.RED;
                case UNKNOWN -> ChatFormatting.YELLOW;
            };
            player.sendSystemMessage(Component.literal(
                    evidence.mechanic() + " = " + evidence.state()
                            + " [" + evidence.scope() + "] via " + evidence.source()
                            + " — " + evidence.value()).withStyle(color));
        }
        return assessment.allRequiredMechanicsVerified() ? 1 : 0;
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
            RuntimeImplementationCatalog.findItemDescriptor(id.toString()).ifPresent(descriptor -> {
                source.sendSuccess(() -> Component.literal("Mod: " + descriptor.modId()
                        + " | hierarchy: " + String.join(" -> ", descriptor.classHierarchy())), false);
                descriptor.staticEvidence().forEach(evidence -> source.sendSuccess(() ->
                        Component.literal(evidence.mechanic() + " " + evidence.state()
                                + " [" + evidence.scope() + "] via " + evidence.source()), false));
            });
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
            RuntimeImplementationCatalog.findBlockDescriptor(id.toString()).ifPresent(descriptor -> {
                source.sendSuccess(() -> Component.literal("Mod: " + descriptor.modId()
                        + " | hierarchy: " + String.join(" -> ", descriptor.classHierarchy())), false);
                descriptor.staticEvidence().forEach(evidence -> source.sendSuccess(() ->
                        Component.literal(evidence.mechanic() + " " + evidence.state()
                                + " [" + evidence.scope() + "] via " + evidence.source()), false));
            });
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
        source.sendSuccess(() -> Component.literal("Supporting implementation: "
                + (result.supportingImplementationId().isBlank()
                ? "none" : result.supportingImplementationId()))
                .withStyle(result.supportingImplementationId().isBlank()
                        ? ChatFormatting.GRAY : ChatFormatting.GREEN), false);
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
        String templateId = GeneratedItemClassRegistry.getTemplateId(stack);
        player.sendSystemMessage(Component.literal("Behavior template: "
                + (templateId.isBlank() ? "none" : templateId))
                .withStyle(templateId.isBlank() ? ChatFormatting.GRAY : ChatFormatting.AQUA));
        if (!templateId.isBlank()) {
            Item template = GeneratedItemClassRegistry.getTemplateItem(templateId);
            player.sendSystemMessage(Component.literal("Template class: "
                    + (template == null ? "MISSING" : template.getClass().getName()))
                    .withStyle(template == null ? ChatFormatting.RED : ChatFormatting.GREEN));
        }
        player.sendSystemMessage(Component.literal("Mechanics found: " + inspection.hasMechanics())
                .withStyle(inspection.hasMechanics() ? ChatFormatting.GREEN : ChatFormatting.RED));
        player.sendSystemMessage(Component.literal("Mechanics: " + inspection.description()));
        player.sendSystemMessage(Component.literal("Durability: " + stack.getDamageValue() + "/" + stack.getMaxDamage()));
        player.sendSystemMessage(Component.literal("Components: " + stack.getComponents()));
        player.sendSystemMessage(Component.literal("Effective attributes: " + stack.getAttributeModifiers()));
        boolean specialBookRegistered = stack.is(ItemStackArray.SPECIAL_BOOK_MODIFIERS)
                || SpecialBookRegistry.isModifier(stack);
        player.sendSystemMessage(Component.literal("Special book modifier: "
                + (specialBookRegistered ? "REGISTERED" : "not registered"))
                .withStyle(specialBookRegistered ? ChatFormatting.AQUA : ChatFormatting.GRAY));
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
                    + " (" + energy.getEnergyStored() + "/" + energy.getMaxEnergyStored() + ")"
                    + ", canReceive=" + energy.canReceive()
                    + ", canExtract=" + energy.canExtract()));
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
        boolean configured = SpecialBookRegistry.isModifier(stack);
        boolean target = stack.is(ItemStackArray.SPECIAL_BOOK_TARGETS) || SpecialBookRegistry.isTarget(stack);
        player.sendSystemMessage(Component.literal("Held registry ID: " + id));
        player.sendSystemMessage(Component.literal("Special-book modifier: "
                + (tagged || configured ? "REGISTERED" : "not registered"))
                .withStyle(tagged || configured ? ChatFormatting.GREEN : ChatFormatting.RED));
        player.sendSystemMessage(Component.literal("Book target: "
                + (target ? "REGISTERED" : "not registered"))
                .withStyle(target ? ChatFormatting.AQUA : ChatFormatting.GRAY));
        if (!tagged && !configured) {
            player.sendSystemMessage(Component.literal(
                    "Use /aicraft debug specialbook register to register this exact item as the modifier.")
                    .withStyle(ChatFormatting.YELLOW));
        }
        if (!target) {
            player.sendSystemMessage(Component.literal(
                    "Use /aicraft debug specialbook target-register when holding a book item you want to open/seal.")
                    .withStyle(ChatFormatting.YELLOW));
        }
        return tagged || configured || target ? 1 : 0;
    }

    private static int registerSpecialBook(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (stack.isEmpty()) {
            player.sendSystemMessage(Component.literal("Hold the special modifier book first.")
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        try {
            if (SpecialBookRegistry.register(stack)) {
                player.sendSystemMessage(Component.literal("Registered exact special-book ID: " + id)
                        .withStyle(ChatFormatting.GREEN));
                player.sendSystemMessage(Component.literal("Saved in config/aicraft-special-books.json"));
                return 1;
            }
            player.sendSystemMessage(Component.literal("Already registered or registry ID unavailable: " + id)
                    .withStyle(ChatFormatting.YELLOW));
            return 0;
        } catch (IOException error) {
            player.sendSystemMessage(Component.literal("Could not save special-book config: " + error.getMessage())
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
    }

    private static int unregisterSpecialBook(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (stack.isEmpty()) {
            player.sendSystemMessage(Component.literal("Hold the special modifier book to unregister it.")
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        try {
            if (SpecialBookRegistry.unregister(stack)) {
                player.sendSystemMessage(Component.literal("Unregistered special-book ID: " + id)
                        .withStyle(ChatFormatting.GREEN));
                return 1;
            }
            player.sendSystemMessage(Component.literal("That ID was not in the local special-book config: " + id)
                    .withStyle(ChatFormatting.YELLOW));
            return 0;
        } catch (IOException error) {
            player.sendSystemMessage(Component.literal("Could not update special-book config: " + error.getMessage())
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
    }

    private static int registerSpecialBookTarget(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (stack.isEmpty()) {
            player.sendSystemMessage(Component.literal("Hold the exact book target item first.")
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        try {
            if (SpecialBookRegistry.registerTarget(stack)) {
                player.sendSystemMessage(Component.literal("Registered exact book-target ID: " + id)
                        .withStyle(ChatFormatting.GREEN));
                player.sendSystemMessage(Component.literal(
                        "Open/seal visual states also require a MainItem target with a saved texture."));
                return 1;
            }
            player.sendSystemMessage(Component.literal("Already registered or registry ID unavailable: " + id)
                    .withStyle(ChatFormatting.YELLOW));
            return 0;
        } catch (IOException error) {
            player.sendSystemMessage(Component.literal("Could not save book-target config: " + error.getMessage())
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
    }

    private static int unregisterSpecialBookTarget(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (stack.isEmpty()) {
            player.sendSystemMessage(Component.literal("Hold the book target item to unregister it.")
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        try {
            if (SpecialBookRegistry.unregisterTarget(stack)) {
                player.sendSystemMessage(Component.literal("Unregistered book-target ID: " + id)
                        .withStyle(ChatFormatting.GREEN));
                return 1;
            }
            player.sendSystemMessage(Component.literal("That ID was not in the local book-target config: " + id)
                    .withStyle(ChatFormatting.YELLOW));
            return 0;
        } catch (IOException error) {
            player.sendSystemMessage(Component.literal("Could not update book-target config: " + error.getMessage())
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
    }

    private static int listSpecialBookTargets(CommandSourceStack source) {
        var ids = SpecialBookRegistry.registeredTargetIds();
        if (ids.isEmpty()) {
            source.sendSuccess(() -> Component.literal("No local special-book target IDs are registered."), false);
            return 0;
        }
        source.sendSuccess(() -> Component.literal("Registered special-book target IDs: "
                + String.join(", ", ids)).withStyle(ChatFormatting.AQUA), false);
        return ids.size();
    }

    private static int listSpecialBooks(CommandSourceStack source) {
        var modifierIds = SpecialBookRegistry.registeredIds();
        var targetIds = SpecialBookRegistry.registeredTargetIds();
        source.sendSuccess(() -> Component.literal("Special-book modifiers: "
                + (modifierIds.isEmpty() ? "none" : String.join(", ", modifierIds))), false);
        source.sendSuccess(() -> Component.literal("Special-book targets: "
                + (targetIds.isEmpty() ? "none" : String.join(", ", targetIds))), false);
        return modifierIds.size() + targetIds.size();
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
        String mask = RecipeShapeMatcher.occupiedMask(recipe);
        player.sendSystemMessage(Component.literal("Position mask TL..BR: "
                + (mask.length() == 9
                    ? mask.substring(0, 3) + " / " + mask.substring(3, 6) + " / " + mask.substring(6, 9)
                    : mask) + " | flat=" + mask)
                .withStyle(ChatFormatting.AQUA));
        RecipeShapeMatcher.Match match = RecipeShapeMatcher.match(recipe);
        player.sendSystemMessage(Component.literal(match == null
                ? "Shape: no supported silhouette; standard tool/armor categories are rejected."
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
        ItemStack[] repeatedMaterial = {
                new ItemStack(Items.IRON_INGOT), new ItemStack(Items.IRON_INGOT), new ItemStack(Items.DIAMOND),
                ItemStack.EMPTY, new ItemStack(Items.STICK), ItemStack.EMPTY,
                ItemStack.EMPTY, new ItemStack(Items.STICK), ItemStack.EMPTY
        };

        ItemStack[] oakDoor = {
                new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_PLANKS), ItemStack.EMPTY,
                new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_PLANKS), ItemStack.EMPTY,
                new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_PLANKS), ItemStack.EMPTY
        };
        ItemStack[] oakTrapdoor = {
                new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_PLANKS),
                new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_PLANKS),
                ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY
        };
        ItemStack[] oakFence = {
                new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.STICK), new ItemStack(Items.OAK_PLANKS),
                new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.STICK), new ItemStack(Items.OAK_PLANKS),
                ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY
        };
        ItemStack[] oakFenceGate = {
                new ItemStack(Items.STICK), new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.STICK),
                new ItemStack(Items.STICK), new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.STICK),
                ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY
        };
        ItemStack[] oakChest = {
                new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_PLANKS),
                new ItemStack(Items.OAK_PLANKS), ItemStack.EMPTY, new ItemStack(Items.OAK_PLANKS),
                new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_PLANKS)
        };
        ItemStack[] oakSlab = {
                new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_PLANKS),
                ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY,
                ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY
        };
        boolean doorShapePassed = RecipeShapeMatcher.match(oakDoor) != null
                && "Door".equals(RecipeShapeMatcher.match(oakDoor).shapeName())
                && CraftIntentClassifier.requiresGeneratedBlock("Oak Door", new ItemStackArray(oakDoor), "");
        boolean trapdoorShapePassed = RecipeShapeMatcher.match(oakTrapdoor) != null
                && "Trapdoor".equals(RecipeShapeMatcher.match(oakTrapdoor).shapeName());
        boolean fenceShapePassed = RecipeShapeMatcher.match(oakFence) != null
                && "Fence".equals(RecipeShapeMatcher.match(oakFence).shapeName());
        boolean gateShapePassed = RecipeShapeMatcher.match(oakFenceGate) != null
                && "FenceGate".equals(RecipeShapeMatcher.match(oakFenceGate).shapeName());
        boolean chestShapePassed = RecipeShapeMatcher.match(oakChest) != null
                && "Chest".equals(RecipeShapeMatcher.match(oakChest).shapeName());
        boolean slabShapePassed = RecipeShapeMatcher.match(oakSlab) != null
                && "Slab".equals(RecipeShapeMatcher.match(oakSlab).shapeName());

        boolean ordinaryBlockItemRejectedAsItemTemplate = false;
        ItemResult blockItemTemplate = new ItemResult();
        blockItemTemplate.implementation_type = "template";
        blockItemTemplate.implementation_id = "minecraft:oak_door";
        try {
            GeneratedItemClassRegistry.resolve(blockItemTemplate);
        } catch (IllegalArgumentException expected) {
            ordinaryBlockItemRejectedAsItemTemplate = true;
        }

        RecipeShapeMatcher.Match mixed = RecipeShapeMatcher.match(mixedPickaxe);
        boolean mixedPassed = mixed != null && "Pickaxe".equals(mixed.shapeName());
        boolean wrongPassed = RecipeShapeMatcher.match(wrongHandlePosition) == null;
        boolean distinctPassed = RecipeShapeMatcher.match(repeatedMaterial) == null;

        // Three untagged, arbitrary Item implementations must be accepted by
        // Item identity when placed in the exact pickaxe-head slots.
        ItemStack[] arbitraryMaterials = {
                new ItemStack(new Item(new Item.Properties())),
                new ItemStack(new Item(new Item.Properties())),
                new ItemStack(new Item(new Item.Properties())),
                ItemStack.EMPTY, new ItemStack(Items.STICK), ItemStack.EMPTY,
                ItemStack.EMPTY, new ItemStack(Items.BLAZE_ROD), ItemStack.EMPTY
        };
        boolean arbitraryMaterialsPassed = RecipeShapeMatcher.match(arbitraryMaterials) != null;

        // Different real handle implementations are valid; display names and
        // a preselected material whitelist must not be required.
        ItemStack[] arbitraryHandles = {
                new ItemStack(new Item(new Item.Properties())),
                new ItemStack(new Item(new Item.Properties())),
                new ItemStack(new Item(new Item.Properties())),
                ItemStack.EMPTY, new ItemStack(new DebugRodItem()), ItemStack.EMPTY,
                ItemStack.EMPTY, new ItemStack(new DebugShaftItem()), ItemStack.EMPTY
        };
        boolean arbitraryHandlesPassed = RecipeShapeMatcher.match(arbitraryHandles) != null;

        ItemStack[] toolAsMaterial = {
                new ItemStack(Items.WOODEN_PICKAXE),
                new ItemStack(new Item(new Item.Properties())),
                new ItemStack(new Item(new Item.Properties())),
                ItemStack.EMPTY, new ItemStack(Items.STICK), ItemStack.EMPTY,
                ItemStack.EMPTY, new ItemStack(Items.BLAZE_ROD), ItemStack.EMPTY
        };
        boolean toolMaterialRejected = RecipeShapeMatcher.match(toolAsMaterial) == null;

        ItemStack[] wearableAsMaterial = {
                new ItemStack(Items.LEATHER_HELMET),
                new ItemStack(new Item(new Item.Properties())),
                new ItemStack(new Item(new Item.Properties())),
                ItemStack.EMPTY, new ItemStack(Items.STICK), ItemStack.EMPTY,
                ItemStack.EMPTY, new ItemStack(Items.BLAZE_ROD), ItemStack.EMPTY
        };
        boolean wearableMaterialRejected = RecipeShapeMatcher.match(wearableAsMaterial) == null;

        ItemMechanicValidator.IdeaInspection decorativeWings =
                ItemMechanicValidator.inspectIdeaOnStack("Decorative Wings", new ItemStack(Items.LEATHER_CHESTPLATE));
        boolean decorativePassed = decorativeWings.mechanicRequired() && !decorativeWings.mechanicVerified();
        ItemMechanicValidator.IdeaInspection functionalWings =
                ItemMechanicValidator.inspectIdeaOnStack("Functional Wings", new ItemStack(Items.ELYTRA));
        boolean functionalPassed = functionalWings.mechanicRequired() && functionalWings.mechanicVerified();
        ItemMechanicValidator.IdeaInspection catalogueFlight =
                ItemMechanicValidator.inspectIdea("Functional Wings");
        boolean candidateIdPassed = "minecraft:elytra".equals(catalogueFlight.supportingImplementationId())
                && "minecraft:elytra".equals(functionalWings.supportingImplementationId());
        ItemMechanicValidator.IdeaInspection poweredWings =
                ItemMechanicValidator.inspectIdeaOnStack("Powered Wings", new ItemStack(Items.ELYTRA));
        boolean combinedMechanicsPassed = poweredWings.mechanicRequired() && !poweredWings.mechanicVerified();
        ItemMechanicValidator.IdeaInspection unsupportedMechanic =
                ItemMechanicValidator.inspectIdea("Teleporting Wand");
        boolean unsupportedMechanicIsUnknown = unsupportedMechanic.mechanicRequired()
                && !unsupportedMechanic.mechanicVerified()
                && unsupportedMechanic.description().contains("UNKNOWN");

        ItemStack attributedUtilityItem = new ItemStack(Items.STICK);
        attributedUtilityItem.set(DataComponents.ATTRIBUTE_MODIFIERS,
                ItemAttributeModifiers.builder().add(Attributes.MOVEMENT_SPEED,
                        new AttributeModifier(ResourceLocation.fromNamespaceAndPath("aicraft", "debug_speed"),
                                0.05, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND).build());
        ItemMechanicValidator.IdeaInspection attributeIdea =
                ItemMechanicValidator.inspectIdeaOnStack("Movement speed attributes", attributedUtilityItem);
        boolean attributePassed = attributeIdea.mechanicRequired() && attributeIdea.mechanicVerified();

        boolean ideaPacketCandidateRoundTrip = false;
        FriendlyByteBuf ideaBuffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            ItemIdeas packetIdeas = new ItemIdeas();
            packetIdeas.id[0] = "functional_wings";
            packetIdeas.names[0] = "Functional Wings";
            packetIdeas.mechanicRequired[0] = true;
            packetIdeas.mechanicVerified[0] = true;
            packetIdeas.mechanicDescriptions[0] = "Verified flight behavior.";
            packetIdeas.candidateImplementationIds[0] = "minecraft:elytra";
            packetIdeas.write(ideaBuffer);
            ItemIdeas decodedIdeas = new ItemIdeas(ideaBuffer);
            ideaPacketCandidateRoundTrip =
                    "minecraft:elytra".equals(decodedIdeas.candidateImplementationIds[0])
                            && decodedIdeas.mechanicRequired[0]
                            && decodedIdeas.mechanicVerified[0];
        } catch (RuntimeException error) {
            ideaPacketCandidateRoundTrip = false;
        } finally {
            ideaBuffer.release();
        }

        ItemStack dataProbe = new ItemStack(Items.DIAMOND_PICKAXE);
        dataProbe.set(DataComponents.DAMAGE, 12);
        CompoundTag customMarker = new CompoundTag();
        customMarker.putString("aicraft_debug", "itemstack_probe");
        dataProbe.set(DataComponents.CUSTOM_DATA, CustomData.of(customMarker));
        ItemStackArray dataGrid = new ItemStackArray(new ItemStack[]{
                dataProbe, ItemStack.EMPTY, ItemStack.EMPTY,
                ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY,
                ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY
        });
        String snapshot = dataGrid.getDetailedDescriptions()[0];
        boolean stackSnapshotPassed = snapshot.contains("damage=12")
                && snapshot.contains("custom_nbt=")
                && snapshot.contains("active_enchantments=")
                && snapshot.contains("stored_enchantments=")
                && snapshot.contains("effective_attributes=")
                && snapshot.contains("energy_state=NO_ENERGY_CAPABILITY");

        ItemStack[] fiveOakLogs = {
                new ItemStack(Items.OAK_LOG), ItemStack.EMPTY, new ItemStack(Items.OAK_LOG),
                ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY,
                new ItemStack(Items.OAK_LOG), new ItemStack(Items.OAK_LOG), new ItemStack(Items.OAK_LOG)
        };
        String fiveOakLogMask = RecipeShapeMatcher.occupiedMask(fiveOakLogs);
        boolean fiveLogLayoutIsPositionAware = "101000111".equals(fiveOakLogMask)
                && RecipeShapeMatcher.match(fiveOakLogs) == null
                && RecipeShapeMatcher.isPatternBoundToolOrArmorName("Oak Shovel");
        String oakShovelMechanicRequest = ItemMechanicValidator.generatedMechanicConcept(
                "Oak Shovel", "Energy storage", true, new ItemStackArray(fiveOakLogs));
        boolean unrelatedEnergyMechanicIgnored = "Oak Shovel".equals(oakShovelMechanicRequest);
        ItemIdeas mismatchedToolIdeas = new ItemIdeas();
        mismatchedToolIdeas.id[0] = "oak_shovel";
        mismatchedToolIdeas.names[0] = "Oak Shovel";
        mismatchedToolIdeas.analyzeMechanics(new ItemStackArray(fiveOakLogs));
        boolean mismatchedToolIsRed = mismatchedToolIdeas.mechanicRequired[0]
                && !mismatchedToolIdeas.mechanicVerified[0]
                && mismatchedToolIdeas.mechanicDescriptions[0].contains("MISSING");

        ItemResult mismatchedShovelResult = new ItemResult();
        mismatchedShovelResult.implementation_type = "template";
        mismatchedShovelResult.implementation_id = "minecraft:diamond_shovel";
        mismatchedShovelResult.item_class = "minecraft:diamond_shovel";
        mismatchedShovelResult.special_book_operation = "none";
        ItemStack generatedMismatchedShovel = GeneratedItem.makeItem(
                mismatchedShovelResult, "debug_mismatched_shovel", "Oak Shovel", new ItemStackArray(fiveOakLogs));
        CompoundTag mismatchedShovelData = generatedMismatchedShovel
                .getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                .copyTag().getCompound("aicraft");
        Component mismatchedShovelName = generatedMismatchedShovel.get(DataComponents.CUSTOM_NAME);
        Integer mismatchedRed = ChatFormatting.RED.getColor();
        boolean generatedMismatchedToolIsRed = mismatchedShovelData.getBoolean("mechanicRequired")
                && !mismatchedShovelData.getBoolean("mechanicVerified")
                && "missing".equals(mismatchedShovelData.getString("mechanicStatus"))
                && mismatchedShovelData.getString("mechanicFailureReason").contains("3x3 layout")
                && mismatchedShovelName != null && mismatchedRed != null
                && mismatchedShovelName.getStyle().getColor() != null
                && mismatchedShovelName.getStyle().getColor().getValue() == mismatchedRed;

        boolean blockEvidencePassed = ItemMechanicValidator.inspect(new ItemStack(Items.STONE))
                .features().contains("Can be placed as a block");
        boolean catalogPassed = RuntimeImplementationCatalog.findItem("minecraft:brush").isPresent()
                && RuntimeImplementationCatalog.findBlock("minecraft:stone").isPresent()
                && RuntimeImplementationCatalog.selfTestDescriptorIndex()
                && RuntimeImplementationCatalog.selfTestFullNamespaceIdentity()
                && RuntimeImplementationCatalog.selfTestChargeIsStackBound()
                && GeneratedItemClassRegistry.isAllowedItemImplementation(Items.BRUSH)
                && !GeneratedItemClassRegistry.isAllowedItemImplementation(Items.TNT);

        ItemStack emptyEnchantedBook = new ItemStack(Items.ENCHANTED_BOOK);
        ItemStack bookTarget = new ItemStack(Items.DIAMOND_PICKAXE);
        ItemStackArray emptyBookGrid = new ItemStackArray(new ItemStack[]{
                emptyEnchantedBook, bookTarget, ItemStack.EMPTY,
                ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY,
                ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY
        });
        boolean emptyBookRejected = !emptyBookGrid.hasBookModifierWithTarget();

        ItemStack enchantedBook = new ItemStack(Items.ENCHANTED_BOOK);
        var enchantmentRegistry = source.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        var efficiencyHolder = enchantmentRegistry.get(Enchantments.EFFICIENCY).orElseThrow();
        var unbreakingHolder = enchantmentRegistry.get(Enchantments.UNBREAKING).orElseThrow();
        var mendingHolder = enchantmentRegistry.get(Enchantments.MENDING).orElseThrow();

        ItemEnchantments.Mutable existingEnchantments = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        existingEnchantments.upgrade(efficiencyHolder, 1);
        existingEnchantments.upgrade(unbreakingHolder, 1);
        existingEnchantments.upgrade(mendingHolder, 1);
        ItemStack enchantTarget = new ItemStack(Items.DIAMOND_PICKAXE);
        enchantTarget.set(DataComponents.ENCHANTMENTS, existingEnchantments.toImmutable());

        ItemEnchantments.Mutable incomingEnchantments = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        incomingEnchantments.upgrade(efficiencyHolder, 3);
        incomingEnchantments.upgrade(unbreakingHolder, 2);
        enchantedBook.set(DataComponents.STORED_ENCHANTMENTS, incomingEnchantments.toImmutable());
        ItemStackArray enchantedBookGrid = new ItemStackArray(new ItemStack[]{
                enchantedBook, enchantTarget, ItemStack.EMPTY,
                ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY,
                ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY
        });
        ItemResult enchantResult = new ItemResult();
        enchantResult.implementation_type = "template";
        enchantResult.implementation_id = "minecraft:diamond_pickaxe";
        enchantResult.item_class = "minecraft:diamond_pickaxe";
        enchantResult.visual_description = "";
        enchantResult.mechanic_description = "";
        enchantResult.special_book_operation = "none";
        ItemStack enchantedOutput = GeneratedItem.makeItem(
                enchantResult, "debug_enchanted_pick", "Debug Enchanted Pickaxe", enchantedBookGrid);
        ItemEnchantments transferred = enchantedOutput.getOrDefault(
                DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        int transferredEfficiency = transferred.getLevel(efficiencyHolder);
        int transferredUnbreaking = transferred.getLevel(unbreakingHolder);
        int preservedMending = transferred.getLevel(mendingHolder);
        boolean enchantTransferPassed = transferredEfficiency == 3
                && transferredUnbreaking == 2 && preservedMending == 1;

        ItemResult unknownMechanicResult = new ItemResult();
        unknownMechanicResult.implementation_type = "template";
        unknownMechanicResult.implementation_id = "minecraft:brush";
        unknownMechanicResult.item_class = "minecraft:brush";
        unknownMechanicResult.requires_mechanic = false;
        unknownMechanicResult.mechanic_description = "teleportation";
        unknownMechanicResult.special_book_operation = "none";
        ItemStack unknownMechanicOutput = GeneratedItem.makeItem(
                unknownMechanicResult, "debug_unknown_mechanic", "Debug Unknown Mechanic Brush", null);
        CompoundTag unknownMechanicData = unknownMechanicOutput
                .getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                .copyTag().getCompound("aicraft");
        boolean unknownMechanicNotGreen = unknownMechanicData.getBoolean("mechanicRequired")
                && !unknownMechanicData.getBoolean("mechanicVerified")
                && "unknown".equals(unknownMechanicData.getString("mechanicStatus"));
        Component unknownName = unknownMechanicOutput.get(DataComponents.CUSTOM_NAME);
        Integer redText = ChatFormatting.RED.getColor();
        boolean missingMechanicNameRed = unknownName != null && redText != null
                && unknownName.getStyle().getColor() != null
                && unknownName.getStyle().getColor().getValue() == redText;
        ItemLore unknownLore = unknownMechanicOutput.getOrDefault(DataComponents.LORE, ItemLore.EMPTY);
        boolean missingMechanicDescriptionVisible = unknownLore.lines().stream()
                .anyMatch(line -> line.getString().startsWith("AICraft: UNKNOWN -"));
        ItemResult verifiedMechanicResult = new ItemResult();
        verifiedMechanicResult.implementation_type = "template";
        verifiedMechanicResult.implementation_id = "minecraft:elytra";
        verifiedMechanicResult.requires_mechanic = true;
        verifiedMechanicResult.mechanic_description = "flight";
        ItemStack verifiedMechanicOutput = GeneratedItem.makeItem(
                verifiedMechanicResult, "debug_verified_mechanic", "Debug Verified Glider", null);
        ItemLore verifiedLore = verifiedMechanicOutput.getOrDefault(DataComponents.LORE, ItemLore.EMPTY);
        boolean verifiedMechanicDescriptionVisible = verifiedLore.lines().stream()
                .anyMatch(line -> line.getString().startsWith("AICraft: Verified -"));
        ItemResult templateResult = new ItemResult();
        templateResult.implementation_type = "template";
        templateResult.implementation_id = "minecraft:diamond_pickaxe";
        templateResult.item_class = "minecraft:diamond_pickaxe";
        templateResult.visual_description = "AICraft template regression fixture";
        templateResult.mechanic_description = "";
        templateResult.special_book_operation = "none";
        ItemStack newTemplateOutput = GeneratedItem.makeItem(
                templateResult, "debug_new_template", "Debug New Template Item", null);
        ResourceLocation newOutputId = BuiltInRegistries.ITEM.getKey(newTemplateOutput.getItem());
        boolean templateOutputIsNewAICraftItem = newOutputId != null
                && "aicraft".equals(newOutputId.getNamespace())
                && !"minecraft:diamond_pickaxe".equals(newOutputId.toString())
                && "minecraft:diamond_pickaxe".equals(
                        GeneratedItemClassRegistry.getTemplateId(newTemplateOutput));

        ItemResult directItemResult = new ItemResult();
        directItemResult.implementation_type = "item";
        directItemResult.implementation_id = "minecraft:diamond_pickaxe";
        boolean directExistingItemRejected = false;
        try {
            GeneratedItemClassRegistry.resolve(directItemResult);
        } catch (IllegalArgumentException expected) {
            directExistingItemRejected = true;
        }

        ItemResult armorTemplateResult = new ItemResult();
        armorTemplateResult.implementation_type = "template";
        armorTemplateResult.implementation_id = "minecraft:diamond_helmet";
        armorTemplateResult.item_class = "minecraft:diamond_helmet";
        armorTemplateResult.visual_description = "AICraft armor template regression fixture";
        armorTemplateResult.requires_mechanic = true;
        armorTemplateResult.mechanic_description = "Equipment";
        armorTemplateResult.special_book_operation = "none";
        ItemStack generatedHelmet = GeneratedItem.makeItem(
                armorTemplateResult, "debug_template_helmet", "Debug Template Helmet", null);
        Equipable helmetEquipable = Equipable.get(generatedHelmet);
        boolean armorTemplateCreatesNewHeadEquipment = helmetEquipable != null
                && helmetEquipable.getEquipmentSlot() == EquipmentSlot.HEAD
                && "aicraft".equals(BuiltInRegistries.ITEM.getKey(generatedHelmet.getItem()).getNamespace());

        String normalizedMixedPickaxeName = RecipeNameResolver.resolve("Oak Scythe", new ItemStackArray(mixedPickaxe));
        boolean recipeNameKeepsDetectedCategory =
                "Mixed-Material Pickaxe".equals(normalizedMixedPickaxeName);

        boolean bookStateVisualPassed = TextureManager.selfTestBookStateMarks();
        boolean itemArtPassed = MinecraftPixelItemArt.selfTest();

        BufferedImage spriteFixture = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);
        for (int y = 24; y < 104; y++) {
            for (int x = 24; x < 104; x++) {
                int rgb = ((x / 8) + (y / 8)) % 2 == 0 ? 0xFF2F8F5B : 0xFFB77A42;
                spriteFixture.setRGB(x, y, rgb);
            }
        }
        BufferedImage pixelizedFixture = SpritePixelizer.pixelizeGuaranteed(spriteFixture);
        boolean pixelizerPassed = pixelizedFixture.getWidth() == pixelizedFixture.getHeight()
                && pixelizedFixture.getWidth() >= 16
                && pixelizedFixture.getWidth() <= SpritePixelizer.MAX_SIDE
                && hasOpaquePixel(pixelizedFixture)
                && LegacyModEncoder.encode(pixelizedFixture).isPresent();
        boolean spritePipelinePassed = SpritePipeline.selfTest();
        boolean sameCandidateAndPassed = RuntimeImplementationCatalog.selfTestSameCandidateAnd();
        boolean descriptorIndexPassed = RuntimeImplementationCatalog.selfTestDescriptorIndex();
        boolean namespaceIdentityPassed = RuntimeImplementationCatalog.selfTestFullNamespaceIdentity();
        boolean chargeStackBoundPassed = RuntimeImplementationCatalog.selfTestChargeIsStackBound();
        boolean adapterChargeScopePassed = RuntimeImplementationCatalog.selfTestAdapterChargeScope();
        boolean adapterDispatchPassed = RuntimeImplementationCatalog.selfTestAdapterDispatch();
        boolean blockStateIdentityPassed = RuntimeImplementationCatalog.selfTestBlockStateIdentity();

        boolean[] checks = {
                doorShapePassed, trapdoorShapePassed, fenceShapePassed, gateShapePassed,
                chestShapePassed, slabShapePassed, ordinaryBlockItemRejectedAsItemTemplate,
                mixedPassed, wrongPassed, distinctPassed, arbitraryMaterialsPassed,
                arbitraryHandlesPassed, toolMaterialRejected, wearableMaterialRejected,
                decorativePassed, functionalPassed, candidateIdPassed, combinedMechanicsPassed,
                unsupportedMechanicIsUnknown, ideaPacketCandidateRoundTrip,
                attributePassed, stackSnapshotPassed, blockEvidencePassed,
                catalogPassed, emptyBookRejected, enchantTransferPassed,
                unknownMechanicNotGreen, missingMechanicNameRed,
                missingMechanicDescriptionVisible, verifiedMechanicDescriptionVisible,
                templateOutputIsNewAICraftItem, directExistingItemRejected,
                armorTemplateCreatesNewHeadEquipment, recipeNameKeepsDetectedCategory,
                bookStateVisualPassed, itemArtPassed, pixelizerPassed, spritePipelinePassed,
                sameCandidateAndPassed, descriptorIndexPassed,
                namespaceIdentityPassed, chargeStackBoundPassed,
                adapterChargeScopePassed, adapterDispatchPassed, blockStateIdentityPassed,
                fiveLogLayoutIsPositionAware, unrelatedEnergyMechanicIgnored,
                mismatchedToolIsRed, generatedMismatchedToolIsRed
        };
        String[] labels = {
                "Door recipe is recognized and routed to a new AICraft block",
                "Trapdoor recipe is recognized as a placed block",
                "Fence recipe is recognized as a placed block",
                "Fence gate recipe is recognized as a placed block",
                "Chest recipe is recognized as a placed block",
                "Slab recipe is recognized as a placed block",
                "Existing vanilla BlockItem is rejected as an ordinary item template",
                "Mixed-material ItemStack pickaxe with two accepted handles",
                "Reject handle in the wrong slot",
                "Reject duplicate head-material Item identity",
                "Accept three arbitrary untagged distinct material Item identities",
                "Accept different rod/shaft handle implementations in the two handle slots",
                "Reject a damageable/tool item as a head material",
                "Reject a wearable item as a head material",
                "Decorative wings are RED",
                "Elytra-backed functional wings are VERIFIED",
                "Exact supporting registry ID is returned for the idea and selected output",
                "Powered wings require flight AND energy on the same implementation",
                "Unrecognized functional abilities remain UNKNOWN, not falsely no-mechanic/green",
                "Exact candidate registry ID survives ItemIdeas packet serialization",
                "Active movement attribute is detected from the real ItemStack component",
                "ItemStack snapshot includes damage, custom data, attributes, enchantments and energy state",
                "Placeable BlockItem implementation is detected",
                "Live catalog discovers brush/stone and rejects TNT",
                "Empty enchanted book is not accepted as an enchantment modifier",
                "Real efficiency enchantment transfers from an enchanted book to a compatible pickaxe",
                "Unrecognized requested mechanics remain UNKNOWN instead of being marked verified by a generic hook",
                "Missing required mechanic forces the generated item name to RED",
                "Missing required mechanic explanation is visible in item Lore",
                "Verified Elytra flight capability is described in item Lore",
                "Selected mod Item is a template and the output is a new AICraft ItemStack",
                "Direct existing ItemStack output is rejected",
                "Armor template creates a new AICraft item in the correct equipment slot",
                "A detected mixed pickaxe recipe cannot be renamed as a scythe",
                "Open/sealed book state marks preserve the sprite size and change at most a few pixels",
                "Item art renderer creates distinct Minecraft-style pixel silhouettes at 16x16 and 32x32",
                "Item pixelizer outputs a square 16-32px sprite and legacy processor round-trips it exactly",
                "SpritePipeline records normal, fallback and unreadable image routes",
                "Multiple mechanics require VERIFIED evidence from one exact candidate",
                "Registry descriptors cover every Item/Block, preserve full IDs and reuse cached immutable index",
                "Identical item paths in two namespaces remain separate implementations",
                "Default-stack energy is never treated as proof of live charged ingredient",
                "Trusted adapter charge evidence is UNKNOWN for default probes and usable for actual stacks",
                "Trusted Item/Block adapters receive the exact supplied stack/state and bind evidence to its candidate ID",
                "A BlockState from another registered block cannot satisfy the selected block candidate",
                "Five oak logs at slots 0,2,6,7,8 keep mask 101/000/111 and cannot be mistaken for a tool",
                "An unrelated Energy Storage claim cannot make an ordinary Oak Shovel falsely red",
                "A tool idea without a matching grid silhouette is retained but marked MISSING/red",
                "The final generated tool item also stays MISSING/red when its recipe layout is unsupported"
        };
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

    private static final class DebugRodItem extends Item {
        private DebugRodItem() {
            super(new Item.Properties());
        }
    }

    private static final class DebugShaftItem extends Item {
        private DebugShaftItem() {
            super(new Item.Properties());
        }
    }

    private static boolean hasOpaquePixel(BufferedImage image) {
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if ((image.getRGB(x, y) >>> 24) > 0) return true;
            }
        }
        return false;
    }

    /**
     * Runs the item/mechanic and generated-block fixture suites and verifies
     * that the runtime catalogue is populated. This is a server-side smoke
     * audit; placement, rendering, persistence and modpack-specific books
     * still require an actual client/server session.
     */
    private static boolean validatePackagedResource(String path) {
        try (InputStream input = AICraftDebugCommand.class.getResourceAsStream(path)) {
            if (input == null) return false;
            String content = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            if (path.endsWith(".json")) {
                JsonParser.parseString(content);
            }
            if (path.contains("/loot_table/blocks/")) {
                if (content.contains("minecraft:copy_nbt")) return false;
                if (!path.endsWith("/ai_crafting_table.json")
                        && !content.contains("minecraft:copy_custom_data")) {
                    return false;
                }
            }
            return true;
        } catch (IOException | RuntimeException error) {
            return false;
        }
    }

    private static int runResourceAudit(CommandSourceStack source) {
        String[] resources = {
                "/assets/aicraft/blockstates/ai_crafting_table.json",
                "/assets/aicraft/blockstates/ai_block.json",
                "/assets/aicraft/blockstates/ai_cross.json",
                "/assets/aicraft/blockstates/ai_fence.json",
                "/assets/aicraft/blockstates/ai_slab.json",
                "/assets/aicraft/blockstates/ai_stairs.json",
                "/assets/aicraft/blockstates/ai_wall.json",
                "/assets/aicraft/models/block/ai_crafting_table.json",
                "/assets/aicraft/models/block/ai_block.json",
                "/assets/aicraft/models/item/ai_crafting_table.json",
                "/assets/aicraft/models/item/ai_block.json",
                "/assets/aicraft/models/item/ai_cross.json",
                "/assets/aicraft/models/item/ai_fence.json",
                "/assets/aicraft/models/item/ai_slab.json",
                "/assets/aicraft/models/item/ai_stairs.json",
                "/assets/aicraft/models/item/ai_wall.json",
                "/assets/aicraft/models/item/meta_helmet_item.json",
                "/assets/aicraft/models/item/meta_chestplate_item.json",
                "/assets/aicraft/models/item/meta_leggings_item.json",
                "/assets/aicraft/models/item/meta_boots_item.json",
                "/data/aicraft/loot_table/blocks/ai_crafting_table.json",
                "/data/aicraft/loot_table/blocks/ai_block.json",
                "/data/aicraft/loot_table/blocks/ai_cross.json",
                "/data/aicraft/loot_table/blocks/ai_fence.json",
                "/data/aicraft/loot_table/blocks/ai_slab.json",
                "/data/aicraft/loot_table/blocks/ai_stairs.json",
                "/data/aicraft/loot_table/blocks/ai_wall.json",
                "/data/aicraft/tags/item/special_book_modifiers.json",
                "/data/aicraft/tags/item/special_book_targets.json",
                "/META-INF/LICENSE-MISMOTOMOS.txt",
                "/META-INF/LICENSE-UPSTREAM.txt",
                "/META-INF/LICENSE.txt",
                "/META-INF/NOTICE-MISMOTOMOS.txt"
        };
        int passed = 0;
        for (String resource : resources) {
            boolean valid = validatePackagedResource(resource);
            if (valid) passed++;
            source.sendSuccess(() -> Component.literal(resource + ": " + (valid ? "VALID" : "MISSING/INVALID"))
                    .withStyle(valid ? ChatFormatting.GREEN : ChatFormatting.RED), false);
        }
        final int total = resources.length;
        final int result = passed;
        source.sendSuccess(() -> Component.literal("Resource audit: " + result + "/" + total + " FOUND")
                .withStyle(result == total ? ChatFormatting.GREEN : ChatFormatting.RED), false);
        return result == total ? 1 : 0;
    }

    private static int inspectPlacedBlock(ServerPlayer player) {
        BlockPos pos = player.blockPosition().below();
        var state = player.level().getBlockState(pos);
        if (!(player.level().getBlockEntity(pos) instanceof AIBlockEntity blockEntity)) {
            player.sendSystemMessage(Component.literal("No generated AI block entity found directly beneath you at " + pos)
                    .withStyle(ChatFormatting.YELLOW));
            player.sendSystemMessage(Component.literal("Stand on a placed generated block and run /aicraft debug placedblock."));
            return 0;
        }
        player.sendSystemMessage(Component.literal("Placed generated block at " + pos)
                .withStyle(ChatFormatting.GREEN));
        player.sendSystemMessage(Component.literal("Block registry ID: " + BuiltInRegistries.BLOCK.getKey(state.getBlock())));
        player.sendSystemMessage(Component.literal("Generated ID: " + blockEntity.getTextureId()));
        player.sendSystemMessage(Component.literal("Class: " + state.getBlock().getClass().getName()));
        player.sendSystemMessage(Component.literal("State properties: " + state.getValues()));
        player.sendSystemMessage(Component.literal("Tool=" + blockEntity.tool().getSerializedName()
                + " | hardness=" + blockEntity.hardness().getSerializedName()
                + " | sound=" + blockEntity.soundType()
                + " | flammable=" + blockEntity.flammable()));
        player.sendSystemMessage(Component.literal("Saved block entity data: " + blockEntity.getAicraftTag()));
        return blockEntity.getTextureId() == null ? 0 : 1;
    }

    private static int runFullAudit(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal("=== AI Crafting Lab full debug audit ===")
                .withStyle(ChatFormatting.AQUA), false);
        int itemResult = runSelfTests(source);
        int blockResult = runBlockSelfTests(source);
        int resourceResult = runResourceAudit(source);
        int itemCount = RuntimeImplementationCatalog.itemCount();
        int blockCount = RuntimeImplementationCatalog.blockCount();
        boolean registryPassed = itemCount > 0 && blockCount > 0
                && RuntimeImplementationCatalog.findItem("minecraft:brush").isPresent()
                && RuntimeImplementationCatalog.findBlock("minecraft:stone").isPresent()
                && RuntimeImplementationCatalog.selfTestDescriptorIndex();
        source.sendSuccess(() -> Component.literal("Runtime safe catalogue: "
                + itemCount + " items; " + blockCount + " blocks; "
                + (registryPassed ? "PASS" : "FAIL"))
                .withStyle(registryPassed ? ChatFormatting.GREEN : ChatFormatting.RED), false);
        source.sendSuccess(() -> Component.literal(
                "Special turquoise book: hold it and run /aicraft debug specialbook register; exact item ID is saved in config/aicraft-special-books.json. Use list/unregister to manage it.")
                .withStyle(ChatFormatting.YELLOW), false);
        boolean passed = itemResult == 1 && blockResult == 1 && resourceResult == 1 && registryPassed;
        source.sendSuccess(() -> Component.literal(passed
                        ? "DEBUG AUDIT PASSED. Now run client/server integration tests."
                        : "DEBUG AUDIT FAILED. Review the red checks above.")
                .withStyle(passed ? ChatFormatting.GREEN : ChatFormatting.RED), false);
        return passed ? 1 : 0;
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

        boolean mechanicStatusPassed = AIBlockInstaller.selfTestMechanicStatus();
        boolean shapedLayoutPassed = ShapedBlockRecipe.selfTestLayouts();
        boolean oversizedPngRejected = BlockFaces.selfTestRejectsOversizedPngHeader();
        boolean[] checks = {pngPassed, facePassed, crossPassed, batchPassed, variantsPassed,
                mechanicStatusPassed, shapedLayoutPassed, oversizedPngRejected};
        String[] labels = {"PNG fixture encoding", "Three 16x16 faces validate as opaque block",
                "Cross sprite and plant bounds validate", "Texture batching keeps one oversized first entry",
                "Cube/slab/stairs/fence/wall/cross items are registered",
                "Generated block properties verify correctly; unsupported storage/energy/flight stay red",
                "Original slab/stairs/wall/fence layouts and localized/sanitized names match",
                "Reject oversized PNG dimensions before image decoding"};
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
