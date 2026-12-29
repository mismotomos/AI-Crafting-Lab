package com.mismotomos.aicraft.composition;

import com.mismotomos.aicraft.composition.ExtensibleTemplateCatalog.Adapter;
import com.mismotomos.aicraft.composition.ExtensibleTemplateCatalog.RegistryKind;
import com.mismotomos.aicraft.composition.ExtensibleTemplateCatalog.Template;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Builds a searchable catalogue from the live ITEM and BLOCK registry
 * snapshots while keeping raw ITEM inventory details out of the player-facing
 * candidate index by default.
 *
 * <p>Every registered Item is counted and checked by the ITEM scanner, but
 * only explicitly reviewed non-combat Item templates supplied by a trusted
 * caller are exposed as catalogue candidates. Blocks remain described by the
 * existing BLOCK scanner. Registry IDs are scoped by registry kind, because
 * the same ResourceLocation can validly identify an Item and a Block.</p>
 *
 * <p>Discovery never invents an output adapter. A candidate is selectable only
 * when a separately reviewed adapter creates a fresh AICraft output and
 * proves every requested mechanic on that same output.</p>
 */
public final class LiveRegistryTemplateBridge {
    private LiveRegistryTemplateBridge() {
    }

    public record CatalogData(
            List<Template> templates,
            int discoveredItemCount,
            int unknownItemTagCount,
            int exactBlockItemLinks,
            Map<String, LiveBlockRegistrySnapshotScanner.BlockDescriptor> blockEvidence
    ) {
        public CatalogData {
            templates = List.copyOf(templates == null ? List.of() : templates);
            blockEvidence = Map.copyOf(blockEvidence == null ? Map.of() : blockEvidence);
            if (discoveredItemCount < 0 || unknownItemTagCount < 0
                    || unknownItemTagCount > discoveredItemCount
                    || exactBlockItemLinks < 0 || exactBlockItemLinks > discoveredItemCount) {
                throw new IllegalArgumentException("Invalid live registry summary counts.");
            }
            if (blockEvidence.values().stream().anyMatch(Objects::isNull)) {
                throw new IllegalArgumentException("Block evidence cannot contain null descriptors.");
            }
        }

        public ExtensibleTemplateCatalog catalogue(Collection<Adapter> adapters) {
            return new ExtensibleTemplateCatalog(templates, adapters);
        }
    }

    /**
     * Default discovery route. It scans every ITEM but publishes no Item
     * candidate until a trusted safe-family adapter explicitly approves one.
     */
    public static CatalogData build(
            LiveItemRegistrySnapshotScanner.Snapshot itemSnapshot,
            LiveBlockRegistrySnapshotScanner.Snapshot blockSnapshot
    ) {
        return build(List.of(), itemSnapshot, blockSnapshot);
    }

    /**
     * Combines both registries and adds only caller-reviewed ITEM templates.
     * Each approved template must resolve to an exact registered ITEM ID in
     * the completed scan. Unreviewed item descriptors are summarized, not
     * exposed through the searchable candidate catalogue.
     */
    public static CatalogData build(
            Collection<Template> reviewedSafeItemTemplates,
            LiveItemRegistrySnapshotScanner.Snapshot itemSnapshot,
            LiveBlockRegistrySnapshotScanner.Snapshot blockSnapshot
    ) {
        Objects.requireNonNull(itemSnapshot, "itemSnapshot");
        Objects.requireNonNull(blockSnapshot, "blockSnapshot");

        ArrayList<Template> templates = new ArrayList<>();
        LiveBlockTemplateBridge.CatalogData blocks =
                LiveBlockTemplateBridge.build(List.of(), blockSnapshot);
        templates.addAll(blocks.templates());

        Map<String, LiveItemRegistrySnapshotScanner.ItemDescriptor> registeredItems =
                itemSnapshot.items().stream().collect(
                        java.util.stream.Collectors.toUnmodifiableMap(
                                LiveItemRegistrySnapshotScanner.ItemDescriptor::registryId,
                                value -> value));

        if (reviewedSafeItemTemplates != null) {
            for (Template itemTemplate : reviewedSafeItemTemplates) {
                Objects.requireNonNull(itemTemplate, "reviewed item template");
                if (itemTemplate.kind() != RegistryKind.ITEM) {
                    throw new IllegalArgumentException(
                            "Reviewed item templates must use the ITEM registry kind.");
                }
                if (!registeredItems.containsKey(itemTemplate.registryId())) {
                    throw new IllegalArgumentException(
                            "Reviewed item template is not present in the scanned ITEM registry: "
                                    + itemTemplate.registryId());
                }
                templates.add(itemTemplate);
            }
        }

        templates.sort(Comparator.comparing(Template::registryId)
                .thenComparing(value -> value.kind().name()));

        int unknownTags = (int) itemSnapshot.items().stream()
                .filter(value -> value.tags().status()
                        == LiveItemRegistrySnapshotScanner.TagReadStatus.UNKNOWN)
                .count();
        int exactBlockLinks = (int) itemSnapshot.items().stream()
                .filter(LiveItemRegistrySnapshotScanner.ItemDescriptor::hasValidBlockLink)
                .count();

        return new CatalogData(
                templates,
                itemSnapshot.size(),
                unknownTags,
                exactBlockLinks,
                blocks.blockEvidence()
        );
    }

