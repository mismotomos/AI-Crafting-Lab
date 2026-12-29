package com.watermelon0117.aicraft.common;

import com.watermelon0117.aicraft.blockentities.AIBlockEntity;
import com.watermelon0117.aicraft.blocks.AIBlockHardness;
import com.watermelon0117.aicraft.blocks.AIBlockLight;
import com.watermelon0117.aicraft.blocks.AIBlockTransparency;
import com.watermelon0117.aicraft.blocks.AIBlockSound;
import com.watermelon0117.aicraft.blocks.AIBlockTool;
import com.watermelon0117.aicraft.blocks.AIPlacedBlock;
import com.watermelon0117.aicraft.blocks.AIBlockShape;
import com.watermelon0117.aicraft.blocks.PlantBounds;
import com.watermelon0117.aicraft.common.BlockFaces;
import com.watermelon0117.aicraft.gpt.GeneratedBlock;
import com.watermelon0117.aicraft.gpt.BlockOutputIntent;
import com.watermelon0117.aicraft.gpt.RuntimeImplementationCatalog;
import java.util.regex.Pattern;
import com.watermelon0117.aicraft.init.BlockInit;
import com.watermelon0117.aicraft.items.AIBlockItem;
import com.watermelon0117.aicraft.network.CAddBlockTexturePacket;
import com.watermelon0117.aicraft.network.PacketHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;

import java.io.IOException;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;

/** Saves and installs one generated block item on the server thread. */
public final class AIBlockInstaller {
    private static final Pattern SAFE_ID = Pattern.compile("[a-z0-9_]{1,64}");
    private AIBlockInstaller() {
    }

    /**
     * Convert an AI display-derived identifier into a safe registry/texture path.
     * Keep the original display name unchanged; registry paths must be lowercase
     * ASCII and may contain only letters, digits and underscores.
     */
    public static String normalizeGeneratedBlockId(String rawId) {
        if (rawId == null || rawId.isBlank()) return "";
        String lower = rawId.toLowerCase(Locale.ROOT);
        StringBuilder safe = new StringBuilder(Math.min(lower.length(), 64));
        boolean separatorPending = false;
        for (int i = 0; i < lower.length(); i++) {
            char ch = lower.charAt(i);
            boolean allowed = ch >= 'a' && ch <= 'z' || ch >= '0' && ch <= '9';
            if (allowed) {
                if (separatorPending && safe.length() > 0 && safe.length() < 64) safe.append('_');
                separatorPending = false;
                if (safe.length() < 64) safe.append(ch);
            } else {
                separatorPending = safe.length() > 0;
            }
        }
        while (!safe.isEmpty() && safe.charAt(safe.length() - 1) == '_') {
            safe.setLength(safe.length() - 1);
        }
        return safe.toString();
    }

    /** Source-level regression test for display names passed as generated IDs. */
    public static boolean selfTestGeneratedBlockIdNormalization() {
        String normalized = normalizeGeneratedBlockId("Compressed Dirt-v3-7d3b948e");
        return "compressed_dirt_v3_7d3b948e".equals(normalized)
                && SAFE_ID.matcher(normalized).matches()
                && normalizeGeneratedBlockId("###").isEmpty();
    }

    public static ItemStack install(String id, String name, GeneratedBlock block) throws IOException {
        String safeId = normalizeGeneratedBlockId(id);
        if (!SAFE_ID.matcher(safeId).matches()) {
            throw new IllegalArgumentException("Generated block ID could not be normalized safely: " + id);
        }
        BlockTextureStore.save(FileUtil.getBlockTextureFolder(), safeId, block.faces());
        PacketHandler.sendToAllClients(new CAddBlockTexturePacket(safeId, block.faces()));

        PlantBounds plantBounds = block.shape() == AIBlockShape.CROSS
                ? block.faces().plantBounds() : null;
        AIBlockHardness hardness = block.hardness();
        ItemStack stack = BlockInit.itemFor(block.shape()).makeStack(
                safeId, name, block.tool(), hardness, block.light(), block.sound(), block.soundOf(),
                block.flammable(), block.transparency(), plantBounds,
                block.shape() == AIBlockShape.CROSS ? block.attach() : null);
        applyMechanicStatus(stack, name, block);
        return stack;
    }

