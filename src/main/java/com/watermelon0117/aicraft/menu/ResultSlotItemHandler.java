package com.watermelon0117.aicraft.menu;

import com.watermelon0117.aicraft.common.RateLimitManager;
import com.watermelon0117.aicraft.items.MainItem;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;
import org.jetbrains.annotations.NotNull;

public class ResultSlotItemHandler extends SlotItemHandler {
    private final ItemStackHandler craftSlots;
    private final Player player;
    private int removeCount;
    private AICraftingTableMenu menu;

    public ResultSlotItemHandler(AICraftingTableMenu menu, Player player, ItemStackHandler itemStackHandler, int p_40169_, int p_40170_, int p_40171_) {
        super(itemStackHandler, p_40169_, p_40170_, p_40171_);
        this.player = player;
        this.craftSlots = itemStackHandler;
        this.menu=menu;
    }

    public boolean mayPlace(ItemStack p_40178_) {
        return false;
    }

    @Override
    public boolean mayPickup(Player player) {
        if (!MainItem.isMainItem(getItem()) || !menu.canTakeGeneratedResult(player)) {
            return false;
        }
        return !(player instanceof ServerPlayer serverPlayer)
                || RateLimitManager.checkCraft(serverPlayer).allowed();
    }

    public ItemStack remove(int p_40173_) {
        if (this.hasItem()) {
            this.removeCount += Math.min(p_40173_, this.getItem().getCount());
        }
        return super.remove(p_40173_);
    }

    protected void onQuickCraft(ItemStack p_40180_, int p_40181_) {
        this.removeCount += p_40181_;
        this.checkTakeAchievements(p_40180_);
    }

    protected void onSwapCraft(int p_40183_) {
        this.removeCount += p_40183_;
    }

    protected void checkTakeAchievements(ItemStack p_40185_) {
        if (this.removeCount > 0) {
            p_40185_.onCraftedBy(this.player.level(), this.player, this.removeCount);
        }

        this.removeCount = 0;
    }
    @Override
    public void onTake(Player p_150638_, ItemStack p_150639_) {
        if (p_150638_.level().isClientSide) {
            this.removeCount = 0;
            return;
        }
        if (!MainItem.isMainItem(p_150639_) || !menu.blockEntity.canFinishResultTake(p_150639_)) {
            this.removeCount = 0;
            return;
        }

        if (!(p_150638_ instanceof ServerPlayer serverPlayer)) {
            this.removeCount = 0;
            return;
        }
        var craftLimit = RateLimitManager.tryConsumeCraft(serverPlayer);
        if (!craftLimit.allowed()) {
            this.removeCount = 0;
            menu.blockEntity.cancelOperation();
            menu.syncResultSlot(serverPlayer);
            RateLimitManager.sendCraftLimitMessage(serverPlayer, craftLimit);
            return;
        }
        if (!menu.blockEntity.finishResultTake(p_150639_)) {
            this.removeCount = 0;
            return;
        }

        this.checkTakeAchievements(p_150639_);
        RemainingItems recipeRemainders = callRecipeManager();
        for (int i = 0; i < 9; i++) {
            int handlerSlot = i + 1;
            ItemStack ingredient = craftSlots.getStackInSlot(handlerSlot);
            if (ingredient.isEmpty()) {
                continue;
            }

            ItemStack craftingRemainder = recipeRemainders.forGridSlot(i);
            if (!recipeRemainders.recipeMatched() && craftingRemainder.isEmpty()
                    && ingredient.hasCraftingRemainingItem()) {
                craftingRemainder = ingredient.getCraftingRemainingItem();
            }
            ItemStack remainingIngredient = ingredient.copy();
            remainingIngredient.shrink(1);
            craftSlots.setStackInSlot(handlerSlot, remainingIngredient);

            if (!craftingRemainder.isEmpty()) {
                if (remainingIngredient.isEmpty()) {
                    craftSlots.setStackInSlot(handlerSlot, craftingRemainder);
                } else if (ItemStack.isSameItemSameComponents(remainingIngredient, craftingRemainder)
                        && remainingIngredient.getCount() < remainingIngredient.getMaxStackSize()) {
                    remainingIngredient.grow(craftingRemainder.getCount());
                    craftSlots.setStackInSlot(handlerSlot, remainingIngredient);
                } else if (!player.getInventory().add(craftingRemainder)) {
                    player.drop(craftingRemainder, false);
                }
            }
        }
        this.menu.slotsChanged();
    }

    @Override
    public void set(@NotNull ItemStack stack) {
        super.set(stack);
        menu.hasCraftResult=!stack.isEmpty();
    }

    @Override
    public void setChanged() {
        super.setChanged();
    }

    /**
     * Resolves the vanilla recipe's shaped remainder map for the submitted
     * 3x3 grid. The crafted output remains the new AICraft result; this method
     * only restores per-slot container/remainder behavior from the original
     * 2.0.0 result-slot implementation.
     *
     * If there is no vanilla recipe, the caller falls back to each ingredient's
     * regular crafting remainder (used by stored AICraft recipes).
     */
    private RemainingItems callRecipeManager() {
        TransientCraftingContainer container = new TransientCraftingContainer(menu, 3, 3);
        for (int i = 0; i < 9; i++) {
            container.setItem(i, craftSlots.getStackInSlot(i + 1).copy());
        }

        CraftingInput.Positioned positioned = container.asPositionedCraftInput();
        var level = player.level();
        try {
            CommonHooks.setCraftingPlayer(player);
            var recipes = level.getRecipeManager();
            var match = recipes.getRecipeFor(RecipeType.CRAFTING, positioned.input(), level);
            NonNullList<ItemStack> remaining = match.isPresent()
                    ? recipes.getRemainingItemsFor(RecipeType.CRAFTING, positioned.input(), level)
                    : NonNullList.withSize(positioned.input().width() * positioned.input().height(),
                            ItemStack.EMPTY);
            return new RemainingItems(remaining, positioned.left(), positioned.top(),
                    positioned.input().width(), positioned.input().height(), match.isPresent());
        } finally {
            CommonHooks.setCraftingPlayer(null);
        }
    }

    /**
     * Maps a compact positioned crafting input back to its original 3x3 slot.
     */
    private record RemainingItems(
            NonNullList<ItemStack> items, int left, int top, int width, int height,
            boolean recipeMatched) {
        private ItemStack forGridSlot(int gridIndex) {
            if (gridIndex < 0 || gridIndex >= 9) return ItemStack.EMPTY;
            int column = gridIndex % 3;
            int row = gridIndex / 3;
            int localColumn = column - left;
            int localRow = row - top;
            if (localColumn < 0 || localRow < 0
                    || localColumn >= width || localRow >= height) {
                return ItemStack.EMPTY;
            }
            int index = localRow * width + localColumn;
            return index >= 0 && index < items.size() ? items.get(index).copy() : ItemStack.EMPTY;
        }
    }

    public static boolean selfTestRemainingItemMapping() {
        NonNullList<ItemStack> items = NonNullList.withSize(4, ItemStack.EMPTY);
        items.set(0, new ItemStack(Items.GLASS_BOTTLE));
        items.set(3, new ItemStack(Items.BUCKET));
        RemainingItems remaining = new RemainingItems(items, 1, 1, 2, 2, true);
        return remaining.forGridSlot(4).is(Items.GLASS_BOTTLE)
                && remaining.forGridSlot(8).is(Items.BUCKET)
                && remaining.forGridSlot(0).isEmpty()
                && remaining.forGridSlot(7).isEmpty();
    }

}
