package com.mismotomos.aicraft.composition;

import com.mismotomos.aicraft.composition.ExtensibleTemplateCatalog.Adapter;
import com.mismotomos.aicraft.composition.ExtensibleTemplateCatalog.RegistryKind;
import com.mismotomos.aicraft.composition.ExtensibleTemplateCatalog.Template;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Joins immutable live BLOCK registry evidence to the searchable Stage 1
 * template catalogue.
 *
 * <p>Discovery never invents an output adapter. Blocks with no valid
 * BlockItem link remain discoverable but are not advertised as placeable.
 * Source-side placement evidence is kept separate from adapter-side proof:
 * selecting a template still requires a trusted adapter that creates a fresh
 * AICraft output and proves the requested output capabilities.</p>
 */
public final class LiveBlockTemplateBridge {
    private static final String SOURCE_BLOCK_ITEM_FORM = "aicraft:evidence/source_block_item_form";

    private LiveBlockTemplateBridge() {
    }

    /**
     * A catalogue build input retains the full source descriptors alongside
     * the reduced fields used for candidate search/ranking. This preserves
     * UNKNOWN tag lookup and BlockState details without presenting them as
     * verified mechanics.
     */
    public record CatalogData(
            List<Template> templates,
            Map<String, LiveBlockRegistrySnapshotScanner.BlockDescriptor> blockEvidence
    ) {
        public CatalogData {
            templates = List.copyOf(templates == null ? List.of() : templates);
            blockEvidence = Map.copyOf(blockEvidence == null ? Map.of() : blockEvidence);
            if (blockEvidence.values().stream().anyMatch(Objects::isNull)) {
                throw new IllegalArgumentException("Block evidence cannot contain null descriptors.");
            }
        }

        public ExtensibleTemplateCatalog catalogue(Collection<Adapter> adapters) {
            return new ExtensibleTemplateCatalog(templates, adapters);
        }
    }

    /**
     * Builds one complete in-memory catalogue snapshot from existing item
     * descriptors plus every block in the supplied live registry snapshot.
     * Item templates are preserved, not reclassified or silently removed.
     */
    public static CatalogData build(
            Collection<Template> itemTemplates,
            LiveBlockRegistrySnapshotScanner.Snapshot blockSnapshot
    ) {
        Objects.requireNonNull(blockSnapshot, "blockSnapshot");

        ArrayList<Template> templates = new ArrayList<>();
        if (itemTemplates != null) {
            for (Template item : itemTemplates) {
                Objects.requireNonNull(item, "item template");
                if (item.kind() != RegistryKind.ITEM) {
                    throw new IllegalArgumentException(
                            "The item input collection may contain ITEM templates only.");
                }
                templates.add(item);
            }
        }

        LinkedHashMap<String, LiveBlockRegistrySnapshotScanner.BlockDescriptor> evidence =
                new LinkedHashMap<>();
        for (LiveBlockRegistrySnapshotScanner.BlockDescriptor block : blockSnapshot.blocks()) {
            Template template = toTemplate(block);
            templates.add(template);
            evidence.put(block.registryId(), block);
        }

        templates.sort(Comparator.comparing(Template::registryId));
        return new CatalogData(templates, evidence);
    }

    private static Template toTemplate(LiveBlockRegistrySnapshotScanner.BlockDescriptor block) {
        Objects.requireNonNull(block, "block descriptor");

        LinkedHashSet<String> tags = new LinkedHashSet<>(block.tags().tagIds());
        if (block.tags().status() == LiveBlockRegistrySnapshotScanner.TagReadStatus.UNKNOWN) {
            // Search hint only. The original UNKNOWN status/reason remains in
            // blockEvidence and is never translated into a verified mechanic.
            tags.add(SOURCE_BLOCK_ITEM_FORM.replace("source_block_item_form", "tag_lookup_unknown"));
        }

        Set<String> sourceEvidence = block.hasValidItemForm()
                ? Set.of(SOURCE_BLOCK_ITEM_FORM)
                : Set.of();

        return new Template(
                block.registryId(),
                RegistryKind.BLOCK,
                Set.copyOf(block.publicClassLineage()),
                Set.copyOf(tags),
                sourceEvidence,
                Set.of(),
                Set.of(),
                Set.of(),
                block.hasValidItemForm()
        );
    }

