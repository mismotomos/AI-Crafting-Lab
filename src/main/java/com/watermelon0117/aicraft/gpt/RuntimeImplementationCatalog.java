package com.watermelon0117.aicraft.gpt;

import com.watermelon0117.aicraft.common.ItemStackArray;
import com.watermelon0117.aicraft.gpt.opanai.RecipeShapeMatcher;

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
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.LinkedHashSet;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Objects;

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
        boolean added = ITEM_ADAPTERS.putIfAbsent(id, adapter) == null;
        if (added && snapshot != null) refresh();
        return added;
    }

    /** Register compiled, trusted mod code that can inspect a non-standard BlockState mechanic. */
    public static boolean registerBlockAdapter(TrustedBlockMechanicAdapter adapter) {
        Objects.requireNonNull(adapter, "adapter");
        String id = validateAdapterId(adapter.id());
        boolean added = BLOCK_ADAPTERS.putIfAbsent(id, adapter) == null;
        if (added && snapshot != null) refresh();
        return added;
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

    public static int itemAdapterCount() {
        return ITEM_ADAPTERS.size();
    }

    public static int blockAdapterCount() {
        return BLOCK_ADAPTERS.size();
    }

    public static List<String> registeredItemAdapterIds() {
        return snapshot().itemAdapters.stream()
                .map(TrustedItemMechanicAdapter::id)
                .sorted()
                .toList();
    }

    public static List<String> registeredBlockAdapterIds() {
        return snapshot().blockAdapters.stream()
                .map(TrustedBlockMechanicAdapter::id)
                .sorted()
                .toList();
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
                    item.getDescriptionId(),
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
                    block.getDescriptionId(),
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

    /**
     * Searches the complete loaded, generation-allowed item index and returns
     * a bounded deterministic page. This is a registry lookup only; callers
     * must still validate the chosen template and output adapter.
     */
    public static CataloguePage<ItemDescriptor> searchItems(String query, int offset, int pageSize) {
        return searchItems(query, offset, pageSize, "", null);
    }

    private static CataloguePage<ItemDescriptor> searchItems(
            String query, int offset, int pageSize,
            String requestedOutputKind, RecipeShapeMatcher.Match shape) {
        Snapshot current = snapshot();
        int safeOffset = Math.max(0, offset);
        int safePageSize = Math.max(1, Math.min(pageSize, 100));
        String exactRegistryQuery = query == null ? "" : query.trim();
        Set<String> tokens = searchTokens(query, null, shape);
        List<ItemDescriptor> matches = current.items.stream()
                .filter(ItemDescriptor::generationAllowed)
                .sorted(Comparator.<ItemDescriptor>comparingInt(item ->
                                item.registryId().equalsIgnoreCase(exactRegistryQuery) ? 0 : 1)
                        .thenComparingInt(item -> -itemRelevance(
                                item, current, tokens, shape, requestedOutputKind))
                        .thenComparing(ItemDescriptor::registryId))
                .toList();
        int end = (int) Math.min(matches.size(), (long) safeOffset + safePageSize);
        List<ItemDescriptor> page = safeOffset >= matches.size()
                ? List.of() : matches.subList(safeOffset, end);
        return new CataloguePage<>(safeOffset, safePageSize, matches.size(),
                current.generation, page, end < matches.size());
    }

    /**
     * Searches the complete loaded, generation-allowed block index. Item and
     * block namespaces remain separate so BlockItem is never confused with a
     * registered Block template.
     */
    public static CataloguePage<BlockDescriptor> searchBlocks(String query, int offset, int pageSize) {
        return searchBlocks(query, offset, pageSize, "", null);
    }

    private static CataloguePage<BlockDescriptor> searchBlocks(
            String query, int offset, int pageSize,
            String requestedOutputKind, RecipeShapeMatcher.Match shape) {
        Snapshot current = snapshot();
        int safeOffset = Math.max(0, offset);
        int safePageSize = Math.max(1, Math.min(pageSize, 100));
        String exactRegistryQuery = query == null ? "" : query.trim();
        Set<String> tokens = searchTokens(query, null, shape);
        List<BlockDescriptor> matches = current.blocks.stream()
                .filter(BlockDescriptor::generationAllowed)
                .sorted(Comparator.<BlockDescriptor>comparingInt(block ->
                                block.registryId().equalsIgnoreCase(exactRegistryQuery) ? 0 : 1)
                        .thenComparingInt(block -> -blockRelevance(block, current, tokens, shape)
                                - TemplateCompatibilityScorer.blockFit(requestedOutputKind,
                                        block.placeable(), block.hasBlockEntity(),
                                        block.tagIds(), block.javaClass()).score())
                        .thenComparing(BlockDescriptor::registryId))
                .toList();
        int end = (int) Math.min(matches.size(), (long) safeOffset + safePageSize);
        List<BlockDescriptor> page = safeOffset >= matches.size()
                ? List.of() : matches.subList(safeOffset, end);
        return new CataloguePage<>(safeOffset, safePageSize, matches.size(),
                current.generation, page, end < matches.size());
    }

    public record CataloguePage<T>(
            int offset, int pageSize, int total, long generation,
            List<T> entries, boolean hasMore
    ) {
        public CataloguePage {
            entries = List.copyOf(entries == null ? List.of() : entries);
        }
    }

    /**
     * Returns whether another real registry page exists after the requested
     * page. No page-count/offset ceiling is imposed; discovery ends naturally
     * when the complete loaded registry has been exhausted.
     */
    public static boolean hasMoreSearchResults(
            String kind, String query, int offset, int pageSize,
            String requestedOutputKind, String requestedRecipeShape) {
        if (offset < 0 || pageSize < 1) return false;
        String normalizedKind = kind == null ? "" : kind.trim().toLowerCase(Locale.ROOT);
        String outputKind = requestedOutputKind == null ? "" : requestedOutputKind.trim().toLowerCase(Locale.ROOT);
        if (!Set.of("", "item", "block", "food", "brush", "armor", "tool", "elytra").contains(outputKind)) {
            outputKind = "";
        }
        RecipeShapeMatcher.Match shape = requestedRecipeShape == null || requestedRecipeShape.isBlank()
                ? null : new RecipeShapeMatcher.Match(requestedRecipeShape.trim(), "");
        if (normalizedKind.equals("item") || normalizedKind.equals("items")) {
            return searchItems(query, offset, pageSize, outputKind, shape).hasMore();
        }
        if (normalizedKind.equals("block") || normalizedKind.equals("blocks")) {
            return searchBlocks(query, offset, pageSize, outputKind, shape).hasMore();
        }
        return false;
    }

    /**
     * Produces a compact, untrusted-data page for the planning model. The model
     * may request another page, but can select only exact IDs returned here.
     */
    public static String promptSearchPage(String kind, String query, int offset, int pageSize) {
        return promptSearchPage(kind, query, offset, pageSize, "", "");
    }

    public static String promptSearchPage(
            String kind, String query, int offset, int pageSize,
            String requestedOutputKind, String requestedRecipeShape) {
        String normalizedKind = kind == null ? "" : kind.trim().toLowerCase(Locale.ROOT);
        String safeQuery = safePromptValue(query, 96);
        RecipeShapeMatcher.Match shape = null;
        if (requestedRecipeShape != null && !requestedRecipeShape.isBlank()) {
            shape = new RecipeShapeMatcher.Match(requestedRecipeShape.trim(), "");
        }
        String outputKind = requestedOutputKind == null ? "" : requestedOutputKind.trim().toLowerCase(Locale.ROOT);
        if (!Set.of("", "item", "block", "food", "brush", "armor", "tool", "elytra").contains(outputKind)) {
            outputKind = "";
        }
        StringBuilder prompt = new StringBuilder(8_000);
        if (normalizedKind.equals("item") || normalizedKind.equals("items")) {
            CataloguePage<ItemDescriptor> page = searchItems(
                    query, offset, pageSize, outputKind, shape);
            prompt.append("ADDITIONAL REGISTERED ITEM TEMPLATE PAGE (untrusted catalogue data)\n")
                    .append("query=").append(safeQuery)
                    .append("|offset=").append(page.offset())
                    .append("|total=").append(page.total())
                    .append("|generation=").append(page.generation())
                    .append("|hasMore=").append(page.hasMore()).append('\n');
            for (ItemDescriptor item : page.entries()) {
                ImplementationDescriptor descriptor = snapshot().itemImplementationsById.get(item.registryId());
                if (descriptor == null) continue;
                prompt.append(item.registryId())
                        .append("|class=").append(safePromptValue(item.javaClass(), 180))
                        .append("|modid=").append(descriptor.modId())
                        .append("|hierarchy=").append(safePromptValue(
                                String.join(">", descriptor.classHierarchy()), 360))
                        .append("|components=").append(safePromptValue(item.components(), 120))
                        .append("|tags=").append(safePromptValue(item.tags(), 120))
                        .append("|attributes=").append(safePromptValue(item.attributes(), 120))
                        .append("|evidence=").append(safePromptValue(
                                formatEvidence(descriptor.staticEvidence()), 180))
                        .append("|trusted_output_adapters=").append(promptOutputAdapterOptions(item.item()));
                TemplateCompatibilityScorer.Fit fit = TemplateCompatibilityScorer.itemFit(
                        outputKind, shape == null ? "" : shape.shapeName(),
                        String.join(">", descriptor.classHierarchy()), item.components(),
                        item.tags(), String.join(" · ", item.inspection().features()),
                        promptOutputAdapterOptions(item.item()));
                prompt.append("|template_family_fit_score=").append(fit.score())
                        .append("|template_family_fit_reasons=").append(safePromptValue(fit.summary(), 240))
                        .append("|block_item=").append(item.blockItem())
                        .append('\n');
            }
            return prompt.toString();
        }
        if (normalizedKind.equals("block") || normalizedKind.equals("blocks")) {
            CataloguePage<BlockDescriptor> page = searchBlocks(
                    query, offset, pageSize, outputKind, shape);
            prompt.append("ADDITIONAL REGISTERED BLOCK TEMPLATE PAGE (untrusted catalogue data)\n")
                    .append("query=").append(safeQuery)
                    .append("|offset=").append(page.offset())
                    .append("|total=").append(page.total())
                    .append("|generation=").append(page.generation())
                    .append("|hasMore=").append(page.hasMore()).append('\n');
            for (BlockDescriptor block : page.entries()) {
                ImplementationDescriptor descriptor = snapshot().blockImplementationsById.get(block.registryId());
                if (descriptor == null) continue;
                prompt.append(block.registryId())
                        .append("|class=").append(safePromptValue(block.javaClass(), 180))
                        .append("|modid=").append(descriptor.modId())
                        .append("|hierarchy=").append(safePromptValue(
                                String.join(">", descriptor.classHierarchy()), 360))
                        .append("|state=").append(safePromptValue(block.properties(), 140))
                        .append("|tags=").append(safePromptValue(block.tagIds(), 120))
                        .append("|destroy_speed=").append(safePromptValue(block.destroySpeed(), 32))
                        .append("|fluid=").append(safePromptValue(block.fluid(), 32))
                        .append("|placeable=").append(block.placeable())
                        .append("|block_item=").append(block.blockItemId())
                        .append("|evidence=").append(safePromptValue(
                                formatEvidence(descriptor.staticEvidence()), 180));
                TemplateCompatibilityScorer.Fit fit = TemplateCompatibilityScorer.blockFit(
                        outputKind, block.placeable(), block.hasBlockEntity(),
                        block.tagIds(), block.javaClass());
                prompt.append("|template_family_fit_score=").append(fit.score())
                        .append("|template_family_fit_reasons=").append(safePromptValue(fit.summary(), 200))
                        .append('\n');
            }
            return prompt.toString();
        }
        throw new IllegalArgumentException("Catalogue search kind must be item or block.");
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
     * Invokes registered compiled mechanic inspectors against the exact fresh
     * output stack. This is deliberately separate from template assessment:
     * evidence from the source template must never prove the generated result.
     */
    public static List<MechanicAdapterEvidence> inspectOutputMechanics(
            ItemStack exactOutputStack, Set<String> requestedMechanics) {
        if (exactOutputStack == null || exactOutputStack.isEmpty()) return List.of();
        Set<String> requested = requestedMechanics == null
                ? Set.of() : requestedMechanics.stream()
                        .filter(Objects::nonNull)
                        .map(String::trim)
                        .filter(value -> !value.isBlank())
                        .collect(java.util.stream.Collectors.toUnmodifiableSet());
        Snapshot current = snapshot();
        return inspectItemAdapters(
                exactOutputStack.getItem(), exactOutputStack, requested, current.itemAdapters);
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
        // Use a registered item identity: runtime test fixtures must not
        // construct intrusive Items after Minecraft freezes BuiltInRegistries.
        Item fixtureItem = Items.PAPER;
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

    /**
     * End-to-end fixture proving a trusted compiled adapter can verify a new
     * mechanic on the exact generated output stack. The temporary adapter is
     * removed and the immutable catalogue snapshot is restored afterward.
     */
    public static boolean selfTestOutputMechanicAdapterBridge() {
        final String adapterId = "aicraft:debug_output_mechanic_fixture";
        // A registered exact item can stand in for the adapter output fixture;
        // the adapter is still bound to this one Item identity and stack.
        Item fixtureOutputItem = Items.CLAY_BALL;
        TrustedItemMechanicAdapter fixtureAdapter = new TrustedItemMechanicAdapter() {
            @Override public String id() { return adapterId; }
            @Override public boolean supports(Item item) { return item == fixtureOutputItem; }
            @Override public List<MechanicAdapterEvidence> inspect(
                    ItemStack stack, Set<String> requestedMechanics) {
                if (stack.isEmpty() || stack.getItem() != fixtureOutputItem) return List.of();
                if (!requestedMechanics.contains("teleportation")) return List.of();
                return List.of(new MechanicAdapterEvidence(
                        "teleportation", ItemMechanicValidator.EvidenceState.VERIFIED,
                        adapterId, "Fixture adapter verified the exact output stack."));
            }
        };

        TrustedItemMechanicAdapter previous = ITEM_ADAPTERS.put(adapterId, fixtureAdapter);
        refresh();
        try {
            ItemStack exactOutput = new ItemStack(fixtureOutputItem);
            ItemMechanicValidator.IdeaInspection inspected =
                    ItemMechanicValidator.inspectIdeaOnStack("Teleporting Wand", exactOutput);
            return inspected.mechanicRequired()
                    && inspected.mechanicVerified()
                    && inspected.description().contains("Fixture adapter verified the exact output stack.");
        } finally {
            if (previous == null) {
                ITEM_ADAPTERS.remove(adapterId, fixtureAdapter);
            } else {
                ITEM_ADAPTERS.put(adapterId, previous);
            }
            refresh();
        }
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
    private static final int MAX_PROMPT_ITEM_TEMPLATES = 80;
    private static final int MAX_PROMPT_BLOCK_TEMPLATES = 48;

    /**
     * Full registry catalogues remain available through items()/blocks() and
     * debug commands. The LLM request receives a deterministic relevant slice
     * so large modpacks do not exceed the model context window.
     */
    public static String promptDescription(
            List<GeneratedItemClassRegistry.Implementation> legacyImplementations) {
        return promptDescription(legacyImplementations, "", null, null, "");
    }

    public static String promptDescription(
            List<GeneratedItemClassRegistry.Implementation> legacyImplementations,
            String requestedResult, ItemStackArray recipe, RecipeShapeMatcher.Match shape,
            String requiredImplementationId) {
        return promptDescription(legacyImplementations, requestedResult, recipe, shape,
                requiredImplementationId, "");
    }

    /**
     * Adds the intended output family to template ranking. The compatibility
     * fit is a selection hint, never a mechanic-verification result.
     */
    public static String promptDescription(
            List<GeneratedItemClassRegistry.Implementation> legacyImplementations,
            String requestedResult, ItemStackArray recipe, RecipeShapeMatcher.Match shape,
            String requiredImplementationId, String requestedOutputKind) {
        Snapshot current = snapshot();
        Set<String> tokens = searchTokens(requestedResult, recipe, shape);
        String rawOutputKind = requestedOutputKind == null ? ""
                : requestedOutputKind.trim().toLowerCase(Locale.ROOT);
        final String outputKind = Set.of("", "item", "block", "food", "brush", "armor", "tool", "elytra")
                .contains(rawOutputKind) ? rawOutputKind : "";
        List<ItemDescriptor> selectedItems = current.items.stream()
                .filter(ItemDescriptor::generationAllowed)
                .sorted(Comparator.<ItemDescriptor>comparingInt(item ->
                                -itemRelevance(item, current, tokens, shape, outputKind))
                        .thenComparing(ItemDescriptor::registryId))
                .limit(MAX_PROMPT_ITEM_TEMPLATES)
                .collect(java.util.stream.Collectors.toCollection(ArrayList::new));

        if (requiredImplementationId != null && !requiredImplementationId.isBlank()
                && selectedItems.stream().noneMatch(item -> item.registryId().equals(requiredImplementationId))) {
            ItemDescriptor required = current.itemsById.get(requiredImplementationId);
            if (required != null && required.generationAllowed()) {
                if (selectedItems.size() >= MAX_PROMPT_ITEM_TEMPLATES) {
                    selectedItems.remove(selectedItems.size() - 1);
                }
                selectedItems.add(required);
                selectedItems.sort(Comparator.comparing(ItemDescriptor::registryId));
            }
        }

        List<BlockDescriptor> selectedBlocks = current.blocks.stream()
                .filter(BlockDescriptor::generationAllowed)
                .sorted(Comparator.<BlockDescriptor>comparingInt(block ->
                                -blockRelevance(block, current, tokens, shape)
                                - TemplateCompatibilityScorer.blockFit(outputKind, block.placeable(),
                                        block.hasBlockEntity(), block.tagIds(), block.javaClass()).score())
                        .thenComparing(BlockDescriptor::registryId))
                .limit(MAX_PROMPT_BLOCK_TEMPLATES)
                .toList();

        StringBuilder prompt = new StringBuilder(48_000);
        prompt.append("LIVE REGISTERED IMPLEMENTATION CATALOGUE — RANKED CANDIDATES\n")
                .append("Full local registry: ").append(current.items.size()).append(" item entries and ")
                .append(current.blocks.size()).append(" block entries from all loaded mods.\n")
                .append("This request contains a ranked candidate subset; the server retains and searches the complete registry.\n")
                .append("Requested result: ").append(safePromptValue(requestedResult, 100)).append('\n')
                .append("Detected recipe shape: ").append(shape == null ? "none" : shape.shapeName()).append('\n')
                .append("Requested output family: ").append(outputKind.isBlank() ? "AI may select the best family" : outputKind).append('\n')
                .append("Template family-fit scores are ranking hints only, not proof of mechanics.\n")
                .append("Stage 1 combines existing registered behavior templates and compatible ingredient properties; it does not generate Java code or invent new mechanics.\n")
                .append("IDs and class names locate candidates; they are NOT proof of mechanics.\n")
                .append("Only attached runtime evidence may be used as evidence; final output is revalidated server-side.\n")
                .append("ITEM CANDIDATES (").append(selectedItems.size()).append("; implementation_type=item):\n");

        for (ItemDescriptor item : selectedItems) {
            ImplementationDescriptor implementation = current.itemImplementationsById.get(item.registryId);
            prompt.append(item.registryId)
                    .append("|class=").append(item.javaClass)
                    .append("|modid=").append(implementation.modId())
                    .append("|class_hierarchy=").append(String.join(">", implementation.classHierarchy()))
                    .append("|components=").append(safePromptValue(item.components, 160))
                    .append("|item_tags=").append(safePromptValue(item.tags, 120))
                    .append("|attributes=").append(safePromptValue(item.attributes, 180))
                    .append("|static_evidence=").append(safePromptValue(formatEvidence(implementation.staticEvidence()), 180))
                    .append("|stack_evidence=inspect the actual recipe ItemStack; default probe does not prove charge")
                    .append("|trusted_output_adapters=").append(promptOutputAdapterOptions(item.item()));
            TemplateCompatibilityScorer.Fit itemFit = TemplateCompatibilityScorer.itemFit(
                    outputKind, shape == null ? "" : shape.shapeName(),
                    String.join(">", implementation.classHierarchy()), item.components(),
                    item.tags(), String.join(" · ", item.inspection().features()),
                    promptOutputAdapterOptions(item.item()));
            prompt.append("|template_family_fit_score=").append(itemFit.score())
                    .append("|template_family_fit_reasons=")
                    .append(safePromptValue(itemFit.summary(), 240));
            if (item.blockItem) prompt.append("|kind=block_item");
            prompt.append('\n');
        }

        prompt.append("BLOCK CANDIDATES (").append(selectedBlocks.size())
                .append("; implementation_type=block):\n");
        for (BlockDescriptor block : selectedBlocks) {
            ImplementationDescriptor implementation = current.blockImplementationsById.get(block.registryId);
            prompt.append(block.registryId)
                    .append("|modid=").append(implementation.modId())
                    .append("|class=").append(block.javaClass)
                    .append("|class_hierarchy=").append(String.join(">", implementation.classHierarchy()))
                    .append("|state=").append(safePromptValue(block.properties, 150))
                    .append("|tags=").append(safePromptValue(block.tags, 100))
                    .append("|all_tag_ids=").append(safePromptValue(block.tagIds, 120))
                    .append("|static_evidence=").append(safePromptValue(formatEvidence(implementation.staticEvidence()), 180))
                    .append("|destroy_speed=").append(safePromptValue(block.destroySpeed, 32))
                    .append("|fluid=").append(safePromptValue(block.fluid, 48))
                    .append("|sound_type=").append(safePromptValue(block.soundType, 48))
                    .append("|render_shape=").append(safePromptValue(block.renderShape, 48))
                    .append("|light_emission=").append(block.lightEmission)
                    .append("|can_occlude=").append(block.canOcclude)
                    .append("|block_entity=").append(block.hasBlockEntity)
                    .append("|placeable=").append(block.placeable)
                    .append("|block_item=").append(block.blockItemId);
            TemplateCompatibilityScorer.Fit blockFit = TemplateCompatibilityScorer.blockFit(
                    outputKind, block.placeable(), block.hasBlockEntity(), block.tagIds(), block.javaClass());
            prompt.append("|template_family_fit_score=").append(blockFit.score())
                    .append("|template_family_fit_reasons=")
                    .append(safePromptValue(blockFit.summary(), 200))
                    .append('\n');
        }

        prompt.append("TRUSTED LEGACY OUTPUT ADAPTERS (compiled AICraft code only):\n");
        for (GeneratedItemClassRegistry.Implementation implementation : legacyImplementations) {
            prompt.append(implementation.id())
                    .append("|").append(safePromptValue(implementation.description().replace('\n', ' '), 160))
                    .append('\n');
        }

        prompt.append("\nSELECTION RULES:\n")
                .append("- Select only an exact candidate ID shown above or a listed trusted legacy output adapter.\n")
                .append("- If the selected ITEM candidate lists trusted_output_adapters, choose one exact adapter ID in output_adapter_id; use an empty output_adapter_id when it says none.\n")
                .append("- Never use output_adapter_id for a BLOCK or legacy selection; never invent or infer adapter IDs.\n")
                .append("- The selected Item/Block is a behavior template only; output must be a new AICraft item/block.\n")
                .append("- Prefer the template with the strongest family-fit and real implementation evidence for the requested result. The score is a ranking hint, not proof.\n")
                .append("- Use one compatible source template as the base behavior. Other ingredients may contribute only supported material/state properties; do not merge unrelated executable behaviors from multiple templates.\n")
                .append("- Stage 1 does not write code or invent mechanics. It creates a fresh AICraft output by adapting an existing supported template/output route.\n")
                .append("- All required existing behaviors must be supported by the SAME output implementation; never combine evidence across unrelated candidates.\n")
                .append("- An absent/unknown evidence field is not verified. Do not invent capabilities, IDs, classes, or Java code.\n")
                .append("- Energy values in the actual crafting stack override catalogue defaults.\n")
                .append("- Select implementation_type=item for an Item ID, block for a Block ID, or legacy for a trusted adapter.\n")
                .append("- For a block, select its Block ID and require placeable=true when a placed result is requested.\n");
        return prompt.toString();
    }

    private static String promptOutputAdapterOptions(Item template) {
        List<TrustedItemTemplateOutputAdapter> adapters =
                GeneratedItemClassRegistry.templateOutputAdaptersFor(template);
        if (adapters.isEmpty()) return "none";
        return adapters.stream()
                .map(adapter -> adapter.id() + "("
                        + safePromptValue(adapter.description(), 140) + ")")
                .collect(java.util.stream.Collectors.joining(","));
    }

    private static Set<String> searchTokens(
            String requestedResult, ItemStackArray recipe, RecipeShapeMatcher.Match shape) {
        StringBuilder context = new StringBuilder(256);
        context.append(requestedResult == null ? "" : requestedResult).append(' ');
        if (shape != null) {
            context.append(shape.shapeName()).append(' ').append(shape.material()).append(' ');
            switch (shape.shapeName()) {
                case "Pickaxe" -> context.append("pickaxe mining digger tool ");
                case "Axe" -> context.append("axe mining tool ");
                case "Shovel" -> context.append("shovel spade mining tool ");
                case "Hoe" -> context.append("hoe till farming tool ");
                case "Brush" -> context.append("brush brushitem archaeology brushing feather bristle ");
                case "Staff" -> context.append("staff staffitem stave magical staff focus crystal shaft rod ");
                case "Wand" -> context.append("wand wanditem magical wand focus crystal handle stick rod ");
                case "Helmet" -> context.append("armor helmet head equipment ");
                case "Chestplate" -> context.append("armor chestplate chest equipment ");
                case "Leggings" -> context.append("armor leggings legs equipment ");
                case "Boots" -> context.append("armor boots feet equipment ");
                default -> { }
            }
        }
        if (recipe != null) {
            for (int i = 0; i < Math.min(9, recipe.items.length); i++) {
                ItemStack stack = recipe.items[i];
                if (stack == null || stack.isEmpty()) continue;
                ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
                if (id != null) context.append(id.getPath()).append(' ');
                context.append(stack.getItem().getClass().getSimpleName()).append(' ');
                try {
                    context.append(stack.getTags().map(tag -> tag.location().getPath())
                            .collect(java.util.stream.Collectors.joining(" "))).append(' ');
                } catch (RuntimeException ignored) {
                    // Unknown tags remain absent; they never become positive evidence.
                }
            }
        }
        String normalizedContext = context.toString().toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
        Set<String> tokens = java.util.Arrays.stream(normalizedContext.split("\\s+"))
                .filter(token -> token.length() >= 3)
                .filter(token -> !Set.of("minecraft", "aicraft", "item", "block", "tool", "the", "and").contains(token))
                .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new));

        // Expand common Russian crafting terms to the English class/registry
        // vocabulary used by vanilla and modded implementations.
        Map<String, List<String>> synonyms = Map.ofEntries(
                Map.entry("посох", List.of("staff", "rod", "wand")),
                Map.entry("посоха", List.of("staff", "rod", "wand")),
                Map.entry("посохом", List.of("staff", "rod", "wand")),
                Map.entry("жезл", List.of("wand", "staff", "rod")),
                Map.entry("жезла", List.of("wand", "staff", "rod")),
                Map.entry("палка", List.of("stick", "rod", "staff")),
                Map.entry("стержень", List.of("rod", "shaft")),
                Map.entry("кисточка", List.of("brush")),
                Map.entry("кисть", List.of("brush")),
                Map.entry("кирка", List.of("pickaxe")),
                Map.entry("кирку", List.of("pickaxe")),
                Map.entry("топор", List.of("axe")),
                Map.entry("лопата", List.of("shovel", "spade")),
                Map.entry("мотыга", List.of("hoe")),
                Map.entry("шлем", List.of("helmet")),
                Map.entry("нагрудник", List.of("chestplate")),
                Map.entry("поножи", List.of("leggings")),
                Map.entry("сапоги", List.of("boots")),
                Map.entry("броня", List.of("armor", "armour")),
                Map.entry("батарея", List.of("battery", "energy", "cell")),
                Map.entry("заряд", List.of("charge", "energy")),
                Map.entry("еда", List.of("food", "consumable")),
                Map.entry("книга", List.of("book", "enchanted", "spellbook"))
        );
        for (Map.Entry<String, List<String>> synonym : synonyms.entrySet()) {
            if (normalizedContext.contains(synonym.getKey())) {
                tokens.addAll(synonym.getValue());
            }
        }
        return tokens;
    }

    private static int itemRelevance(
            ItemDescriptor item, Snapshot current, Set<String> tokens, RecipeShapeMatcher.Match shape) {
        return itemRelevance(item, current, tokens, shape, "");
    }

    private static int itemRelevance(
            ItemDescriptor item, Snapshot current, Set<String> tokens,
            RecipeShapeMatcher.Match shape, String requestedOutputKind) {
        ImplementationDescriptor implementation = current.itemImplementationsById.get(item.registryId);
        String corpus = (item.registryId + " " + item.javaClass + " " + item.descriptionKey + " "
                + implementation.classHierarchy() + " " + item.components + " " + item.tags + " "
                + item.attributes + " " + formatEvidence(implementation.staticEvidence()) + " "
                + item.inspection.features()).toLowerCase(Locale.ROOT);
        int score = tokenScore(corpus, tokens);
        // Include only adapters actually registered for this exact template.
        // The scorer treats this as a routing hint, never as mechanic proof.
        TemplateCompatibilityScorer.Fit fit = TemplateCompatibilityScorer.itemFit(
                requestedOutputKind, shape == null ? "" : shape.shapeName(),
                String.join(">", implementation.classHierarchy()), item.components(), item.tags(),
                String.join(" · ", item.inspection().features()),
                promptOutputAdapterOptions(item.item()));
        score += fit.score();
        if (shape != null) {
            String type = shape.shapeName().toLowerCase(Locale.ROOT);
            if (corpus.contains(type)) score += 12;
            if (shape.shapeName().equals("Helmet") || shape.shapeName().equals("Chestplate")
                    || shape.shapeName().equals("Leggings") || shape.shapeName().equals("Boots")) {
                if (corpus.contains("armoritem") || corpus.contains("equipable")) score += 24;
            }
            if (shape.shapeName().equals("Pickaxe") && corpus.contains("pickaxeitem")) score += 24;
            if (shape.shapeName().equals("Axe") && corpus.contains("axeitem")) score += 24;
            if (shape.shapeName().equals("Shovel") && corpus.contains("shovelitem")) score += 24;
            if (shape.shapeName().equals("Hoe") && corpus.contains("hoeitem")) score += 24;
            if (shape.shapeName().equals("Brush") && corpus.contains("brushitem")) score += 32;
            if (shape.shapeName().equals("Staff")
                    && (corpus.contains("staffitem") || corpus.contains("staveitem"))) score += 32;
            if (shape.shapeName().equals("Wand")
                    && (corpus.contains("wanditem") || corpus.contains("roditem"))) score += 32;
        }
        return score;
    }

    private static int blockRelevance(
            BlockDescriptor block, Snapshot current, Set<String> tokens, RecipeShapeMatcher.Match shape) {
        ImplementationDescriptor implementation = current.blockImplementationsById.get(block.registryId);
        String corpus = (block.registryId + " " + block.javaClass + " " + block.descriptionKey + " "
                + implementation.classHierarchy() + " " + block.properties + " " + block.tags + " "
                + block.tagIds + " " + block.fluid + " " + block.soundType + " " + block.renderShape
                + " " + formatEvidence(implementation.staticEvidence())).toLowerCase(Locale.ROOT);
        int score = tokenScore(corpus, tokens);
        if (block.placeable) score += 1;
        if (block.hasBlockEntity && tokens.stream().anyMatch(t ->
                Set.of("storage", "machine", "battery", "energy", "container").contains(t))) score += 8;
        if (shape != null && shape.shapeName().equalsIgnoreCase("Block")) score += 10;
        return score;
    }

    private static int tokenScore(String corpus, Set<String> tokens) {
        int score = 0;
        for (String token : tokens) {
            if (corpus.contains(token)) score += token.length() >= 6 ? 5 : 2;
        }
        return score;
    }

    private static String safePromptValue(String value, int maxLength) {
        if (value == null) return "unknown";
        String compact = value.replace('\n', ' ').replace('\r', ' ').trim();
        return compact.length() <= maxLength
                ? compact : compact.substring(0, Math.max(0, maxLength - 1)) + "…";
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
