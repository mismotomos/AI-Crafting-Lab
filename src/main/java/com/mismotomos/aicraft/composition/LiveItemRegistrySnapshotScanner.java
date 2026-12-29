package com.mismotomos.aicraft.composition;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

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
 * Immutable descriptive snapshot of every registered ITEM entry after mod
 * registration has completed.
 *
 * <p>This scanner discovers classes, tags and exact BlockItem-to-Block
 * relationships. It deliberately does not infer a live ItemStack's charge,
 * durability, enchantments, inventory contents or other per-stack state.
 * Those values must be read from the actual nine crafting input stacks by a
 * separate snapshot adapter. A scan failure is represented as UNKNOWN rather
 * than an empty or verified value.</p>
 */
public final class LiveItemRegistrySnapshotScanner {
    private static final Pattern RESOURCE_ID =
            Pattern.compile("[a-z0-9_.-]+:[a-z0-9/._-]+");

    private LiveItemRegistrySnapshotScanner() {
    }

    public enum TagReadStatus {
        PRESENT,
        EMPTY,
        UNKNOWN
    }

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

    /**
     * Descriptive metadata for one registered ITEM.
     *
     * <p>{@code linkedBlockId} is present only for a BlockItem whose item
     * registry object and block's inverse {@code asItem()} relationship are
     * both exact. A normal item or an unresolvable BlockItem remains in the
     * snapshot with an empty link.</p>
     */
    public record ItemDescriptor(
            String registryId,
            String namespace,
            List<String> publicClassLineage,
            TagSnapshot tags,
            boolean blockItem,
            Optional<String> linkedBlockId
    ) {
        public ItemDescriptor {
            registryId = requireResourceId(registryId, "item registry ID");
            String expectedNamespace = registryId.substring(0, registryId.indexOf(':'));
            namespace = requireText(namespace, "namespace");
            if (!namespace.equals(expectedNamespace)) {
                throw new IllegalArgumentException(
                        "Namespace does not match the item registry ID.");
            }

            publicClassLineage = sortedClassNames(publicClassLineage);
            Objects.requireNonNull(tags, "tags");
            linkedBlockId = linkedBlockId == null ? Optional.empty() : linkedBlockId;
            linkedBlockId.ifPresent(id -> requireResourceId(id, "linked block registry ID"));
            if (linkedBlockId.isPresent() && !blockItem) {
                throw new IllegalArgumentException("Only a BlockItem may have a linked block ID.");
            }
        }

        public boolean hasValidBlockLink() {
            return linkedBlockId.isPresent();
        }
    }

    /** Complete, deterministically ordered ITEM registry snapshot. */
    public record Snapshot(List<ItemDescriptor> items) {
        public Snapshot {
            ArrayList<ItemDescriptor> sorted =
                    new ArrayList<>(items == null ? List.of() : items);
            sorted.sort(Comparator.comparing(ItemDescriptor::registryId));
            String previousId = null;
            for (ItemDescriptor descriptor : sorted) {
                Objects.requireNonNull(descriptor, "item descriptor");
                if (descriptor.registryId().equals(previousId)) {
                    throw new IllegalArgumentException(
                            "Duplicate ITEM registry ID: " + descriptor.registryId());
                }
                previousId = descriptor.registryId();
            }
            items = List.copyOf(sorted);
        }

        public int size() {
            return items.size();
        }
    }

    /**
     * Enumerates the live ITEM registry after all mod registration has
     * completed. It intentionally includes AIR and every other registered
     * item; later selection is an independent adapter/evidence decision.
     */
    public static Snapshot scanAfterRegistration() {
        ArrayList<ItemDescriptor> descriptors =
                new ArrayList<>(BuiltInRegistries.ITEM.size());

        for (Map.Entry<ResourceKey<Item>, Item> entry
                : BuiltInRegistries.ITEM.entrySet()) {
            ResourceKey<Item> key = Objects.requireNonNull(entry.getKey(), "item registry key");
            Item item = Objects.requireNonNull(entry.getValue(), "registered item");
            ResourceLocation id = key.location();
            descriptors.add(describeRegisteredItem(key, id, item));
        }

        return new Snapshot(descriptors);
    }

    private static ItemDescriptor describeRegisteredItem(
            ResourceKey<Item> key, ResourceLocation id, Item item) {
        boolean isBlockItem = item instanceof BlockItem;
        return new ItemDescriptor(
                id.toString(),
                id.getNamespace(),
                readPublicClassLineage(item.getClass()),
                readTags(key),
                isBlockItem,
                findExactBlock(item)
        );
    }

