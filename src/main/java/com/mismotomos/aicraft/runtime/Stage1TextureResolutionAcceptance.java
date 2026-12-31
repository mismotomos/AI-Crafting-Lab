package com.mismotomos.aicraft.runtime;

import com.watermelon0117.aicraft.common.FileUtil;
import com.watermelon0117.aicraft.gpt.GeneratedItem;
import com.watermelon0117.aicraft.gpt.opanai.ItemResult;
import com.watermelon0117.aicraft.items.MainItem;
import com.watermelon0117.aicraft.network.SSelectIdeaPacket;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Opt-in exact 16/24/32 Visual Architect texture CREATE/save/second-process-RELOAD.
 * The fixture uses the same item output factory, production texture helper, world
 * texture folder and login packet path as ordinary generated items.
 */
public final class Stage1TextureResolutionAcceptance {
    private static final String JVM_PROPERTY = Stage1UtilityAttributeAcceptance.JVM_PROPERTY;
    public static final String TEXTURE_PREFIX = "stage1_texture_resolution_";

    private Stage1TextureResolutionAcceptance() {
    }

    public static void run(ServerLevel level) {
        if (!Boolean.getBoolean(JVM_PROPERTY)) return;
        Stage1TextureResolutionProofData proof = Stage1TextureResolutionProofData.get(level);
        switch (proof.phase()) {
            case "EMPTY" -> create(proof);
            case "CREATED" -> verifyReload(proof);
            case "VERIFIED" -> System.out.println(
                    "[AICRAFT_STAGE1_TEXTURE] ALREADY_VERIFIED 16x16/24x24/32x32 files and output metadata are intact.");
            default -> throw new IllegalStateException(
                    "Visual Architect texture proof has an unknown SavedData state: " + proof.phase());
        }
    }

    private static void create(Stage1TextureResolutionProofData proof) {
        ItemStack output16 = createOutput(16,
                "Default Minecraft inventory-scale 16x16 icon.");
        ItemStack output24 = createOutput(24,
                "The long, narrow object silhouette loses an important structural pixel row at 16x16.");
        ItemStack output32 = createOutput(32,
                "The requested tall, layered silhouette needs additional pixels to remain recognizable.");

        verifyOutput(output16, 16);
        verifyOutput(output24, 24);
        verifyOutput(output32, 32);
        proof.created(output16, output24, output32);

        System.out.println("[AICRAFT_STAGE1_TEXTURE] CREATE_PASS"
                + " size16=16x16 size24=24x24 size32=32x32"
                + " storage=world/aicraft/textures"
                + " persistence=SavedData");
    }

    private static void verifyReload(Stage1TextureResolutionProofData proof) {
        verifyOutput(proof.output16(), 16);
        verifyOutput(proof.output24(), 24);
        verifyOutput(proof.output32(), 32);
        proof.verified();
        System.out.println("[AICRAFT_STAGE1_TEXTURE] RELOAD_PASS"
                + " size16=16x16 size24=24x24 size32=32x32"
                + " metadata=PASS fileHash=PASS dimensions=PASS");
    }

    private static ItemStack createOutput(int resolution, String rationale) {
        String id = TEXTURE_PREFIX + resolution;
        ItemResult design = new ItemResult();
        design.implementation_type = "item";
        design.implementation_id = "minecraft:paper";
        design.item_class = "minecraft:paper";
        design.texture_resolution = resolution;
        design.texture_resolution_reason = rationale;

        ItemStack output = GeneratedItem.makeItem(
                design, id, "Stage1 Visual Architect " + resolution, null);
        byte[] canonicalPng = SSelectIdeaPacket.applyGeneratedTexture(output, id, sourcePng());
        if (output.isEmpty() || !MainItem.isMainItem(output) || !id.equals(MainItem.getID(output))) {
            throw new IllegalStateException("Visual Architect did not create a fresh AICraft result for size " + resolution);
        }
        if (!sha256(canonicalPng).equals(MainItem.getAICraftData(output).getString("textureHash"))) {
            throw new IllegalStateException("Visual Architect output SHA-256 metadata mismatch for size " + resolution);
        }
        return output;
    }

    private static void verifyOutput(ItemStack output, int expectedResolution) {
        String id = TEXTURE_PREFIX + expectedResolution;
        if (output == null || output.isEmpty() || !MainItem.isMainItem(output)) {
            throw new IllegalStateException("Saved Visual Architect result is not a generated AICraft item for " + id);
        }

        CompoundTag data = MainItem.getAICraftData(output);
        File textureFile = new File(FileUtil.getTextureFolder(), id + ".png");
        if (!textureFile.isFile()) {
            throw new IllegalStateException("Canonical Visual Architect texture file is missing: " + textureFile);
        }

        try {
            byte[] png = Files.readAllBytes(textureFile.toPath());
            BufferedImage image;
            try (ByteArrayInputStream input = new ByteArrayInputStream(png)) {
                image = ImageIO.read(input);
            }
            String actualHash = sha256(png);
            String storedHash = data.getString("textureHash");
            int selected = data.getInt("textureResolution");
            String reason = data.getString("textureResolutionReason");

            if (image == null
                    || image.getWidth() != expectedResolution
                    || image.getHeight() != expectedResolution
                    || selected != expectedResolution
                    || data.getInt("textureResolutionApplied") != expectedResolution
                    || data.getInt("textureWidth") != expectedResolution
                    || data.getInt("textureHeight") != expectedResolution
                    || !id.equals(data.getString("textureId"))
                    || !"APPLIED".equals(data.getString("textureResolutionStatus"))
                    || reason.isBlank()
                    || !actualHash.equals(storedHash)) {
                throw new IllegalStateException("Visual Architect metadata/file dimension/hash mismatch for "
                        + id + ": " + data);
            }
        } catch (IOException error) {
            throw new IllegalStateException("Could not read the saved Visual Architect texture: " + id, error);
        }
    }

    private static byte[] sourcePng() {
        BufferedImage image = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        try {
            graphics.setColor(new Color(0xFF3B82A0, true));
            graphics.fillRect(48, 12, 32, 104);
            graphics.setColor(new Color(0xFFE0B34D, true));
            graphics.fillRect(24, 40, 80, 48);
            graphics.setColor(new Color(0xFF263B59, true));
            graphics.fillRect(56, 20, 16, 88);
            graphics.setColor(new Color(0xFF77C58A, true));
            graphics.fillRect(32, 48, 64, 32);
        } finally {
            graphics.dispose();
        }
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            if (!ImageIO.write(image, "png", output)) {
                throw new IllegalStateException("Could not encode the deterministic Visual Architect fixture PNG.");
            }
            return output.toByteArray();
        } catch (IOException error) {
            throw new IllegalStateException("Could not encode the deterministic Visual Architect fixture PNG.", error);
        }
    }

    private static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException("SHA-256 is required for Visual Architect texture provenance.", error);
        }
    }
}
