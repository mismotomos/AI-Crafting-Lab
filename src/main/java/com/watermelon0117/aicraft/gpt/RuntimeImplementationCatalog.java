package com.watermelon0117.aicraft.gpt;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.LinkedHashSet;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Objects;
import java.util.ServiceConfigurationError;
import java.util.ServiceLoader;

/**
 * Immutable, lazily-built snapshot of every registered Item and Block.
 *
 * Registry identity is always the full namespaced ID. Names and class names
 * are catalogue/search hints only; mechanic evidence is gathered from real
 * ItemStacks, item components/capabilities/actions, and BlockStates.
 */
public final class RuntimeImplementationCatalog {
    private static final AtomicLong SNAPSHOT_GENERATION = new AtomicLong();
    private static final Map<String, TrustedItemMechanicAdapter> ITEM_ADAPTERS = new ConcurrentHashMap<>();
    private static final Map<String, TrustedBlockMechanicAdapter> BLOCK_ADAPTERS = new ConcurrentHashMap<>();
    private static volatile Snapshot snapshot;

    private RuntimeImplementationCatalog() {
    }

    /**
     * Register compiled, trusted mod code that can inspect a non-standard ItemStack mechanic.
     * Call refresh() after all adapters and registries are registered.
     */
    public static boolean registerItemAdapter(TrustedItemMechanicAdapter adapter) {
        Objects.requireNonNull(adapter, "adapter");
        String id = validateAdapterId(adapter.id());
        return ITEM_ADAPTERS.putIfAbsent(id, adapter) == null;
    }

    /** Register compiled, trusted mod code that can inspect a non-standard BlockState mechanic. */
    public static boolean registerBlockAdapter(TrustedBlockMechanicAdapter adapter) {
        Objects.requireNonNull(adapter, "adapter");
        String id = validateAdapterId(adapter.id());
        return BLOCK_ADAPTERS.putIfAbsent(id, adapter) == null;
    }

    private static String validateAdapterId(String rawId) {
        if (rawId == null || rawId.isBlank()) {
            throw new IllegalArgumentException("Trusted mechanic adapter ID must be a namespaced resource ID.");
        }
        ResourceLocation id = ResourceLocation.tryParse(rawId);
        if (id == null || !id.toString().equals(rawId)) {
            throw new IllegalArgumentException("Trusted mechanic adapter ID must be a namespaced resource ID.");
        }
        return rawId;
    }

    /**
     * Discover opt-in trusted adapters bundled by installed mods using Java ServiceLoader.
     * The catalog never compiles or loads code returned by a generative model.
     */
    public static synchronized void discoverTrustedAdapters() {
        ClassLoader loader = Thread.currentThread().getContextClassLoader();
        if (loader == null) loader = RuntimeImplementationCatalog.class.getClassLoader();
        try {
            for (TrustedItemMechanicAdapter adapter : ServiceLoader.load(TrustedItemMechanicAdapter.class, loader)) {
                if (adapter != null) registerItemAdapter(adapter);
            }
        } catch (ServiceConfigurationError | LinkageError error) {
            System.err.println("[AICraft] Trusted item adapter discovery stopped: " + error.getClass().getSimpleName());
        }
        try {
            for (TrustedBlockMechanicAdapter adapter : ServiceLoader.load(TrustedBlockMechanicAdapter.class, loader)) {
                if (adapter != null) registerBlockAdapter(adapter);
            }
        } catch (ServiceConfigurationError | LinkageError error) {
            System.err.println("[AICraft] Trusted block adapter discovery stopped: " + error.getClass().getSimpleName());
        }
        // Registry scanning is intentionally lazy. This discovery callback runs during
        // early common setup, before some third-party APIs (for example Moonlight's
        // color-set registry) have finished initialization. Building the snapshot
        // here can invoke their overridden description methods too early.
    }
    public static int itemAdapterCount() {
        return ITEM_ADAPTERS.size();
    }

    public static int blockAdapterCount() {
        return BLOCK_ADAPTERS.size();
    }

    /**
     * Rebuild after mod registration has completed. Readers keep using the
     * previous immutable snapshot until the replacement is fully published.
     */
    public static synchronized void refresh() {
        snapshot = buildSnapshot();
    }

    public static long generation() {
        return snapshot().generation;
    }

    private static Snapshot snapshot() {
        Snapshot current = snapshot;
        if (current != null) {
            return current;
        }

        synchronized (RuntimeImplementationCatalog.class) {
            current = snapshot;
            if (current == null) {
                current = buildSnapshot();
                snapshot = current;
            }
        }
        return current;
    }

    private static Snapshot buildSnapshot() {
        List<TrustedItemMechanicAdapter> itemAdapters = ITEM_ADAPTERS.values().stream()
                .sorted(Comparator.comparing(TrustedItemMechanicAdapter::id)).toList();
        List<TrustedBlockMechanicAdapter> blockAdapters = BLOCK_ADAPTERS.values().stream()
                .sorted(Comparator.comparing(TrustedBlockMechanicAdapter::id)).toList();
        List<ItemDescriptor> items = new ArrayList<>();
        Map<String, ItemDescriptor> itemsById = new LinkedHashMap<>();

        for (Item item : BuiltInRegistries.ITEM) {
            ResourceLocation key = BuiltInRegistries.ITEM.getKey(item);
            if (key == null) {
                continue;
            }

            boolean generationAllowed = GeneratedItemClassRegistry.isAllowedItemImplementation(item);
            ItemStack probe = new ItemStack(item);
            ItemMechanicValidator.Inspection inspection;
            try {
                inspection = ItemMechanicValidator.inspect(probe);
            } catch (RuntimeException error) {
                inspection = new ItemMechanicValidator.Inspection(
                        false, List.of("UNKNOWN: " + error.getClass().getSimpleName()),
                        "Mechanic inspection is UNKNOWN");
            }

            String components = abbreviate(String.valueOf(probe.getComponents()), 220);
            String itemTags;
            try {
                itemTags = probe.getTags().map(tag -> tag.location().toString())
                        .sorted().collect(java.util.stream.Collectors.joining(","));
                if (itemTags.isBlank()) itemTags = "none";
            } catch (RuntimeException error) {
                itemTags = "UNKNOWN";
            }
            String attributes;
            try {
                attributes = abbreviate(
                        "effective=" + String.valueOf(probe.get(DataComponents.ATTRIBUTE_MODIFIERS))
                                + "|default=" + String.valueOf(item.getDefaultAttributeModifiers(probe)),
                        360);
            } catch (RuntimeException error) {
                attributes = "UNKNOWN";
            }

            boolean blockItem = item instanceof BlockItem;
            ItemDescriptor descriptor = new ItemDescriptor(
                    key.toString(),
                    item,
                    item.getClass().getName(),
                    safeDescriptionKey("item", key),
                    components,
                    attributes,
                    itemTags,
                    blockItem,
                    generationAllowed,
                    inspection
            );
            items.add(descriptor);
            itemsById.put(key.toString(), descriptor);
        }

        items.sort(Comparator.comparing(ItemDescriptor::registryId));

        List<BlockDescriptor> blocks = new ArrayList<>();
        Map<String, BlockDescriptor> blocksById = new LinkedHashMap<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            ResourceLocation key = BuiltInRegistries.BLOCK.getKey(block);
            if (key == null) {
                continue;
            }

            boolean generationAllowed = GeneratedItemClassRegistry.isAllowedBlockImplementation(block);
            BlockState state;
            String properties;
            String tags;
            String tagIds;
            String destroySpeed;
            String fluid;
            String soundType;
            String renderShape;
            int lightEmission;
            boolean canOcclude;
            try {
                state = block.defaultBlockState();
                properties = abbreviate(String.valueOf(state.getValues()), 240);
                try {
                    destroySpeed = String.valueOf(state.getDestroySpeed(null, BlockPos.ZERO));
                } catch (RuntimeException error) {
                    destroySpeed = "UNKNOWN";
                }
                fluid = String.valueOf(state.getFluidState().getType());
                soundType = String.valueOf(state.getSoundType());
                renderShape = String.valueOf(state.getRenderShape());
                lightEmission = state.getLightEmission();
                canOcclude = state.canOcclude();
                List<String> tagEvidence = new ArrayList<>();
                if (state.is(BlockTags.MINEABLE_WITH_PICKAXE)) tagEvidence.add("mineable_pickaxe");
                if (state.is(BlockTags.MINEABLE_WITH_AXE)) tagEvidence.add("mineable_axe");
                if (state.is(BlockTags.MINEABLE_WITH_SHOVEL)) tagEvidence.add("mineable_shovel");
                if (state.is(BlockTags.MINEABLE_WITH_HOE)) tagEvidence.add("mineable_hoe");
                if (state.is(BlockTags.NEEDS_STONE_TOOL)) tagEvidence.add("needs_stone_tool");
                if (state.is(BlockTags.NEEDS_IRON_TOOL)) tagEvidence.add("needs_iron_tool");
                if (state.is(BlockTags.NEEDS_DIAMOND_TOOL)) tagEvidence.add("needs_diamond_tool");
                tags = tagEvidence.isEmpty() ? "none" : String.join(",", tagEvidence);
                tagIds = state.getTags().map(tag -> tag.location().toString())
                        .sorted().collect(java.util.stream.Collectors.joining(","));
                if (tagIds.isBlank()) tagIds = "none";
            } catch (RuntimeException error) {
                properties = "UNKNOWN";
                tags = "UNKNOWN";
                tagIds = "UNKNOWN";
                destroySpeed = "UNKNOWN";
                fluid = "UNKNOWN";
                soundType = "UNKNOWN";
                renderShape = "UNKNOWN";
                lightEmission = -1;
                canOcclude = false;
            }

            Item placeableItem = block.asItem();
            boolean placeable = placeableItem != null && placeableItem != Items.AIR;
            BlockDescriptor descriptor = new BlockDescriptor(
                    key.toString(),
                    block,
                    block.getClass().getName(),
                    safeDescriptionKey("block", key),
                    properties,
                    tags,
                    tagIds,
                    destroySpeed,
                    fluid,
                    soundType,
                    renderShape,
                    lightEmission,
                    canOcclude,
                    placeable,
                    block instanceof EntityBlock,
                    placeable ? String.valueOf(BuiltInRegistries.ITEM.getKey(placeableItem)) : "none",
                    generationAllowed
            );
            blocks.add(descriptor);
            blocksById.put(key.toString(), descriptor);
        }

