package com.watermelon0117.aicraft.common;

import com.watermelon0117.aicraft.items.MainItem;
import com.watermelon0117.aicraft.network.CSyncSpecialItemsPacket;
import com.watermelon0117.aicraft.network.PacketHandler;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Side-agnostic read/write API. Both sides keep items oldest-first internally;
 * list() exposes them newest-first for the creative tab.
 */
public final class SpecialItemManager {
    private final boolean isServer;

    SpecialItemManager(boolean isServer) {
        this.isServer = isServer;
    }

    public static SpecialItemManager get(Level level) {
        return level.isClientSide ? ClientSide.INSTANCE : ServerSide.INSTANCE;
    }

    public ItemStack getItem(String id) {
        ItemStack stack = backing().get(id);
        if (stack == null) {
            throw new IllegalArgumentException("SpecialItemManager: no generated item with ID " + id);
        }
        return stack.copy();
    }

    public boolean hasItem(String id) {
        return backing().containsKey(id);
    }

    /** Every generated item, newest first. */
    public List<ItemStack> list() {
        return newestFirst(backing());
    }

    /** A new ID is appended as newest; replacing an existing ID keeps its position. */
    public void put(ItemStack stack) {
        checkServer();
        if (stack == null || stack.isEmpty()) {
            throw new IllegalArgumentException("Cannot save an empty generated item.");
        }
        String id = MainItem.getID(stack);
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Generated item has no stable ID.");
        }
        backing().put(id, stack.copy());
        dirtyAndSync();
    }

    public void remove(String id) {
        checkServer();
        if (!backing().containsKey(id)) {
            throw new IllegalArgumentException("SpecialItemManager: no generated item with ID " + id);
        }
        backing().remove(id);
        dirtyAndSync();
    }

    private Map<String, ItemStack> backing() {
        return isServer ? ServerSide.data().data : ClientSide.CACHE;
    }

    private static List<ItemStack> newestFirst(Map<String, ItemStack> oldestFirst) {
        List<ItemStack> stacks = new ArrayList<>(oldestFirst.size());
        oldestFirst.values().forEach(stack -> stacks.add(stack.copy()));
        Collections.reverse(stacks);
        return Collections.unmodifiableList(stacks);
    }

    private void dirtyAndSync() {
        if (isServer) {
            ServerSide.data().setDirty();
            PacketHandler.sendSpecialItemsToAllClients(ServerSide.data().data);
        }
    }

    private void checkServer() {
        if (!isServer) {
            throw new UnsupportedOperationException("Cannot mutate SpecialItemManager on the client");
        }
    }

    public static final class ClientSide {
        private static final SpecialItemManager INSTANCE = new SpecialItemManager(false);
        /** Atomic immutable snapshot; LinkedHashMap preserves the server's saved order. */
        private static volatile Map<String, ItemStack> CACHE = Map.of();

        private ClientSide() {
        }

        public static void refill(Map<String, ItemStack> fresh) {
            applySync(fresh, true);
        }

        public static void applySync(Map<String, ItemStack> fresh, boolean replace) {
            Map<String, ItemStack> next = replace ? new LinkedHashMap<>() : new LinkedHashMap<>(CACHE);
            fresh.forEach((id, stack) -> {
                if (id != null && !id.isBlank() && stack != null && !stack.isEmpty()) {
                    next.put(id, stack.copy());
                }
            });
            CACHE = Collections.unmodifiableMap(next);
        }

        public static List<ItemStack> list() {
            return newestFirst(CACHE);
        }
    }

    public static final class ServerSide {
        private static SpecialItemManager INSTANCE;
        private static MinecraftServer SERVER;

        private ServerSide() {
        }

        public static void init(MinecraftServer server) {
            SERVER = server;
            INSTANCE = new SpecialItemManager(true);
        }

        public static GlobalData data() {
            if (SERVER == null) {
                throw new IllegalStateException("SpecialItemManager has not been initialized by the server.");
            }
            return GlobalData.get(SERVER);
        }
    }

    /** SavedData stored in the world data folder. */
    public static final class GlobalData extends SavedData {
        private static final String FILE_ID = "aicraft_special_items";
        private static final String TAG_KEY = "items";
        private static final String ORDER_KEY = "order";

        /** Server-thread-only insertion-ordered map, oldest first. */
        public final Map<String, ItemStack> data = new LinkedHashMap<>();

        private GlobalData() {
        }

        static GlobalData get(MinecraftServer server) {
            ServerLevel overworld = server.overworld();
            Path aicraftFolder = server.getWorldPath(LevelResource.ROOT).resolve("aicraft");
            return overworld.getDataStorage().computeIfAbsent(
                    new SavedData.Factory<>(
                            GlobalData::new,
                            (tag, registries) -> GlobalData.load(tag, registries, aicraftFolder)),
                    FILE_ID);
        }

        @Override
        public CompoundTag save(CompoundTag nbt, HolderLookup.Provider registries) {
            CompoundTag all = new CompoundTag();
            ListTag order = new ListTag();
            data.forEach((id, stack) -> {
                all.put(id, stack.saveOptional(registries));
                order.add(StringTag.valueOf(id));
            });
            nbt.put(TAG_KEY, all);
            nbt.put(ORDER_KEY, order);
            return nbt;
        }

        static GlobalData load(CompoundTag nbt, HolderLookup.Provider registries, Path aicraftFolder) {
            GlobalData loaded = new GlobalData();
            CompoundTag all = nbt.getCompound(TAG_KEY);
            ListTag order = nbt.getList(ORDER_KEY, Tag.TAG_STRING);
            List<String> savedOrder = new ArrayList<>(order.size());
            for (int i = 0; i < order.size(); i++) {
                savedOrder.add(order.getString(i));
            }

            List<String> ids = CreationOrder.oldestFirst(
                    all.getAllKeys(), savedOrder,
                    id -> CreationOrder.firstFileTime(aicraftFolder, id));
            for (String id : ids) {
                ItemStack stack = ItemStack.parseOptional(registries, all.getCompound(id));
                if (!stack.isEmpty()) {
                    loaded.data.put(id, stack);
                }
            }

            // Persist an inferred order immediately so later file changes do not
            // change an old world's creative-tab order.
            if (!savedOrder.containsAll(all.getAllKeys())) {
                loaded.setDirty();
            }
            return loaded;
        }
    }
}
