package com.watermelon0117.aicraft.blockentities;

import com.watermelon0117.aicraft.AICraftingTable;
import com.watermelon0117.aicraft.common.ItemStackArray;
import com.watermelon0117.aicraft.common.LegacyItemStackSerialization;
import com.watermelon0117.aicraft.init.BlockEntityInit;
import com.watermelon0117.aicraft.items.MainItem;
import com.watermelon0117.aicraft.menu.AICraftingTableMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.wrapper.RangedWrapper;
import org.jetbrains.annotations.Nullable;

public class AICraftingTableBlockEntity extends BlockEntity implements MenuProvider {
    public static final int RESULT_READY_PROGRESS = 580;
    private int progress=0;
    private int taskID=0;
    private ItemStackArray readyRecipe;
    private ItemStack authorizedResult = ItemStack.EMPTY;
    private final ItemStackHandler inventory = new ItemStackHandler(10) {
        @Override
        protected void onContentsChanged(int slot) {
            super.onContentsChanged(slot);
            AICraftingTableBlockEntity.this.setChanged();
            if (slot > 0 && level != null && !level.isClientSide
                    && (progress != 0 || !getStackInSlot(0).isEmpty())) {
                AICraftingTableBlockEntity.this.cancelOperation();
            }
        }
    };
    private final IItemHandler automationInventory = new RangedWrapper(inventory, 1, 10);
    public AICraftingTableBlockEntity(BlockPos p_155229_, BlockState p_155230_) {
        super(BlockEntityInit.AI_CRAFTING_TABLE_BE.get(), p_155229_, p_155230_);
    }
    @Override
    protected void loadAdditional(CompoundTag nbt, HolderLookup.Provider registries) {
        super.loadAdditional(nbt, registries);
        var tag = nbt.getCompound(AICraftingTable.MODID);
        CompoundTag inventoryTag = tag.getCompound("Inventory");
        boolean legacyInventory = LegacyItemStackSerialization.hasLegacyItemHandler(inventoryTag);
        this.inventory.deserializeNBT(registries,
                LegacyItemStackSerialization.upgradeItemHandler(inventoryTag));
        if (legacyInventory) {
            setChanged();
        }
        this.progress=tag.getInt("Progress");
        ItemStack loadedResult = this.inventory.getStackInSlot(0);
        ItemStackArray loadedRecipe = copyInputGrid();
        if (level != null && level.isClientSide) {
            clearResultAuthorization();
            if (this.progress == RESULT_READY_PROGRESS && MainItem.isMainItem(loadedResult) && !loadedRecipe.isEmpty()) {
                this.authorizedResult = loadedResult.copy();
                this.readyRecipe = loadedRecipe;
            } else if (this.progress == RESULT_READY_PROGRESS) {
                this.inventory.setStackInSlot(0, ItemStack.EMPTY);
                this.progress = 0;
            }
            return;
        }
        if (this.progress != RESULT_READY_PROGRESS || !MainItem.isMainItem(loadedResult) || loadedRecipe.isEmpty()) {
            this.inventory.setStackInSlot(0, ItemStack.EMPTY);
            this.progress = 0;
            clearResultAuthorization();
        } else {
            this.authorizedResult = loadedResult.copy();
            this.readyRecipe = loadedRecipe;
            if (!ItemStack.matches(loadedResult, this.authorizedResult)) {
                this.inventory.setStackInSlot(0, this.authorizedResult.copy());
            }
        }
    }
    @Override
    protected void saveAdditional(CompoundTag nbt, HolderLookup.Provider registries) {
        super.saveAdditional(nbt, registries);
        var tag=new CompoundTag();
        tag.put("Inventory", this.inventory.serializeNBT(registries));
        tag.putInt("Progress", this.progress);
        nbt.put(AICraftingTable.MODID, tag);
    }
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        var tag= new CompoundTag();
        saveAdditional(tag, registries);
        return tag;
    }
    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt, HolderLookup.Provider registries) {
        super.onDataPacket(net, pkt, registries);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.aicraft.ai_crafting_table");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new AICraftingTableMenu(id,inventory,this);
    }
    public ItemStackHandler getInventory(){
        return this.inventory;
    }
    public IItemHandler getAutomationInventory() {
        return this.automationInventory;
    }
    public NonNullList<ItemStack> getDropList(){
        NonNullList<ItemStack> ret=NonNullList.create();
        for (int i = 1; i < inventory.getSlots(); i++) {
            ret.add(inventory.getStackInSlot(i));
        }
        return ret;
    }
    public void tick() {
        if (level != null && !level.isClientSide) {
            if (this.progress > 0 && this.progress < RESULT_READY_PROGRESS - 1) {
                this.progress += 1;
                sync();
            }
        }
    }

    public int getProgress() {
        return progress;
    }

    public ItemStackArray copyInputGrid() {
        ItemStack[] stacks = new ItemStack[9];
        for (int i = 0; i < stacks.length; i++) {
            stacks[i] = inventory.getStackInSlot(i + 1).copy();
        }
        return new ItemStackArray(stacks);
    }

    public boolean inputGridMatches(ItemStackArray snapshot) {
        return snapshot != null && copyInputGrid().equals(snapshot);
    }

    public int beginGeneration(ItemStackArray snapshot) {
        if (snapshot == null || snapshot.isEmpty() || !inputGridMatches(snapshot)
                || progress != 0 || !inventory.getStackInSlot(0).isEmpty()) {
            return -1;
        }
        return startGeneration();
    }

    public int beginRegeneration(ItemStackArray snapshot, ItemStack expectedResult) {
        if (snapshot == null || snapshot.isEmpty() || !inputGridMatches(snapshot)
                || !isGeneratedResultReady()
                || !ItemStack.matches(inventory.getStackInSlot(0), expectedResult)) {
            return -1;
        }
        return startGeneration();
    }

    private int startGeneration() {
        taskID++;
        clearResultAuthorization();
        inventory.setStackInSlot(0, ItemStack.EMPTY);
        progress = 10;
        setChanged();
        sync();
        return taskID;
    }

    public boolean armGeneratedResult(int expectedTaskID, ItemStack result, ItemStackArray snapshot) {
        if (!isGenerationActive(expectedTaskID, snapshot) || result.isEmpty() || !MainItem.isMainItem(result)) {
            return false;
        }
        if (result.getCount() < 1 || result.getCount() > result.getMaxStackSize()) {
            return false;
        }
        authorizedResult = result.copy();
        readyRecipe = ItemStackArray.deepCopy(snapshot);
        inventory.setStackInSlot(0, authorizedResult.copy());
        progress = RESULT_READY_PROGRESS;
        setChanged();
        sync();
        return true;
    }

    public boolean isGenerationActive(int expectedTaskID, ItemStackArray snapshot) {
        return expectedTaskID == taskID && progress > 0 && progress < RESULT_READY_PROGRESS
                && inventory.getStackInSlot(0).isEmpty() && inputGridMatches(snapshot);
    }

    public boolean failGeneration(int expectedTaskID) {
        if (expectedTaskID != taskID) {
            return false;
        }
        cancelOperation();
        return true;
    }

    public boolean isGeneratedResultReady() {
        ItemStack output = inventory.getStackInSlot(0);
        return progress == RESULT_READY_PROGRESS && readyRecipe != null && !readyRecipe.isEmpty()
                && inputGridMatches(readyRecipe) && MainItem.isMainItem(output)
                && ItemStack.matches(output, authorizedResult);
    }

    public boolean finishResultTake(ItemStack taken) {
        if (!canFinishResultTake(taken)) {
            return false;
        }
        taskID++;
        progress = 0;
        clearResultAuthorization();
        setChanged();
        sync();
        return true;
    }

    public boolean canFinishResultTake(ItemStack taken) {
        return progress == RESULT_READY_PROGRESS && readyRecipe != null && inputGridMatches(readyRecipe)
                && MainItem.isMainItem(taken) && ItemStack.matches(taken, authorizedResult);
    }

    public void cancelOperation() {
        taskID++;
        progress = 0;
        clearResultAuthorization();
        if (!inventory.getStackInSlot(0).isEmpty()) {
            inventory.setStackInSlot(0, ItemStack.EMPTY);
        }
        setChanged();
        sync();
    }

    private void sync() {
        if (level != null) {
            level.sendBlockUpdated(getBlockPos(), level.getBlockState(getBlockPos()), level.getBlockState(getBlockPos()), Block.UPDATE_ALL);
        }
    }

    private void clearResultAuthorization() {
        readyRecipe = null;
        authorizedResult = ItemStack.EMPTY;
    }
}
