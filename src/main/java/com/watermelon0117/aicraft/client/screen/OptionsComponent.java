package com.watermelon0117.aicraft.client.screen;

import com.watermelon0117.aicraft.gpt.ItemIdeas;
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
        Component tooltip = Component.literal(description == null ? "" : description);
        button.setTooltip(Tooltip.create(tooltip));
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