    private static TagSnapshot readTags(ResourceKey<Item> key) {
        try {
            Optional<Holder.Reference<Item>> holder = BuiltInRegistries.ITEM.getHolder(key);
            if (holder.isEmpty()) {
                return TagSnapshot.unknown("The ITEM registry entry has no resolvable holder.");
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

    private static Optional<String> findExactBlock(Item item) {
        if (!(item instanceof BlockItem blockItem)) {
            return Optional.empty();
        }
        try {
            Block block = blockItem.getBlock();
            if (block == null || block.asItem() != item) {
                return Optional.empty();
            }
            ResourceLocation blockId = BuiltInRegistries.BLOCK.getKey(block);
            if (blockId == null) {
                return Optional.empty();
            }
            return Optional.of(blockId.toString());
        } catch (RuntimeException | LinkageError ignored) {
            return Optional.empty();
        }
    }

    private static List<String> readPublicClassLineage(Class<?> implementationClass) {
        TreeSet<String> names = new TreeSet<>();
        Set<Class<?>> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        collectPublicLineage(implementationClass, visited, names);
        return List.copyOf(names);
    }

    private static void collectPublicLineage(
            Class<?> type, Set<Class<?>> visited, Set<String> names) {
        if (type == null || !visited.add(type)) return;
        if (Modifier.isPublic(type.getModifiers())) names.add(type.getName());
        for (Class<?> implementedInterface : type.getInterfaces()) {
            collectPublicLineage(implementedInterface, visited, names);
        }
        collectPublicLineage(type.getSuperclass(), visited, names);
    }

    private static List<String> canonicalSortedIds(Collection<String> ids) {
        if (ids == null || ids.isEmpty()) return List.of();
        TreeSet<String> result = new TreeSet<>();
        for (String id : ids) result.add(requireResourceId(id, "tag registry ID"));
        return List.copyOf(result);
    }

    private static List<String> sortedClassNames(Collection<String> names) {
        if (names == null || names.isEmpty()) return List.of();
        TreeSet<String> result = new TreeSet<>();
        for (String name : names) result.add(requireText(name, "class/interface name"));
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
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    /** Pure value checks; no live Item/Block registry is required. */
    public static boolean selfTest() {
        TagSnapshot present = TagSnapshot.present(List.of("minecraft:tools", "minecraft:tools"));
        TagSnapshot empty = TagSnapshot.empty();
        TagSnapshot unknown = TagSnapshot.unknown("ITEM holder lookup unavailable.");
        if (present.status() != TagReadStatus.PRESENT
                || present.tagIds().size() != 1
                || empty.status() != TagReadStatus.EMPTY
                || unknown.status() != TagReadStatus.UNKNOWN) return false;

        ItemDescriptor normal = new ItemDescriptor(
                "example:z_item", "example", List.of("net.minecraft.world.item.Item"),
                empty, false, Optional.empty());
        ItemDescriptor blockItem = new ItemDescriptor(
                "minecraft:stone", "minecraft",
                List.of("net.minecraft.world.item.BlockItem", "net.minecraft.world.item.Item"),
                present, true, Optional.of("minecraft:stone"));
        ItemDescriptor unknownItem = new ItemDescriptor(
                "example:a_item", "example", List.of("example.SpecialItem"),
                unknown, false, Optional.empty());

        Snapshot snapshot = new Snapshot(List.of(normal, blockItem, unknownItem));
        if (snapshot.size() != 3
                || !"example:a_item".equals(snapshot.items().get(0).registryId())
                || !"example:z_item".equals(snapshot.items().get(1).registryId())
                || !"minecraft:stone".equals(snapshot.items().get(2).registryId())
                || snapshot.items().get(1).hasValidBlockLink()
                || !snapshot.items().get(2).hasValidBlockLink()) return false;
        if (snapshot.items().get(0).tags().status() != TagReadStatus.UNKNOWN
                || snapshot.items().get(1).tags().status() != TagReadStatus.EMPTY
                || snapshot.items().get(2).tags().status() != TagReadStatus.PRESENT) return false;

        try {
            snapshot.items().clear();
            return false;
        } catch (UnsupportedOperationException expected) {
            // Expected: snapshot list is immutable.
        }
        try {
            new Snapshot(List.of(normal, normal));
            return false;
        } catch (IllegalArgumentException expected) {
            // Expected: item IDs are unique within the ITEM registry.
        }
        try {
            new ItemDescriptor(
                    "example:not_block_item", "example",
                    List.of("net.minecraft.world.item.Item"),
                    empty, false, Optional.of("example:block"));
            return false;
        } catch (IllegalArgumentException expected) {
            // Expected: exact BlockItem linkage cannot be asserted by a normal Item.
        }
        try {
            new ItemDescriptor(
                    "example:wrong_namespace", "different",
                    List.of("net.minecraft.world.item.Item"), empty, false, Optional.empty());
            return false;
        } catch (IllegalArgumentException expected) {
            // Expected: namespace must match the canonical registry ID.
        }
        return true;
    }
}
