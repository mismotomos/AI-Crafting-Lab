package com.watermelon0117.aicraft.common;

import com.watermelon0117.aicraft.client.renderer.MyBlockEntityWithoutLevelRenderer;
import com.watermelon0117.aicraft.network.CAddTexturePacket;
import com.watermelon0117.aicraft.network.PacketHandler;
import net.minecraft.server.level.ServerPlayer;

import java.util.logging.Logger;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.concurrent.CompletableFuture;

public class TextureManager {
    private static final Logger LOGGER = Logger.getLogger("aicraft");

    public static CompletableFuture<Map<String, byte[]>> loadFromFileAsync() {
        return CompletableFuture.supplyAsync(() -> {
            Map<String, byte[]> map = new HashMap<>();
            File folder = FileUtil.getTextureFolder();
            File[] files = folder.listFiles();

            if (files != null) {
                for (File file : files) {
                    String fileName = file.getName();
                    if (file.isFile() && fileName.toLowerCase(Locale.ROOT).endsWith(".png")) {
                        try {
                            byte[] data = Files.readAllBytes(file.toPath());
                            String name = fileName.substring(0, fileName.length() - 4);
                            map.put(name, data);
                        } catch (IOException exception) {
                            LOGGER.log(java.util.logging.Level.WARNING,
                                    "Failed to read generated texture: " + file, exception);
                        }
                    }
                }
            }

            return map;
        });
    }

    /**
     * Sends generated item sprites as individually bounded payloads. A single
     * malformed or oversized legacy image is skipped rather than disconnecting
     * a player during login.
     */
    public static void sendToPlayer(ServerPlayer player, Map<String, byte[]> textures) {
        for (Map.Entry<String, byte[]> entry : textures.entrySet()) {
            String id = entry.getKey();
            byte[] bytes = entry.getValue();
            if (id == null || id.isBlank() || id.length() > CAddTexturePacket.MAX_ID_LENGTH
                    || bytes == null || bytes.length == 0
                    || bytes.length > CAddTexturePacket.MAX_TEXTURE_BYTES) {
                LOGGER.warning("Skipping dynamic texture '" + id
                        + "': payload size is outside the supported range");
                continue;
            }
            try {
                PacketHandler.sendToPlayer(new CAddTexturePacket(id, bytes), player);
            } catch (IllegalArgumentException error) {
                LOGGER.warning("Skipping dynamic texture '" + id + "': " + error.getMessage());
            }
        }
    }

    private static String getCurrentDateTime() {
        LocalDateTime now = LocalDateTime.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
        return now.format(formatter);
    }

