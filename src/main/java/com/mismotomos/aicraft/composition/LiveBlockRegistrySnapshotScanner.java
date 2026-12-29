package com.mismotomos.aicraft.composition;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

/**
 * Read-only snapshot scanner for the registered BLOCK registry.
 *
 * <p>Call {@link #scanAfterRegistration()} only after Minecraft and mod block
 * registration has fully completed. Querying a registry while registration is
 * ongoing is unsafe.</p>
 *
 * <p>This class deliberately does not enumerate the ITEM registry. It performs
 * one exact ITEM-key lookup only when a block's own {@link Block#asItem()}
 * value is a non-AIR {@link BlockItem} that points back to the same block.
 * That lookup is linkage metadata, not item discovery.</p>
 *
 * <p>All returned values are immutable descriptions. No Registry, Holder,
 * Block, Item, BlockState, Property, or other live game object escapes this
 * scanner. The result does not imply mechanic support, output creation,
 * SELECTABLE status, or GREEN verification.</p>
 */
public final class LiveBlockRegistrySnapshotScanner {
    private static final Pattern RESOURCE_ID =
            Pattern.compile("[a-z0-9_.-]+:[a-z0-9/._-]+");

    private LiveBlockRegistrySnapshotScanner() {
    }

    public enum TagReadStatus {
        PRESENT,
        EMPTY,
        UNKNOWN
    }

    /**
     * Immutable tag evidence.
     *
     * <p>EMPTY means tag lookup completed successfully and returned no tags.
     * UNKNOWN means lookup could not be completed; it must never be treated as
     * an empty, verified tag set.</p>
     */
    public record TagSnapshot(TagReadStatus status, List<String> tagIds, String error) {
        public TagSnapshot {
            Objects.requireNonNull(status, "status");
            tagIds = canonicalSortedIds(tagIds);
            error = error == null ? "" : error.trim();

            switch (status) {
                case PRESENT -> {
                    if (tagIds.isEmpty() || !error.isEmpty()) {
                        throw new IllegalArgumentException(
                                "PRESENT tags require at least one tag ID and no error.");
                    }
                }
                case EMPTY -> {
                    if (!tagIds.isEmpty() || !error.isEmpty()) {
                        throw new IllegalArgumentException(
                                "EMPTY tags require an empty list and no error.");
                    }
                }
                case UNKNOWN -> {
                    if (!tagIds.isEmpty() || error.isBlank()) {
                        throw new IllegalArgumentException(
                                "UNKNOWN tags require no asserted IDs and a reason.");
                    }
                    error = bounded(error, 240);
                }
            }
        }

        public static TagSnapshot present(Collection<String> ids) {
            return new TagSnapshot(TagReadStatus.PRESENT, List.copyOf(ids), "");
        }

        public static TagSnapshot empty() {
            return new TagSnapshot(TagReadStatus.EMPTY, List.of(), "");
        }

        public static TagSnapshot unknown(String reason) {
            return new TagSnapshot(TagReadStatus.UNKNOWN, List.of(),
                    reason == null || reason.isBlank() ? "Tag lookup failed." : reason);
        }
    }

    /** Name and default value of one registered BlockState property. */
    public record StatePropertySnapshot(String name, String defaultValue) {
        public StatePropertySnapshot {
            name = requireText(name, "state property name");
            defaultValue = requireText(defaultValue, "state property default value");
        }
    }

    /**
     * Descriptive metadata for one BLOCK registry entry.
     *
     * <p>{@code linkedBlockItemId} is present only for a non-AIR BlockItem
     * whose {@code getBlock()} is the exact source Block. An absent value does
     * not remove the block from the snapshot; it only means no valid item form
     * was established.</p>
     */
    public record BlockDescriptor(
            String registryId,
            String namespace,
            List<String> publicClassLineage,
            TagSnapshot tags,
            List<StatePropertySnapshot> stateProperties,
            Optional<String> linkedBlockItemId
    ) {
        public BlockDescriptor {
            registryId = requireResourceId(registryId, "block registry ID");
            String expectedNamespace = registryId.substring(0, registryId.indexOf(':'));
            namespace = requireText(namespace, "namespace");
            if (!namespace.equals(expectedNamespace)) {
                throw new IllegalArgumentException(
                        "Namespace does not match the block registry ID.");
            }

            publicClassLineage = sortedClassNames(publicClassLineage);
            Objects.requireNonNull(tags, "tags");
            stateProperties = sortedProperties(stateProperties);
            linkedBlockItemId = linkedBlockItemId == null
                    ? Optional.empty()
                    : linkedBlockItemId;
            linkedBlockItemId.ifPresent(id -> {
                requireResourceId(id, "linked BlockItem registry ID");
                if ("minecraft:air".equals(id)) {
                    throw new IllegalArgumentException(
                            "The AIR item cannot be a linked BlockItem.");
                }
            });
        }

        public boolean hasValidItemForm() {
            return linkedBlockItemId.isPresent();
        }
    }

