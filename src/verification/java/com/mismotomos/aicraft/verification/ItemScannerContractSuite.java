package com.mismotomos.aicraft.verification;

import com.mismotomos.aicraft.composition.LiveItemRegistrySnapshotScanner;
import com.mismotomos.aicraft.composition.LiveItemRegistrySnapshotScanner.ItemDescriptor;
import com.mismotomos.aicraft.composition.LiveItemRegistrySnapshotScanner.Snapshot;
import com.mismotomos.aicraft.composition.LiveItemRegistrySnapshotScanner.TagReadStatus;
import com.mismotomos.aicraft.composition.LiveItemRegistrySnapshotScanner.TagSnapshot;

import java.util.List;
import java.util.Optional;

/**
 * Dependency-free contract checks for immutable live ITEM registry snapshots.
 * Actual registration enumeration is exercised by the server lifecycle
 * bootstrap during the full NeoForge runtime test.
 */
public final class ItemScannerContractSuite {
    private ItemScannerContractSuite() {
    }

    public static void main(String[] args) {
        run();
    }

    public static void run() {
        require(LiveItemRegistrySnapshotScanner.selfTest(),
                "The item scanner built-in value self-test must pass.");
        verifyStableSortedItemIds();
        verifyTagStatusBoundaries();
        verifyBlockItemLinkBoundary();
        verifyImmutableSnapshot();
        System.out.println(
                "[AICraft clean-room verification] Live ITEM registry snapshot contract: PASS");
    }

    private static void verifyStableSortedItemIds() {
        Snapshot snapshot = new Snapshot(List.of(
                descriptor("example:z_item", TagSnapshot.empty(), false, Optional.empty()),
                descriptor("example:a_item", TagSnapshot.empty(), false, Optional.empty()),
                descriptor("example:m_item", TagSnapshot.empty(), false, Optional.empty())));
        require(snapshot.items().stream().map(ItemDescriptor::registryId).toList().equals(
                        List.of("example:a_item", "example:m_item", "example:z_item")),
                "ITEM registry IDs must be sorted by their canonical namespaced ID.");
    }

    private static void verifyTagStatusBoundaries() {
        TagSnapshot present = TagSnapshot.present(List.of("minecraft:tools"));
        TagSnapshot empty = TagSnapshot.empty();
        TagSnapshot unknown = TagSnapshot.unknown("Holder lookup unavailable.");
        require(present.status() == TagReadStatus.PRESENT && present.tagIds().size() == 1,
                "PRESENT tags must retain their exact IDs.");
        require(empty.status() == TagReadStatus.EMPTY && empty.tagIds().isEmpty(),
                "EMPTY means tag lookup succeeded and no tags were assigned.");
        require(unknown.status() == TagReadStatus.UNKNOWN && unknown.tagIds().isEmpty()
                        && !unknown.error().isBlank(),
                "UNKNOWN must retain a reason and cannot be collapsed into EMPTY.");
    }

    private static void verifyBlockItemLinkBoundary() {
        ItemDescriptor normal = descriptor(
                "example:normal", TagSnapshot.empty(), false, Optional.empty());
        ItemDescriptor blockItem = descriptor(
                "example:stone_item", TagSnapshot.empty(), true, Optional.of("example:stone"));
        require(!normal.hasValidBlockLink(),
                "A normal Item cannot claim a linked Block.");
        require(blockItem.hasValidBlockLink()
                        && "example:stone".equals(blockItem.linkedBlockId().orElseThrow()),
                "A BlockItem must preserve its exact linked Block registry ID.");
    }

    private static void verifyImmutableSnapshot() {
        ItemDescriptor item = descriptor(
                "example:immutable", TagSnapshot.empty(), false, Optional.empty());
        Snapshot snapshot = new Snapshot(List.of(item));
        try {
            snapshot.items().clear();
            throw new AssertionError("Snapshot item list must be immutable.");
        } catch (UnsupportedOperationException expected) {
            // Expected.
        }
    }

    private static ItemDescriptor descriptor(
            String id, TagSnapshot tags, boolean blockItem, Optional<String> linkedBlock) {
        String namespace = id.substring(0, id.indexOf(':'));
        return new ItemDescriptor(id, namespace,
                List.of("net.minecraft.world.item.Item"), tags, blockItem, linkedBlock);
    }

    private static void require(boolean condition, String reason) {
        if (!condition) throw new AssertionError(reason);
    }
}
