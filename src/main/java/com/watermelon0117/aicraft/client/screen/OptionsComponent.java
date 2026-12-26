package com.watermelon0117.aicraft.client.screen;

import com.watermelon0117.aicraft.AICraftingTable;
import com.watermelon0117.aicraft.gpt.ItemIdeas;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Three AI choices with the original shared custom background. Mechanic
 * status and tooltip content are layered on top without replacing the
 * source mod's button art or hover/focus states.
 */
public class OptionsComponent implements Renderable, GuiEventListener, NarratableEntry {
    private static final ResourceLocation BUTTONS_LOCATION = ResourceLocation.fromNamespaceAndPath(
            AICraftingTable.MODID, "textures/gui/options_3_buttons.png");
    private static final int BUTTON_GROUP_WIDTH = 69;
    private static final int BUTTON_GROUP_HEIGHT = 53;

    private Button optBtn1, optBtn2, optBtn3;
    public boolean visible = false;
    public OnPressNum optBtnPress;
    public String[] idea;
    private boolean focused;

    public void init(int leftPos, int topPos, OnPressNum optBtnPress) {
        optBtn1 = new TextOnlyButton(leftPos + 98, topPos + 16, BUTTON_GROUP_WIDTH, 17, this::optBtnPress1);
        optBtn2 = new TextOnlyButton(leftPos + 98, topPos + 33, BUTTON_GROUP_WIDTH, 17, this::optBtnPress2);
        optBtn3 = new TextOnlyButton(leftPos + 98, topPos + 50, BUTTON_GROUP_WIDTH, 19, this::optBtnPress3);
        this.optBtnPress = optBtnPress;
    }

    private void optBtnPress1(Button button) { optBtnPress.onPress(button, 0); }
    private void optBtnPress2(Button button) { optBtnPress.onPress(button, 1); }
    private void optBtnPress3(Button button) { optBtnPress.onPress(button, 2); }

    public void updateWidgetPos(int leftPos, int topPos) {
        optBtn1.setPosition(leftPos + 98, topPos + 16);
        optBtn2.setPosition(leftPos + 98, topPos + 33);
        optBtn3.setPosition(leftPos + 98, topPos + 50);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        if (visible) {
            int textureY = getHoveredButtonIndex(mouseX, mouseY) * BUTTON_GROUP_HEIGHT;
            graphics.blit(BUTTONS_LOCATION, optBtn1.getX(), optBtn1.getY(),
                    0, textureY, BUTTON_GROUP_WIDTH, BUTTON_GROUP_HEIGHT);
            optBtn1.render(graphics, mouseX, mouseY, partialTicks);
            optBtn2.render(graphics, mouseX, mouseY, partialTicks);
            optBtn3.render(graphics, mouseX, mouseY, partialTicks);
        }
    }

