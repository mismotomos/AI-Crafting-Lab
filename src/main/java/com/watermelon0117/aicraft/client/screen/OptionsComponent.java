package com.watermelon0117.aicraft.client.screen;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

public class OptionsComponent implements Renderable, GuiEventListener, NarratableEntry {
    private Button optBtn1, optBtn2, optBtn3;
    public boolean visible = false;
    public OnPressNum optBtnPress;
    public String[] idea;
    private boolean[] mechanicFound = new boolean[3];
    private String[] mechanicDescriptions = new String[3];
    private boolean focused;

    public void init(int leftPos, int topPos, OnPressNum optBtnPress) {
        optBtn1 = Button.builder(Component.empty(), this::optBtnPress1).bounds(leftPos + 98, topPos + 16, 70, 17).build();
        optBtn2 = Button.builder(Component.empty(), this::optBtnPress2).bounds(leftPos + 98, topPos + 33, 70, 17).build();
        optBtn3 = Button.builder(Component.empty(), this::optBtnPress3).bounds(leftPos + 98, topPos + 50, 70, 18).build();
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
            optBtn1.render(graphics, mouseX, mouseY, partialTicks);
            optBtn2.render(graphics, mouseX, mouseY, partialTicks);
            optBtn3.render(graphics, mouseX, mouseY, partialTicks);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (visible) {
            if (optBtn1.mouseClicked(mouseX, mouseY, button)) return true;
            if (optBtn2.mouseClicked(mouseX, mouseY, button)) return true;
            if (optBtn3.mouseClicked(mouseX, mouseY, button)) return true;
        }
        return false;
    }

    public void setMessage(String[] idea) {
        setMessage(idea, mechanicFound, mechanicDescriptions);
    }

    public void setMessage(String[] idea, boolean[] found, String[] descriptions) {
        visible = true;
        this.idea = idea == null ? new String[3] : idea.clone();
        this.mechanicFound = found == null ? new boolean[3] : found.clone();
        this.mechanicDescriptions = descriptions == null ? new String[3] : descriptions.clone();
        setOptionMessage(optBtn1, this.idea[0], 0);
        setOptionMessage(optBtn2, this.idea[1], 1);
        setOptionMessage(optBtn3, this.idea[2], 2);
    }

    private void setOptionMessage(Button button, String text, int index) {
        String safeText = text == null ? "" : text;
        boolean available = index < mechanicFound.length && mechanicFound[index];
        String description = index < mechanicDescriptions.length
                ? mechanicDescriptions[index] : "Механика не проверена.";
        Component label = Component.literal(safeText);
        if (!available) label = label.withStyle(ChatFormatting.RED);
        button.setMessage(label);
        button.setTooltip(Tooltip.create(Component.literal(description == null ? "" : description)));
    }

    @Override
    public NarrationPriority narrationPriority() { return NarrationPriority.NONE; }

    @Override
    public void updateNarration(NarrationElementOutput output) {
    }

    @Override
    public void setFocused(boolean focused) { this.focused = focused; }

    @Override
    public boolean isFocused() { return focused; }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return visible && (optBtn1.isMouseOver(mouseX, mouseY)
                || optBtn2.isMouseOver(mouseX, mouseY)
                || optBtn3.isMouseOver(mouseX, mouseY));
    }

    public interface OnPressNum {
        void onPress(Button button, int index);
    }
}
