package com.watermelon0117.aicraft.gpt;

import com.watermelon0117.aicraft.blocks.AIBlockAttach;
import com.watermelon0117.aicraft.blocks.AIBlockHardness;
import com.watermelon0117.aicraft.blocks.AIBlockLight;
import com.watermelon0117.aicraft.blocks.AIBlockShape;
import com.watermelon0117.aicraft.blocks.AIBlockSound;
import com.watermelon0117.aicraft.blocks.AIBlockTool;
import com.watermelon0117.aicraft.blocks.AIBlockTransparency;
import com.watermelon0117.aicraft.common.BlockFaces;

import java.util.Base64;
import java.util.Locale;

public record GeneratedBlock(
        AIBlockShape shape,
        AIBlockTool tool,
        AIBlockHardness hardness,
        AIBlockLight light,
        AIBlockSound sound,
        String soundOf,
        boolean flammable,
        AIBlockTransparency transparency,
        int count,
        boolean shapeless,
        AIBlockAttach attach,
        BlockFaces faces,
        String templateRegistryId,
        String visualDescription
) implements GeneratedResult {
    public GeneratedBlock {
        templateRegistryId = templateRegistryId == null ? "" : templateRegistryId;
        visualDescription = visualDescription == null ? "" : visualDescription.trim();
        if (visualDescription.length() > 384) visualDescription = visualDescription.substring(0, 384);
    }

    /** Source-compatible constructor for the previous canonical record shape. */
    public GeneratedBlock(
            AIBlockShape shape, AIBlockTool tool, AIBlockHardness hardness, AIBlockLight light,
            AIBlockSound sound, String soundOf, boolean flammable, AIBlockTransparency transparency,
            int count, boolean shapeless, AIBlockAttach attach, BlockFaces faces, String templateRegistryId) {
        this(shape, tool, hardness, light, sound, soundOf, flammable, transparency,
                count, shapeless, attach, faces, templateRegistryId, "");
    }

    public GeneratedBlock(
            AIBlockShape shape, AIBlockTool tool, AIBlockHardness hardness, AIBlockLight light,
            AIBlockSound sound, String soundOf, boolean flammable, AIBlockTransparency transparency,
            int count, boolean shapeless, AIBlockAttach attach, BlockFaces faces) {
        this(shape, tool, hardness, light, sound, soundOf, flammable, transparency,
                count, shapeless, attach, faces, "", "");
    }

    public GeneratedBlock withTemplateRegistryId(String registryId) {
        return new GeneratedBlock(shape, tool, hardness, light, sound, soundOf, flammable,
                transparency, count, shapeless, attach, faces,
                registryId == null ? "" : registryId, visualDescription);
    }
    public GeneratedBlock withVisualDescription(String description) {
        return new GeneratedBlock(shape, tool, hardness, light, sound, soundOf, flammable,
                transparency, count, shapeless, attach, faces, templateRegistryId,
                description == null ? "" : description);
    }
    private static final int MAX_COUNT = 64;

    public static GeneratedBlock fromResponse(GeneratedResult.Response response) {
        AIBlockShape shape = AIBlockShape.fromModel(response.model());
        AIBlockTool tool = parse("tool", response.tool(), AIBlockTool.class);
        AIBlockHardness hardness = parse("hardness", response.hardness(), AIBlockHardness.class);
        AIBlockLight light = parse("light", response.light(), AIBlockLight.class);
        AIBlockSound sound = parse("sound", response.sound(), AIBlockSound.class);

        if (response.flammable() == null) {
            throw new IllegalArgumentException("The block plan has no flammable value.");
        }
        int count = response.count() == null ? 1 : response.count();
        if (count < 1 || count > MAX_COUNT) {
            throw new IllegalArgumentException("The block plan count is outside 1.." + MAX_COUNT + ".");
        }

        BlockFaces faces = shape == AIBlockShape.CROSS
                ? BlockFaces.ofCross(decodeRequired(response.texture(), "plant texture")).validatedCross()
                : BlockFaces.of(response.kind(),
                    decodeRequired(response.top(), "top face"),
                    decodeRequired(response.front(), "front face"),
                    decodeRequired(response.side(), "side face")).validated();
        AIBlockTransparency transparency = shape == AIBlockShape.CROSS
                ? AIBlockTransparency.OPAQUE : faces.transparency();
        AIBlockAttach attach = shape == AIBlockShape.CROSS
                ? parse("attach", response.attach(), AIBlockAttach.class) : AIBlockAttach.BELOW;

        return new GeneratedBlock(shape, tool, hardness, light, sound, null,
                response.flammable(), transparency, count, Boolean.TRUE.equals(response.shapeless()),
                attach, faces);
    }

    private static byte[] decodeRequired(String encoded, String field) {
        if (encoded == null || encoded.isBlank()) {
            throw new IllegalArgumentException("The block plan is missing " + field + ".");
        }
        try {
            return Base64.getDecoder().decode(encoded);
        } catch (IllegalArgumentException error) {
            throw new IllegalArgumentException("The block plan contains invalid base64 for " + field + ".", error);
        }
    }

    private static <E extends Enum<E>> E parse(String field, String value, Class<E> type) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("The block plan has no " + field + ".");
        }
        try {
            return Enum.valueOf(type, value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException error) {
            throw new IllegalArgumentException("The block plan has an unknown " + field + ": " + value, error);
        }
    }
}
