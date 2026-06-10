package com.totallyspies.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class CompowderScreen extends Screen {
    private static final Component TITLE = Component.literal("Compowder");
    private static final Component STATUS = Component.literal("WOOHP connection online");
    private static final Component MISSION = Component.literal("Current Mission: None");

    public CompowderScreen() {
        super(TITLE);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);

        int panelWidth = 220;
        int panelHeight = 100;
        int left = (width - panelWidth) / 2;
        int top = (height - panelHeight) / 2;

        graphics.fill(left, top, left + panelWidth, top + panelHeight, 0xEE2A1836);
        graphics.fill(left + 4, top + 4, left + panelWidth - 4, top + panelHeight - 4, 0xEE4D275F);
        graphics.drawCenteredString(font, TITLE, width / 2, top + 16, 0xFFFF8BD9);
        graphics.drawString(font, STATUS, left + 18, top + 44, 0xFFFFFFFF);
        graphics.drawString(font, MISSION, left + 18, top + 62, 0xFFEAD7FF);

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
