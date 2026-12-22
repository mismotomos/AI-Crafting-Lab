package com.watermelon0117.aicraft.common;

import com.watermelon0117.aicraft.blocks.AIBlockHardness;
import com.watermelon0117.aicraft.blocks.AIBlockLight;
import com.watermelon0117.aicraft.blocks.AIBlockTransparency;
import com.watermelon0117.aicraft.blocks.AIBlockShape;
import com.watermelon0117.aicraft.blocks.PlantBounds;
import com.watermelon0117.aicraft.gpt.GeneratedBlock;
import java.util.regex.Pattern;
import com.watermelon0117.aicraft.init.BlockInit;
import com.watermelon0117.aicraft.network.CAddBlockTexturePacket;
import com.watermelon0117.aicraft.network.PacketHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Saves and installs one generated block item on the server thread. */
public final class AIBlockInstaller {
    private static final Pattern SAFE_ID = Pattern.compile("[a-z0-9_]{1,64}");
    private AIBlockInstaller() {
    }

    public static ItemStack install(String id, String name, GeneratedBlock block) throws IOException {
        if (id == null || !SAFE_ID.matcher(id).matches()) {
            throw new IllegalArgumentException("Unsafe generated block ID: " + id);
        }
        BlockTextureStore.save(FileUtil.getBlockTextureFolder(), id, block.faces());
        PacketHandler.sendToAllClients(new CAddBlockTexturePacket(id, block.faces()));

        PlantBounds plantBounds = block.shape() == AIBlockShape.CROSS
                ? block.faces().plantBounds() : null;
        AIBlockHardness hardness = block.hardness();
        ItemStack stack = BlockInit.itemFor(block.shape()).makeStack(
                id, name, block.tool(), hardness, block.light(), block.sound(), block.soundOf(),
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

        if (containsAny(concept, "light", "lamp", "glow", "illuminat", "свет", "ламп", "свеч")) {
            required = true;
            if (block.light() != AIBlockLight.NONE) verified.add("Emits " + block.light().getSerializedName() + " light");
            else missing.add("Light emission was requested but the selected block has no light output");
        }
        if (containsAny(concept, "transparent", "glass", "seethrough", "прозрач", "стекл")) {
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
                "машин", "генератор", "процессор", "насос", "конвейер", "редстоун")) {
            required = true;
            missing.add("This generated block has no automation or redstone logic");
        }
        if (containsAny(concept, "energy", "battery", "powercell", "энерг", "батар", "аккумулятор")) {
            required = true;
            missing.add("This generated block has no energy capability");
        }
        if (containsAny(concept, "teleport", "teleporter", "телепорт", "flight", "flying", "летать", "полет")) {
            required = true;
            missing.add("This generated block has no teleportation or flight behavior");
        }

        boolean mechanicVerified = required && missing.isEmpty();
        String properties = "Placeable " + block.shape().name().toLowerCase(Locale.ROOT)
                + " block; mining tool=" + block.tool().getSerializedName()
                + "; hardness=" + block.hardness().getSerializedName()
                + "; light=" + block.light().getSerializedName()
                + "; sound=" + block.sound().getSerializedName()
                + "; flammable=" + block.flammable()
                + "; transparency=" + block.transparency().getSerializedName();
        String description = required
                ? mechanicVerified ? String.join(" · ", verified) : String.join(" · ", missing)
                : properties;

        CompoundTag root = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag data = root.getCompound(AIBlockEntity.DATA_KEY);
        data.putBoolean("mechanicRequired", required);
        data.putBoolean("mechanicVerified", mechanicVerified);
        data.putString("mechanicStatus", !required ? "not_required" : mechanicVerified ? "verified" : "missing");
        data.putString("mechanicDescription", required && mechanicVerified ? description : "");
        data.putString("mechanicFailureReason", required && !mechanicVerified ? description : "");
        root.put(AIBlockEntity.DATA_KEY, data);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(root));

        Component nameComponent = Component.literal(name == null ? "" : name);
        if (required && !mechanicVerified) nameComponent = nameComponent.copy().withStyle(ChatFormatting.RED);
        stack.set(DataComponents.CUSTOM_NAME, nameComponent);
        ChatFormatting color = required
                ? mechanicVerified ? ChatFormatting.GREEN : ChatFormatting.RED
                : ChatFormatting.GRAY;
        ItemLore lore = ItemLore.EMPTY.withLineAdded(
                Component.literal((required
                        ? mechanicVerified ? "AICraft: Verified - " : "AICraft: MISSING - "
                        : "AICraft: Block properties - ") + trimLore(description)).withStyle(color));
        stack.set(DataComponents.LORE, lore);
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