    /** Full immutable result for one completed BLOCK-registry scan. */
    public record Snapshot(List<BlockDescriptor> blocks) {
        public Snapshot {
            ArrayList<BlockDescriptor> sorted =
                    new ArrayList<>(blocks == null ? List.of() : blocks);
            sorted.sort(Comparator.comparing(BlockDescriptor::registryId));

            String previousId = null;
            for (BlockDescriptor descriptor : sorted) {
                Objects.requireNonNull(descriptor, "block descriptor");
                if (descriptor.registryId().equals(previousId)) {
                    throw new IllegalArgumentException(
                            "Duplicate BLOCK registry ID: " + descriptor.registryId());
                }
                previousId = descriptor.registryId();
            }
            blocks = List.copyOf(sorted);
        }

        public int size() {
            return blocks.size();
        }
    }

    /**
     * Enumerates the live BLOCK registry after all registration has completed.
     * The registry's own entry keys provide stable namespaced block IDs.
     */
    public static Snapshot scanAfterRegistration() {
        ArrayList<BlockDescriptor> descriptors =
                new ArrayList<>(BuiltInRegistries.BLOCK.size());

        for (Map.Entry<ResourceKey<Block>, Block> entry
                : BuiltInRegistries.BLOCK.entrySet()) {
            ResourceKey<Block> key = Objects.requireNonNull(entry.getKey(), "block registry key");
            Block block = Objects.requireNonNull(entry.getValue(), "registered block");
            ResourceLocation id = key.location();
            descriptors.add(describeRegisteredBlock(key, id, block));
        }

        return new Snapshot(descriptors);
    }

    private static BlockDescriptor describeRegisteredBlock(
            ResourceKey<Block> key, ResourceLocation id, Block block) {
        String registryId = id.toString();
        return new BlockDescriptor(
                registryId,
                id.getNamespace(),
                readPublicClassLineage(block.getClass()),
                readTags(key),
                readStateProperties(block),
                findExactBlockItem(block)
        );
    }

    private static TagSnapshot readTags(ResourceKey<Block> key) {
        try {
            Optional<Holder.Reference<Block>> holder =
                    BuiltInRegistries.BLOCK.getHolder(key);
            if (holder.isEmpty()) {
                return TagSnapshot.unknown(
                        "The BLOCK registry entry has no resolvable holder.");
            }

            List<String> ids = holder.get().tags()
                    .map(TagKey::location)
                    .map(ResourceLocation::toString)
                    .sorted()
                    .toList();

            return ids.isEmpty() ? TagSnapshot.empty() : TagSnapshot.present(ids);
        } catch (RuntimeException | LinkageError error) {
            return TagSnapshot.unknown(errorDescription(error));
        }
    }

    private static List<StatePropertySnapshot> readStateProperties(Block block) {
        BlockState defaultState = block.defaultBlockState();
        ArrayList<StatePropertySnapshot> properties = new ArrayList<>();

        for (Property<?> property : block.getStateDefinition().getProperties()) {
            properties.add(readStateProperty(property, defaultState));
        }

        return sortedProperties(properties);
    }

    private static <T extends Comparable<T>> StatePropertySnapshot readStateProperty(
            Property<T> property, BlockState defaultState) {
        T defaultValue = defaultState.getValue(property);
        return new StatePropertySnapshot(
                property.getName(),
                property.getName(defaultValue)
        );
    }

    /**
     * Resolves the block's own item form without enumerating or indexing any
     * ITEM entries. Only an exact BlockItem -> same Block relationship counts.
     */
    private static Optional<String> findExactBlockItem(Block block) {
        Item itemForm = block.asItem();
        if (itemForm == Items.AIR || !(itemForm instanceof BlockItem blockItem)) {
            return Optional.empty();
        }
        if (blockItem.getBlock() != block) {
            return Optional.empty();
        }

        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(itemForm);
        if (itemId == null || itemId.equals(BuiltInRegistries.ITEM.getKey(Items.AIR))) {
            return Optional.empty();
        }
        return Optional.of(itemId.toString());
    }

    private static List<String> readPublicClassLineage(Class<?> implementationClass) {
        TreeSet<String> names = new TreeSet<>();
        Set<Class<?>> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        collectPublicLineage(implementationClass, visited, names);
        return List.copyOf(names);
    }

    private static void collectPublicLineage(
            Class<?> type, Set<Class<?>> visited, Set<String> names) {
        if (type == null || !visited.add(type)) {
            return;
        }

        if (Modifier.isPublic(type.getModifiers())) {
            names.add(type.getName());
        }
        for (Class<?> implementedInterface : type.getInterfaces()) {
            collectPublicLineage(implementedInterface, visited, names);
        }
        collectPublicLineage(type.getSuperclass(), visited, names);
    }

