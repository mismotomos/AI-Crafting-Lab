package com.watermelon0117.aicraft.common;

import com.watermelon0117.aicraft.blocks.AIBlockTransparency;
import com.watermelon0117.aicraft.blocks.PlantBounds;
import org.jetbrains.annotations.Nullable;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Arrays;

/**
 * The three PNG faces of one AI block. On a cube, top also stands in for the bottom, and side for the back and both flanks.
 * A slab, stairs, a fence or a wall has no front, so its underside is kept there: see {@link #ofShaped}.
 */
public record BlockFaces(byte[] top, byte[] front, byte[] side) {
    public static final int FACE_SIZE = 16;

    /**
     * Settles what the block's kind means here, so the model needs no kind of its own.
     * A natural block has no front: it shows its side all the way round.
     */
    public static BlockFaces of(String kind, byte[] top, byte[] front, byte[] side) {
        return switch (kind == null ? "" : kind) {
            case "material" -> new BlockFaces(top, top, top);
            case "natural" -> new BlockFaces(top, side, side);
            case "machine" -> new BlockFaces(top, front, side);
            default -> throw new IllegalArgumentException("Unknown block kind: " + kind);
        };
    }

    /** A plant has one picture, which stands in for all three faces. It is 16x16, or 24 or 32 square when it keeps its item sprite's size. */
    public static BlockFaces ofCross(byte[] texture) {
        return new BlockFaces(texture, texture, texture);
    }

    /** Vanilla's slab and stairs models tell a top, a bottom and a side apart and have no front, so the underside takes the front's place. */
    public static BlockFaces ofShaped(byte[] top, byte[] underside, byte[] side) {
        return new BlockFaces(top, underside, side);
    }

    /** What a shape cut from this cube shows: its top stands in for the bottom, as it does on the cube, and a front has nowhere to go. */
    public BlockFaces shaped() {
        return ofShaped(top, top, side);
    }

    /**
     * Throws unless each face is a 16x16 image, another size reading as an animation in the atlas, that shows something.
     * A face may be see-through: the texture server draws one so only when its judge says the block is.
     */
    public BlockFaces validated() {
        validate("top", top);
        validate("front", front);
        validate("side", side);
        return this;
    }

    /** What the faces' pixels let through. Read when a block is made, as a block state must know it before any face arrives. */
    public AIBlockTransparency transparency() {
        int[] alphas = new int[3 * FACE_SIZE * FACE_SIZE];
        int at = 0;
        for (byte[] face : new byte[][]{top, front, side}) {
            BufferedImage image = readSized("block", face);
            for (int pixel : image.getRGB(0, 0, FACE_SIZE, FACE_SIZE, null, 0, FACE_SIZE)) {
                alphas[at++] = pixel >>> 24;
            }
        }
        return AIBlockTransparency.ofAlphas(alphas);
    }

    /** Throws unless the picture is 16, 24 or 32 square and shows something. It may be see-through, unlike a face. */
    public BlockFaces validatedCross() {
        BufferedImage image = readPlant(top);
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if ((image.getRGB(x, y) >>> 24) != 0) {
                    return this;
                }
            }
        }
        throw new IllegalArgumentException("The plant picture is empty");
    }

    /** Where a plant's picture is drawn, which sets its outline; null when it shows no pixel. */
    @Nullable
    public PlantBounds plantBounds() {
        return PlantBounds.of(readPlant(top));
    }

    private static BufferedImage readPlant(byte[] png) {
        BufferedImage image = read("plant", png);
        if (image.getWidth() != image.getHeight() || !PlantBounds.isPictureSide(image.getWidth())) {
            throw new IllegalArgumentException("The plant face is " + image.getWidth() + "x" + image.getHeight() + ", not 16x16, 24x24 or 32x32");
        }
        return image;
    }

    private static void validate(String name, byte[] png) {
        BufferedImage image = readSized(name, png);
        for (int y = 0; y < FACE_SIZE; y++) {
            for (int x = 0; x < FACE_SIZE; x++) {
                if ((image.getRGB(x, y) >>> 24) != 0) {
                    return;
                }
            }
        }
        throw new IllegalArgumentException("The " + name + " face is empty");
    }

    private static BufferedImage readSized(String name, byte[] png) {
        BufferedImage image = read(name, png);
        if (image.getWidth() != FACE_SIZE || image.getHeight() != FACE_SIZE) {
            throw new IllegalArgumentException("The " + name + " face is " + image.getWidth() + "x" + image.getHeight() + ", not 16x16");
        }
        return image;
    }

    private static void validatePngHeader(String name, byte[] png) {
        if (png == null || png.length < 24
                || (png[0] & 0xFF) != 0x89
                || png[1] != 'P' || png[2] != 'N' || png[3] != 'G'
                || (png[4] & 0xFF) != 13 || (png[5] & 0xFF) != 10
                || (png[6] & 0xFF) != 26 || (png[7] & 0xFF) != 10
                || png[8] != 0 || png[9] != 0 || png[10] != 0 || png[11] != 13
                || png[12] != 'I' || png[13] != 'H' || png[14] != 'D' || png[15] != 'R') {
            throw new IllegalArgumentException("The " + name + " face has an invalid PNG header");
        }
        long width = unsignedInt(png, 16);
        long height = unsignedInt(png, 20);
        // Reject decompression bombs before ImageIO allocates a raster.
        if (width < 1 || height < 1 || width > 32 || height > 32) {
            throw new IllegalArgumentException("The " + name + " face dimensions exceed the 32x32 limit");
        }
    }

    /**
     * Validates transport PNG headers before the client allocates NativeImage
     * or BufferedImage memory. The actual pixel decode still happens in the
     * atlas pipeline, after this bounded dimension check.
     */
    public BlockFaces validatedForTransport() {
        validatePngHeader("top", top);
        validatePngHeader("front", front);
        validatePngHeader("side", side);
        return this;
    }

    private static long unsignedInt(byte[] bytes, int offset) {
        return ((bytes[offset] & 0xFFL) << 24)
                | ((bytes[offset + 1] & 0xFFL) << 16)
                | ((bytes[offset + 2] & 0xFFL) << 8)
                | (bytes[offset + 3] & 0xFFL);
    }

    public static boolean selfTestRejectsOversizedPngHeader() {
        byte[] png = new byte[24];
        byte[] signature = {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10};
        System.arraycopy(signature, 0, png, 0, signature.length);
        png[11] = 13;
        png[12] = 'I'; png[13] = 'H'; png[14] = 'D'; png[15] = 'R';
        png[16] = 0; png[17] = 0; png[18] = 1; png[19] = 0; // 256 px wide
        png[23] = 16;
        try {
            new BlockFaces(png, png, png).validatedForTransport();
            return false;
        } catch (IllegalArgumentException expected) {
            return true;
        }
    }

    private static BufferedImage read(String name, byte[] png) {
        validatePngHeader(name, png);
        BufferedImage image;
        try {
            image = ImageIO.read(new ByteArrayInputStream(png));
        } catch (IOException e) {
            throw new IllegalArgumentException("The " + name + " face is not a readable image", e);
        }
        if (image == null) {
            throw new IllegalArgumentException("The " + name + " face is not a readable image");
        }
        return image;
    }

    /** Whether one side of the block looks different, as on a furnace. */
    public boolean hasFront() {
        return !Arrays.equals(front, side);
    }

    public int byteSize() {
        return top.length + front.length + side.length;
    }
}
