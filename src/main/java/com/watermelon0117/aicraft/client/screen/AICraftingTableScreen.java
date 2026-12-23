package com.watermelon0117.aicraft.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import com.watermelon0117.aicraft.AICraftingTable;
import com.watermelon0117.aicraft.blockentities.AICraftingTableBlockEntity;
import com.watermelon0117.aicraft.gpt.ItemIdeas;
import com.watermelon0117.aicraft.init.ItemInit;
import com.watermelon0117.aicraft.items.MainItem;
import com.watermelon0117.aicraft.network.SGenIdeaPacket;
import com.watermelon0117.aicraft.common.ItemStackArray;
import com.watermelon0117.aicraft.common.BlockFaces;
import com.watermelon0117.aicraft.common.ShapedBlockRecipe;
import com.watermelon0117.aicraft.client.block.BlockFaceReader;
import com.watermelon0117.aicraft.menu.AICraftingTableMenu;
import com.watermelon0117.aicraft.network.PacketHandler;
import com.watermelon0117.aicraft.network.SSelectIdeaPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.language.LanguageManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class AICraftingTableScreen extends AbstractContainerScreen<AICraftingTableMenu> {
    private static final ResourceLocation CRAFTING_TABLE_LOCATION_1 = ResourceLocation.fromNamespaceAndPath(AICraftingTable.MODID, "textures/gui/ai_crafting_table_1.png");
    private static final ResourceLocation CRAFTING_TABLE_LOCATION_2 = ResourceLocation.fromNamespaceAndPath(AICraftingTable.MODID, "textures/gui/ai_crafting_table_2.png");

    private enum State {INITIAL, GENERATING, GENERATED, PROGRESS}

    private State state;
    private ItemStackArray currentRecipe;
    private ItemIdeas itemIdeas;
    private boolean error = false;
    private boolean first = true;
    private boolean awaitingItemGeneration;
    private boolean awaitingRegeneration;
    private int awaitingItemGenerationTicks;

    private Button mainBtn, reBtn;
    private ImageButton bookBtn;
    private EditBox promptInput;
    private String customPrompt = "";
    private static final int MAX_CUSTOM_PROMPT_LENGTH = 512;
    private OptionsComponent options;
    public final CustomRecipeBookComponent recipeBookComponent = new CustomRecipeBookComponent();

    public AICraftingTableScreen(AICraftingTableMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void init() {
        super.init();
        titleLabelX = 29;
        mainBtn = addRenderableWidget(new InvisibleButton(leftPos + 67, topPos + 34, 26, 17, this::btnPress));
        reBtn = addRenderableWidget(new InvisibleButton(leftPos + 155, topPos + 49, 6, 6, this::reBtnPress));

        recipeBookComponent.init(width, height, minecraft, menu);
        options = addRenderableWidget(new OptionsComponent());
        options.init(leftPos, topPos, this::optBtnPress);

        promptInput = addRenderableWidget(new EditBox(
                font, leftPos + 98, topPos + 70, 69, 13, Component.literal("AI prompt")));
        promptInput.setMaxLength(MAX_CUSTOM_PROMPT_LENGTH);
        promptInput.setHint(Component.literal("Prompt..."));
        promptInput.setValue(customPrompt);
        promptInput.setResponder(value -> customPrompt = value);

        bookBtn = addRenderableWidget(new ImageButton(leftPos + 70, topPos + 56, 20, 18, RecipeBookComponent.RECIPE_BUTTON_SPRITES, btn -> {
            recipeBookComponent.toggleVisibility();
            leftPos = recipeBookComponent.updateScreenPosition(width, imageWidth);
            updateWidgetPos();
        }));

        addWidget(recipeBookComponent);
        setInitialFocus(recipeBookComponent);

        if (first) {
            if (menu.hasCraftResult || menu.blockEntity.getProgress() > 0) setProgress();
            else setInitial();
            currentRecipe = new ItemStackArray(menu);
            first = false;
        } else {
            mainBtn.visible = state != State.PROGRESS;
            setRegenerateButtonAvailable(state == State.PROGRESS && hasReadyGeneratedResult());
        }
    }

    private void updateWidgetPos() {
        bookBtn.setPosition(leftPos + 70, topPos + 56);
        options.updateWidgetPos(leftPos, topPos);
        mainBtn.setPosition(leftPos + 67, topPos + 34);
        reBtn.setPosition(leftPos + 155, topPos + 49);
        if (promptInput != null) promptInput.setPosition(leftPos + 98, topPos + 70);
    }

    private void setInitial() {
        awaitingItemGeneration = false;
        awaitingRegeneration = false;
        awaitingItemGenerationTicks = 0;
        mainBtn.visible = true;
        setRegenerateButtonAvailable(false);
        options.visible = false;
        if (promptInput != null) {
            promptInput.visible = true;
            promptInput.active = true;
        }
        state = State.INITIAL;
    }

    private void setProgress() {
        mainBtn.visible = false;
        setRegenerateButtonAvailable(hasReadyGeneratedResult());
        options.visible = false;
        if (promptInput != null) {
            promptInput.visible = false;
            promptInput.active = false;
        }
        state = State.PROGRESS;
    }

    private void setGenerating() {
        if (state != State.INITIAL && state != State.GENERATING && state != State.GENERATED)
            throw new IllegalStateException();
        setRegenerateButtonAvailable(false);
        options.visible = false;
        if (promptInput != null) promptInput.active = false;
        error = false;
        state = State.GENERATING;
    }

    private void setGenerated(ItemIdeas idea) {
        if (state != State.GENERATING)
            throw new IllegalStateException();
        setRegenerateButtonAvailable(false);
        options.setMessage(idea);
        this.itemIdeas = idea;
        if (promptInput != null) {
            promptInput.visible = true;
            promptInput.active = true;
        }
        state = State.GENERATED;
    }

    private void setRegenerateButtonAvailable(boolean available) {
        reBtn.visible = available;
        reBtn.active = available;
    }

    private boolean hasReadyGeneratedResult() {
        return !awaitingItemGeneration
                && menu.blockEntity.getProgress() == AICraftingTableBlockEntity.RESULT_READY_PROGRESS
                && MainItem.isMainItem(menu.slots.get(0).getItem());
    }

    private void awaitItemGeneration() {
        error = false;
        awaitingRegeneration = menu.blockEntity.getProgress() == AICraftingTableBlockEntity.RESULT_READY_PROGRESS
                && MainItem.isMainItem(menu.slots.get(0).getItem());
        awaitingItemGeneration = true;
        awaitingItemGenerationTicks = 0;
        setProgress();
        setRegenerateButtonAvailable(false);
    }

    private void reBtnPress(Button button) {
        ItemStack itemStack = menu.slots.get(0).getItem();
        if (MainItem.isMainItem(itemStack)) {
            String id = MainItem.getID(itemStack);
            String name = ItemInit.MAIN_ITEM.get().getName(itemStack).getString();
            PacketHandler.sendToServer(new SSelectIdeaPacket(
                    menu.blockEntity.getBlockPos(), id, name, "", currentRecipe.items, true, null,
                    currentPromptValue()));
            awaitItemGeneration();
            // send feedback
        } else
            System.out.println("Can't regen because no item");
    }

    private void optBtnPress(Button button, int i) {
        if (state == State.GENERATED) {
            String id = itemIdeas.id[i];
            String name = itemIdeas.names[i];
            String candidateImplementationId = itemIdeas.candidateImplementationIds[i] == null
                    ? "" : itemIdeas.candidateImplementationIds[i];
            // A shaped block recipe copies the actual model faces of the selected
            // full block. Only the client has the baked model/resource view.
            BlockFaces copiedFaces = null;
            var shaped = ShapedBlockRecipe.match(currentRecipe.items, id);
            if (shaped.isPresent() && shaped.get().copiedBlock() != null) {
                try {
                    copiedFaces = BlockFaceReader.faces(shaped.get().copiedBlock());
                } catch (RuntimeException ignored) {
                    // The server will fall back to normal generation when a model
                    // cannot be read as three simple 16x16 faces.
                    copiedFaces = null;
                }
            }
            PacketHandler.sendToServer(new SSelectIdeaPacket(
                    menu.blockEntity.getBlockPos(), id, name, candidateImplementationId,
                    currentRecipe.items, false, copiedFaces, currentPromptValue()));
            awaitItemGeneration();
        }
    }

    private void btnPress(Button button) {
        if (state == State.INITIAL || state == State.GENERATED) {
            if (currentRecipe.isEmpty()) return;
            setGenerating();
            PacketHandler.sendToServer(new SGenIdeaPacket(
                    menu.blockEntity.getBlockPos(), currentRecipe, getLanguage(), currentPromptValue()));
        }
    }

    public void handleIdeaPacket(ItemStack[] recipe, ItemIdeas idea, boolean err, Component errorMessage,
                                 boolean restorePreviousState) {
        boolean sameRecipe = new ItemStackArray(menu).equals(new ItemStackArray(recipe));
        if (err && sameRecipe) {
            if (Minecraft.getInstance().player != null) {
                Minecraft.getInstance().player.sendSystemMessage(errorMessage);
            }
            error = true;
            if (restorePreviousState) {
                restoreAfterCraftLimit();
            } else {
                setInitial();
            }
        } else if (state == State.GENERATING) {
            if (sameRecipe) {
                setGenerated(idea);
            } else {
                System.out.println("Canceled, not putting ideas");
            }
        }
    }

    private void restoreAfterCraftLimit() {
        awaitingItemGeneration = false;
        awaitingRegeneration = false;
        awaitingItemGenerationTicks = 0;
        if (menu.blockEntity.getProgress() == AICraftingTableBlockEntity.RESULT_READY_PROGRESS
                && MainItem.isMainItem(menu.slots.get(0).getItem())) {
            setProgress();
            return;
        }
        if (itemIdeas != null) {
            mainBtn.visible = true;
            setRegenerateButtonAvailable(false);
            options.visible = true;
            state = State.GENERATED;
            return;
        }
        setInitial();
    }

    @Override
    public void containerTick() {
        super.containerTick();
        ItemStackArray updatedRecipe = new ItemStackArray(menu);
        if (!currentRecipe.equals(updatedRecipe)) {
            if (menu.blockEntity.getProgress() > 0 || MainItem.isMainItem(menu.slots.get(0).getItem())) {
                setProgress();
            } else {
                setInitial();
            }
            currentRecipe = updatedRecipe;
        }

        int progress = menu.blockEntity.getProgress();
        boolean hasGeneratedOutput = MainItem.isMainItem(menu.slots.get(0).getItem());
        if (awaitingItemGeneration) {
            boolean acknowledged = awaitingRegeneration
                    ? progress != AICraftingTableBlockEntity.RESULT_READY_PROGRESS || !hasGeneratedOutput
                    : progress > 0 || hasGeneratedOutput;
            if (acknowledged) {
                awaitingItemGeneration = false;
                awaitingRegeneration = false;
                awaitingItemGenerationTicks = 0;
            } else if (awaitingItemGenerationTicks++ < 100) {
                setRegenerateButtonAvailable(false);
                return;
            } else {
                setInitial();
                return;
            }
        }

        if (progress > 0 || hasGeneratedOutput) {
            awaitingItemGeneration = false;
            awaitingItemGenerationTicks = 0;
            if (state != State.PROGRESS) {
                setProgress();
            }
            setRegenerateButtonAvailable(hasReadyGeneratedResult());
        } else if (state == State.PROGRESS) {
            setInitial();
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        renderBackground(guiGraphics, mouseX, mouseY, partialTicks);
        if (state != State.PROGRESS) {
            Slot slot = menu.slots.get(0);
            menu.slots.remove(0);
            super.render(guiGraphics, mouseX, mouseY, partialTicks);
            menu.slots.add(0, slot);
        } else
            super.render(guiGraphics, mouseX, mouseY, partialTicks);

        recipeBookComponent.render(guiGraphics, mouseX, mouseY, partialTicks);
        recipeBookComponent.renderGhostRecipe(guiGraphics, leftPos, topPos, true, partialTicks);
        renderTooltip(guiGraphics, mouseX, mouseY);
        recipeBookComponent.renderTooltip(guiGraphics, leftPos, topPos, mouseX, mouseY);

        if (state == State.GENERATING)
            guiGraphics.drawString(this.font, Component.translatable("gui.aicraft.ai_crafting_table.generating"), leftPos + 102, topPos + 20, 4210752, false);
        if (error)
            guiGraphics.drawString(this.font, Component.translatable("gui.aicraft.ai_crafting_table.error"), leftPos + 102, topPos + 20, 4210752, false);
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTicks, int mouseX, int mouseY) {
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

        ResourceLocation texture = CRAFTING_TABLE_LOCATION_1;
        if (state == State.INITIAL || state == State.GENERATING || state == State.GENERATED)
            texture = CRAFTING_TABLE_LOCATION_1;
        else if (state == State.PROGRESS)
            texture = CRAFTING_TABLE_LOCATION_2;

        int i = leftPos;
        int j = (height - imageHeight) / 2;
        guiGraphics.blit(texture, i, j, 0, 0, imageWidth, imageHeight);

        if (state == State.PROGRESS)  //progress arrow
            guiGraphics.blit(texture, i + 66, j + 34, 0, 167, menu.blockEntity.getProgress() / 10, 16);
        if (state == State.GENERATING)   //locked button
            guiGraphics.blit(texture, i + 67, j + 34, 0, 185, 27, 18);
        else if (mainBtn.isHoveredOrFocused())   //hovered button
            guiGraphics.blit(texture, i + 67, j + 34, 0, 203, 27, 18);
    }

    private String currentPromptValue() {
        String value = promptInput == null ? customPrompt : promptInput.getValue();
        if (value == null) return "";
        value = value.trim();
        return value.length() > MAX_CUSTOM_PROMPT_LENGTH
                ? value.substring(0, MAX_CUSTOM_PROMPT_LENGTH) : value;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        // The recipe book can consume clicks over the result list. Let the
        // three custom idea buttons receive their click before the book widget.
        if (options != null && options.visible && options.mouseClicked(mouseX, mouseY, button)) {
            setFocused(options);
            return true;
        }
        if (promptInput != null && promptInput.visible
                && promptInput.mouseClicked(mouseX, mouseY, button)) {
            setFocused(promptInput);
            return true;
        }
        if (recipeBookComponent.mouseClicked(mouseX, mouseY, button)) {
            setFocused(recipeBookComponent);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void resize(Minecraft minecraft, int width, int height) {
        ItemIdeas cachedIdeas = options.visible ? itemIdeas : null;
        String[] cachedNames = options.visible && cachedIdeas == null ? options.idea : null;
        super.init(minecraft, width, height);
        leftPos = recipeBookComponent.updateScreenPosition(this.width, imageWidth);
        updateWidgetPos();
        if (cachedIdeas != null) options.setMessage(cachedIdeas);
        else if (cachedNames != null) options.setMessage(cachedNames);
    }

    @Override
    protected void slotClicked(Slot slot, int slotId, int mouseButton, ClickType type) {
        super.slotClicked(slot, slotId, mouseButton, type);
        recipeBookComponent.slotClicked(slot);
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int guiLeft, int guiTop, int button) {
        boolean outside = mouseX < guiLeft || mouseY < guiTop || mouseX >= guiLeft + imageWidth || mouseY >= guiTop + imageHeight;
        return recipeBookComponent.hasClickedOutside(mouseX, mouseY, leftPos, topPos, imageWidth, imageHeight, button) && outside;
    }

    private static String getLanguage() {
        LanguageManager langManager = Minecraft.getInstance().getLanguageManager();
        return langManager.getSelected(); // e.g. "en_us"
    }

    private static class InvisibleButton extends Button {
        protected InvisibleButton(int x, int y, int width, int height, OnPress onPress) {
            super(x, y, width, height, Component.empty(), onPress, supplier -> supplier.get());
        }

        @Override
        protected void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        }
    }
}
