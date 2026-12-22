package com.watermelon0117.aicraft.common;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.ToLongFunction;

/** Stable oldest-first ordering for generated items in SavedData and client sync. */
public final class CreationOrder {
    private static final String[] BLOCK_FACES = {"top", "front", "side"};

    private CreationOrder() {
    }

    /**
     * Saved IDs keep their previous order. IDs without a saved position are
     * appended by the earliest known texture-file creation time and then ID.
     */
    public static List<String> oldestFirst(
            Collection<String> ids, List<String> saved, ToLongFunction<String> firstFileTime) {
        Set<String> remaining = new LinkedHashSet<>(ids);
        List<String> ordered = new ArrayList<>(ids.size());
        for (String id : saved) {
            if (remaining.remove(id)) {
                ordered.add(id);
            }
        }
        Map<String, Long> times = new HashMap<>();
        remaining.forEach(id -> times.put(id, firstFileTime.applyAsLong(id)));
        remaining.stream()
                .sorted(Comparator.comparingLong((String id) -> times.get(id))
                        .thenComparing(Comparator.naturalOrder()))
                .forEach(ordered::add);
        return ordered;
    }

    /** Earliest creation time of an item PNG or any block face; 0 when none exists. */
    public static long firstFileTime(Path aicraftFolder, String id) {
        long earliest = Long.MAX_VALUE;
        List<Path> files = new ArrayList<>();
        files.add(aicraftFolder.resolve("textures").resolve(id + ".png"));
        for (String face : BLOCK_FACES) {
            files.add(aicraftFolder.resolve("block_textures").resolve(BlockTextureStore.fileName(id, face)));
        }
        for (Path file : files) {
            if (!Files.isRegularFile(file)) {
                continue;
            }
            try {
                earliest = Math.min(earliest,
                        Files.readAttributes(file, BasicFileAttributes.class).creationTime().toMillis());
            } catch (IOException | RuntimeException ignored) {
                // File times are only a fallback for older saves; they must never break loading.
            }
        }
        return earliest == Long.MAX_VALUE ? 0 : earliest;
    }
}
