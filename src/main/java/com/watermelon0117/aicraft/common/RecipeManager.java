package com.watermelon0117.aicraft.common;

import com.watermelon0117.aicraft.items.MainItem;
import com.watermelon0117.aicraft.network.CSyncRecipesPacket;
import com.watermelon0117.aicraft.network.PacketHandler;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.RepairItemRecipe;
import net.minecraft.world.level.Level;
import net.neoforged.fml.LogicalSide;
import net.neoforged.fml.util.thread.EffectiveSide;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class RecipeManager {
    /* ── helpers ── */
    private static String key(ItemStack s) {
        return s.isEmpty() ? "" :
                BuiltInRegistries.ITEM.getKey(s.getItem()) + s.getComponentsPatch().toString();
    }

    private static ItemStack[] sortShapeless(ItemStack[] in) {
        return Arrays.stream(in)
                .filter(s -> s != null && !s.isEmpty())
                .sorted(Comparator.comparing(RecipeManager::key))
                .map(ItemStack::copy)
                .limit(9)
                .toArray(n -> {
                    ItemStack[] a = new ItemStack[9];
                    Arrays.fill(a, ItemStack.EMPTY);
                    return a;
                });
    }
    private static ItemStack[] normShaped(ItemStack[] g) {
        int minR = 3, minC = 3, maxR = -1, maxC = -1;
        for (int i = 0; i < 9; i++)
            if (!g[i].isEmpty()) {
                int r = i / 3, c = i % 3;
                minR = Math.min(minR, r); maxR = Math.max(maxR, r);
                minC = Math.min(minC, c); maxC = Math.max(maxC, c);
            }
        ItemStack[] o = new ItemStack[9]; Arrays.fill(o, ItemStack.EMPTY);
        if (maxR < 0) return o;
        for (int r = minR; r <= maxR; r++)
            for (int c = minC; c <= maxC; c++)
                o[(r - minR) * 3 + (c - minC)] = g[r * 3 + c];
        return o;
    }

    /* ── recipe POJO ── */

    public static final class Recipe {
        public final boolean shapeless;
        public final ItemStack result;
        public final ItemStack[] grid; // len 9

        public Recipe(ItemStack res, ItemStack[] grid, boolean shapeless) {
            this.shapeless = shapeless;
            this.result = res;
            this.grid = grid;
        }

        boolean match(ItemStack[] in) {
            if (shapeless) {
                ItemStack[] cmp = sortShapeless(in);
                for (int i = 0; i < 9; i++)
                    if (!ItemStack.isSameItemSameComponents(grid[i], cmp[i]))
                        return false;
                return true;
            } else {
                ItemStack[] a = normShaped(grid);
                ItemStack[] b = normShaped(in);
                for (int i = 0; i < 9; i++)
                    if (!ItemStack.isSameItemSameComponents(a[i], b[i]))
                        return false;
                return true;
            }
        }
    }

    /* ── public API (identical names / params) ── */
    public static ItemStack callRecipeManager(CraftingContainer container, Level level){
        ItemStack result;
        CraftingInput input = container.asCraftInput();
        Optional<RecipeHolder<CraftingRecipe>> optional = level.getRecipeManager()
                .getRecipeFor(RecipeType.CRAFTING, input, level);
        if (optional.isPresent()) {
            CraftingRecipe craftingrecipe = optional.get().value();
            result = craftingrecipe.assemble(input, level.registryAccess());
            if (craftingrecipe instanceof RepairItemRecipe && MainItem.isMainItem(result)) {
                //already has 2 item and are all main item
                ItemStack stack1 = null, stack2 = null;
                for (int i = 0; i < 9; i++)
                    if (!container.getItem(i).isEmpty())
                        stack1 = container.getItem(i);
                for (int i = 8; i >= 0; i--)
                    if (!container.getItem(i).isEmpty())
                        stack2 = container.getItem(i);
                if (MainItem.getID(stack1).contentEquals(MainItem.getID(stack2))) {
                    ItemStack ret = stack1.copy();
                    ret.setDamageValue(Math.min(stack1.getMaxDamage(),
                            stack1.getDamageValue() + stack2.getDamageValue() - stack1.getMaxDamage()));
                    return ret;
                }
                return ItemStack.EMPTY;
            }
        } else {
            ItemStack[] itemStacks = new ItemStack[9];
            for (int i = 0; i < 9; i++)
                itemStacks[i] = container.getItem(i);
            result = RecipeManager.get().match(itemStacks);
        }
        return result;
    }
    public ItemStack match(ItemStack[] g) {
        return backing().stream()
                .filter(r -> r.match(g)).map(r -> r.result.copy())
                .findFirst().orElse(ItemStack.EMPTY);
    }

    public void addRecipe(ItemStack result, ItemStack[] g, boolean shapeless) {
        checkServer();
        ItemStack[] stored = shapeless ? sortShapeless(g) : Arrays.copyOf(g, 9);
        for (int i = 0; i < stored.length; i++) {
            if (!stored[i].isEmpty()) {
                stored[i] = stored[i].copy(); // make our own copy first
                stored[i].setCount(1);        // …then force stack-size to 1
            }
        }
        ItemStack resCopy = result.copy();
        // Keep generated block output_count (and any legitimate stack size)
        // in SavedData and client sync. Craft input slots remain count=1.
        Recipe replacement = new Recipe(resCopy, stored, shapeless);
        List<Recipe> recipes = backing();
        for (int i = 0; i < recipes.size(); i++) {
            Recipe existing = recipes.get(i);
            if (existing.shapeless == shapeless && sameResultIdentity(existing.result, resCopy)
                    && existing.match(stored)) {
                recipes.set(i, replacement);
                dirtyAndSync();
                return;
            }
        }
        recipes.add(replacement);
        dirtyAndSync();
    }

    private static boolean sameResultIdentity(ItemStack first, ItemStack second) {
        if (MainItem.isMainItem(first) && MainItem.isMainItem(second)) {
            return Objects.equals(MainItem.getID(first), MainItem.getID(second));
        }
        return ItemStack.isSameItemSameComponents(first, second);
    }

    /**
     * Replaces the stored result stack of every learned recipe for this exact
     * generated ID while preserving its ingredients, output count and shape.
     * This is used when a generated item is regenerated outside the crafting
     * table (for example through /aicraft generateItem).
     */
    public void updateItem(ItemStack updatedStack) {
        checkServer();
        if (updatedStack == null || updatedStack.isEmpty()) {
            throw new IllegalArgumentException("Cannot update learned recipes with an empty result.");
        }
        String id = MainItem.getID(updatedStack);
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("The updated item has no generated item ID.");
        }

        List<Recipe> recipes = backing();
        boolean changed = false;
        for (int i = 0; i < recipes.size(); i++) {
            Recipe existing = recipes.get(i);
            if (!MainItem.isMainItem(existing.result)
                    || !id.equals(MainItem.getID(existing.result))) {
                continue;
            }

            ItemStack result = updatedStack.copyWithCount(existing.result.getCount());
            ItemStack[] ingredients = Arrays.stream(existing.grid)
                    .map(ItemStack::copy)
                    .toArray(ItemStack[]::new);
            recipes.set(i, new Recipe(result, ingredients, existing.shapeless));
            changed = true;
        }

        // Match the original public API: even if no recipe exists yet, the
        // manager is marked/synchronized so any existing client state is fresh.
        if (changed) {
            dirtyAndSync();
        } else {
            dirtyAndSync();
        }
    }

    public void removeItem(String id) {
        checkServer();
        backing().removeIf(r -> (MainItem.isMainItem(r.result) && id.equals(MainItem.getID(r.result))) ||
                        Arrays.stream(r.grid).anyMatch(s -> MainItem.isMainItem(s) && id.equals(MainItem.getID(s))));
        dirtyAndSync();
    }

    public List<ItemStack[]> getRecipesForItem(ItemStack t) {
        if (t == null || t.isEmpty()) return List.of();
        List<ItemStack[]> out = new ArrayList<>();
        backing().forEach(r -> {
            if (ItemStack.isSameItemSameComponents(r.result, t))
                out.add(Arrays.copyOf(r.grid, 9));
        });
        return out;
    }

    public boolean itemIsShapeless(ItemStack t) {
        return t != null && !t.isEmpty() && backing().stream()
                        .anyMatch(r -> r.shapeless && ItemStack.isSameItemSameComponents(r.result, t));
    }

    public boolean isKnownRecipe(ItemStack[] grid) {
        if (grid == null || grid.length != 9) {
            return false;
        }
        return backing().stream().anyMatch(recipe -> recipe.match(grid));
    }

    // Syncing part
    public static RecipeManager get() {
        if (!isServer())
            return RecipeManager.ClientSide.INSTANCE;          // client singleton
        return RecipeManager.ServerSide.INSTANCE;              // server singleton (initialised in FMLServerStartingEvent)
    }
    private List<RecipeManager.Recipe> backing() {
        return !isServer() ? ClientSide.CACHE : ServerSide.data().recipes;
    }

    private void dirtyAndSync() {
        if (isServer()) {
            ServerSide.data().setDirty();
            PacketHandler.sendRecipesToAllClients(ServerSide.data().recipes);
        }
    }

    private static void checkServer() {
        if (!isServer())
            throw new UnsupportedOperationException("Cannot mutate RecipeManager on the client");
    }
    private static boolean isServer() {
        return EffectiveSide.get() == LogicalSide.SERVER;
    }
    public static final class ClientSide {
        private static final RecipeManager INSTANCE = new RecipeManager();
        public static final List<RecipeManager.Recipe> CACHE = new ArrayList<>();
        /* Packet handler fills the cache */
        public static void refill(List<RecipeManager.Recipe> fresh) {
            applySync(fresh, true);
        }

        public static void applySync(List<RecipeManager.Recipe> fresh, boolean replace) {
            if (replace) CACHE.clear();
            CACHE.addAll(fresh);
        }
    }
    public static final class ServerSide {
        private static RecipeManager INSTANCE;
        private static MinecraftServer SERVER;
        public static void init(MinecraftServer srv) {
            SERVER = srv;
            INSTANCE = new RecipeManager();
        }
        public static RecipeSavedData data() {
            return RecipeSavedData.get(SERVER);
        }
    }
}