        blocks.sort(Comparator.comparing(BlockDescriptor::registryId));
        List<ImplementationDescriptor> itemImplementations = new ArrayList<>(items.size());
        Map<String, ImplementationDescriptor> itemImplementationsById = new LinkedHashMap<>();
        for (ItemDescriptor item : items) {
            ImplementationDescriptor implementation = describeItem(item, itemAdapters);
            itemImplementations.add(implementation);
            itemImplementationsById.put(item.registryId(), implementation);
        }

        List<ImplementationDescriptor> blockImplementations = new ArrayList<>(blocks.size());
        Map<String, ImplementationDescriptor> blockImplementationsById = new LinkedHashMap<>();
        for (BlockDescriptor block : blocks) {
            ImplementationDescriptor implementation = describeBlock(block, blockAdapters);
            blockImplementations.add(implementation);
            blockImplementationsById.put(block.registryId(), implementation);
        }

        List<ImplementationDescriptor> all = new ArrayList<>(
                itemImplementations.size() + blockImplementations.size());
        all.addAll(itemImplementations);
        all.addAll(blockImplementations);
        all.sort(Comparator.comparing(ImplementationDescriptor::kind)
                .thenComparing(ImplementationDescriptor::registryId));

        return new Snapshot(List.copyOf(items), List.copyOf(blocks),
                Map.copyOf(itemsById), Map.copyOf(blocksById),
                List.copyOf(itemImplementations), List.copyOf(blockImplementations),
                Map.copyOf(itemImplementationsById), Map.copyOf(blockImplementationsById),
                List.copyOf(all), List.copyOf(itemAdapters), List.copyOf(blockAdapters),
                SNAPSHOT_GENERATION.incrementAndGet());
    }

    /**
     * Build the conventional translation key from registry identity without invoking
     * an overridable method on a third-party Item or Block during catalogue creation.
     */
    private static String safeDescriptionKey(String type, ResourceLocation key) {
        return type + "." + key.getNamespace() + "." + key.getPath().replace('/', '.');
    }

    private static List<ItemDescriptor> selectPromptItems(Snapshot current, String focus, int limit) {
        List<String> tokens = promptTokens(focus);
        return current.items.stream()
                .filter(ItemDescriptor::generationAllowed)
                // BlockItem entries belong to the block-property catalogue.
                // They must never be offered as ordinary item behavior templates.
                .filter(item -> !item.blockItem())
                .filter(item -> !item.registryId().startsWith("aicraft:"))
                .sorted(Comparator.<ItemDescriptor>comparingInt(item -> {
                    ImplementationDescriptor implementation = current.itemImplementationsById.get(item.registryId());
                    String evidence = implementation == null ? "" : formatEvidence(implementation.staticEvidence())
                            + " " + String.join(" ", implementation.classHierarchy());
                    return promptMatchScore(tokens, item.registryId(), item.javaClass(),
                            item.descriptionKey(), item.components(), item.attributes(), item.tags(), evidence);
                }).reversed().thenComparing(ItemDescriptor::registryId))
                .limit(limit)
                .toList();
    }

    private static List<BlockDescriptor> selectPromptBlocks(Snapshot current, String focus, int limit) {
        List<String> tokens = promptTokens(focus);
        return current.blocks.stream()
                .filter(BlockDescriptor::generationAllowed)
                .sorted(Comparator.<BlockDescriptor>comparingInt(block -> {
                    ImplementationDescriptor implementation = current.blockImplementationsById.get(block.registryId());
                    String evidence = implementation == null ? "" : formatEvidence(implementation.staticEvidence())
                            + " " + String.join(" ", implementation.classHierarchy());
                    return promptMatchScore(tokens, block.registryId(), block.javaClass(),
                            block.descriptionKey(), block.properties(), block.tags(), block.tagIds(),
                            block.fluid(), block.soundType(), evidence);
                }).reversed().thenComparing(BlockDescriptor::registryId))
                .limit(limit)
                .toList();
    }

    private static List<String> promptTokens(String focus) {
        if (focus == null || focus.isBlank()) return List.of();
        String value = focus.toLowerCase(java.util.Locale.ROOT);
        if (value.contains("кирк")) value += " pickaxe mining";
        if (value.contains("топор")) value += " axe";
        if (value.contains("лопат")) value += " shovel";
        if (value.contains("мотыг")) value += " hoe till";
        if (value.contains("крыл")) value += " wing flight elytra";
        if (value.contains("батар")) value += " battery energy storage";
        if (value.contains("хранилищ") || value.contains("рюкзак")) value += " storage inventory backpack";
        if (value.contains("ведр")) value += " bucket fluid";
        if (value.contains("растен") || value.contains("цвет")) value += " plant flower";
        if (value.contains("brush") || value.contains("archaeolog")
                || value.contains("кист") || value.contains("щет")) value += " brush archaeology";
        if (value.contains("staff") || value.contains("wand") || value.contains("scepter")
                || value.contains("посох") || value.contains("жезл")) value += " staff wand scepter magic";
        Set<String> ignored = Set.of("the", "and", "for", "with", "item", "block", "crafted",
                "craft", "new", "functional", "improved", "reinforced", "предмет", "блок",
                "созданный", "новый", "функциональный", "улучшенный", "усиленный");
        return java.util.Arrays.stream(value.split("[^\\p{L}\\p{N}]+"))
                .map(token -> token.trim())
                .filter(token -> token.length() >= 3 && !ignored.contains(token))
                .distinct()
                .limit(24)
                .toList();
    }

    private static int promptMatchScore(List<String> tokens, String... fields) {
        if (tokens.isEmpty()) return 0;
        StringBuilder haystack = new StringBuilder();
        for (String field : fields) {
            if (field != null) haystack.append(' ').append(field.toLowerCase(java.util.Locale.ROOT));
        }
        String text = haystack.toString();
        int score = 0;
        for (String token : tokens) {
            if (text.contains(token)) score += token.length() >= 6 ? 3 : 2;
        }
        return score;
    }

    private static String abbreviate(String value, int maxLength) {
        if (value == null) {
            return "unknown";
        }
        return value.length() <= maxLength
                ? value
                : value.substring(0, maxLength) + "…";
    }

    public static List<ItemDescriptor> items() {
        return snapshot().items;
    }

    public static List<BlockDescriptor> blocks() {
        return snapshot().blocks;
    }

    public static Optional<ItemDescriptor> findItem(String namespacedId) {
        return Optional.ofNullable(snapshot().itemsById.get(namespacedId));
    }

    public static Optional<BlockDescriptor> findBlock(String namespacedId) {
        return Optional.ofNullable(snapshot().blocksById.get(namespacedId));
    }

    public static int itemCount() {
        return snapshot().items.size();
    }

    public static int blockCount() {
        return snapshot().blocks.size();
    }


    /** All immutable descriptors, sorted by kind and full registry ID. */
    public static List<ImplementationDescriptor> descriptors() {
        return snapshot().allDescriptors;
    }

    public static List<ImplementationDescriptor> itemDescriptors() {
        return snapshot().itemImplementations;
    }

    public static List<ImplementationDescriptor> blockDescriptors() {
        return snapshot().blockImplementations;
    }

    public static Optional<ImplementationDescriptor> findItemDescriptor(String fullRegistryId) {
        return Optional.ofNullable(snapshot().itemImplementationsById.get(fullRegistryId));
    }

    public static Optional<ImplementationDescriptor> findBlockDescriptor(String fullRegistryId) {
        return Optional.ofNullable(snapshot().blockImplementationsById.get(fullRegistryId));
    }

    /**
     * Inspects all requested mechanics against one exact Item implementation
     * and the caller-supplied real crafting ItemStack. No default stack is
     * created here. A mismatched stack fails closed.
     */
    public static CandidateAssessment assessItem(
            String fullRegistryId, String concept, ItemStack actualRecipeStack) {
        Snapshot current = snapshot();
        ItemDescriptor indexed = current.itemsById.get(fullRegistryId);
        if (indexed == null) {
            return new CandidateAssessment(fullRegistryId, false, false,
                    List.of(new MechanicEvidenceDescriptor("registry_identity",
                            ItemMechanicValidator.EvidenceState.MISSING,
                            MechanicEvidenceDescriptor.Scope.IMPLEMENTATION,
                            "BuiltInRegistries.ITEM", "No item with this exact full registry ID")));
        }

        if (actualRecipeStack == null || actualRecipeStack.isEmpty()) {
            List<ItemMechanicValidator.MechanicEvidence> unknown =
                    ItemMechanicValidator.inspectMechanicsOnStack(concept, ItemStack.EMPTY);
            return new CandidateAssessment(fullRegistryId, !unknown.isEmpty(), false,
                    unknown.stream().map(result -> new MechanicEvidenceDescriptor(
                            result.mechanic(), ItemMechanicValidator.EvidenceState.UNKNOWN,
                            MechanicEvidenceDescriptor.Scope.ACTUAL_ITEM_STACK,
                            "actual recipe ItemStack", result.evidence())).toList());
        }

        if (actualRecipeStack.getItem() != indexed.item()) {
            return new CandidateAssessment(fullRegistryId, true, false,
                    List.of(new MechanicEvidenceDescriptor("registry_identity",
                            ItemMechanicValidator.EvidenceState.MISSING,
                            MechanicEvidenceDescriptor.Scope.ACTUAL_ITEM_STACK,
                            "actual recipe ItemStack",
                            "The supplied stack is " + BuiltInRegistries.ITEM.getKey(actualRecipeStack.getItem())
                                    + ", not " + fullRegistryId)));
        }
        List<ItemMechanicValidator.MechanicEvidence> checked =
                ItemMechanicValidator.inspectMechanicsOnStack(concept, actualRecipeStack);
        Set<String> requested = checked.stream().map(ItemMechanicValidator.MechanicEvidence::mechanic)
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
        List<MechanicAdapterEvidence> adapted = inspectItemAdapters(
                indexed.item(), actualRecipeStack, requested, current.itemAdapters);
        List<MechanicEvidenceDescriptor> evidence = new ArrayList<>();

        for (ItemMechanicValidator.MechanicEvidence base : checked) {
            List<MechanicAdapterEvidence> matching = adapted.stream()
                    .filter(result -> result.mechanic().equalsIgnoreCase(base.mechanic()))
                    .toList();
            MechanicAdapterEvidence verified = matching.stream()
                    .filter(result -> result.state() == ItemMechanicValidator.EvidenceState.VERIFIED)
                    .findFirst().orElse(null);
            MechanicAdapterEvidence unknown = matching.stream()
                    .filter(result -> result.state() == ItemMechanicValidator.EvidenceState.UNKNOWN)
                    .findFirst().orElse(null);
            MechanicAdapterEvidence missing = matching.stream()
                    .filter(result -> result.state() == ItemMechanicValidator.EvidenceState.MISSING)
                    .findFirst().orElse(null);

            if (verified != null) {
                evidence.add(adapterDescriptor(fullRegistryId, verified,
                        MechanicEvidenceDescriptor.Scope.ACTUAL_ITEM_STACK));
            } else if (unknown != null) {
                evidence.add(adapterDescriptor(fullRegistryId, unknown,
                        MechanicEvidenceDescriptor.Scope.ACTUAL_ITEM_STACK));
            } else if (base.state() == ItemMechanicValidator.EvidenceState.VERIFIED) {
                evidence.add(new MechanicEvidenceDescriptor(
                        fullRegistryId, base.mechanic(), base.state(),
                        MechanicEvidenceDescriptor.Scope.ACTUAL_ITEM_STACK,
                        "ItemMechanicValidator.inspectMechanicsOnStack(actual ItemStack)", base.evidence()));
            } else if (missing != null) {
                evidence.add(adapterDescriptor(fullRegistryId, missing,
                        MechanicEvidenceDescriptor.Scope.ACTUAL_ITEM_STACK));
            } else {
                evidence.add(new MechanicEvidenceDescriptor(
                        fullRegistryId, base.mechanic(), base.state(),
                        MechanicEvidenceDescriptor.Scope.ACTUAL_ITEM_STACK,
                        "ItemMechanicValidator.inspectMechanicsOnStack(actual ItemStack)", base.evidence()));
            }
        }

        boolean required = !evidence.isEmpty();
        boolean allVerified = evidence.stream().allMatch(
                result -> result.state() == ItemMechanicValidator.EvidenceState.VERIFIED);
        return new CandidateAssessment(fullRegistryId, required, allVerified, evidence);
    }

    /**
     * Validates a newly-generated AICraft meta stack against its exact source
     * template. The output Item identity is intentionally different from the
     * template Item identity; adapter support is checked against the source class
     * while evidence is gathered from the generated stack's preserved state.
     */
    public static CandidateAssessment assessGeneratedTemplate(
            String templateRegistryId, String concept, ItemStack generatedStack) {
        Snapshot current = snapshot();
        ItemDescriptor indexed = current.itemsById.get(templateRegistryId);
        if (indexed == null || generatedStack == null || generatedStack.isEmpty()
                || !templateRegistryId.equals(GeneratedItemClassRegistry.getTemplateId(generatedStack))) {
            return new CandidateAssessment(templateRegistryId, true, false,
                    List.of(new MechanicEvidenceDescriptor("template_identity",
                            ItemMechanicValidator.EvidenceState.MISSING,
                            MechanicEvidenceDescriptor.Scope.ACTUAL_ITEM_STACK,
                            "GeneratedItemClassRegistry.getTemplateId",
                            "The generated stack does not preserve the requested exact template ID.")));
        }

        List<ItemMechanicValidator.MechanicEvidence> checked =
                ItemMechanicValidator.inspectMechanicsOnStack(concept, generatedStack);
        Set<String> requested = checked.stream()
                .map(ItemMechanicValidator.MechanicEvidence::mechanic)
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
        List<MechanicAdapterEvidence> adapted = inspectItemAdapters(
                indexed.item(), generatedStack, requested, current.itemAdapters);
        List<MechanicEvidenceDescriptor> evidence = new ArrayList<>();
        for (ItemMechanicValidator.MechanicEvidence base : checked) {
            List<MechanicAdapterEvidence> matching = adapted.stream()
                    .filter(result -> result.mechanic().equalsIgnoreCase(base.mechanic())).toList();
            MechanicAdapterEvidence verified = matching.stream()
                    .filter(result -> result.state() == ItemMechanicValidator.EvidenceState.VERIFIED)
                    .findFirst().orElse(null);
            MechanicAdapterEvidence unknown = matching.stream()
                    .filter(result -> result.state() == ItemMechanicValidator.EvidenceState.UNKNOWN)
                    .findFirst().orElse(null);
            MechanicAdapterEvidence missing = matching.stream()
                    .filter(result -> result.state() == ItemMechanicValidator.EvidenceState.MISSING)
                    .findFirst().orElse(null);

            if (verified != null) {
                evidence.add(adapterDescriptor(templateRegistryId, verified,
                        MechanicEvidenceDescriptor.Scope.ACTUAL_ITEM_STACK));
            } else if (unknown != null) {
                evidence.add(adapterDescriptor(templateRegistryId, unknown,
                        MechanicEvidenceDescriptor.Scope.ACTUAL_ITEM_STACK));
            } else if (base.state() == ItemMechanicValidator.EvidenceState.VERIFIED) {
                evidence.add(new MechanicEvidenceDescriptor(
                        templateRegistryId, base.mechanic(), base.state(),
                        MechanicEvidenceDescriptor.Scope.ACTUAL_ITEM_STACK,
                        "ItemMechanicValidator.inspectMechanicsOnStack(generated AICraft stack)",
                        base.evidence()));
            } else if (missing != null) {
                evidence.add(adapterDescriptor(templateRegistryId, missing,
                        MechanicEvidenceDescriptor.Scope.ACTUAL_ITEM_STACK));
            } else {
                evidence.add(new MechanicEvidenceDescriptor(
                        templateRegistryId, base.mechanic(), base.state(),
                        MechanicEvidenceDescriptor.Scope.ACTUAL_ITEM_STACK,
                        "ItemMechanicValidator.inspectMechanicsOnStack(generated AICraft stack)",
                        base.evidence()));
            }
        }
        boolean allVerified = !evidence.isEmpty() && evidence.stream().allMatch(
                result -> result.state() == ItemMechanicValidator.EvidenceState.VERIFIED);
        return new CandidateAssessment(templateRegistryId, !evidence.isEmpty(), allVerified, evidence);
    }

    /**
     * Evaluates concrete BlockState facts on one exact registered Block.
     * Supported facts: placeable, block_entity, mineable_pickaxe/axe/shovel/hoe,
     * fluid, sound, light, destroy_speed, render_shape and occlusion.
     */
    public static CandidateAssessment assessBlock(String fullRegistryId, List<String> requiredFacts) {
        BlockDescriptor block = snapshot().blocksById.get(fullRegistryId);
        return block == null ? assessBlock(fullRegistryId, requiredFacts, null)
                : assessBlock(fullRegistryId, requiredFacts, block.block().defaultBlockState());
    }

    public static CandidateAssessment assessBlock(
            String fullRegistryId, List<String> requiredFacts, BlockState actualState) {
        Snapshot current = snapshot();
        BlockDescriptor block = current.blocksById.get(fullRegistryId);
        if (block == null) {
            return new CandidateAssessment(fullRegistryId, true, false,
                    List.of(new MechanicEvidenceDescriptor("registry_identity",
                            ItemMechanicValidator.EvidenceState.MISSING,
                            MechanicEvidenceDescriptor.Scope.IMPLEMENTATION,
                            "BuiltInRegistries.BLOCK", "No block with this exact full registry ID")));
        }
        if (actualState != null && actualState.getBlock() != block.block()) {
            return new CandidateAssessment(fullRegistryId, true, false,
                    List.of(new MechanicEvidenceDescriptor("registry_identity",
                            ItemMechanicValidator.EvidenceState.MISSING,
                            MechanicEvidenceDescriptor.Scope.BLOCK_DEFAULT_STATE,
                            "actual BlockState",
                            "The supplied state belongs to "
                                    + BuiltInRegistries.BLOCK.getKey(actualState.getBlock())
                                    + ", not " + fullRegistryId)));
        }

        BlockState checkedState = actualState == null ? block.block().defaultBlockState() : actualState;
        List<MechanicEvidenceDescriptor> evidence = new ArrayList<>();
        for (String required : requiredFacts == null ? List.<String>of() : requiredFacts) {
            String key = required == null ? "" : required.trim().toLowerCase(java.util.Locale.ROOT);
            String value;
            ItemMechanicValidator.EvidenceState state;
            switch (key) {
                case "placeable" -> {
                    value = String.valueOf(block.placeable());
                    state = block.placeable() ? ItemMechanicValidator.EvidenceState.VERIFIED
                            : ItemMechanicValidator.EvidenceState.MISSING;
                }
                case "block_entity" -> {
                    value = String.valueOf(block.hasBlockEntity());
                    state = block.hasBlockEntity() ? ItemMechanicValidator.EvidenceState.VERIFIED
                            : ItemMechanicValidator.EvidenceState.MISSING;
                }
                case "mineable_pickaxe", "mineable_axe", "mineable_shovel", "mineable_hoe" -> {
                    boolean matches = switch (key) {
                        case "mineable_pickaxe" -> checkedState.is(BlockTags.MINEABLE_WITH_PICKAXE);
                        case "mineable_axe" -> checkedState.is(BlockTags.MINEABLE_WITH_AXE);
                        case "mineable_shovel" -> checkedState.is(BlockTags.MINEABLE_WITH_SHOVEL);
                        default -> checkedState.is(BlockTags.MINEABLE_WITH_HOE);
                    };
                    value = checkedState.getTags().map(tag -> tag.location().toString())
                            .sorted().collect(java.util.stream.Collectors.joining(","));
                    state = matches ? ItemMechanicValidator.EvidenceState.VERIFIED
                            : ItemMechanicValidator.EvidenceState.UNKNOWN;
                }
                case "fluid" -> {
                    value = String.valueOf(checkedState.getFluidState().getType());
                    state = ItemMechanicValidator.EvidenceState.VERIFIED;
                }
                case "sound" -> {
                    value = String.valueOf(checkedState.getSoundType());
                    state = ItemMechanicValidator.EvidenceState.VERIFIED;
                }
                case "light" -> {
                    value = String.valueOf(checkedState.getLightEmission());
                    state = ItemMechanicValidator.EvidenceState.VERIFIED;
                }
                case "destroy_speed" -> {
                    try {
                        value = String.valueOf(checkedState.getDestroySpeed(null, BlockPos.ZERO));
                        state = ItemMechanicValidator.EvidenceState.VERIFIED;
                    } catch (RuntimeException error) {
                        value = "UNKNOWN";
                        state = ItemMechanicValidator.EvidenceState.UNKNOWN;
                    }
                }
                case "render_shape" -> {
                    value = String.valueOf(checkedState.getRenderShape());
                    state = ItemMechanicValidator.EvidenceState.VERIFIED;
                }
                case "occlusion" -> {
                    value = String.valueOf(checkedState.canOcclude());
                    state = ItemMechanicValidator.EvidenceState.VERIFIED;
                }
                default -> {
                    value = "No trusted block evidence adapter is registered for this fact.";
                    state = ItemMechanicValidator.EvidenceState.UNKNOWN;
                }
            }
            List<MechanicAdapterEvidence> adapted = actualState == null ? List.of()
                    : inspectBlockAdapters(block.block(), actualState, Set.of(key), current.blockAdapters);
            MechanicAdapterEvidence adapterVerified = adapted.stream()
                    .filter(result -> result.mechanic().equalsIgnoreCase(key)
                            && result.state() == ItemMechanicValidator.EvidenceState.VERIFIED)
                    .findFirst().orElse(null);
            MechanicAdapterEvidence adapterUnknown = adapted.stream()
                    .filter(result -> result.mechanic().equalsIgnoreCase(key)
                            && result.state() == ItemMechanicValidator.EvidenceState.UNKNOWN)
                    .findFirst().orElse(null);
            MechanicAdapterEvidence adapterMissing = adapted.stream()
                    .filter(result -> result.mechanic().equalsIgnoreCase(key)
                            && result.state() == ItemMechanicValidator.EvidenceState.MISSING)
                    .findFirst().orElse(null);
            if (adapterVerified != null) {
                evidence.add(adapterDescriptor(fullRegistryId, adapterVerified,
                        MechanicEvidenceDescriptor.Scope.BLOCK_DEFAULT_STATE));
            } else if (adapterUnknown != null) {
                evidence.add(adapterDescriptor(fullRegistryId, adapterUnknown,
                        MechanicEvidenceDescriptor.Scope.BLOCK_DEFAULT_STATE));
            } else if (adapterMissing != null && state != ItemMechanicValidator.EvidenceState.VERIFIED) {
                evidence.add(adapterDescriptor(fullRegistryId, adapterMissing,
                        MechanicEvidenceDescriptor.Scope.BLOCK_DEFAULT_STATE));
            } else {
                evidence.add(new MechanicEvidenceDescriptor(fullRegistryId, key, state,
                        MechanicEvidenceDescriptor.Scope.BLOCK_DEFAULT_STATE,
                        "BuiltInRegistries.BLOCK default BlockState / properties / tags", value));
            }
        }
        boolean allVerified = !evidence.isEmpty() && evidence.stream().allMatch(
                result -> result.state() == ItemMechanicValidator.EvidenceState.VERIFIED);
        return new CandidateAssessment(fullRegistryId, !evidence.isEmpty(), allVerified, evidence);
    }


    private static List<MechanicAdapterEvidence> inspectItemAdapters(
            Item item, ItemStack stack, Set<String> requestedMechanics,
            List<TrustedItemMechanicAdapter> adapters) {
        List<MechanicAdapterEvidence> evidence = new ArrayList<>();
        for (TrustedItemMechanicAdapter adapter : adapters) {
            try {
                if (!adapter.supports(item)) continue;
                List<MechanicAdapterEvidence> supplied = adapter.inspect(stack, requestedMechanics);
                if (supplied == null) {
                    evidence.add(new MechanicAdapterEvidence(
                            "adapter:" + adapter.id(), ItemMechanicValidator.EvidenceState.UNKNOWN,
                            adapter.id(), "Adapter returned null evidence"));
                    continue;
                }
                supplied.stream().filter(Objects::nonNull).limit(64).forEach(evidence::add);
            } catch (RuntimeException error) {
                evidence.add(new MechanicAdapterEvidence(
                        "adapter:" + safeAdapterId(adapter), ItemMechanicValidator.EvidenceState.UNKNOWN,
                        safeAdapterId(adapter), "Adapter failed: " + error.getClass().getSimpleName()));
            }
        }
        return List.copyOf(evidence);
    }

    private static List<MechanicAdapterEvidence> inspectBlockAdapters(
            Block block, BlockState state, Set<String> requestedFacts,
            List<TrustedBlockMechanicAdapter> adapters) {
        List<MechanicAdapterEvidence> evidence = new ArrayList<>();
        for (TrustedBlockMechanicAdapter adapter : adapters) {
            try {
                if (!adapter.supports(block)) continue;
                List<MechanicAdapterEvidence> supplied = adapter.inspect(state, requestedFacts);
                if (supplied == null) {
                    evidence.add(new MechanicAdapterEvidence(
                            "adapter:" + adapter.id(), ItemMechanicValidator.EvidenceState.UNKNOWN,
                            adapter.id(), "Adapter returned null evidence"));
                    continue;
                }
                supplied.stream().filter(Objects::nonNull).limit(64).forEach(evidence::add);
            } catch (RuntimeException error) {
                evidence.add(new MechanicAdapterEvidence(
                        "adapter:" + safeAdapterId(adapter), ItemMechanicValidator.EvidenceState.UNKNOWN,
                        safeAdapterId(adapter), "Adapter failed: " + error.getClass().getSimpleName()));
            }
        }
        return List.copyOf(evidence);
    }

    private static String safeAdapterId(Object adapter) {
        try {
            if (adapter instanceof TrustedItemMechanicAdapter itemAdapter) return itemAdapter.id();
            if (adapter instanceof TrustedBlockMechanicAdapter blockAdapter) return blockAdapter.id();
        } catch (RuntimeException ignored) {
            // Diagnostics must not invoke a broken adapter a second time.
        }
        return "unknown-adapter";
    }

    private static MechanicEvidenceDescriptor adapterDescriptor(
            String candidateId, MechanicAdapterEvidence evidence,
            MechanicEvidenceDescriptor.Scope scope) {
        ItemMechanicValidator.EvidenceState state = evidence.state();
        String source = evidence.source();
        if (scope == MechanicEvidenceDescriptor.Scope.DEFAULT_ITEM_STACK_PROBE
                && isStackChargeMechanic(evidence.mechanic())) {
            // A trusted adapter may observe a pre-charged default stack, but
            // that does not prove the actual ingredient's charge.
            state = ItemMechanicValidator.EvidenceState.UNKNOWN;
            source += " (default probe only; actual recipe stack required)";
        }
        return new MechanicEvidenceDescriptor(candidateId, evidence.mechanic(), state,
                scope, "trusted-adapter:" + abbreviate(source, 256),
                abbreviate(evidence.value(), 512));
    }

    private static boolean isStackChargeMechanic(String mechanic) {
        String normalized = mechanic == null ? "" : mechanic.toLowerCase(java.util.Locale.ROOT)
                .replaceAll("[^a-z0-9]", "");
        return normalized.contains("storedenergy")
                || normalized.contains("energycharged")
                || normalized.contains("fullycharged")
                || normalized.equals("charged");
    }



    /** A BlockState from another implementation cannot satisfy the requested candidate. */
    public static boolean selfTestBlockStateIdentity() {
        CandidateAssessment result = assessBlock(
                "minecraft:stone", List.of("sound"), Blocks.DIRT.defaultBlockState());
        return !result.allRequiredMechanicsVerified()
                && result.evidence().size() == 1
                && result.evidence().get(0).state() == ItemMechanicValidator.EvidenceState.MISSING
                && result.evidence().get(0).value().contains("minecraft:dirt");
    }

    /** Exercises both trusted adapter dispatch paths with the exact supplied objects. */
    public static boolean selfTestAdapterDispatch() {
        Item fixtureItem = new Item(new Item.Properties());
        ItemStack actualStack = new ItemStack(fixtureItem);
        java.util.concurrent.atomic.AtomicReference<ItemStack> seenStack =
                new java.util.concurrent.atomic.AtomicReference<>();
        java.util.concurrent.atomic.AtomicReference<Set<String>> seenRequested =
                new java.util.concurrent.atomic.AtomicReference<>(Set.of());
        TrustedItemMechanicAdapter itemAdapter = new TrustedItemMechanicAdapter() {
            @Override public String id() { return "fixture:item_adapter"; }
            @Override public boolean supports(Item item) { return item == fixtureItem; }
            @Override public List<MechanicAdapterEvidence> inspect(
                    ItemStack stack, Set<String> requestedMechanics) {
                seenStack.set(stack);
                seenRequested.set(Set.copyOf(requestedMechanics));
                return List.of(new MechanicAdapterEvidence(
                        "Energy storage", ItemMechanicValidator.EvidenceState.VERIFIED,
                        "fixture item capability", "stored=2/capacity=8"));
            }
        };
        List<MechanicAdapterEvidence> itemResults = inspectItemAdapters(
                fixtureItem, actualStack, Set.of("Energy storage"), List.of(itemAdapter));
        MechanicEvidenceDescriptor itemEvidence = adapterDescriptor(
                "fixture:item_adapter_target", itemResults.get(0),
                MechanicEvidenceDescriptor.Scope.ACTUAL_ITEM_STACK);

        Block fixtureBlock = Blocks.STONE;
        BlockState actualState = fixtureBlock.defaultBlockState();
        java.util.concurrent.atomic.AtomicReference<BlockState> seenState =
                new java.util.concurrent.atomic.AtomicReference<>();
        TrustedBlockMechanicAdapter blockAdapter = new TrustedBlockMechanicAdapter() {
            @Override public String id() { return "fixture:block_adapter"; }
            @Override public boolean supports(Block block) { return block == fixtureBlock; }
            @Override public List<MechanicAdapterEvidence> inspect(
                    BlockState state, Set<String> requestedFacts) {
                seenState.set(state);
                return List.of(new MechanicAdapterEvidence(
                        "custom_block_power", ItemMechanicValidator.EvidenceState.VERIFIED,
                        "fixture block state", "powered=true"));
            }
        };
        List<MechanicAdapterEvidence> blockResults = inspectBlockAdapters(
                fixtureBlock, actualState, Set.of("custom_block_power"), List.of(blockAdapter));
        MechanicEvidenceDescriptor blockEvidence = adapterDescriptor(
                "minecraft:stone", blockResults.get(0),
                MechanicEvidenceDescriptor.Scope.BLOCK_DEFAULT_STATE);

        return seenStack.get() == actualStack
                && seenRequested.get().contains("Energy storage")
                && itemEvidence.candidateRegistryId().equals("fixture:item_adapter_target")
                && itemEvidence.scope() == MechanicEvidenceDescriptor.Scope.ACTUAL_ITEM_STACK
                && itemEvidence.state() == ItemMechanicValidator.EvidenceState.VERIFIED
                && seenState.get() == actualState
                && blockEvidence.candidateRegistryId().equals("minecraft:stone")
                && blockEvidence.scope() == MechanicEvidenceDescriptor.Scope.BLOCK_DEFAULT_STATE
                && blockEvidence.state() == ItemMechanicValidator.EvidenceState.VERIFIED;
    }

    /** Confirms a default-stack adapter cannot mark charge VERIFIED in the static index. */
    public static boolean selfTestAdapterChargeScope() {
        MechanicAdapterEvidence probeEvidence = new MechanicAdapterEvidence(
                "Stored energy", ItemMechanicValidator.EvidenceState.VERIFIED,
                "fixture:charged_default_item", "stored=40/capacity=100");
        MechanicEvidenceDescriptor indexed = adapterDescriptor(
                "fixture:energy_tool", probeEvidence,
                MechanicEvidenceDescriptor.Scope.DEFAULT_ITEM_STACK_PROBE);
        MechanicEvidenceDescriptor actual = adapterDescriptor(
                "fixture:energy_tool", probeEvidence,
                MechanicEvidenceDescriptor.Scope.ACTUAL_ITEM_STACK);
        return indexed.state() == ItemMechanicValidator.EvidenceState.UNKNOWN
                && actual.state() == ItemMechanicValidator.EvidenceState.VERIFIED;
    }

    /** Verifies descriptor coverage, full IDs, hierarchy provenance and cache reuse. */
    public static boolean selfTestDescriptorIndex() {
        Snapshot first = snapshot();
        Snapshot second = snapshot();
        if (first != second || first.generation != second.generation) {
            return false;
        }
        if (first.allDescriptors.size() != first.items.size() + first.blocks.size()) {
            return false;
        }
        Set<String> identities = new LinkedHashSet<>();
        for (ImplementationDescriptor descriptor : first.allDescriptors) {
            ResourceLocation id = ResourceLocation.tryParse(descriptor.registryId());
            if (id == null || !id.getNamespace().equals(descriptor.modId())) {
                return false;
            }
            if (!descriptor.classHierarchy().contains(descriptor.javaClass())) {
                return false;
            }
            if (!identities.add(descriptor.kind() + ":" + descriptor.registryId())) {
                return false;
            }
        }
        return findItemDescriptor("minecraft:brush").isPresent()
                && findBlockDescriptor("minecraft:stone").isPresent();
    }


    /** Two mods may register the same path; only their full namespace IDs distinguish them. */
    public static boolean selfTestFullNamespaceIdentity() {
        ImplementationDescriptor copperA = new ImplementationDescriptor(
                "moda:copper_ingot", "moda", ImplementationDescriptor.Kind.ITEM,
                "fixture.modA.CopperItem", List.of("fixture.modA.CopperItem", Item.class.getName()),
                "item.moda.copper_ingot", true, Map.of(),
                List.of(new MechanicEvidenceDescriptor("material",
                        ItemMechanicValidator.EvidenceState.VERIFIED,
                        MechanicEvidenceDescriptor.Scope.IMPLEMENTATION, "fixture", "A")));
        ImplementationDescriptor copperB = new ImplementationDescriptor(
                "modb:copper_ingot", "modb", ImplementationDescriptor.Kind.ITEM,
                "fixture.modB.CopperItem", List.of("fixture.modB.CopperItem", Item.class.getName()),
                "item.modb.copper_ingot", true, Map.of(),
                List.of(new MechanicEvidenceDescriptor("material",
                        ItemMechanicValidator.EvidenceState.VERIFIED,
                        MechanicEvidenceDescriptor.Scope.IMPLEMENTATION, "fixture", "B")));
        return !copperA.registryId().equals(copperB.registryId())
                && copperA.registryId().substring(copperA.registryId().indexOf(':') + 1)
                        .equals(copperB.registryId().substring(copperB.registryId().indexOf(':') + 1))
                && !copperA.modId().equals(copperB.modId())
                && copperA.classHierarchy().contains(Item.class.getName())
                && copperA.staticEvidence().get(0).scope()
                        == MechanicEvidenceDescriptor.Scope.IMPLEMENTATION;
    }

    /** Default probe charge is never accepted as a live charged-stack candidate. */
    public static boolean selfTestChargeIsStackBound() {
        return candidatesWithStaticMechanic(
                ImplementationDescriptor.Kind.ITEM, "energy_charged", 32).isEmpty();
    }

    /** Pure fixture: all required mechanics must be VERIFIED on the same candidate. */
    public static boolean selfTestSameCandidateAnd() {
        String sameCandidate = "fixture:powered_wings";
        List<MechanicEvidenceDescriptor> pass = List.of(
                new MechanicEvidenceDescriptor("flight", ItemMechanicValidator.EvidenceState.VERIFIED,
                        MechanicEvidenceDescriptor.Scope.ACTUAL_ITEM_STACK, "fake item hook", "canElytraFly")
                        .withCandidateRegistryId(sameCandidate),
                new MechanicEvidenceDescriptor("energy_storage", ItemMechanicValidator.EvidenceState.VERIFIED,
                        MechanicEvidenceDescriptor.Scope.ACTUAL_ITEM_STACK, "fake item capability", "stored=1/capacity=10")
                        .withCandidateRegistryId(sameCandidate));
        List<MechanicEvidenceDescriptor> missingOnSameCandidate = List.of(
                pass.get(0),
                new MechanicEvidenceDescriptor("energy_storage", ItemMechanicValidator.EvidenceState.MISSING,
                        MechanicEvidenceDescriptor.Scope.ACTUAL_ITEM_STACK, "same fake item", "no energy capability")
                        .withCandidateRegistryId(sameCandidate));
        List<MechanicEvidenceDescriptor> splitAcrossCandidates = List.of(
                pass.get(0),
                new MechanicEvidenceDescriptor("energy_storage", ItemMechanicValidator.EvidenceState.VERIFIED,
                        MechanicEvidenceDescriptor.Scope.ACTUAL_ITEM_STACK, "different fake battery", "stored=10/capacity=10")
                        .withCandidateRegistryId("fixture:separate_battery"));
        return allVerifiedOnOneCandidate(pass)
                && !allVerifiedOnOneCandidate(missingOnSameCandidate)
                && !allVerifiedOnOneCandidate(splitAcrossCandidates);
    }

    public static boolean allVerifiedOnOneCandidate(List<MechanicEvidenceDescriptor> evidence) {
        if (evidence == null || evidence.isEmpty()) return false;
        String candidate = evidence.get(0).candidateRegistryId();
        if (candidate == null || candidate.isBlank()) return false;
        return evidence.stream().allMatch(result ->
                candidate.equals(result.candidateRegistryId())
                        && result.state() == ItemMechanicValidator.EvidenceState.VERIFIED);
    }

    private static ImplementationDescriptor describeItem(
            ItemDescriptor item, List<TrustedItemMechanicAdapter> itemAdapters) {
        Map<String, String> properties = new LinkedHashMap<>();
        properties.put("components", item.components());
        properties.put("attributes", item.attributes());
        properties.put("item_tags", item.tags());
        properties.put("block_item", String.valueOf(item.blockItem()));
        List<MechanicEvidenceDescriptor> evidence = new ArrayList<>();
        for (String feature : item.inspection().features()) {
            if (feature == null || feature.isBlank()) continue;
            String mechanic = itemMechanicKey(feature);
            // A default probe stack is never evidence that the actual recipe
            // ingredient is charged, even when the probe itself starts charged.
            ItemMechanicValidator.EvidenceState state;
            if (feature.contains("UNKNOWN") || mechanic.equals("unclassified_hook")
                    || mechanic.equals("energy_charged") || feature.startsWith("Has custom")) {
                state = ItemMechanicValidator.EvidenceState.UNKNOWN;
            } else if (feature.contains("zero capacity")) {
                state = ItemMechanicValidator.EvidenceState.MISSING;
            } else {
                state = ItemMechanicValidator.EvidenceState.VERIFIED;
            }
            String scopeNote = sourceForItemFeature(feature);
            evidence.add(new MechanicEvidenceDescriptor(mechanic, state,
                    MechanicEvidenceDescriptor.Scope.DEFAULT_ITEM_STACK_PROBE,
                    scopeNote, feature));
        }
        evidence.addAll(inspectItemAdapters(item.item(), new ItemStack(item.item()),
                Set.of(), itemAdapters).stream().map(adapter ->
                adapterDescriptor(item.registryId(), adapter,
                        MechanicEvidenceDescriptor.Scope.DEFAULT_ITEM_STACK_PROBE)).toList());
        return new ImplementationDescriptor(
                item.registryId(), namespace(item.registryId()),
                ImplementationDescriptor.Kind.ITEM, item.javaClass(),
                classHierarchy(item.item().getClass()), item.descriptionKey(),
                item.generationAllowed(), properties, evidence);
    }

    private static ImplementationDescriptor describeBlock(
            BlockDescriptor block, List<TrustedBlockMechanicAdapter> blockAdapters) {
        Map<String, String> properties = new LinkedHashMap<>();
        properties.put("state", block.properties());
        properties.put("tags", block.tags());
        properties.put("tag_ids", block.tagIds());
        properties.put("destroy_speed", block.destroySpeed());
        properties.put("fluid", block.fluid());
        properties.put("sound", block.soundType());
        properties.put("render_shape", block.renderShape());
        properties.put("light_emission", String.valueOf(block.lightEmission()));
        properties.put("can_occlude", String.valueOf(block.canOcclude()));
        properties.put("placeable", String.valueOf(block.placeable()));
        properties.put("block_entity", String.valueOf(block.hasBlockEntity()));
        properties.put("block_item", block.blockItemId());

        List<MechanicEvidenceDescriptor> evidence = new ArrayList<>();
        addBlockEvidence(evidence, "placeable", block.placeable(),
                "Block.asItem()", String.valueOf(block.blockItemId()));
        addBlockEvidence(evidence, "block_entity", block.hasBlockEntity(),
                "Block instanceof EntityBlock", block.javaClass());
        addBlockEvidence(evidence, "mineable_pickaxe", block.tags(), "mineable_pickaxe",
                "BlockState BlockTags.MINEABLE_WITH_PICKAXE");
        addBlockEvidence(evidence, "mineable_axe", block.tags(), "mineable_axe",
                "BlockState BlockTags.MINEABLE_WITH_AXE");
        addBlockEvidence(evidence, "mineable_shovel", block.tags(), "mineable_shovel",
                "BlockState BlockTags.MINEABLE_WITH_SHOVEL");
        addBlockEvidence(evidence, "mineable_hoe", block.tags(), "mineable_hoe",
                "BlockState BlockTags.MINEABLE_WITH_HOE");
        addPropertyEvidence(evidence, "fluid", block.fluid(), "BlockState.getFluidState");
        addPropertyEvidence(evidence, "sound", block.soundType(), "BlockState.getSoundType");
        addPropertyEvidence(evidence, "destroy_speed", block.destroySpeed(), "BlockState.getDestroySpeed");
        addPropertyEvidence(evidence, "render_shape", block.renderShape(), "BlockState.getRenderShape");
        addPropertyEvidence(evidence, "light", block.lightEmission() < 0 ? "UNKNOWN"
                : String.valueOf(block.lightEmission()), "BlockState.getLightEmission");
        addPropertyEvidence(evidence, "occlusion", String.valueOf(block.canOcclude()), "BlockState.canOcclude");
        BlockState defaultState = block.block().defaultBlockState();
        evidence.addAll(inspectBlockAdapters(block.block(), defaultState, Set.of(), blockAdapters).stream()
                .map(adapter -> adapterDescriptor(block.registryId(), adapter,
                        MechanicEvidenceDescriptor.Scope.BLOCK_DEFAULT_STATE)).toList());

        return new ImplementationDescriptor(
                block.registryId(), namespace(block.registryId()),
                ImplementationDescriptor.Kind.BLOCK, block.javaClass(),
                classHierarchy(block.block().getClass()), block.descriptionKey(),
                block.generationAllowed(), properties, evidence);
    }

    private static void addBlockEvidence(List<MechanicEvidenceDescriptor> evidence,
                                         String key, boolean present, String source, String value) {
        evidence.add(new MechanicEvidenceDescriptor(key,
                present ? ItemMechanicValidator.EvidenceState.VERIFIED
                        : ItemMechanicValidator.EvidenceState.MISSING,
                MechanicEvidenceDescriptor.Scope.BLOCK_DEFAULT_STATE, source, value));
    }

    private static void addBlockEvidence(List<MechanicEvidenceDescriptor> evidence,
                                         String key, String tags, String tag, String source) {
        ItemMechanicValidator.EvidenceState state = "UNKNOWN".equals(tags)
                ? ItemMechanicValidator.EvidenceState.UNKNOWN
                : hasTag(tags, tag) ? ItemMechanicValidator.EvidenceState.VERIFIED
                : ItemMechanicValidator.EvidenceState.UNKNOWN;
        evidence.add(new MechanicEvidenceDescriptor(key, state,
                MechanicEvidenceDescriptor.Scope.BLOCK_DEFAULT_STATE, source, tags));
    }

    private static void addPropertyEvidence(List<MechanicEvidenceDescriptor> evidence,
                                            String key, String value, String source) {
        evidence.add(new MechanicEvidenceDescriptor(key,
                "UNKNOWN".equals(value) ? ItemMechanicValidator.EvidenceState.UNKNOWN
                        : ItemMechanicValidator.EvidenceState.VERIFIED,
                MechanicEvidenceDescriptor.Scope.BLOCK_DEFAULT_STATE, source, value));
    }

    private static boolean hasTag(String tags, String tag) {
        return tags != null && !tags.equals("UNKNOWN")
                && java.util.Arrays.asList(tags.split(",")).contains(tag);
    }

    private static String namespace(String registryId) {
        ResourceLocation id = ResourceLocation.tryParse(registryId);
        return id == null ? "unknown" : id.getNamespace();
    }

    private static List<String> classHierarchy(Class<?> initial) {
        Set<String> names = new LinkedHashSet<>();
        appendClassHierarchy(initial, names, new LinkedHashSet<>());
        return List.copyOf(names);
    }

    private static void appendClassHierarchy(Class<?> type, Set<String> names, Set<Class<?>> visited) {
        if (type == null || !visited.add(type)) return;
        names.add(type.getName());
        for (Class<?> iface : type.getInterfaces()) {
            appendClassHierarchy(iface, names, visited);
        }
        appendClassHierarchy(type.getSuperclass(), names, visited);
    }

    private static String itemMechanicKey(String feature) {
        String lower = feature.toLowerCase(java.util.Locale.ROOT);
        if (lower.contains("flight")) return "flight";
        if (lower.contains("stored energy")) return "energy_charged";
        if (lower.contains("energy storage") || lower.contains("energy capability")) return "energy_storage";
        if (lower.contains("pickaxe")) return "pickaxe_mining";
        if (lower.contains("shovel")) return "shovel_mining";
        if (lower.contains("axe")) return "axe_mining";
        if (lower.contains("hoe")) return "hoe_tilling";
        if (lower.contains("stores item") || lower.contains("storage")) return "storage";
        if (lower.contains("food") || lower.contains("consum")) return "consumable";
        if (lower.contains("equip")) return "equipment";
        if (lower.contains("attribute")) return "attribute_modifiers";
        if (lower.contains("placed as a block")) return "placeable";
        if (lower.contains("block")) return "block_interaction";
        return "unclassified_hook";
    }

    private static String sourceForItemFeature(String feature) {
        String lower = feature.toLowerCase(java.util.Locale.ROOT);
        if (lower.contains("energy")) return "NeoForge Capabilities.EnergyStorage.ITEM on a default probe stack; not live recipe charge";
        if (lower.contains("attribute")) return "DataComponents.ATTRIBUTE_MODIFIERS / ItemStack.getAttributeModifiers";
        if (lower.contains("food") || lower.contains("consum")) return "DataComponents.FOOD / CONSUMABLE or trusted MainItem data";
        if (lower.contains("equip")) return "DataComponents.EQUIPPABLE";
        if (lower.contains("place") || lower.contains("block")) return "Item implementation / BlockItem";
        if (lower.contains("mine") || lower.contains("till")) return "NeoForge ItemAbilities on a default probe stack";
        if (lower.contains("elytra") || lower.contains("flight")) return "Item.canElytraFly / elytraFlightTick override";
        return "Generic use/tick hook only; it is not proof of a named mechanic";
    }


    private static String formatEvidence(List<MechanicEvidenceDescriptor> evidence) {
        if (evidence == null || evidence.isEmpty()) return "none";
        StringBuilder text = new StringBuilder();
        for (MechanicEvidenceDescriptor item : evidence) {
            if (text.length() > 0) text.append(";");
            text.append(item.mechanic()).append("=")
                    .append(item.state()).append("@").append(item.scope())
                    .append("(").append(item.source()).append(": ")
                    .append(item.value()).append(")");
            if (text.length() >= 900) {
                text.append("…");
                break;
            }
        }
        return text.toString();
    }

    /**
     * Finds static candidates with implementation-level evidence. A charged
     * stack is deliberately not discoverable from default-stack probes.
     */
    public static List<ImplementationDescriptor> candidatesWithStaticMechanic(
            ImplementationDescriptor.Kind kind, String mechanic, int maxResults) {
        if (maxResults <= 0) return List.of();
        String key = mechanic == null ? "" : mechanic.trim().toLowerCase(java.util.Locale.ROOT);
        if (key.isBlank() || key.equals("energy_charged")) return List.of();
        List<ImplementationDescriptor> source = kind == ImplementationDescriptor.Kind.ITEM
                ? snapshot().itemImplementations : snapshot().blockImplementations;
        return source.stream()
                .filter(ImplementationDescriptor::generationAllowed)
                .filter(descriptor -> descriptor.hasVerifiedStaticEvidence(key))
                .limit(Math.min(maxResults, 256))
                .toList();
    }

    public record CandidateAssessment(
            String registryId,
            boolean mechanicRequired,
            boolean allRequiredMechanicsVerified,
            List<MechanicEvidenceDescriptor> evidence
    ) {
        public CandidateAssessment {
            evidence = (evidence == null ? List.<MechanicEvidenceDescriptor>of() : evidence)
                    .stream().map(result -> result.withCandidateRegistryId(registryId)).toList();
        }
    }

    /**
     * Provides the complete loaded-registry catalogue to the model. The
     * per-entry evidence is concise; server-side validation remains decisive.
     */
    public static String promptDescription(
            List<GeneratedItemClassRegistry.Implementation> legacyImplementations) {
        return promptDescription(legacyImplementations, "");
    }

    /**
     * Retrieves a compact, relevance-ranked prompt view from the complete loaded-mod
     * registry. The server-side catalogue remains complete; this only bounds the
     * amount of context sent to a local language model.
     */
    public static String promptDescription(
            List<GeneratedItemClassRegistry.Implementation> legacyImplementations, String focus) {
        Snapshot current = snapshot();
        List<ItemDescriptor> promptItems = selectPromptItems(current, focus, 32);
        List<BlockDescriptor> promptBlocks = selectPromptBlocks(current, focus, 6);
        StringBuilder prompt = new StringBuilder(22_000);
        prompt.append("LIVE REGISTERED IMPLEMENTATION CATALOGUE (bounded relevance-ranked view)\n")
                .append("Candidates are discovered from every loaded mod; IDs/classes are lookup hints, not proof.\n")
                .append("Mechanics must be confirmed by runtime evidence and are revalidated on the exact output stack.\n")
                .append("ITEM TEMPLATES (exact namespaced IDs; implementation_type=template). These are behavior sources, NEVER output stacks:\n");

        for (ItemDescriptor item : promptItems) {
            if (!item.generationAllowed()) continue;
            ImplementationDescriptor implementation = current.itemImplementationsById.get(item.registryId());
            if (implementation == null) continue;
            String behavior = item.inspection.features().isEmpty()
                    ? "none"
                    : item.inspection.features().stream().limit(4)
                            .collect(java.util.stream.Collectors.joining(","));
            String row = "template_id=" + item.registryId
                    + "|implementation_type=template"
                    + "|class=" + abbreviate(item.javaClass, 90)
                    + "|hierarchy=" + abbreviate(String.join(">", implementation.classHierarchy()), 100)
                    + "|components=" + abbreviate(item.components, 100)
                    + "|tags=" + abbreviate(item.tags, 90)
                    + "|attributes=" + abbreviate(item.attributes, 80)
                    + "|static=" + abbreviate(formatEvidence(implementation.staticEvidence()), 110)
                    + "|behavior=" + abbreviate(behavior, 150)
                    + (item.blockItem ? "|block_item" : "") + "\n";
            if (prompt.length() + row.length() > 22_000) break;
            prompt.append(row);
        }

        prompt.append("BLOCK PROPERTY TEMPLATES (metadata only; never return these as output block IDs):\n");
        for (BlockDescriptor block : promptBlocks) {
            if (!block.generationAllowed()) continue;
            ImplementationDescriptor implementation = current.blockImplementationsById.get(block.registryId);
            if (implementation == null) continue;
            String row = block.registryId
                    + "|class=" + abbreviate(block.javaClass, 90)
                    + "|hierarchy=" + abbreviate(String.join(">", implementation.classHierarchy()), 90)
                    + "|state=" + abbreviate(block.properties, 100)
                    + "|tags=" + abbreviate(block.tags + " " + block.tagIds, 100)
                    + "|tool=" + abbreviate(formatEvidence(implementation.staticEvidence()), 110)
                    + "|placeable=" + block.placeable
                    + "|block_item=" + abbreviate(block.blockItemId, 90) + "\n";
            if (prompt.length() + row.length() > 25_000) break;
            prompt.append(row);
        }

        prompt.append("TRUSTED LEGACY FACTORIES (explicitly registered code only):\n");
        for (GeneratedItemClassRegistry.Implementation implementation : legacyImplementations) {
            String row = implementation.id() + "|" + abbreviate(implementation.description(), 180) + "\n";
            if (prompt.length() + row.length() > 26_000) break;
            prompt.append(row);
        }

        prompt.append("\nSELECTION RULES:\n")
                .append("- For an item output, select implementation_type=template and one exact template_id from ITEM TEMPLATES.\n")
                .append("- The selected source Item is NEVER the output. The server creates a new AICraft dynamic item and delegates supported behavior to this template.\n")
                .append("- Never select an ordinary item or block ID as an output stack. For a new placed block use only aicraft:ai_block.\n")
                .append("- Prefer one exact template with real evidence for the requested mechanics.\n")
                .append("- All requested mechanics must be present on the SAME output implementation.\n")
                .append("- An absent/unknown evidence field is not verified. Do not invent capabilities, IDs, classes, or Java code.\n")
                .append("- Energy values in the actual crafting stack override any default catalogue snapshot.\n")
                .append("- Select implementation_type=template for item templates, block with implementation_id=aicraft:ai_block for a new generated block, or legacy only for an explicitly listed AICraft-generated base class.\n")
                .append("- Never hand the source template ItemStack or source BlockItem to the player.\n");
        return prompt.toString();
    }

    public record ItemDescriptor(
            String registryId,
            Item item,
            String javaClass,
            String descriptionKey,
            String components,
            String attributes,
            String tags,
            boolean blockItem,
            boolean generationAllowed,
            ItemMechanicValidator.Inspection inspection
    ) {
    }

    public record BlockDescriptor(
            String registryId,
            Block block,
            String javaClass,
            String descriptionKey,
            String properties,
            String tags,
            String tagIds,
            String destroySpeed,
            String fluid,
            String soundType,
            String renderShape,
            int lightEmission,
            boolean canOcclude,
            boolean placeable,
            boolean hasBlockEntity,
            String blockItemId,
            boolean generationAllowed
    ) {
    }

    private record Snapshot(
            List<ItemDescriptor> items,
            List<BlockDescriptor> blocks,
            Map<String, ItemDescriptor> itemsById,
            Map<String, BlockDescriptor> blocksById,
            List<ImplementationDescriptor> itemImplementations,
            List<ImplementationDescriptor> blockImplementations,
            Map<String, ImplementationDescriptor> itemImplementationsById,
            Map<String, ImplementationDescriptor> blockImplementationsById,
            List<ImplementationDescriptor> allDescriptors,
            List<TrustedItemMechanicAdapter> itemAdapters,
            List<TrustedBlockMechanicAdapter> blockAdapters,
            long generation
    ) {
    }
}
