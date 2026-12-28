package com.mismotomos.aicraft.verification;

import com.mismotomos.aicraft.composition.LiveBlockRegistrySnapshotScanner;
import com.mismotomos.aicraft.composition.LiveBlockRegistrySnapshotScanner.BlockDescriptor;
import com.mismotomos.aicraft.composition.LiveBlockRegistrySnapshotScanner.Snapshot;
import com.mismotomos.aicraft.composition.LiveBlockRegistrySnapshotScanner.StatePropertySnapshot;
import com.mismotomos.aicraft.composition.LiveBlockRegistrySnapshotScanner.TagReadStatus;
import com.mismotomos.aicraft.composition.LiveBlockRegistrySnapshotScanner.TagSnapshot;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Dependency-free value-contract checks for the live BLOCK registry snapshot.
 *
 * <p>These checks do not start Minecraft or enumerate a live registry. The
 * scanner's BlockItem inverse-link guard is reviewed in production source:
 * it accepts a linked item only when BlockItem#getBlock() is the exact source
 * Block instance. This pure-value suite verifies the detached descriptor's
 * linked/unlinked result contract, including rejection of the AIR item ID.</p>
 */
public final class BlockScannerContractSuite {
    private BlockScannerContractSuite() {
    }

    /**
     * Allows this focused suite to be invoked independently of the broader
     * Stage1ExtensionSuite without adding or changing a Gradle task.
     */
    public static void main(String[] args) {
        run();
    }

    public static void run() {
        verifyScannerSelfTest();
        verifyStableSortedRegistryIds();
        verifyTagStatusBoundaries();
        verifyBlockItemLinkValueContract();
        verifyImmutableSnapshots();
        System.out.println(
                "[AICraft clean-room verification] Live block registry snapshot contract: PASS");
    }

    private static void verifyScannerSelfTest() {
        require(LiveBlockRegistrySnapshotScanner.selfTest(),
                "The scanner's built-in descriptor self-test must pass.");
    }

    private static void verifyStableSortedRegistryIds() {
        BlockDescriptor later = descriptor(
                "example:z_block", TagSnapshot.empty(), List.of(), Optional.empty());
        BlockDescriptor earlier = descriptor(
                "example:a_block", TagSnapshot.empty(), List.of(), Optional.empty());
        BlockDescriptor middle = descriptor(
                "example:m_block", TagSnapshot.empty(), List.of(), Optional.empty());

        Snapshot snapshot = new Snapshot(List.of(later, earlier, middle));
        List<String> ids = snapshot.blocks().stream()
                .map(BlockDescriptor::registryId)
                .toList();

        require(ids.equals(List.of(
                        "example:a_block",
                        "example:m_block",
                        "example:z_block")),
                "Snapshot IDs must be sorted by their canonical namespaced registry ID.");

        expectThrows(IllegalArgumentException.class,
                () -> new Snapshot(List.of(earlier, earlier)),
                "Duplicate BLOCK registry IDs must be rejected.");
    }

    private static void verifyTagStatusBoundaries() {
        TagSnapshot present = TagSnapshot.present(List.of(
                "minecraft:mineable/pickaxe",
                "example:custom_tag",
                "example:custom_tag"));
        TagSnapshot empty = TagSnapshot.empty();
        TagSnapshot unknown = TagSnapshot.unknown("Holder lookup was unavailable.");

        require(present.status() == TagReadStatus.PRESENT,
                "A successful non-empty tag lookup must be PRESENT.");
        require(present.tagIds().equals(List.of(
                        "example:custom_tag",
                        "minecraft:mineable/pickaxe")),
                "PRESENT tags must be unique and sorted.");
        require(empty.status() == TagReadStatus.EMPTY && empty.tagIds().isEmpty(),
                "A successful lookup with no tags must be EMPTY.");
        require(unknown.status() == TagReadStatus.UNKNOWN
                        && unknown.tagIds().isEmpty()
                        && !unknown.error().isBlank(),
                "An unreadable tag lookup must remain UNKNOWN with a reason.");

        expectThrows(IllegalArgumentException.class,
                () -> new TagSnapshot(TagReadStatus.PRESENT, List.of(), ""),
                "PRESENT cannot represent a successful empty tag set.");
        expectThrows(IllegalArgumentException.class,
                () -> new TagSnapshot(TagReadStatus.EMPTY, List.of("example:tag"), ""),
                "EMPTY cannot contain tag IDs.");
        expectThrows(IllegalArgumentException.class,
                () -> new TagSnapshot(TagReadStatus.UNKNOWN, List.of(), ""),
                "UNKNOWN must retain a non-blank explanation.");
        expectThrows(IllegalArgumentException.class,
                () -> new TagSnapshot(
                        TagReadStatus.UNKNOWN, List.of("example:tag"), "lookup failed"),
                "UNKNOWN must not assert tag IDs that were not read.");
    }

