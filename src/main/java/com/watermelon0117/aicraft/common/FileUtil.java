package com.watermelon0117.aicraft.common;

import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class FileUtil {
    private FileUtil() {}

    public static File getTextureFolder() {
        return ensureExist(worldFolder().resolve("aicraft").resolve("textures")).toFile();
    }

    public static Path getTextureFolderPath() {
        return ensureExist(worldFolder().resolve("aicraft").resolve("textures"));
    }

    public static Path getBlockTextureFolder() {
        return ensureExist(worldFolder().resolve("aicraft").resolve("block_textures"));
    }

    public static File getTempFolder(String name) {
        return ensureExist(Path.of("aicraft", "process")).resolve(safeChild(name)).toFile();
    }

    public static File getArchiveFolder(String name) {
        return ensureExist(Path.of("aicraft", "images")).resolve(safeChild(name)).toFile();
    }

    private static Path worldFolder() {
        var server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            throw new IllegalStateException("Texture storage is unavailable before the server starts.");
        }
        return server.getWorldPath(LevelResource.ROOT);
    }

    private static Path ensureExist(Path folder) {
        try {
            Files.createDirectories(folder);
            if (!Files.isDirectory(folder)) {
                throw new IllegalStateException("Path exists but is not a directory: " + folder);
            }
            return folder;
        } catch (IOException error) {
            throw new IllegalStateException("Unable to create directory: " + folder, error);
        }
    }

    private static String safeChild(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("File name cannot be blank.");
        }
        Path path = Path.of(name);
        if (path.isAbsolute() || path.getNameCount() != 1
                || name.equals(".") || name.equals("..")) {
            throw new IllegalArgumentException("Invalid file name: " + name);
        }
        return name;
    }
}