    /** Pure value test for safe candidate exposure and dual-registry identity. */
    public static boolean selfTest() {
        var stoneItem = new LiveItemRegistrySnapshotScanner.ItemDescriptor(
                "minecraft:stone",
                "minecraft",
                List.of("net.minecraft.world.item.BlockItem", "net.minecraft.world.item.Item"),
                LiveItemRegistrySnapshotScanner.TagSnapshot.present(List.of("minecraft:stone")),
                true,
                java.util.Optional.of("minecraft:stone")
        );
        var unreviewedItem = new LiveItemRegistrySnapshotScanner.ItemDescriptor(
                "example:unreviewed_item",
                "example",
                List.of("example.UnreviewedItem"),
                LiveItemRegistrySnapshotScanner.TagSnapshot.unknown("Item holder lookup unavailable."),
                false,
                java.util.Optional.empty()
        );
        var stoneBlock = new LiveBlockRegistrySnapshotScanner.BlockDescriptor(
                "minecraft:stone",
                "minecraft",
                List.of("net.minecraft.world.level.block.Block"),
                LiveBlockRegistrySnapshotScanner.TagSnapshot.present(
                        List.of("minecraft:mineable/pickaxe")),
                List.of(),
                java.util.Optional.of("minecraft:stone")
        );

        Template reviewedStoneItem = new Template(
                "minecraft:stone",
                RegistryKind.ITEM,
                java.util.Set.of("net.minecraft.world.item.BlockItem"),
                java.util.Set.of("minecraft:stone"),
                java.util.Set.of(),
                java.util.Set.of(),
                java.util.Set.of(),
                java.util.Set.of("building_material"),
                false
        );

        CatalogData data = build(
                List.of(reviewedStoneItem),
                new LiveItemRegistrySnapshotScanner.Snapshot(List.of(stoneItem, unreviewedItem)),
                new LiveBlockRegistrySnapshotScanner.Snapshot(List.of(stoneBlock)));
        if (data.templates().size() != 2
                || data.discoveredItemCount() != 2
                || data.unknownItemTagCount() != 1
                || data.exactBlockItemLinks() != 1
                || data.blockEvidence().size() != 1) return false;

        ExtensibleTemplateCatalog catalogue = data.catalogue(List.of());
        if (catalogue.itemCount() != 1 || catalogue.blockCount() != 1) return false;

        // The same namespaced ID remains valid in two distinct registries.
        var sameName = catalogue.search("minecraft:stone", null, 0, 10);
        if (sameName.total() != 2
                || sameName.entries().stream().filter(v -> v.kind() == RegistryKind.ITEM).count() != 1
                || sameName.entries().stream().filter(v -> v.kind() == RegistryKind.BLOCK).count() != 1) {
            return false;
        }

        // Unreviewed item IDs are deliberately absent from the searchable
        // candidate index even though the full registry scan counted them.
        if (catalogue.search("unreviewed_item", RegistryKind.ITEM, 0, 10).total() != 0) {
            return false;
        }

        ExtensibleTemplateCatalog.Request request = new ExtensibleTemplateCatalog.Request(
                "aicraft:item/custom", RegistryKind.ITEM,
                java.util.Set.of("example:unverified_mechanic"),
                java.util.Set.of(), java.util.Set.of(), false);
        ExtensibleTemplateCatalog.Decision decision = catalogue.choose(request);
        return decision.selected().isEmpty()
                && decision.evaluations().stream().anyMatch(value ->
                value.template().registryId().equals("minecraft:stone")
                        && value.status() == ExtensibleTemplateCatalog.Status.MISSING);
    }
}