    /**
     * Tiny deterministic contract test for the bridge. It verifies that
     * UNKNOWN tag lookup remains available as source evidence and that a block
     * without a BlockItem does not become placeable.
     */
    public static boolean selfTest() {
        var tagged = new LiveBlockRegistrySnapshotScanner.BlockDescriptor(
                "minecraft:stone",
                "minecraft",
                List.of("net.minecraft.world.level.block.Block"),
                LiveBlockRegistrySnapshotScanner.TagSnapshot.present(
                        List.of("minecraft:mineable/pickaxe")),
                List.of(new LiveBlockRegistrySnapshotScanner.StatePropertySnapshot("axis", "y")),
                Optional.of("minecraft:stone")
        );
        var noItemForm = new LiveBlockRegistrySnapshotScanner.BlockDescriptor(
                "example:invisible_marker",
                "example",
                List.of("example.MarkerBlock"),
                LiveBlockRegistrySnapshotScanner.TagSnapshot.empty(),
                List.of(),
                Optional.empty()
        );
        var unknownTags = new LiveBlockRegistrySnapshotScanner.BlockDescriptor(
                "example:unknown_tags",
                "example",
                List.of("example.UnknownTagBlock"),
                LiveBlockRegistrySnapshotScanner.TagSnapshot.unknown("Holder lookup unavailable."),
                List.of(),
                Optional.of("example:unknown_tags")
        );

        CatalogData data = build(List.of(), new LiveBlockRegistrySnapshotScanner.Snapshot(
                List.of(unknownTags, noItemForm, tagged)));
        if (data.templates().size() != 3 || data.blockEvidence().size() != 3) return false;

        ExtensibleTemplateCatalog catalogue = data.catalogue(List.of());
        if (catalogue.blockCount() != 3 || catalogue.itemCount() != 0) return false;

        Template stone = catalogue.search("minecraft:mineable/pickaxe",
                RegistryKind.BLOCK, 0, 10).entries().stream()
                .filter(value -> value.registryId().equals("minecraft:stone"))
                .findFirst().orElse(null);
        if (stone == null || !stone.placeable()
                || !stone.tags().contains("minecraft:mineable/pickaxe")
                || !stone.verifiedCapabilities().contains(SOURCE_BLOCK_ITEM_FORM)) return false;

        Template marker = catalogue.allTemplates().stream()
                .filter(value -> value.registryId().equals("example:invisible_marker"))
                .findFirst().orElse(null);
        if (marker == null || marker.placeable() || !marker.verifiedCapabilities().isEmpty()) return false;

        LiveBlockRegistrySnapshotScanner.BlockDescriptor unknown =
                data.blockEvidence().get("example:unknown_tags");
        if (unknown == null
                || unknown.tags().status() != LiveBlockRegistrySnapshotScanner.TagReadStatus.UNKNOWN
                || !"Holder lookup unavailable.".equals(unknown.tags().error())) return false;

        ExtensibleTemplateCatalog.Request request = new ExtensibleTemplateCatalog.Request(
                "aicraft:block/custom", RegistryKind.BLOCK,
                Set.of(SOURCE_BLOCK_ITEM_FORM), Set.of(), Set.of(), true);
        ExtensibleTemplateCatalog.Decision decision = catalogue.choose(request);
        return decision.selected().isEmpty()
                && decision.evaluations().stream().anyMatch(value ->
                value.template().registryId().equals("minecraft:stone")
                        && value.status() == ExtensibleTemplateCatalog.Status.MISSING);
    }
}