    /**
     * The generated block adapter implements only the listed block properties.
     * Requests for unrelated machine/storage/energy behavior must not be
     * reported as verified merely because the AI drew a machine-like texture.
     */
    private static void applyMechanicStatus(ItemStack stack, String name, GeneratedBlock block) {
        String concept = normalize(name);
        List<String> verified = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        boolean required = false;

        String templateRegistryId = block.templateRegistryId() == null ? "" : block.templateRegistryId();
        RuntimeImplementationCatalog.BlockDescriptor selectedTemplate = templateRegistryId.isBlank()
                ? null : RuntimeImplementationCatalog.findBlock(templateRegistryId).orElse(null);
        if (!templateRegistryId.isBlank() && selectedTemplate == null) {
            required = true;
            missing.add("UNKNOWN — selected block template is no longer present in the registry");
        } else if (selectedTemplate != null) {
            String templateFailure = BlockOutputIntent.templateCompatibilityFailure(selectedTemplate, block.shape());
            if (!templateFailure.isBlank()) {
                required = true;
                missing.add(templateFailure);
            } else {
                String propertyMismatch = templatePropertyMismatch(selectedTemplate, block);
                if (propertyMismatch.isBlank()) {
                    verified.add("Selected block template " + templateRegistryId
                            + " has matching supported native properties on this new AICraft output");
                } else {
                    required = true;
                    missing.add("MISSING — the fresh AICraft block does not match selected template properties: "
                            + propertyMismatch);
                }
            }
        }

        // Placeability is the base contract of every generated block, not an
        // optional mechanic inferred from the result's name. Verify the exact
        // fresh BlockItem that will enter the result slot.
        required = true;
        boolean realPlaceableOutput = stack.getItem() instanceof AIBlockItem blockItem
                && blockItem.getBlock() instanceof AIPlacedBlock;
        if (realPlaceableOutput) {
            verified.add("Fresh AICraft BlockItem uses a registered AIPlacedBlock implementation and can be placed");
        } else {
            missing.add("MISSING — the generated result is not a placeable fresh AICraft BlockItem");
        }

        if (containsAny(concept, "light", "lamp", "glow", "illuminat", "свет", "ламп", "свеч")) {
            required = true;
            if (block.light() != AIBlockLight.NONE) verified.add("Emits " + block.light().getSerializedName() + " light");
            else missing.add("Light emission was requested but the selected block has no light output");
        }
        if (containsAny(concept, "transparent", "glass", "see through", "seethrough", "прозрач", "стекл")) {
            required = true;
            if (block.transparency() != AIBlockTransparency.OPAQUE) verified.add("Has " + block.transparency().getSerializedName() + " transparency");
            else missing.add("Transparency was requested but the selected block is opaque");
        }
        if (containsAny(concept, "flammable", "burnable", "combustible", "горюч", "воспламен")) {
            required = true;
            if (block.flammable()) verified.add("Flammable block behavior is enabled");
            else missing.add("Flammability was requested but is disabled");
        }
        if (containsAny(concept, "unbreakable", "indestructible", "неразруш", "непробиваем")) {
            required = true;
            if (block.hardness() == AIBlockHardness.UNBREAKABLE) verified.add("Unbreakable hardness is enabled");
            else missing.add("Unbreakable behavior was requested but hardness is not unbreakable");
        }
        if (containsAny(concept, "pickaxe", "кирк")) {
            required = true;
            if (block.tool().name().equals("PICKAXE")) verified.add("Pickaxe mining requirement is configured");
            else missing.add("Pickaxe mining requirement was requested but another tool is configured");
        }
        if (containsAny(concept, "axe", "топор")) {
            required = true;
            if (block.tool().name().equals("AXE")) verified.add("Axe mining requirement is configured");
            else missing.add("Axe mining requirement was requested but another tool is configured");
        }
        if (containsAny(concept, "shovel", "лопат")) {
            required = true;
            if (block.tool().name().equals("SHOVEL")) verified.add("Shovel mining requirement is configured");
            else missing.add("Shovel mining requirement was requested but another tool is configured");
        }
        if (containsAny(concept, "storage", "container", "inventory", "chest", "хранилищ", "контейнер", "инвентар", "сундук")) {
            required = true;
            missing.add("This generated block has no inventory or storage implementation");
        }
        if (containsAny(concept, "machine", "generator", "processor", "pump", "conveyor", "redstone",
                "automation", "automated", "машин", "генератор", "процессор", "насос", "конвейер", "редстоун", "автомат")) {
            required = true;
            missing.add("This generated block has no automation or redstone logic");
        }
        if (containsAny(concept, "energy", "battery", "power", "powercell", "electric",
                "энерг", "батар", "аккумулятор", "электр")) {
            required = true;
            missing.add("This generated block has no energy capability");
        }
        if (containsAny(concept, "teleport", "teleporter", "телепорт", "flight", "flying", "летать", "полет")) {
            required = true;
            missing.add("This generated block has no teleportation or flight behavior");
        }

        boolean mechanicVerified = required && missing.isEmpty() && !verified.isEmpty();
        boolean hasKnownMissing = missing.stream().anyMatch(reason -> reason.startsWith("MISSING"));
        boolean mechanicUnknown = !mechanicVerified && !hasKnownMissing
                && missing.stream().anyMatch(reason -> reason.startsWith("UNKNOWN"));
        String properties = "Placeable " + block.shape().name().toLowerCase(Locale.ROOT)
                + " block; mining tool=" + block.tool().getSerializedName()
                + "; hardness=" + block.hardness().getSerializedName()
                + "; light=" + block.light().getSerializedName()
                + "; sound=" + block.sound().getSerializedName()
                + "; flammable=" + block.flammable()
                + "; transparency=" + block.transparency().getSerializedName();
        String description = required
                ? mechanicVerified ? String.join(" · ", verified)
                    : (verified.isEmpty() ? "" : "Verified: " + String.join(" · ", verified) + " · ")
                            + (missing.isEmpty() ? "No confirmed failure details." : "Required but not verified: " + String.join(" · ", missing))
                : properties;

        CompoundTag root = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag data = root.getCompound(AIBlockEntity.DATA_KEY);
        data.putString("templateRegistryId", templateRegistryId);
        data.putString("templateJavaClass", selectedTemplate == null ? "" : selectedTemplate.javaClass());
        data.putString("outputAdapterId", "aicraft:dynamic_block");
        data.putString("outputKind", "block");
        data.putBoolean("mechanicRequired", required);
        data.putBoolean("mechanicVerified", mechanicVerified);
        data.putString("mechanicStatus", !required ? "not_required"
                : mechanicVerified ? "verified" : mechanicUnknown ? "unknown" : "missing");
        data.putString("mechanicDescription", required && mechanicVerified ? description : "");
        data.putString("mechanicFailureReason", required && !mechanicVerified ? description : "");
        root.put(AIBlockEntity.DATA_KEY, data);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(root));

