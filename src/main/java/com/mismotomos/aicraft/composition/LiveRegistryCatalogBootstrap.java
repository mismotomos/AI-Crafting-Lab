package com.mismotomos.aicraft.composition;

import com.mojang.logging.LogUtils;
import com.mismotomos.aicraft.composition.ExtensibleTemplateCatalog.Adapter;
import com.mismotomos.aicraft.composition.LiveBlockRegistrySnapshotScanner.BlockDescriptor;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import org.slf4j.Logger;

import java.util.Collection;
import java.util.Optional;

/**
 * Builds the complete ITEM + BLOCK discovery snapshot once NeoForge reports
 * that the server has started, i.e. after mod registration is complete.
 *
 * <p>The bootstrap retains immutable registry summaries and block evidence.
 * Raw arbitrary ITEM descriptors are not published as searchable candidates;
 * only explicitly reviewed safe ITEM templates may enter the catalogue.</p>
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
            // combined catalogue has passed its registry-identity checks.
            currentSnapshot = built;

            long unknownBlockTags = built.blockEvidence().values().stream()
                    .map(BlockDescriptor::tags)
                    .filter(value -> value.status()
                            == LiveBlockRegistrySnapshotScanner.TagReadStatus.UNKNOWN)
                    .count();

            LOGGER.info(
                    "[AICRAFT_LIVE_REGISTRY] PASS items={} blocks={} searchable={} "
                            + "itemTagUnknown={} blockTagUnknown={} exactBlockItemLinks={}",
                    built.discoveredItemCount(),
                    blocks.size(),
                    built.templates().size(),
                    built.unknownItemTagCount(),
                    unknownBlockTags,
                    built.exactBlockItemLinks());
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
     * Creates a decision catalogue using only reviewed adapters supplied by
     * the caller. The discovery bootstrap intentionally installs none by
     * itself, so discovery cannot silently grant support or a green status.
     */
    public static Optional<ExtensibleTemplateCatalog> currentCatalogue(
            Collection<Adapter> trustedAdapters) {
        LiveRegistryTemplateBridge.CatalogData snapshot = currentSnapshot;
        return snapshot == null ? Optional.empty()
                : Optional.of(snapshot.catalogue(trustedAdapters));
    }
}
