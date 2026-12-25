package com.watermelon0117.aicraft.common;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Optional;

/**
 * Restored image processing decision point from the original mod.
 *
 * The current NeoForge renderer consumes the final pixel sprite directly,
 * rather than asking the client to decode a 1024px compatibility canvas.
 * The legacy encoder is still attempted and round-trip checked so sprites
 * remain compatible with the original client-side processor where possible.
 */
public final class SpritePipeline {
    public enum Route {
        SPRITE,
        FALLBACK_NO_SPRITE,
        FALLBACK_NOT_REPRODUCIBLE,
        FALLBACK_UNREADABLE
    }

    public record Output(BufferedImage sprite, Route route, int contentWidth, int contentHeight) {
        public boolean usable() {
            return sprite != null && sprite.getWidth() >= 16
                    && sprite.getWidth() <= SpritePixelizer.MAX_SIDE
                    && sprite.getHeight() == sprite.getWidth();
        }
    }

    private SpritePipeline() {
    }

    /** Reads the model's PNG and returns the original 16x16-default bounded texture. */
    public static Output process(byte[] modelPng) {
        return process(modelPng, 16);
    }

    /** Reads the model's PNG while retaining the selected Visual Architect resolution. */
    public static Output process(byte[] modelPng, int requestedResolution) {
        int resolution = SpritePixelizer.normalizeInventoryResolution(requestedResolution);
        if (modelPng == null || modelPng.length == 0) {
            return new Output(null, Route.FALLBACK_UNREADABLE, 0, 0);
        }

        final BufferedImage model;
        try (ByteArrayInputStream input = new ByteArrayInputStream(modelPng)) {
            model = ImageIO.read(input);
        } catch (IOException | RuntimeException error) {
            return new Output(null, Route.FALLBACK_UNREADABLE, 0, 0);
        }
        if (model == null || model.getWidth() < 1 || model.getHeight() < 1) {
            return new Output(null, Route.FALLBACK_UNREADABLE, 0, 0);
        }

        Optional<SpritePixelizer.Result> recovered;
        try {
            recovered = SpritePixelizer.pixelize(model);
        } catch (RuntimeException error) {
            recovered = Optional.empty();
        }

        if (recovered.isEmpty()) {
            try {
                BufferedImage fallback = SpritePixelizer.pixelizeGuaranteed(model, resolution);
                return new Output(fallback, Route.FALLBACK_NO_SPRITE,
                        Math.max(0, fallback.getWidth() - 2), Math.max(0, fallback.getHeight() - 2));
            } catch (RuntimeException error) {
                return new Output(null, Route.FALLBACK_UNREADABLE, 0, 0);
            }
        }

        SpritePixelizer.Result found = recovered.get();
        Optional<LegacyModEncoder.Encoded> encoded;
        try {
            encoded = LegacyModEncoder.encode(found.sprite());
        } catch (RuntimeException error) {
            encoded = Optional.empty();
        }

        // If a compatibility encoding is found, the old client would reconstruct
        // exactly the same texture. The current renderer needs only that final sprite.
        if (encoded.isPresent()) {
            BufferedImage selectedSprite = SpritePixelizer.fitNativeInventoryIcon(
                    encoded.get().playerTexture(), resolution);
            return new Output(selectedSprite, Route.SPRITE,
                    found.contentWidth(), found.contentHeight());
        }

        // A valid grid was recovered but the legacy 1024px transport could not be
        // reconstructed exactly. Keep the true bounded sprite for this direct renderer.
        BufferedImage selectedSprite = SpritePixelizer.fitNativeInventoryIcon(found.sprite(), resolution);
        return new Output(selectedSprite, Route.FALLBACK_NOT_REPRODUCIBLE,
                found.contentWidth(), found.contentHeight());
    }

    /** Small pure fixture for debug commands and build-time parity checks. */
    public static boolean selfTest() {
        BufferedImage fixture = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);
        for (int y = 16; y < 112; y++) {
            for (int x = 16; x < 112; x++) {
                int color = ((x / 8) + (y / 8)) % 2 == 0 ? 0xFF2F8F5B : 0xFFB77A42;
                fixture.setRGB(x, y, color);
            }
        }

        byte[] png;
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            if (!ImageIO.write(fixture, "png", output)) {
                return false;
            }
            png = output.toByteArray();
        } catch (IOException error) {
            return false;
        }

        Output result = process(png);
        Output unreadable = process(new byte[]{1, 2, 3, 4});
        return result.usable()
                && result.route() != Route.FALLBACK_UNREADABLE
                && unreadable.route() == Route.FALLBACK_UNREADABLE
                && unreadable.sprite() == null;
    }

    /** Verifies that every route returns the Visual Architect's selected native size. */
    public static boolean selfTestNativeResolution() {
        BufferedImage fixture = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);
        for (int y = 16; y < 112; y++) {
            for (int x = 16; x < 112; x++) {
                int color = ((x / 8) + (y / 8)) % 2 == 0 ? 0xFF2F8F5B : 0xFFB77A42;
                fixture.setRGB(x, y, color);
            }
        }

        byte[] png;
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            if (!ImageIO.write(fixture, "png", output)) return false;
            png = output.toByteArray();
        } catch (IOException error) {
            return false;
        }

        for (int size : new int[]{16, 24, 32}) {
            Output selected = process(png, size);
            if (!selected.usable()
                    || selected.sprite().getWidth() != size
                    || selected.sprite().getHeight() != size) return false;
        }
        return true;
    }
}