        Component nameComponent = Component.literal(name == null ? "" : name);
        if (required && !mechanicVerified) {
            nameComponent = nameComponent.copy().withStyle(mechanicUnknown ? ChatFormatting.YELLOW : ChatFormatting.RED);
        }
        stack.set(DataComponents.CUSTOM_NAME, nameComponent);
        ChatFormatting color = !required ? ChatFormatting.GRAY
                : mechanicVerified ? ChatFormatting.GREEN
                : mechanicUnknown ? ChatFormatting.YELLOW : ChatFormatting.RED;
        String statusLabel = !required ? "AICraft: Block properties - "
                : mechanicVerified ? "AICraft: Verified - "
                : mechanicUnknown ? "AICraft: UNKNOWN - " : "AICraft: MISSING - ";
        ItemLore lore = ItemLore.EMPTY.withLineAdded(
                Component.literal(statusLabel + trimLore(description)).withStyle(color));
        stack.set(DataComponents.LORE, lore);
    }

    /** Compares only properties the generic AICraft block adapter really supports. */
    private static String templatePropertyMismatch(
            RuntimeImplementationCatalog.BlockDescriptor template, GeneratedBlock output) {
        BlockState source = template.block().defaultBlockState();
        List<String> mismatches = new ArrayList<>();
        AIBlockTool expectedTool = AIBlockTool.of(source);
        AIBlockHardness expectedHardness = AIBlockHardness.nearest(
                source.getDestroySpeed(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
        AIBlockLight expectedLight = AIBlockLight.nearest(source.getLightEmission());
        AIBlockSound expectedSound = AIBlockSound.of(source.getSoundType());
        boolean expectedFlammable = source.getFlammability(
                EmptyBlockGetter.INSTANCE, BlockPos.ZERO, net.minecraft.core.Direction.UP) > 0;

        if (output.tool() != expectedTool) mismatches.add("tool expected " + expectedTool + " but got " + output.tool());
        if (output.hardness() != expectedHardness) {
            mismatches.add("hardness expected " + expectedHardness + " but got " + output.hardness());
        }
        if (output.light() != expectedLight) mismatches.add("light expected " + expectedLight + " but got " + output.light());
        if (output.sound() != expectedSound) mismatches.add("sound expected " + expectedSound + " but got " + output.sound());
        if (output.flammable() != expectedFlammable) {
            mismatches.add("flammability expected " + expectedFlammable + " but got " + output.flammable());
        }
        return String.join("; ", mismatches);
    }

    /**
     * Exercises the generated-block mechanic rules without saving textures or
     * placing anything in the world. Called by the in-game block self-test.
     */
    public static boolean selfTestMechanicStatus() {
        try {
            BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    image.setRGB(x, y, 0xFF5A8C63);
                }
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            if (!ImageIO.write(image, "png", out)) return false;
            byte[] face = out.toByteArray();
            BlockFaces faces = BlockFaces.of("material", face, face, face).validated();

            GeneratedBlock brightLamp = new GeneratedBlock(
                    AIBlockShape.CUBE, AIBlockTool.NONE, AIBlockHardness.NORMAL,
                    AIBlockLight.BRIGHT, AIBlockSound.STONE, null, false,
                    AIBlockTransparency.OPAQUE, 1, false, null, faces);
            ItemStack verifiedStack = BlockInit.itemFor(AIBlockShape.CUBE).makeStack(
                    "debug_lamp", "Bright Lamp", brightLamp.tool(), brightLamp.hardness(),
                    brightLamp.light(), brightLamp.sound(), null, false,
                    brightLamp.transparency(), null, null);
            applyMechanicStatus(verifiedStack, "Bright Lamp", brightLamp);
            CompoundTag verifiedData = verifiedStack.getOrDefault(
                    DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getCompound(AIBlockEntity.DATA_KEY);
            boolean lightVerified = "verified".equals(verifiedData.getString("mechanicStatus"))
                    && verifiedData.getString("mechanicDescription").contains("light");

            GeneratedBlock plainBlock = new GeneratedBlock(
                    AIBlockShape.CUBE, AIBlockTool.NONE, AIBlockHardness.NORMAL,
                    AIBlockLight.NONE, AIBlockSound.STONE, null, false,
                    AIBlockTransparency.OPAQUE, 1, false, null, faces);
            ItemStack machineStack = BlockInit.itemFor(AIBlockShape.CUBE).makeStack(
                    "debug_machine", "Battery Storage Machine", plainBlock.tool(), plainBlock.hardness(),
                    plainBlock.light(), plainBlock.sound(), null, false,
                    plainBlock.transparency(), null, null);
            applyMechanicStatus(machineStack, "Battery Storage Machine", plainBlock);
            CompoundTag machineData = machineStack.getOrDefault(
                    DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getCompound(AIBlockEntity.DATA_KEY);
            boolean unsupportedMissing = "missing".equals(machineData.getString("mechanicStatus"))
                    && machineData.getString("mechanicFailureReason").contains("storage")
                    && machineData.getString("mechanicFailureReason").contains("energy");

            ItemStack flightStack = BlockInit.itemFor(AIBlockShape.CUBE).makeStack(
                    "debug_flight", "Flight Platform", plainBlock.tool(), plainBlock.hardness(),
                    plainBlock.light(), plainBlock.sound(), null, false,
                    plainBlock.transparency(), null, null);
            applyMechanicStatus(flightStack, "Flight Platform", plainBlock);
            CompoundTag flightData = flightStack.getOrDefault(
                    DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getCompound(AIBlockEntity.DATA_KEY);
            boolean noLightFalsePositive = !flightData.getString("mechanicFailureReason").contains("Light emission");

            boolean placeabilityVerified = "verified".equals(verifiedData.getString("mechanicStatus"))
                    && verifiedData.getBoolean("mechanicRequired")
                    && verifiedData.getString("mechanicDescription").contains("can be placed");

            GeneratedBlock matchingStone = BlockOutputIntent.applyTemplateProperties(
                    new GeneratedBlock(AIBlockShape.CUBE, AIBlockTool.NONE, AIBlockHardness.SOFT,
                            AIBlockLight.NONE, AIBlockSound.WOOD, null, false,
                            AIBlockTransparency.OPAQUE, 1, false, null, faces, ""),
                    "minecraft:stone");
            ItemStack matchingStoneStack = BlockInit.itemFor(matchingStone.shape()).makeStack(
                    "debug_matching_stone", "Debug Matching Stone", matchingStone.tool(),
                    matchingStone.hardness(), matchingStone.light(), matchingStone.sound(),
                    matchingStone.soundOf(), matchingStone.flammable(), matchingStone.transparency(), null, null);
            applyMechanicStatus(matchingStoneStack, "Debug Matching Stone", matchingStone);
            CompoundTag matchingStoneData = matchingStoneStack.getOrDefault(
                    DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getCompound(AIBlockEntity.DATA_KEY);
            boolean exactTemplatePropertiesVerified = "verified".equals(matchingStoneData.getString("mechanicStatus"))
                    && matchingStoneData.getString("templateRegistryId").equals("minecraft:stone")
                    && matchingStoneData.getString("mechanicDescription").contains("native properties");

            GeneratedBlock mismatchedStone = new GeneratedBlock(
                    AIBlockShape.CUBE, AIBlockTool.NONE, AIBlockHardness.SOFT,
                    AIBlockLight.NONE, AIBlockSound.WOOD, null, false,
                    AIBlockTransparency.OPAQUE, 1, false, null, faces, "minecraft:stone");
            ItemStack mismatchedStoneStack = BlockInit.itemFor(mismatchedStone.shape()).makeStack(
                    "debug_mismatched_stone", "Debug Mismatched Stone", mismatchedStone.tool(),
                    mismatchedStone.hardness(), mismatchedStone.light(), mismatchedStone.sound(),
                    null, mismatchedStone.flammable(), mismatchedStone.transparency(), null, null);
            applyMechanicStatus(mismatchedStoneStack, "Debug Mismatched Stone", mismatchedStone);
            CompoundTag mismatchedStoneData = mismatchedStoneStack.getOrDefault(
                    DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getCompound(AIBlockEntity.DATA_KEY);
            boolean mismatchedTemplateStaysRed = "missing".equals(mismatchedStoneData.getString("mechanicStatus"))
                    && mismatchedStoneData.getString("mechanicFailureReason").contains("tool expected");

            boolean missingTemplateMechanicsRemainRed = "missing".equals(machineData.getString("mechanicStatus"))
                    && machineData.getString("mechanicFailureReason").contains("can be placed")
                    && machineData.getString("mechanicFailureReason").contains("storage");
            return lightVerified && unsupportedMissing && noLightFalsePositive
                    && placeabilityVerified && missingTemplateMechanicsRemainRed
                    && exactTemplatePropertiesVerified && mismatchedTemplateStaysRed;
        } catch (RuntimeException | IOException error) {
            return false;
        }
    }

    private static String normalize(String value) {
        if (value == null) return "";
        return value.toLowerCase(Locale.ROOT).replace('ё', 'е')
                .replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
    }

    /**
     * Match whole words or inflected word prefixes, not arbitrary substrings.
     * This prevents e.g. "flight" from accidentally requesting light emission.
     */
    private static boolean containsAny(String text, String... tokens) {
        if (text == null || text.isBlank()) return false;
        String[] words = text.split("\\s+");
        for (String token : tokens) {
            String normalizedToken = normalize(token);
            if (normalizedToken.isEmpty()) continue;
            if (normalizedToken.indexOf(' ') >= 0) {
                if ((" " + text + " ").contains(" " + normalizedToken + " ")) return true;
                continue;
            }
            for (String word : words) {
                if (word.equals(normalizedToken) || word.startsWith(normalizedToken)) return true;
            }
        }
        return false;
    }

    private static String trimLore(String value) {
        if (value == null || value.isBlank()) return "No block mechanics available.";
        String compact = value.replace('\n', ' ').trim();
        return compact.length() > 220 ? compact.substring(0, 217) + "..." : compact;
    }
}
