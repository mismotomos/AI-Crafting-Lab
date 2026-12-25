package com.watermelon0117.aicraft.common;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Resolves the mod's persistent and temporary storage directories.
 *
 * <p>All paths are built with {@link Path#resolve(String)} rather than
 * platform-specific separators so the same code works on Windows, Linux,
 * and macOS dedicated servers.</p>
 */
public final class FileUtil {
    private FileUtil() {
    }

    /**
     * World-scoped storage for generated item textures.
     */
    public static File getTextureFolder() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            throw new IllegalStateException(
                    "Cannot resolve the AI Crafting Table texture directory before the server starts");
        }

        Path folder = server.getWorldPath(LevelResource.ROOT)
                .resolve("aicraft")
                .resolve("textures");
        return ensureExist(folder);
    }

    /**
     * Process-local temporary files. The directory is relative to the game
     * working directory, matching the previous storage location.
     */
    public static File getTempFolder(String name) {
        Path folder = Path.of("aicraft", "process");
        ensureExist(folder);
        return folder.resolve(name).toFile();
    }

    /**
     * Archived source images. The directory is relative to the game working
     * directory, matching the previous storage location.
     */
    public static File getArchiveFolder(String name) {
        Path folder = Path.of("aicraft", "images");
        ensureExist(folder);
        return folder.resolve(name).toFile();
    }

    private static File ensureExist(Path folder) {
        try {
            Files.createDirectories(folder);
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to create directory: " + folder, exception);
        }

        if (!Files.isDirectory(folder)) {
            throw new IllegalStateException("Path exists but is not a directory: " + folder);
        }
        return folder.toFile();
    }
}
