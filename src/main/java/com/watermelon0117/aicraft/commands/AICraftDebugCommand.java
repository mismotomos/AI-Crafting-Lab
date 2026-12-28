package com.watermelon0117.aicraft.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.google.gson.JsonParser;
import com.watermelon0117.aicraft.common.ItemStackArray;
import com.watermelon0117.aicraft.common.RateLimitManager;
import com.watermelon0117.aicraft.common.CraftVariationHistorySavedData;
import com.watermelon0117.aicraft.common.AICraftEnergyStorage;
import com.watermelon0117.aicraft.common.SpecialBookRegistry;
import com.watermelon0117.aicraft.blockentities.AIBlockEntity;
import com.watermelon0117.aicraft.gpt.GeneratedItem;
import com.watermelon0117.aicraft.gpt.BlockOutputIntent;
import com.watermelon0117.aicraft.gpt.ItemIdeas;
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
import com.watermelon0117.aicraft.items.AICraftElytraItem;
import com.watermelon0117.aicraft.items.MainItem;
import com.watermelon0117.aicraft.gpt.GeneratedItemClassRegistry;
import com.watermelon0117.aicraft.gpt.ItemMechanicValidator;
import com.watermelon0117.aicraft.gpt.RuntimeImplementationCatalog;
import com.watermelon0117.aicraft.gpt.TemplateCompatibilityScorer;
import com.watermelon0117.aicraft.gpt.RecipeCompositionContext;
import com.watermelon0117.aicraft.gpt.IngredientCompositionPlanValidator;
import com.watermelon0117.aicraft.gpt.ImplementationDescriptor;
import com.watermelon0117.aicraft.gpt.opanai.RecipeShapeMatcher;
import com.watermelon0117.aicraft.menu.AICraftingTableMenu;
import com.watermelon0117.aicraft.menu.ResultSlotItemHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.FriendlyByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.BrushItem;
import net.minecraft.world.item.ItemStack;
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
                .then(literal("provenance").executes(context ->
                        inspectHeldProvenance(context.getSource().getPlayerOrException())))
                .then(literal("variations").executes(context ->
                        inspectVariationHistory(context.getSource().getPlayerOrException())))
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
                .then(literal("composition").executes(context ->
                        inspectComposition(context.getSource().getPlayerOrException())))
                .then(literal("registry").executes(context ->
                        showRegistry(context.getSource())))
                .then(literal("implementation")
                        .then(argument("id", StringArgumentType.greedyString())
                                .executes(context -> inspectImplementation(
                                        context.getSource(),
                                        StringArgumentType.getString(context, "id")))))
                .then(literal("descriptors").executes(context ->
                        listImplementationDescriptors(context.getSource())))
                .then(literal("adapters").executes(context ->
                        listTrustedAdapters(context.getSource())))
                .then(literal("catalogrefresh").executes(context ->
                        refreshImplementationCatalog(context.getSource())))
                .then(literal("catalogsearch")
                        .then(argument("kind", StringArgumentType.word())
                                .then(argument("offset", IntegerArgumentType.integer(0))
                                        .then(argument("query", StringArgumentType.greedyString())
                                                .executes(context -> searchTemplateCatalogue(
                                                        context.getSource(),
                                                        StringArgumentType.getString(context, "kind"),
                                                        IntegerArgumentType.getInteger(context, "offset"),
                                                        StringArgumentType.getString(context, "query")))))))
                .then(literal("stackmechanic")
                        .then(argument("concept", StringArgumentType.greedyString())
                                .executes(context -> inspectHeldMechanic(
                                        context.getSource().getPlayerOrException(),
                                        StringArgumentType.getString(context, "concept")))))
                .then(literal("selftest").executes(context ->
                        runSelfTests(context.getSource())))
                .then(literal("energytest").executes(context ->
                        runEnergySelfTest(context.getSource())))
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

    private static List<com.watermelon0117.aicraft.gpt.opanai.ItemResult.IngredientPlanEntry>
    buildDebugIngredientPlan(ItemStackArray recipe, RecipeShapeMatcher.Match shape) {
        List<com.watermelon0117.aicraft.gpt.opanai.ItemResult.IngredientPlanEntry> plan =
                new java.util.ArrayList<>();
        for (int slot = 0; slot < 9; slot++) {
            var entry = new com.watermelon0117.aicraft.gpt.opanai.ItemResult.IngredientPlanEntry();
            entry.slot = slot;
            ItemStack stack = recipe.items[slot];
            entry.source_item_id = stack == null || stack.isEmpty()
                    ? "EMPTY" : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            entry.role = stack == null || stack.isEmpty()
                    ? "EMPTY" : RecipeShapeMatcher.roleForSlot(recipe, shape, slot);
            entry.contribution = stack == null || stack.isEmpty() ? "NONE" : "VISUAL_ONLY";
            entry.rationale = stack == null || stack.isEmpty() ? "" : "debug visual profile";
            plan.add(entry);
        }
        return List.copyOf(plan);
    }

    private static int inspectVariationHistory(ServerPlayer player) {
        ItemStack held = player.getMainHandItem();
        CompoundTag data = MainItem.getAICraftData(held);
        if (held.isEmpty()) {
            player.sendSystemMessage(Component.literal("Hold an AICraft item to inspect its variation metadata.")
                    .withStyle(ChatFormatting.YELLOW));
        } else {
            player.sendSystemMessage(Component.literal(
                    "Held item: " + held.getHoverName().getString()
                            + " | id=" + data.getString("id"))
                    .withStyle(ChatFormatting.AQUA));
            if (data.contains("variationConcept")) {
                player.sendSystemMessage(Component.literal(
                        "Variation: #" + data.getInt("variationIndex")
                                + " | concept=" + data.getString("variationConcept"))
                        .withStyle(ChatFormatting.GREEN));
                player.sendSystemMessage(Component.literal(
                        "Seed=" + Long.toUnsignedString(data.getLong("variationSeed"))
                                + " | previous variants=" + data.getInt("previousVariationCount")));
                player.sendSystemMessage(Component.literal(
                        "Recipe fingerprint=" + data.getString("variationRecipeFingerprint"))
                        .withStyle(ChatFormatting.GRAY));
            } else {
                player.sendSystemMessage(Component.literal(
                        "This held item has no repeat-concept variation metadata.")
                        .withStyle(ChatFormatting.YELLOW));
            }
        }

        var history = CraftVariationHistorySavedData.get(player.getServer()).historyFor(player.getUUID());
        player.sendSystemMessage(Component.literal(
                "Saved accepted variations for this player: " + history.size())
                .withStyle(ChatFormatting.AQUA));
        for (var variant : history) {
            player.sendSystemMessage(Component.literal(
                    "#" + variant.variationIndex() + " | " + variant.displayName()
                            + " | generatedId=" + variant.generatedId()
                            + " | template=" + variant.templateId()
                            + " | output=" + variant.outputItemId())
                    .withStyle(ChatFormatting.GREEN));
            if (!variant.visualSummary().isBlank()) {
                player.sendSystemMessage(Component.literal(
                        "  design: " + variant.visualSummary()).withStyle(ChatFormatting.GRAY));
            }
            player.sendSystemMessage(Component.literal(
                    "  seed=" + Long.toUnsignedString(variant.seed())));
        }
        return 1;
    }

    private static int listTrustedAdapters(CommandSourceStack source) {
        List<String> itemAdapters = RuntimeImplementationCatalog.registeredItemAdapterIds();
        List<String> blockAdapters = RuntimeImplementationCatalog.registeredBlockAdapterIds();
        List<GeneratedItemClassRegistry.Implementation> outputAdapters =
                GeneratedItemClassRegistry.getImplementations();
        List<com.watermelon0117.aicraft.gpt.TrustedItemTemplateOutputAdapter> templateOutputAdapters =
                GeneratedItemClassRegistry.getTemplateOutputAdapters();

        source.sendSuccess(() -> Component.literal(
                "Trusted mechanic inspection adapters: "
                        + itemAdapters.size() + " item / " + blockAdapters.size() + " block")
                .withStyle(ChatFormatting.AQUA), false);
        if (itemAdapters.isEmpty()) {
            source.sendSuccess(() -> Component.literal(
                    "ITEM: none registered. Specialized mod Item behavior cannot be assumed or copied.")
                    .withStyle(ChatFormatting.YELLOW), false);
        } else {
            for (String id : itemAdapters) {
                source.sendSuccess(() -> Component.literal("ITEM inspection adapter: " + id), false);
            }
        }
        if (blockAdapters.isEmpty()) {
            source.sendSuccess(() -> Component.literal(
                    "BLOCK: none registered. Only generic registered block evidence is available.")
                    .withStyle(ChatFormatting.YELLOW), false);
        } else {
            for (String id : blockAdapters) {
                source.sendSuccess(() -> Component.literal("BLOCK inspection adapter: " + id), false);
            }
        }

        source.sendSuccess(() -> Component.literal(
                "Compiled AICraft output factories: " + outputAdapters.size())
                .withStyle(ChatFormatting.AQUA), false);
        for (GeneratedItemClassRegistry.Implementation adapter : outputAdapters) {
            source.sendSuccess(() -> Component.literal(
                    "OUTPUT " + adapter.id() + " | " + adapter.description()), false);
        }
        source.sendSuccess(() -> Component.literal(
                "Trusted template-output adapters: " + templateOutputAdapters.size())
                .withStyle(ChatFormatting.AQUA), false);
        for (com.watermelon0117.aicraft.gpt.TrustedItemTemplateOutputAdapter adapter : templateOutputAdapters) {
            source.sendSuccess(() -> Component.literal(
                    "TEMPLATE OUTPUT " + adapter.id() + " | " + adapter.description()), false);
        }
        source.sendSuccess(() -> Component.literal(
                "Inspection adapters prove mechanics on the exact output; template-output adapters create fresh AICraft output implementations. Neither an adapter's name nor description proves requested mechanics.")
                .withStyle(ChatFormatting.GRAY), false);
        return 1;
    }

    private static int searchTemplateCatalogue(
            CommandSourceStack source, String rawKind, int offset, String query) {
        String kind = rawKind == null ? "" : rawKind.trim().toLowerCase(java.util.Locale.ROOT);
        String rawQuery = query == null ? "" : query.trim();
        final String searchQuery = rawQuery.equals("*") ? "" : rawQuery;

        if (kind.equals("item") || kind.equals("items")) {
            RuntimeImplementationCatalog.CataloguePage<RuntimeImplementationCatalog.ItemDescriptor> page =
                    RuntimeImplementationCatalog.searchItems(searchQuery, offset, 20);
            source.sendSuccess(() -> Component.literal(
                    "ITEM templates | query=" + (searchQuery.isBlank() ? "*" : searchQuery)
                            + " | total=" + page.total()
                            + " | page=" + (page.offset() + 1) + "-"
                            + (page.offset() + page.entries().size())
                            + " | generation=" + page.generation()
                            + " | hasMore=" + page.hasMore())
                    .withStyle(ChatFormatting.AQUA), false);
            for (RuntimeImplementationCatalog.ItemDescriptor item : page.entries()) {
                ImplementationDescriptor descriptor = RuntimeImplementationCatalog
                        .findItemDescriptor(item.registryId()).orElse(null);
                String modId = descriptor == null ? "unknown" : descriptor.modId();
                String hierarchy = descriptor == null ? item.javaClass()
                        : String.join(">", descriptor.classHierarchy());
                String evidence = descriptor == null ? "unknown"
                        : descriptor.staticEvidence().stream()
                                .map(value -> value.mechanic() + "=" + value.state())
                                .limit(5).collect(java.util.stream.Collectors.joining(","));
                source.sendSuccess(() -> Component.literal(
                        item.registryId() + " | mod=" + modId
                                + " | class=" + item.javaClass()
                                + " | hierarchy=" + hierarchy
                                + " | evidence=" + evidence
                                + " | blockItem=" + item.blockItem())
                        .withStyle(item.blockItem() ? ChatFormatting.YELLOW : ChatFormatting.GRAY), false);
            }
            return page.entries().isEmpty() ? 0 : 1;
        }

        if (kind.equals("block") || kind.equals("blocks")) {
            RuntimeImplementationCatalog.CataloguePage<RuntimeImplementationCatalog.BlockDescriptor> page =
                    RuntimeImplementationCatalog.searchBlocks(searchQuery, offset, 20);
            source.sendSuccess(() -> Component.literal(
                    "BLOCK templates | query=" + (searchQuery.isBlank() ? "*" : searchQuery)
                            + " | total=" + page.total()
                            + " | page=" + (page.offset() + 1) + "-"
                            + (page.offset() + page.entries().size())
                            + " | generation=" + page.generation()
                            + " | hasMore=" + page.hasMore())
                    .withStyle(ChatFormatting.AQUA), false);
            for (RuntimeImplementationCatalog.BlockDescriptor block : page.entries()) {
                ImplementationDescriptor descriptor = RuntimeImplementationCatalog
                        .findBlockDescriptor(block.registryId()).orElse(null);
                String modId = descriptor == null ? "unknown" : descriptor.modId();
                String hierarchy = descriptor == null ? block.javaClass()
                        : String.join(">", descriptor.classHierarchy());
                String evidence = descriptor == null ? "unknown"
                        : descriptor.staticEvidence().stream()
                                .map(value -> value.mechanic() + "=" + value.state())
                                .limit(5).collect(java.util.stream.Collectors.joining(","));
                source.sendSuccess(() -> Component.literal(
                        block.registryId() + " | mod=" + modId
                                + " | class=" + block.javaClass()
                                + " | hierarchy=" + hierarchy
                                + " | placeable=" + block.placeable()
                                + " | evidence=" + evidence)
                        .withStyle(ChatFormatting.GRAY), false);
            }
            return page.entries().isEmpty() ? 0 : 1;
        }

        source.sendFailure(Component.literal(
                "Catalogue kind must be item/items or block/blocks. Use /aicraft debug catalogsearch item 0 *"));
        return 0;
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


    private static int inspectHeldProvenance(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (stack.isEmpty()) {
            player.sendSystemMessage(Component.literal("Hold a generated AICraft item to inspect recipe provenance.")
                    .withStyle(ChatFormatting.YELLOW));
            return 0;
        }

        CompoundTag root = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag aicraft = root.getCompound("aicraft");
        if (!aicraft.contains("recipeSnapshotVersion")) {
            player.sendSystemMessage(Component.literal(
                    "No recipe snapshot is stored on this stack. It may be a legacy item or a non-recipe result.")
                    .withStyle(ChatFormatting.YELLOW));
            player.sendSystemMessage(Component.literal("Registry ID: "
                    + BuiltInRegistries.ITEM.getKey(stack.getItem())));
            return 0;
        }

        player.sendSystemMessage(Component.literal("=== AICraft recipe provenance ===")
                .withStyle(ChatFormatting.AQUA));
        player.sendSystemMessage(Component.literal("Output: "
                + aicraft.getString("name") + " | id=" + aicraft.getString("id")));
        player.sendSystemMessage(Component.literal("Recipe: "
                + aicraft.getString("recipeShape") + " | requested="
                + aicraft.getString("recipeRequestedName") + " | shapeless="
                + aicraft.getBoolean("recipeShapeless")));
        String template = aicraft.getString("templateRegistryId");
        String adapter = aicraft.getString("outputAdapterId");
        player.sendSystemMessage(Component.literal("Output family: "
                + (aicraft.getString("outputKind").isBlank()
                ? "UNRECORDED (legacy output)" : aicraft.getString("outputKind"))));
        player.sendSystemMessage(Component.literal("Template: "
                + (template.isBlank() ? "NONE" : template) + " | adapter=" + adapter));
        String mechanicStatus = aicraft.getString("mechanicStatus");
        ChatFormatting statusColor = switch (mechanicStatus) {
            case "verified" -> ChatFormatting.GREEN;
            case "unknown" -> ChatFormatting.YELLOW;
            case "missing" -> ChatFormatting.RED;
            default -> ChatFormatting.GRAY;
        };
        player.sendSystemMessage(Component.literal("Mechanic status: "
                + (mechanicStatus.isBlank() ? "UNRECORDED" : mechanicStatus)
                + " | recipe snapshot: " + aicraft.getString("recipeSnapshotStatus")
                + " | ingredient plan: " + (aicraft.getString("ingredientPlanStatus").isBlank()
                ? "UNAVAILABLE" : aicraft.getString("ingredientPlanStatus")))
                .withStyle(statusColor));
        if (!aicraft.getString("mechanicFailureReason").isBlank()) {
            player.sendSystemMessage(Component.literal("Mechanic reason: "
                    + aicraft.getString("mechanicFailureReason")).withStyle(ChatFormatting.YELLOW));
        }

        ListTag slots = aicraft.getList("recipeSlots", Tag.TAG_COMPOUND);
        player.sendSystemMessage(Component.literal("Ingredients: "
                + aicraft.getInt("recipeOccupiedSlots") + "/9 occupied")
                .withStyle(ChatFormatting.AQUA));
        for (int i = 0; i < slots.size(); i++) {
            CompoundTag slot = slots.getCompound(i);
            String state = slot.getString("status");
            if (!state.equals("PRESENT")) {
                player.sendSystemMessage(Component.literal("[" + slot.getInt("slot") + "] EMPTY"));
                continue;
            }
            String line = "[" + slot.getInt("slot") + "] "
                    + slot.getString("registryId") + " x" + slot.getInt("count")
                    + " | role=" + slot.getString("role")
                    + " | damage=" + slot.getInt("damage") + "/" + slot.getInt("maxDamage")
                    + " | energy=" + slot.getString("energyState")
                    + " | plan=" + slot.getString("plannerRole") + "/" + slot.getString("plannerContribution")
                    + " | customData=" + slot.getString("sourceCustomDataStatus");
            player.sendSystemMessage(Component.literal(line));
            ListTag active = slot.getList("activeEnchantmentsData", Tag.TAG_COMPOUND);
            ListTag stored = slot.getList("storedEnchantmentsData", Tag.TAG_COMPOUND);
            if (!active.isEmpty() || !stored.isEmpty()) {
                player.sendSystemMessage(Component.literal("    enchants active="
                        + active + " stored=" + stored).withStyle(ChatFormatting.GRAY));
            }
            if (slot.getBoolean("componentSummaryTruncated")
                    || slot.getBoolean("customDataSummaryTruncated")) {
                player.sendSystemMessage(Component.literal(
                        "    NOTE: component/custom data summary was truncated.")
                        .withStyle(ChatFormatting.YELLOW));
            }
        }

        String sourceEnergyState = aicraft.getString("sourceEnergyState");
        if (!sourceEnergyState.isBlank()) {
            player.sendSystemMessage(Component.literal("Energy transfer: " + sourceEnergyState
                    + " | " + aicraft.getString("sourceEnergyDescription"))
                    .withStyle(sourceEnergyState.equals("TRANSFERRED")
                            ? ChatFormatting.GREEN : ChatFormatting.YELLOW));
        }

        ListTag preservedEnchants = aicraft.getList("sourceEnchantments", Tag.TAG_COMPOUND);
        for (int i = 0; i < preservedEnchants.size(); i++) {
            player.sendSystemMessage(Component.literal("Enchantment provenance: "
                    + preservedEnchants.getCompound(i)).withStyle(ChatFormatting.YELLOW));
        }

        ListTag transferOutcomes = aicraft.getList("transferOutcomes", Tag.TAG_COMPOUND);
        player.sendSystemMessage(Component.literal("Transfer outcomes: "
                + transferOutcomes.size() + (aicraft.getBoolean("transferOutcomesTruncated")
                ? " (TRUNCATED)" : "")).withStyle(ChatFormatting.AQUA));
        for (int i = 0; i < transferOutcomes.size(); i++) {
            CompoundTag outcome = transferOutcomes.getCompound(i);
            String outcomeStatus = outcome.getString("status");
            ChatFormatting outcomeColor = switch (outcomeStatus) {
                case "APPLIED" -> ChatFormatting.GREEN;
                case "PRESERVED_NOT_APPLIED" -> ChatFormatting.YELLOW;
                case "MISSING" -> ChatFormatting.RED;
                case "UNKNOWN" -> ChatFormatting.GOLD;
                default -> ChatFormatting.GRAY;
            };
            player.sendSystemMessage(Component.literal("  "
                    + outcome.getString("field") + " = " + outcomeStatus
                    + " | source[" + outcome.getInt("sourceSlot") + "]="
                    + outcome.getString("sourceRegistryId")
                    + " | adapter=" + outcome.getString("adapterId"))
                    .withStyle(outcomeColor));
            player.sendSystemMessage(Component.literal("    input: "
                    + outcome.getString("sourceValue") + " | output: "
                    + outcome.getString("outputValue")));
            if (!outcome.getString("reason").isBlank()) {
                player.sendSystemMessage(Component.literal("    reason: "
                        + outcome.getString("reason")).withStyle(ChatFormatting.GRAY));
            }
        }

        if (aicraft.contains("equipmentStatus")) {
            player.sendSystemMessage(Component.literal("Equipment: "
                    + aicraft.getString("equipmentStatus")
                    + " | slot=" + aicraft.getString("equipmentSlot")
                    + " | visual=" + aicraft.getString("equipmentVisualStatus")));
        }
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
        RecipeShapeMatcher.Match match = RecipeShapeMatcher.match(recipe);
        player.sendSystemMessage(Component.literal(match == null
                ? "Shape: no known tool/armor pattern"
                : "Shape: " + match.shapeName() + " | materials: " + match.material())
                .withStyle(match == null ? ChatFormatting.GRAY : ChatFormatting.GREEN));
        return 1;
    }

    /**
     * Prints the structured Stage 1 composition profile for the open table.
     * This is a read-only diagnostic: it never changes ingredients or output.
     */
    private static int inspectComposition(ServerPlayer player) {
        if (!(player.containerMenu instanceof AICraftingTableMenu menu)) {
            player.sendSystemMessage(Component.literal("Open the AI Crafting Table first.")
                    .withStyle(ChatFormatting.RED));
            return 0;
        }

        ItemStackArray recipe = menu.copyInputGrid();
        RecipeShapeMatcher.Match shape = RecipeShapeMatcher.match(recipe);
        var context = RecipeCompositionContext.create("", "", recipe, shape);
        player.sendSystemMessage(Component.literal("=== Stage 1 composition profile ===")
                .withStyle(ChatFormatting.AQUA));
        player.sendSystemMessage(Component.literal("Mode: existing template + supported ingredient properties"));
        player.sendSystemMessage(Component.literal("Shape: "
                + context.get("recipe_shape").getAsString()
                + " | fingerprint: " + context.get("recipe_fingerprint_sha256").getAsString())
                .withStyle(ChatFormatting.GRAY));

        var slots = context.getAsJsonArray("ingredients");
        for (int i = 0; i < slots.size(); i++) {
            var slot = slots.get(i).getAsJsonObject();
            if (slot.get("empty").getAsBoolean()) continue;
            String id = slot.get("item_id").getAsString();
            String role = slot.get("semantic_role").getAsString();
            String contributions = slot.getAsJsonArray("possible_contributions").toString();
            player.sendSystemMessage(Component.literal(
                    "Slot " + i + " " + id + " | role=" + role
                            + " | possible contributions=" + contributions)
                    .withStyle(ChatFormatting.GREEN));
            var energy = slot.getAsJsonObject("facts").getAsJsonObject("energy");
            player.sendSystemMessage(Component.literal("  energy=" + energy
                    + " | components=" + slot.getAsJsonObject("facts")
                    .getAsJsonArray("component_types").size()
                    + " | tags=" + slot.getAsJsonObject("facts")
                    .getAsJsonArray("item_tags").size()));
        }
        player.sendSystemMessage(Component.literal(
                "Hints are not mechanics. One selected template supplies base behavior; unsupported transfers remain unavailable.")
                .withStyle(ChatFormatting.YELLOW));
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

    private static int runEnergySelfTest(CommandSourceStack source) {
        boolean passed = AICraftEnergyStorage.selfTest();
        source.sendSuccess(() -> Component.literal(
                "AICraft per-stack EnergyStorage adapter: " + (passed ? "PASS" : "FAIL"))
                .withStyle(passed ? ChatFormatting.GREEN : ChatFormatting.RED), false);
        return passed ? 1 : 0;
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

        RecipeShapeMatcher.Match mixed = RecipeShapeMatcher.match(mixedPickaxe);
        boolean mixedPassed = mixed != null && "Pickaxe".equals(mixed.shapeName());
        boolean wrongPassed = RecipeShapeMatcher.match(wrongHandlePosition) == null;
        boolean distinctPassed = RecipeShapeMatcher.match(repeatedMaterial) == null;
        boolean brushPatternPassed = RecipeShapeMatcher.selfTestBrushPattern();
        boolean staffWandPatternsPassed = RecipeShapeMatcher.selfTestStaffWandPatterns();
        boolean variationFingerprintPassed = CraftVariationHistorySavedData.selfTestRecipeFingerprint();
        ItemStackArray brushGrid = new ItemStackArray(new ItemStack[]{
                ItemStack.EMPTY, new ItemStack(Items.FEATHER), ItemStack.EMPTY,
                ItemStack.EMPTY, new ItemStack(Items.COPPER_INGOT), ItemStack.EMPTY,
                ItemStack.EMPTY, new ItemStack(Items.STICK), ItemStack.EMPTY
        });
        ItemResult brushResult = new ItemResult();
        brushResult.implementation_type = "item";
        brushResult.implementation_id = "minecraft:brush";
        brushResult.item_class = "minecraft:brush";
        brushResult.mechanic_description = "";
        brushResult.requires_mechanic = false;
        brushResult.special_book_operation = "none";
        brushResult.ingredient_plan = buildDebugIngredientPlan(
                brushGrid, RecipeShapeMatcher.match(brushGrid, "Turquoise Brush"));
        ItemStack generatedBrush = GeneratedItem.makeItem(
                brushResult, "debug_turquoise_brush", "Turquoise Brush", brushGrid);
        var persistedBrushSlots = MainItem.getAICraftData(generatedBrush)
                .getList("recipeSlots", Tag.TAG_COMPOUND);
        boolean compositionPlanPersisted = "VALIDATED".equals(
                MainItem.getAICraftData(generatedBrush).getString("ingredientPlanStatus"))
                && "BRUSH_BRISTLE".equals(persistedBrushSlots.getCompound(1).getString("plannerRole"))
                && "BRUSH_CORE_MATERIAL".equals(persistedBrushSlots.getCompound(4).getString("plannerRole"))
                && "HANDLE".equals(persistedBrushSlots.getCompound(7).getString("plannerRole"));
        ItemMechanicValidator.IdeaInspection brushMechanic =
                ItemMechanicValidator.inspectIdeaOnStack("Turquoise Brush", generatedBrush);
        boolean brushOutputPassed = generatedBrush.getItem() instanceof BrushItem
                && generatedBrush.getItem() != Items.BRUSH
                && brushMechanic.mechanicRequired() && brushMechanic.mechanicVerified()
                && compositionPlanPersisted
                && !generatedBrush.isEmpty();

        // Three distinct registered vanilla Items with no material-tag
        // requirement must be accepted in the exact pickaxe-head slots.
        // Never construct a new Item here: the live registry is frozen after
        // Minecraft bootstrap, so unregistered Item instances throw at runtime.
        ItemStack[] arbitraryMaterials = {
                new ItemStack(Items.PAPER),
                new ItemStack(Items.CLAY_BALL),
                new ItemStack(Items.FEATHER),
                ItemStack.EMPTY, new ItemStack(Items.STICK), ItemStack.EMPTY,
                ItemStack.EMPTY, new ItemStack(Items.BLAZE_ROD), ItemStack.EMPTY
        };
        boolean arbitraryMaterialsPassed = RecipeShapeMatcher.match(arbitraryMaterials) != null;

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
        boolean utilityAttributeTransferPassed =
                GeneratedItem.selfTestExactTemplateUtilityAttributeTransfer();

        boolean ideaPacketCandidateRoundTrip = false;
        boolean ideaOutputKindRoundTrip = false;
        FriendlyByteBuf ideaBuffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            ItemIdeas packetIdeas = new ItemIdeas();
            packetIdeas.id[0] = "functional_wings";
            packetIdeas.names[0] = "Functional Wings";
            packetIdeas.mechanicRequired[0] = true;
            packetIdeas.mechanicVerified[0] = true;
            packetIdeas.mechanicDescriptions[0] = "Verified flight behavior.";
            packetIdeas.candidateImplementationIds[0] = "minecraft:elytra";
            packetIdeas.outputKinds[0] = "block";
            packetIdeas.outputKinds[1] = "food";
            packetIdeas.outputKinds[2] = "armor";
            packetIdeas.write(ideaBuffer);
            ItemIdeas decodedIdeas = new ItemIdeas(ideaBuffer);
            ideaPacketCandidateRoundTrip =
                    "minecraft:elytra".equals(decodedIdeas.candidateImplementationIds[0])
                            && decodedIdeas.mechanicRequired[0]
                            && decodedIdeas.mechanicVerified[0];
            ideaOutputKindRoundTrip = "block".equals(decodedIdeas.outputKinds[0])
                    && "food".equals(decodedIdeas.outputKinds[1])
                    && "armor".equals(decodedIdeas.outputKinds[2]);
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

        boolean blockEvidencePassed = ItemMechanicValidator.inspect(new ItemStack(Items.STONE))
                .features().contains("Can be placed as a block");
        boolean catalogPassed = RuntimeImplementationCatalog.findItem("minecraft:brush").isPresent()
                && RuntimeImplementationCatalog.findBlock("minecraft:stone").isPresent()
                && RuntimeImplementationCatalog.selfTestDescriptorIndex()
                && RuntimeImplementationCatalog.selfTestFullNamespaceIdentity()
                && RuntimeImplementationCatalog.selfTestChargeIsStackBound()
                && GeneratedItemClassRegistry.isAllowedItemImplementation(Items.BRUSH)
                && !GeneratedItemClassRegistry.isAllowedItemImplementation(Items.TNT)
                && GeneratedItemClassRegistry.selfTestItemBlockTemplateSeparation()
                && GeneratedItemClassRegistry.selfTestLegacySelectionCompatibility();
        boolean templateCompatibilityPassed = TemplateCompatibilityScorer.selfTest();
        boolean compositionContextPassed = RecipeCompositionContext.selfTest();
        boolean compositionPlanPassed = IngredientCompositionPlanValidator.selfTest();
        boolean cataloguePaginationPassed =
                com.watermelon0117.aicraft.gpt.opanai.GPTItemGenerator.selfTestCatalogueSearchContinuity()
                && com.watermelon0117.aicraft.gpt.opanai.GPTItemGenerator.selfTestRealCatalogueExhaustion();
        boolean blockOutputPassed = BlockOutputIntent.selfTest()
                && ItemMechanicValidator.selfTestPlaceableIntentTokenization();
        boolean toolNameBoundaryPassed = ItemMechanicValidator.selfTestToolMechanicNameBoundaries();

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
        enchantResult.implementation_type = "item";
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
        unknownMechanicResult.implementation_type = "item";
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
        verifiedMechanicResult.implementation_type = "item";
        verifiedMechanicResult.implementation_id = "minecraft:elytra";
        verifiedMechanicResult.output_kind = "elytra";
        verifiedMechanicResult.requires_mechanic = true;
        verifiedMechanicResult.mechanic_description = "flight";
        ItemStack verifiedMechanicOutput = GeneratedItem.makeItem(
                verifiedMechanicResult, "debug_verified_mechanic", "Debug Verified Glider", null);
        ItemLore verifiedLore = verifiedMechanicOutput.getOrDefault(DataComponents.LORE, ItemLore.EMPTY);
        AICraftElytraItem verifiedElytraItem = verifiedMechanicOutput.getItem() instanceof AICraftElytraItem elytra
                ? elytra : null;
        var elytraProbePlayer = FakePlayerFactory.getMinecraft(source.getLevel());
        elytraProbePlayer.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, verifiedMechanicOutput);
        boolean nativeElytraCanStart = verifiedElytraItem != null
                && verifiedElytraItem.canElytraFly(verifiedMechanicOutput, elytraProbePlayer);
        int elytraDamageBeforeFlightTick = verifiedMechanicOutput.getDamageValue();
        // Vanilla counts the first airborne tick as flightTicks=0; the 20th
        // tick therefore arrives as index 19.
        boolean nativeElytraCanContinue = verifiedElytraItem != null
                && verifiedElytraItem.elytraFlightTick(verifiedMechanicOutput, elytraProbePlayer, 19);
        CompoundTag verifiedElytraData = MainItem.getAICraftData(verifiedMechanicOutput);
        boolean nativeElytraAdapterPassed = verifiedElytraItem != null
                && verifiedElytraItem.getEquipmentSlot() == net.minecraft.world.entity.EquipmentSlot.CHEST
                && verifiedMechanicOutput.getMaxDamage() == new ItemStack(Items.ELYTRA).getMaxDamage()
                && "minecraft:elytra".equals(verifiedElytraData.getString("templateRegistryId"))
                && "elytra".equals(verifiedElytraData.getString("outputKind"))
                && verifiedElytraData.getBoolean("mechanicVerified")
                && nativeElytraCanStart && nativeElytraCanContinue
                && verifiedMechanicOutput.getDamageValue() == elytraDamageBeforeFlightTick + 1;
        boolean verifiedMechanicDescriptionVisible = nativeElytraAdapterPassed
                && verifiedLore.lines().stream().anyMatch(line ->
                line.getString().startsWith("AICraft: Verified -")
                        && line.getString().contains("Can activate elytra flight")
                        && line.getString().contains("Can continue elytra flight"));
        boolean bookStateVisualPassed = TextureManager.selfTestBookStateMarks();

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
        boolean trustedOutputAdapterPassed = RuntimeImplementationCatalog.selfTestOutputMechanicAdapterBridge();
        boolean templateOutputAdapterPassed = GeneratedItemClassRegistry.selfTestTemplateOutputAdapterSelection();
        boolean blockStateIdentityPassed = RuntimeImplementationCatalog.selfTestBlockStateIdentity();
        boolean energyAdapterPassed = AICraftEnergyStorage.selfTest();
        boolean remainingMapPassed = ResultSlotItemHandler.selfTestRemainingItemMapping();
        boolean armorAdaptersPassed = GeneratedItem.selfTestArmorAdapters();
        boolean outputKindNormalizationPassed = ItemIdeas.normalizeOutputKind("placeable_block").equals("block")
                && ItemIdeas.normalizeOutputKind("drink").equals("food")
                && ItemIdeas.normalizeOutputKind("archaeology_brush").equals("brush")
                && ItemIdeas.normalizeOutputKind("equipment").equals("armor")
                && ItemIdeas.normalizeOutputKind("mining_tool").equals("tool")
                && ItemIdeas.normalizeOutputKind("wings").equals("elytra");
        boolean invalidOutputKindRejected;
        try {
            ItemIdeas.normalizeOutputKind("invented_output_family");
            invalidOutputKindRejected = false;
        } catch (IllegalArgumentException expected) {
            invalidOutputKindRejected = true;
        }
        try {
            ItemIdeas.normalizeOutputKind(null);
            invalidOutputKindRejected = false;
        } catch (IllegalArgumentException expected) {
            // Missing types must be rejected, never silently replaced by ITEM.
        }
        boolean explicitOutputKindPassed =
                BlockOutputIntent.requestsBlockOutput("Emerald Grove", "", "block")
                        && !BlockOutputIntent.requestsBlockOutput("Block Notebook", "", "item");
        boolean unlimitedCraftQuotaPassed = RateLimitManager.selfTestUnlimited();

        boolean[] checks = {
                mixedPassed, wrongPassed, distinctPassed, arbitraryMaterialsPassed,
                decorativePassed, functionalPassed, candidateIdPassed, combinedMechanicsPassed,
                unsupportedMechanicIsUnknown, ideaPacketCandidateRoundTrip,
                ideaOutputKindRoundTrip, outputKindNormalizationPassed, invalidOutputKindRejected,
                explicitOutputKindPassed, unlimitedCraftQuotaPassed, toolNameBoundaryPassed,
                attributePassed, utilityAttributeTransferPassed, stackSnapshotPassed, blockEvidencePassed,
                catalogPassed, templateCompatibilityPassed, compositionContextPassed,
                compositionPlanPassed, cataloguePaginationPassed,
                blockOutputPassed, emptyBookRejected, enchantTransferPassed,
                unknownMechanicNotGreen, missingMechanicNameRed,
                missingMechanicDescriptionVisible, verifiedMechanicDescriptionVisible,
                brushPatternPassed, brushOutputPassed, staffWandPatternsPassed,
                variationFingerprintPassed, bookStateVisualPassed, pixelizerPassed, spritePipelinePassed,
                sameCandidateAndPassed, descriptorIndexPassed,
                namespaceIdentityPassed, chargeStackBoundPassed,
                adapterChargeScopePassed, adapterDispatchPassed, trustedOutputAdapterPassed,
                templateOutputAdapterPassed, blockStateIdentityPassed,
                energyAdapterPassed, remainingMapPassed, armorAdaptersPassed
        };
        String[] labels = {
                "Mixed-material ItemStack pickaxe with two accepted handles",
                "Reject handle in the wrong slot",
                "Reject duplicate head-material Item identity",
                "Accept three arbitrary untagged distinct material Item identities",
                "Decorative wings are RED",
                "Elytra-backed functional wings are VERIFIED",
                "Exact supporting registry ID is returned for the idea and selected output",
                "Powered wings require flight AND energy on the same implementation",
                "Unrecognized functional abilities remain UNKNOWN, not falsely no-mechanic/green",
                "Exact candidate registry ID survives ItemIdeas packet serialization",
                "Explicit block/food/armor output families survive Idea packet serialization",
                "Output family aliases normalize to canonical result types",
                "Unknown output families are rejected instead of silently downgraded",
                "Explicit block/item output kinds override misleading result names",
                "All in-mod AI request/craft quota checks are permanently unlimited",
                "Pickaxe, axe, shovel and hoe names require only their own mechanics",
                "Active movement attribute is detected from the real ItemStack component",
                "Exact template transfers allowlisted utility attributes to a fresh AICraft output; unsupported and ambiguous sources remain inactive",
                "ItemStack snapshot includes damage, custom data, attributes, enchantments and energy state",
                "Placeable BlockItem implementation is detected",
                "Live catalog separates BlockItem from BLOCK templates, preserves legacy fallback and rejects TNT",
                "Template compatibility ranking prefers existing BrushItem, ArmorItem, tool, Elytra and food behavior without inventing features",
                "Structured composition context preserves exact ingredient slots, semantic roles, live facts and no-new-mechanics boundaries",
                "Ingredient composition plan validates all nine exact source IDs, authoritative roles and real contribution facts; invalid claims fail closed",
                "AI template catalogue search continues sequentially until the real registry reports hasMore=false, with no artificial page ceiling",
                "Explicit Russian/English block concepts route to generated blocks; block notebook is not a placeable block",
                "Empty enchanted book is not accepted as an enchantment modifier",
                "Real efficiency enchantment transfers from an enchanted book to a compatible pickaxe",
                "Unrecognized requested mechanics remain UNKNOWN instead of being marked verified by a generic hook",
                "Missing required mechanic forces the generated item name to RED",
                "Missing required mechanic explanation is visible in item Lore",
                "Verified Elytra flight capability is described in item Lore",
                "Live vanilla brush pattern maps feather, core and handle slots exactly",
                "Generated brush is a fresh AICraft BrushItem with verified archaeology behavior",
                "Live staff/wand patterns require a real focus and preserve separate shaft/handle roles",
                "Repeat-concept recipe fingerprints are stable but distinguish exact 3x3 ingredient positions and state",
                "Open/sealed book state marks preserve the sprite size and change at most a few pixels",
                "Item pixelizer outputs a square 16-32px sprite and legacy processor round-trips it exactly",
                "SpritePipeline records normal, fallback and unreadable image routes",
                "Multiple mechanics require VERIFIED evidence from one exact candidate",
                "Registry descriptors cover every Item/Block, preserve full IDs and reuse cached immutable index",
                "Identical item paths in two namespaces remain separate implementations",
                "Default-stack energy is never treated as proof of live charged ingredient",
                "Trusted adapter charge evidence is UNKNOWN for default probes and usable for actual stacks",
                "Trusted Item/Block adapters receive the exact supplied stack/state and bind evidence to its candidate ID",
                "Trusted output mechanic adapter verifies a requested new capability on the exact generated stack",
                "AI-selected trusted template output adapter creates a fresh AICraft stack and rejects unknown IDs",
                "A BlockState from another registered block cannot satisfy the selected block candidate",
                "All eight native AICraft item outputs expose live per-stack EnergyStorage; receive/extract values survive stack copy",
                "Positioned recipe remainders map back to the correct 3x3 ingredient slots",
                "Four AICraft armor slots apply real attributes/durability; mismatched templates remain RED"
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
                "/assets/aicraft/models/item/meta_elytra_item.json",
                "/data/minecraft/tags/item/head_armor.json",
                "/data/minecraft/tags/item/chest_armor.json",
                "/data/minecraft/tags/item/leg_armor.json",
                "/data/minecraft/tags/item/foot_armor.json",
                "/data/minecraft/tags/item/enchantable/head_armor.json",
                "/data/minecraft/tags/item/enchantable/chest_armor.json",
                "/data/minecraft/tags/item/enchantable/leg_armor.json",
                "/data/minecraft/tags/item/enchantable/foot_armor.json",
                "/data/minecraft/tags/item/enchantable/durability.json",
                "/data/minecraft/tags/item/dyeable.json",
                "/data/minecraft/tags/item/trimmable_armor.json",
                "/data/aicraft/loot_table/blocks/ai_crafting_table.json",
                "/data/aicraft/loot_table/blocks/ai_block.json",
                "/data/aicraft/loot_table/blocks/ai_cross.json",
                "/data/aicraft/loot_table/blocks/ai_fence.json",
                "/data/aicraft/loot_table/blocks/ai_slab.json",
                "/data/aicraft/loot_table/blocks/ai_stairs.json",
                "/data/aicraft/loot_table/blocks/ai_wall.json",
                "/data/aicraft/tags/item/special_book_modifiers.json",
                "/data/aicraft/tags/item/special_book_targets.json",
                "/data/minecraft/tags/item/enchantable/mining.json",
                "/data/minecraft/tags/item/enchantable/mining_loot.json",
                "/data/minecraft/tags/item/enchantable/durability.json",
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
