package com.mismotomos.aicraft.composition;

import com.mojang.logging.LogUtils;
import com.mismotomos.aicraft.composition.ExtensibleTemplateCatalog.Adapter;
import com.mismotomos.aicraft.composition.LiveBlockRegistrySnapshotScanner.BlockDescriptor;
import com.mismotomos.aicraft.composition.LiveItemRegistrySnapshotScanner.ItemDescriptor;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import org.slf4j.Logger;

import java.util.Collection;
import java.util.Optional;

/**
 * Builds the complete ITEM + BLOCK candidate catalogue once the NeoForge
 * server has finished registration and is ready to play.
 *
 * <p>The published snapshot is immutable and contains descriptors, not live
 * mutable registry internals. No candidate is made selectable merely because
 * it was discovered; the default catalogue has no trusted output adapters.</p>
 */
@EventBusSubscriber(modid = "aicraft")
public final class LiveRegistryCatalogBootstrap {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static volatile LiveRegistryTemplateBridge.CatalogData currentSnapshot;

    private LiveRegistryCatalogBootstrap() {
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        try {
            LiveItemRegistrySnapshotScanner.Snapshot items =
                    LiveItemRegistrySnapshotScanner.scanAfterRegistration();
            LiveBlockRegistrySnapshotScanner.Snapshot blocks =
                    LiveBlockRegistrySnapshotScanner.scanAfterRegistration();
            LiveRegistryTemplateBridge.CatalogData built =
                    LiveRegistryTemplateBridge.build(items, blocks);

            // Publish only after every registry has been scanned and the
            // combined catalogue has passed its own identity checks.
            currentSnapshot = built;

            long unknownItemTags = built.itemEvidence().values().stream()
                    .map(ItemDescriptor::tags)
                    .filter(value -> value.status()
                            == LiveItemRegistrySnapshotScanner.TagReadStatus.UNKNOWN)
                    .count();
            long unknownBlockTags = built.blockEvidence().values().stream()
                    .map(BlockDescriptor::tags)
                    .filter(value -> value.status()
                            == LiveBlockRegistrySnapshotScanner.TagReadStatus.UNKNOWN)
                    .count();
            long exactBlockItemLinks = built.itemEvidence().values().stream()
                    .filter(ItemDescriptor::hasValidBlockLink)
                    .count();

            LOGGER.info(
                    "[AICRAFT_LIVE_REGISTRY] PASS items={} blocks={} searchable={} "
                            + "itemTagUnknown={} blockTagUnknown={} exactBlockItemLinks={}",
                    items.size(), blocks.size(), built.templates().size(),
                    unknownItemTags, unknownBlockTags, exactBlockItemLinks);
        } catch (RuntimeException | LinkageError error) {
            currentSnapshot = null;
            LOGGER.error("[AICRAFT_LIVE_REGISTRY] FAIL: unable to build the complete "
                    + "ITEM + BLOCK descriptor catalogue.", error);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        currentSnapshot = null;
    }

    /** Returns the current immutable descriptor snapshot, if server scanning passed. */
    public static Optional<LiveRegistryTemplateBridge.CatalogData> currentSnapshot() {
        return Optional.ofNullable(currentSnapshot);
    }

    /**
     * Creates a decision catalogue using the same discovered descriptors and
     * only the reviewed adapters supplied by the caller.
     */
    public static Optional<ExtensibleTemplateCatalog> currentCatalogue(
            Collection<Adapter> trustedAdapters) {
        LiveRegistryTemplateBridge.CatalogData snapshot = currentSnapshot;
        return snapshot == null ? Optional.empty()
                : Optional.of(snapshot.catalogue(trustedAdapters));
    }
}