    private int getHoveredButtonIndex(int mouseX, int mouseY) {
        if (optBtn1.isMouseOver(mouseX, mouseY)) return 1;
        if (optBtn2.isMouseOver(mouseX, mouseY)) return 2;
        if (optBtn3.isMouseOver(mouseX, mouseY)) return 3;
        if (optBtn1.isActive() && optBtn1.isFocused()) return 1;
        if (optBtn2.isActive() && optBtn2.isFocused()) return 2;
        if (optBtn3.isActive() && optBtn3.isFocused()) return 3;
        return 0;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (visible) {
            if (optBtn1.mouseClicked(mouseX, mouseY, button)) {
                setFocusedButton(optBtn1);
                return true;
            }
            if (optBtn2.mouseClicked(mouseX, mouseY, button)) {
                setFocusedButton(optBtn2);
                return true;
            }
            if (optBtn3.mouseClicked(mouseX, mouseY, button)) {
                setFocusedButton(optBtn3);
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (visible && focused) {
            if (optBtn1.isFocused()) return optBtn1.keyPressed(keyCode, scanCode, modifiers);
            if (optBtn2.isFocused()) return optBtn2.keyPressed(keyCode, scanCode, modifiers);
            if (optBtn3.isFocused()) return optBtn3.keyPressed(keyCode, scanCode, modifiers);
        }
        return false;
    }

    public void setMessage(String[] ideas) {
        visible = true;
        this.idea = ideas == null ? new String[]{"", "", ""} : ideas.clone();
        setOptionMessage(optBtn1, this.idea[0], false, true, "No mechanic status available.");
        setOptionMessage(optBtn2, this.idea[1], false, true, "No mechanic status available.");
        setOptionMessage(optBtn3, this.idea[2], false, true, "No mechanic status available.");
    }

    public void setMessage(ItemIdeas ideas) {
        visible = true;
        this.idea = ideas == null ? new String[]{"", "", ""} : ideas.names.clone();
        for (int i = 0; i < 3; i++) {
            boolean required = ideas != null && ideas.mechanicRequired[i];
            boolean verified = ideas == null || ideas.mechanicVerified[i];
            String description = ideas == null ? "Mechanic status unavailable." : ideas.mechanicDescriptions[i];
            String outputKind = ideas == null || ideas.outputKinds[i] == null
                    ? "item" : ItemIdeas.normalizeOutputKind(ideas.outputKinds[i]);
            description += "\nOutput type: " + outputKind;
            String candidateId = ideas == null || ideas.candidateImplementationIds[i] == null
                    ? "" : ideas.candidateImplementationIds[i];
            if (required && verified && !candidateId.isBlank()) {
                description += "\nVerified implementation: " + candidateId;
            }
            setOptionMessage(button(i), this.idea[i], required, verified, description);
        }
    }

    private Button button(int index) {
        return switch (index) {
            case 0 -> optBtn1;
            case 1 -> optBtn2;
            default -> optBtn3;
        };
    }

    private static void setOptionMessage(Button button, String text,
                                         boolean mechanicRequired, boolean mechanicVerified,
                                         String description) {
        var message = Component.literal(text == null ? "" : text);
        if (mechanicRequired && !mechanicVerified) {
            message = message.withStyle(ChatFormatting.RED);
        }
        button.setMessage(message);
        button.setTooltip(Tooltip.create(Component.literal(description == null ? "" : description)));
    }

    @Override
    public NarrationPriority narrationPriority() {
        return NarrationPriority.NONE;
    }

    @Override
    public void updateNarration(NarrationElementOutput output) {
    }

    @Override
    public void setFocused(boolean focused) {
        this.focused = focused;
        if (!focused) {
            setFocusedButton(null);
        } else if (!optBtn1.isFocused() && !optBtn2.isFocused() && !optBtn3.isFocused()) {
            setFocusedButton(optBtn1);
        }
    }

    private void setFocusedButton(Button button) {
        optBtn1.setFocused(button == optBtn1);
        optBtn2.setFocused(button == optBtn2);
        optBtn3.setFocused(button == optBtn3);
    }

    @Override
    public boolean isFocused() {
        return focused;
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return visible && (optBtn1.isMouseOver(mouseX, mouseY)
                || optBtn2.isMouseOver(mouseX, mouseY)
                || optBtn3.isMouseOver(mouseX, mouseY));
    }

    public interface OnPressNum {
        void onPress(Button button, int index);
    }

    /** Keeps button interaction while the parent component renders the shared background. */
    private static final class TextOnlyButton extends Button {
        private TextOnlyButton(int x, int y, int width, int height, OnPress onPress) {
            super(x, y, width, height, Component.empty(), onPress, supplier -> supplier.get());
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
            Minecraft minecraft = Minecraft.getInstance();
            int textColor = getFGColor() | Mth.ceil(alpha * 255.0F) << 24;
            graphics.drawCenteredString(minecraft.font, getMessage(),
                    getX() + getWidth() / 2, getY() + (getHeight() - 8) / 2, textColor);
        }
    }
}
