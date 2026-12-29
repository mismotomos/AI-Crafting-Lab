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
import java.util.Set;

/**
 * Builds one searchable catalogue from the live ITEM and BLOCK registry
 * snapshots. Source descriptors are retained verbatim beside the reduced
 * search records so UNKNOWN tag reads, BlockState properties and BlockItem
 * links are not lost.
 *
 * <p>Registry IDs are scoped by registry kind: Minecraft legitimately has
 * both minecraft:stone as an Item and minecraft:stone as a Block. Neither is
 * allowed to overwrite the other.</p>
 *
 * <p>No adapter is created here. Discovery is not support. A candidate stays
 * visible, but selection requires a separate trusted adapter that creates a
 * fresh AICraft output and proves the requested mechanics.</p>
 */
public final class LiveRegistryTemplateBridge {
    private LiveRegistryTemplateBridge() {
    }

    public record CatalogData(
            List<Template> templates,
            Map<String, LiveItemRegistrySnapshotScanner.ItemDescriptor> itemEvidence,
            Map<String, LiveBlockRegistrySnapshotScanner.BlockDescriptor> blockEvidence
    ) {
        public CatalogData {
            templates = List.copyOf(templates == null ? List.of() : templates);
            itemEvidence = Map.copyOf(itemEvidence == null ? Map.of() : itemEvidence);
            blockEvidence = Map.copyOf(blockEvidence == null ? Map.of() : blockEvidence);
            if (itemEvidence.values().stream().anyMatch(Objects::isNull)
                    || blockEvidence.values().stream().anyMatch(Objects::isNull)) {
                throw new IllegalArgumentException("Registry evidence cannot contain null descriptors.");
            }
        }

        public ExtensibleTemplateCatalog catalogue(Collection<Adapter> adapters) {
            return new ExtensibleTemplateCatalog(templates, adapters);
        }
    }

    /** Combines complete snapshots from both independent Minecraft registries. */
    public static CatalogData build(
            LiveItemRegistrySnapshotScanner.Snapshot itemSnapshot,
            LiveBlockRegistrySnapshotScanner.Snapshot blockSnapshot
    ) {
        Objects.requireNonNull(itemSnapshot, "itemSnapshot");
        Objects.requireNonNull(blockSnapshot, "blockSnapshot");

        ArrayList<Template> templates = new ArrayList<>();
        LinkedHashMap<String, LiveItemRegistrySnapshotScanner.ItemDescriptor> itemEvidence =
                new LinkedHashMap<>();
        LinkedHashMap<String, LiveBlockRegistrySnapshotScanner.BlockDescriptor> blockEvidence =
                new LinkedHashMap<>();

        // Reuse the BLOCK bridge so its exact BlockItem linkage/evidence
        // semantics remain consistent with existing Stage 1 decisions.
        LiveBlockTemplateBridge.CatalogData blocks =
                LiveBlockTemplateBridge.build(List.of(), blockSnapshot);
        templates.addAll(blocks.templates());
        blockEvidence.putAll(blocks.blockEvidence());

        for (LiveItemRegistrySnapshotScanner.ItemDescriptor item : itemSnapshot.items()) {
            Objects.requireNonNull(item, "item descriptor");
            templates.add(toTemplate(item));
            itemEvidence.put(item.registryId(), item);
        }

        templates.sort(Comparator.comparing(Template::registryId)
                .thenComparing(value -> value.kind().name()));
        return new CatalogData(templates, itemEvidence, blockEvidence);
    }

    private static Template toTemplate(LiveItemRegistrySnapshotScanner.ItemDescriptor item) {
        return new Template(
                item.registryId(),
                RegistryKind.ITEM,
                Set.copyOf(item.publicClassLineage()),
                Set.copyOf(item.tags().tagIds()),
                Set.of(),
                Set.of(),
                Set.of(),
                Set.of(),
                false
        );
    }

    /** Pure value test for dual-registry identity and fail-closed discovery. */
    public static boolean selfTest() {
        var stoneItem = new LiveItemRegistrySnapshotScanner.ItemDescriptor(
                "minecraft:stone",
                "minecraft",
                List.of("net.minecraft.world.item.BlockItem", "net.minecraft.world.item.Item"),
                LiveItemRegistrySnapshotScanner.TagSnapshot.present(List.of("minecraft:stone")),
                true,
                java.util.Optional.of("minecraft:stone")
        );
        var unknownItem = new LiveItemRegistrySnapshotScanner.ItemDescriptor(
                "example:unknown_widget",
                "example",
                List.of("example.UnknownWidgetItem"),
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

        CatalogData data = build(
                new LiveItemRegistrySnapshotScanner.Snapshot(List.of(stoneItem, unknownItem)),
                new LiveBlockRegistrySnapshotScanner.Snapshot(List.of(stoneBlock)));
        if (data.templates().size() != 3
                || data.itemEvidence().size() != 2
                || data.blockEvidence().size() != 1) return false;

        ExtensibleTemplateCatalog catalogue = data.catalogue(List.of());
        if (catalogue.itemCount() != 2 || catalogue.blockCount() != 1) return false;

        // Same textual ID in ITEM and BLOCK registries must remain as two
        // independent candidates, not a duplicate-ID exception or overwrite.
        var sameName = catalogue.search("minecraft:stone", null, 0, 10);
        if (sameName.total() != 2
                || sameName.entries().stream().filter(v -> v.kind() == RegistryKind.ITEM).count() != 1
                || sameName.entries().stream().filter(v -> v.kind() == RegistryKind.BLOCK).count() != 1) {
            return false;
        }

        Template itemTemplate = sameName.entries().stream()
                .filter(value -> value.kind() == RegistryKind.ITEM)
                .findFirst().orElse(null);
        if (itemTemplate == null || itemTemplate.placeable()
                || !itemTemplate.verifiedCapabilities().isEmpty()) return false;

        var unknown = data.itemEvidence().get("example:unknown_widget");
        if (unknown == null
                || unknown.tags().status() != LiveItemRegistrySnapshotScanner.TagReadStatus.UNKNOWN
                || !"Item holder lookup unavailable.".equals(unknown.tags().error())) return false;

        var block = data.blockEvidence().get("minecraft:stone");
        if (block == null || !block.hasValidItemForm()) return false;

        ExtensibleTemplateCatalog.Request request = new ExtensibleTemplateCatalog.Request(
                "aicraft:item/custom", RegistryKind.ITEM,
                Set.of("example:unverified_mechanic"), Set.of(), Set.of(), false);
        ExtensibleTemplateCatalog.Decision decision = catalogue.choose(request);
        return decision.selected().isEmpty()
                && decision.evaluations().stream().anyMatch(value ->
                value.template().registryId().equals("minecraft:stone")
                        && value.status() == ExtensibleTemplateCatalog.Status.MISSING);
    }
}