    private static List<String> canonicalSortedIds(Collection<String> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        TreeSet<String> result = new TreeSet<>();
        for (String id : ids) {
            result.add(requireResourceId(id, "tag registry ID"));
        }
        return List.copyOf(result);
    }

    private static List<String> sortedClassNames(Collection<String> names) {
        if (names == null || names.isEmpty()) {
            return List.of();
        }
        TreeSet<String> result = new TreeSet<>();
        for (String name : names) {
            result.add(requireText(name, "class/interface name"));
        }
        return List.copyOf(result);
    }

    private static List<StatePropertySnapshot> sortedProperties(
            Collection<StatePropertySnapshot> properties) {
        if (properties == null || properties.isEmpty()) {
            return List.of();
        }
        ArrayList<StatePropertySnapshot> result = new ArrayList<>(properties);
        result.forEach(value -> Objects.requireNonNull(value, "state property"));
        result.sort(Comparator.comparing(StatePropertySnapshot::name));

        String previousName = null;
        for (StatePropertySnapshot property : result) {
            if (property.name().equals(previousName)) {
                throw new IllegalArgumentException(
                        "Duplicate state property: " + property.name());
            }
            previousName = property.name();
        }
        return List.copyOf(result);
    }

    private static String requireResourceId(String value, String label) {
        String id = requireText(value, label);
        if (!RESOURCE_ID.matcher(id).matches()) {
            throw new IllegalArgumentException(label + " must be a canonical namespaced ID.");
        }
        return id;
    }

    private static String requireText(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " cannot be blank.");
        }
        String trimmed = value.trim();
        if (!trimmed.equals(value)) {
            throw new IllegalArgumentException(label + " cannot contain surrounding whitespace.");
        }
        return value;
    }

    private static String errorDescription(Throwable error) {
        String message = error.getMessage();
        String description = error.getClass().getSimpleName()
                + (message == null || message.isBlank() ? "" : ": " + message.trim());
        return bounded(description.replace('\n', ' ').replace('\r', ' '), 240);
    }

    private static String bounded(String value, int maxLength) {
        if (value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }

    /**
     * Pure descriptor-contract checks. These do not launch Minecraft, scan a
     * live registry, create Blocks/Items, or verify in-world placement.
     */
    public static boolean selfTest() {
        TagSnapshot present = TagSnapshot.present(List.of("minecraft:mineable/pickaxe"));
        TagSnapshot empty = TagSnapshot.empty();
        TagSnapshot unknown = TagSnapshot.unknown("Tag holder lookup unavailable.");

        if (present.status() != TagReadStatus.PRESENT
                || empty.status() != TagReadStatus.EMPTY
                || unknown.status() != TagReadStatus.UNKNOWN) {
            return false;
        }

        BlockDescriptor later = new BlockDescriptor(
                "example:z_block",
                "example",
                List.of("net.minecraft.world.level.block.Block"),
                empty,
                List.of(new StatePropertySnapshot("waterlogged", "false")),
                Optional.of("example:z_block")
        );
        BlockDescriptor earlier = new BlockDescriptor(
                "example:a_block",
                "example",
                List.of("net.minecraft.world.level.block.Block"),
                present,
                List.of(),
                Optional.empty()
        );
        Snapshot snapshot = new Snapshot(List.of(later, earlier));

        if (snapshot.size() != 2
                || !"example:a_block".equals(snapshot.blocks().get(0).registryId())
                || snapshot.blocks().get(0).hasValidItemForm()
                || !snapshot.blocks().get(1).hasValidItemForm()) {
            return false;
        }

        try {
            snapshot.blocks().clear();
            return false;
        } catch (UnsupportedOperationException expected) {
            // Expected: snapshot collections cannot be mutated by callers.
        }

        try {
            new Snapshot(List.of(earlier, earlier));
            return false;
        } catch (IllegalArgumentException expected) {
            // Expected: IDs are unique within the BLOCK registry snapshot.
        }

        try {
            new BlockDescriptor(
                    "example:wrong_namespace",
                    "different",
                    List.of("net.minecraft.world.level.block.Block"),
                    unknown,
                    List.of(),
                    Optional.empty()
            );
            return false;
        } catch (IllegalArgumentException expected) {
            // Expected: namespace must agree with the canonical registry ID.
        }

        try {
            new TagSnapshot(TagReadStatus.PRESENT, List.of(), "");
            return false;
        } catch (IllegalArgumentException expected) {
            // Expected: successful empty tag lookup is EMPTY, not PRESENT.
        }

        return true;
    }
}