    private static byte[] toBytes(BufferedImage txt) throws IOException {
        if (txt == null) throw new IOException("Cannot encode a null texture image.");
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            if (!ImageIO.write(txt, "png", baos)) {
                throw new IOException("PNG writer is unavailable.");
            }
            return baos.toByteArray();
        }
    }

    private static final Pattern SAFE_TEXTURE_FILE_NAME =
            Pattern.compile("[\\p{L}\\p{N}_ .()'!-]{1,80}");

    public static byte[] applyTexture(byte[] bytes, String id) {
        // Generated idea IDs can be human-readable ("Oak Axe") or localized.
        // Keep spaces and Unicode letters; reject only path/OS-reserved characters.
        if (id == null || !SAFE_TEXTURE_FILE_NAME.matcher(id).matches()
                || id.contains("..") || id.startsWith(".") || id.endsWith(".")) {
            throw new IllegalArgumentException("Generated item texture ID is null or unsafe.");
        }
        if (bytes == null || bytes.length == 0
                || bytes.length > CAddTexturePacket.MAX_TEXTURE_BYTES) {
            throw new IllegalArgumentException("Generated item image is empty or exceeds the supported texture size.");
        }
        try {
            Files.write(FileUtil.getArchiveFolder(id + "_" + getCurrentDateTime() + ".png").toPath(), bytes);
            // Use the restored source pipeline. It prefers a recovered pixel
            // grid + exact legacy round-trip, but always falls back to a
            // bounded direct-renderer sprite when the old transport cannot
            // reconstruct the same pixels.
            SpritePipeline.Output output = SpritePipeline.process(bytes);
            if (!output.usable()) {
                throw new IOException("Generated item image could not be converted into a bounded sprite.");
            }
            BufferedImage canonicalSprite = output.sprite();
            LOGGER.info("Processed item texture " + id + " via " + output.route()
                    + " (" + output.contentWidth() + "x" + output.contentHeight() + " content).");

            ImageGridProcessor.saveImage(canonicalSprite, new File(FileUtil.getTextureFolder(), id + ".png"));
            return toBytes(canonicalSprite);
        } catch (IOException error) {
            throw new IllegalStateException("Could not convert generated item art into a bounded pixel sprite.", error);
        }
    }

    private static final Pattern SAFE_TEXTURE_ID = Pattern.compile("[a-z0-9_]{1,64}");

    /**
     * Creates a minimal state variant from an existing pixel-art sprite.
     * The original pixels, canvas size and silhouette are kept; only a tiny
     * central page crease or seal marker is added.
     */
    public static byte[] applyBookStateVariant(
            String sourceTextureId, String outputTextureId, String state) {
        if (sourceTextureId == null || !SAFE_TEXTURE_ID.matcher(sourceTextureId).matches()
                || outputTextureId == null || !SAFE_TEXTURE_ID.matcher(outputTextureId).matches()) {
            throw new IllegalArgumentException("Invalid book-state texture identity.");
        }
        String normalizedState = state == null ? "" : state.toUpperCase(Locale.ROOT);
        if (!normalizedState.equals("OPEN") && !normalizedState.equals("SEALED")) {
            throw new IllegalArgumentException("Book state must be OPEN or SEALED.");
        }

        try {
            File sourceFile = new File(FileUtil.getTextureFolder(), sourceTextureId + ".png");
            BufferedImage source = ImageIO.read(sourceFile);
            if (source == null || source.getWidth() < 4 || source.getHeight() < 4) {
                throw new IOException("The original generated book texture is unavailable or too small.");
            }

            BufferedImage variant = applyBookStateMark(source, normalizedState);
            byte[] png = toBytes(variant);
            Files.write(new File(FileUtil.getTextureFolder(), outputTextureId + ".png").toPath(), png);
            return png;
        } catch (IOException error) {
            throw new IllegalStateException("Could not preserve and mark the original book texture.", error);
        }
    }

    /** Package-visible pure image transform used by debug fixtures. */
    static BufferedImage applyBookStateMark(BufferedImage source, String state) {
        int width = source.getWidth();
        int height = source.getHeight();
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        result.setRGB(0, 0, width, height,
                source.getRGB(0, 0, width, height, null, 0, width), 0, width);

        int darkest = 0xFF202020;
        int darkestBrightness = Integer.MAX_VALUE;
        boolean foundOpaque = false;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int pixel = source.getRGB(x, y);
                if ((pixel >>> 24) == 0) continue;
                foundOpaque = true;
                int brightness = ((pixel >> 16 & 0xFF) * 3
                        + (pixel >> 8 & 0xFF) * 6 + (pixel & 0xFF)) / 10;
                if (brightness < darkestBrightness) {
                    darkestBrightness = brightness;
                    darkest = 0xFF000000 | (pixel & 0xFFFFFF);
                }
            }
        }
        if (!foundOpaque) {
            throw new IllegalArgumentException("The original book texture is fully transparent.");
        }

        if ("OPEN".equals(state)) {
            int centerX = width / 2;
            for (int y = Math.max(1, height / 4); y < Math.min(height - 1, height * 3 / 4); y++) {
                int original = result.getRGB(centerX, y);
                if ((original >>> 24) != 0) {
                    result.setRGB(centerX, y, darkest);
                }
            }
        } else if ("SEALED".equals(state)) {
            // A tiny 2x2 seal mark on the cover; do not redraw or resize the sprite.
            int startX = Math.min(width - 2, Math.max(1, width * 2 / 3));
            int startY = Math.min(height - 2, Math.max(1, height / 3));
            int seal = 0xFFC49A45;
            for (int y = startY; y < startY + 2; y++) {
                for (int x = startX; x < startX + 2; x++) {
                    if ((result.getRGB(x, y) >>> 24) != 0) {
                        result.setRGB(x, y, seal);
                    }
                }
            }
        }
        return result;
    }

    public static String bookStateTextureId(String itemId, String state) {
        String safe = itemId == null ? "item"
                : itemId.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "_");
        if (safe.length() > 44) safe = safe.substring(0, 44);
        String suffix = "OPEN".equalsIgnoreCase(state) ? "_book_open" : "_book_sealed";
        return "aicraft_" + safe + suffix;
    }

    /** Deterministic image-only fixture: both states must retain size and alter only a few opaque pixels. */
    public static boolean selfTestBookStateMarks() {
        BufferedImage source = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 2; y < 14; y++) {
            for (int x = 3; x < 13; x++) {
                int shade = ((x + y) & 1) == 0 ? 0xFF6D482C : 0xFFB88A52;
                source.setRGB(x, y, shade);
            }
        }
        BufferedImage open = applyBookStateMark(source, "OPEN");
        BufferedImage sealed = applyBookStateMark(source, "SEALED");
        return sameDimensions(source, open) && sameDimensions(source, sealed)
                && changedPixels(source, open) > 0 && changedPixels(source, open) <= 8
                && changedPixels(source, sealed) > 0 && changedPixels(source, sealed) <= 4
                && SAFE_TEXTURE_ID.matcher(bookStateTextureId("generated_book", "OPEN")).matches()
                && SAFE_TEXTURE_ID.matcher(bookStateTextureId("generated_book", "SEALED")).matches();
    }

    private static boolean sameDimensions(BufferedImage a, BufferedImage b) {
        return a.getWidth() == b.getWidth() && a.getHeight() == b.getHeight();
    }

    private static int changedPixels(BufferedImage before, BufferedImage after) {
        int changed = 0;
        for (int y = 0; y < before.getHeight(); y++) {
            for (int x = 0; x < before.getWidth(); x++) {
                if (before.getRGB(x, y) != after.getRGB(x, y)) changed++;
            }
        }
        return changed;
    }

}
