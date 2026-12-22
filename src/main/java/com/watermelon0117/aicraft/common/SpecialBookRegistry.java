package com.watermelon0117.aicraft.common;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * Exact-ID allowlist for a modpack's special/turquoise modifier books.
 * No texture, colour, or display-name heuristics are used.
 */
public final class SpecialBookRegistry {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Set<String> REGISTERED_IDS = new TreeSet<>();
    private static boolean loaded;

    private SpecialBookRegistry() {
    }

    private static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve("aicraft-special-books.json");
    }

    private static synchronized void ensureLoaded() {
        if (loaded) return;
        loaded = true;

        Path file = file();
        if (!Files.isRegularFile(file)) return;

        try {
            JsonElement parsed = JsonParser.parseString(Files.readString(file));
            if (!parsed.isJsonObject()) return;
            JsonElement values = parsed.getAsJsonObject().get("modifiers");
            if (values == null || !values.isJsonArray()) return;

            for (JsonElement value : values.getAsJsonArray()) {
                if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) continue;
                String rawId = value.getAsString().trim();
                ResourceLocation id = ResourceLocation.tryParse(rawId);
                if (id != null && BuiltInRegistries.ITEM.containsKey(id)) {
                    REGISTERED_IDS.add(id.toString());
                }
            }
        } catch (IOException | RuntimeException error) {
            System.err.println("[AICraft] Could not read special-book config: " + error.getMessage());
        }
    }

    private static synchronized void save() throws IOException {
        JsonObject root = new JsonObject();
        root.addProperty("format", 1);
        JsonArray values = new JsonArray();
        for (String id : REGISTERED_IDS) values.add(id);
        root.add("modifiers", values);

        Path file = file();
        Files.createDirectories(file.getParent());
        Files.writeString(file, GSON.toJson(root));
    }

    public static synchronized boolean isModifier(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        ensureLoaded();
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id != null && REGISTERED_IDS.contains(id.toString());
    }

    /**
     * Registers the exact registry identity of the held item and persists it
     * for this game/server installation. The caller must pass the real stack.
     */
    public static synchronized boolean register(ItemStack stack) throws IOException {
        if (stack == null || stack.isEmpty()) return false;
        ensureLoaded();
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) return false;
        if (!REGISTERED_IDS.add(id.toString())) return false;
        try {
            save();
            return true;
        } catch (IOException error) {
            REGISTERED_IDS.remove(id.toString());
            throw error;
        }
    }

    public static synchronized boolean unregister(ItemStack stack) throws IOException {
        if (stack == null || stack.isEmpty()) return false;
        ensureLoaded();
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (id == null || !REGISTERED_IDS.remove(id.toString())) return false;
        try {
            save();
            return true;
        } catch (IOException error) {
            REGISTERED_IDS.add(id.toString());
            throw error;
        }
    }

    public static synchronized List<String> registeredIds() {
        ensureLoaded();
        return new ArrayList<>(REGISTERED_IDS);
    }

    public static synchronized Path configPath() {
        return file();
    }
}