    private static void verifyBlockItemLinkValueContract() {
        BlockDescriptor withoutItemForm = descriptor(
                "example:structure_only_block",
                TagSnapshot.empty(),
                List.of(),
                Optional.empty());
        require(withoutItemForm.linkedBlockItemId().isEmpty()
                        && !withoutItemForm.hasValidItemForm(),
                "A block without a valid item form must remain present with no linked ID.");

        BlockDescriptor withItemForm = descriptor(
                "example:stone_block",
                TagSnapshot.empty(),
                List.of(),
                Optional.of("example:stone_block"));
        require(withItemForm.linkedBlockItemId().equals(Optional.of("example:stone_block"))
                        && withItemForm.hasValidItemForm(),
                "A validated non-AIR BlockItem link must be represented by its own item ID.");

        expectThrows(IllegalArgumentException.class,
                () -> descriptor(
                        "example:air_link_test",
                        TagSnapshot.empty(),
                        List.of(),
                        Optional.of("minecraft:air")),
                "The AIR item must never be accepted as a linked BlockItem.");

        expectThrows(IllegalArgumentException.class,
                () -> new BlockDescriptor(
                        "example:wrong_namespace",
                        "different",
                        List.of("net.minecraft.world.level.block.Block"),
                        TagSnapshot.empty(),
                        List.of(),
                        Optional.empty()),
                "A descriptor namespace must agree with the BLOCK registry ID.");

        // The inverse object-identity condition itself is part of the scanner's
        // live-only path and is not reproducible with detached string records.
        // Source review confirms: blockItem.getBlock() != block => Optional.empty().
    }

    private static void verifyImmutableSnapshots() {
        ArrayList<String> classNames = new ArrayList<>(List.of(
                "example.ZBlock",
                "net.minecraft.world.level.block.Block"));
        ArrayList<String> tagIds = new ArrayList<>(List.of(
                "minecraft:mineable/pickaxe",
                "example:custom_tag"));
        ArrayList<StatePropertySnapshot> properties = new ArrayList<>(List.of(
                new StatePropertySnapshot("waterlogged", "false"),
                new StatePropertySnapshot("facing", "north")));
        ArrayList<BlockDescriptor> sourceBlocks = new ArrayList<>();

        TagSnapshot tags = TagSnapshot.present(tagIds);
        BlockDescriptor descriptor = new BlockDescriptor(
                "example:immutable_block",
                "example",
                classNames,
                tags,
                properties,
                Optional.empty());
        sourceBlocks.add(descriptor);
        Snapshot snapshot = new Snapshot(sourceBlocks);

        // Mutating constructor inputs must not mutate the detached snapshot.
        classNames.clear();
        tagIds.clear();
        properties.clear();
        sourceBlocks.clear();

        require(snapshot.size() == 1,
                "Snapshot must defensively copy the source block collection.");
        BlockDescriptor stored = snapshot.blocks().get(0);
        require(stored.publicClassLineage().size() == 2,
                "Class-lineage values must be detached from constructor inputs.");
        require(stored.tags().tagIds().size() == 2,
                "Tag values must be detached from constructor inputs.");
        require(stored.stateProperties().stream()
                        .map(StatePropertySnapshot::name)
                        .toList()
                        .equals(List.of("facing", "waterlogged")),
                "State-property values must be sorted and detached.");

        expectThrows(UnsupportedOperationException.class,
                () -> snapshot.blocks().clear(),
                "Snapshot block collection must be immutable.");
        expectThrows(UnsupportedOperationException.class,
                () -> stored.publicClassLineage().clear(),
                "Class-lineage collection must be immutable.");
        expectThrows(UnsupportedOperationException.class,
                () -> stored.tags().tagIds().clear(),
                "Tag-ID collection must be immutable.");
        expectThrows(UnsupportedOperationException.class,
                () -> stored.stateProperties().clear(),
                "State-property collection must be immutable.");
    }

    private static BlockDescriptor descriptor(
            String registryId,
            TagSnapshot tags,
            List<StatePropertySnapshot> properties,
            Optional<String> linkedBlockItemId) {
        int namespaceSeparator = registryId.indexOf(':');
        require(namespaceSeparator > 0,
                "Test fixture registry IDs must be canonical namespaced IDs.");
        return new BlockDescriptor(
                registryId,
                registryId.substring(0, namespaceSeparator),
                List.of("net.minecraft.world.level.block.Block"),
                tags,
                properties,
                linkedBlockItemId);
    }

    private static void expectThrows(
            Class<? extends RuntimeException> expectedType,
            Runnable operation,
            String message) {
        try {
            operation.run();
        } catch (RuntimeException actual) {
            if (expectedType.isInstance(actual)) {
                return;
            }
            throw new AssertionError(
                    message + " Expected " + expectedType.getSimpleName()
                            + " but received " + actual.getClass().getSimpleName(),
                    actual);
        }
        throw new AssertionError(message + " Expected " + expectedType.getSimpleName() + ".");
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
