package com.totallyspies.client;

import com.totallyspies.menu.JetpackMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Custom WOOHP-themed spy-tech interface for the Heart Jetpack Backpack:
 * 54 storage slots (6x9), dedicated Coal fuel chamber with animated jet flame gauge,
 * and an interactive Flight Mode ON/OFF toggle button.
 */
public final class JetpackScreen extends AbstractContainerScreen<JetpackMenu> {
    private static final ResourceLocation FURNACE_TEXTURE =
            new ResourceLocation("minecraft", "textures/gui/container/furnace.png");

    private Button flightButton;

    public JetpackScreen(JetpackMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 248;
        this.imageHeight = 236;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 136;
        this.titleLabelX = 10;
        this.titleLabelY = 7;
    }

    @Override
    protected void init() {
        super.init();
        this.flightButton = addRenderableWidget(
                Button.builder(getFlightButtonLabel(), button -> {
                            if (minecraft != null && minecraft.gameMode != null) {
                                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, JetpackMenu.BUTTON_TOGGLE_FLIGHT);
                            }
                        })
                        .bounds(leftPos + 182, topPos + 108, 58, 18)
                        .build()
        );
        addRenderableWidget(
                Button.builder(Component.translatable("gui.totallyspies.jetpack.open_inv"),
                                button -> JetpackClientEvents.openVanillaInventoryBypass())
                        .bounds(leftPos + 182, topPos + 206, 58, 18)
                        .build()
        );
    }

    private Component getFlightButtonLabel() {
        return Component.translatable(menu.isFlightModeEnabled()
                ? "gui.totallyspies.jetpack.flight_on"
                : "gui.totallyspies.jetpack.flight_off");
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (flightButton != null) {
            flightButton.setMessage(getFlightButtonLabel());
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;

        // Outer glossy hot-pink Totally Spies chassis
        drawRoundedPanel(graphics, x, y, imageWidth, imageHeight, 0xFF8C0D52, 0xFFE8268F, 0xFF28192C);

        // Sleek header bar across top
        graphics.fill(x + 3, y + 3, x + imageWidth - 3, y + 18, 0xFFD81E82);
        graphics.fill(x + 3, y + 18, x + imageWidth - 3, y + 19, 0xFFFF88CC);

        // Decorative yellow flower badge in header right corner
        graphics.fill(x + imageWidth - 15, y + 6, x + imageWidth - 9, y + 14, 0xFFFFD038);
        graphics.fill(x + imageWidth - 17, y + 8, x + imageWidth - 7, y + 12, 0xFFFFD038);
        graphics.fill(x + imageWidth - 13, y + 9, x + imageWidth - 11, y + 11, 0xFFE8268F);

        // Main 54-slot storage recessed bay (left)
        graphics.fill(x + 6, y + 20, x + 172, y + 132, 0xFF1A1020);
        for (int row = 0; row < 6; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlotBox(graphics, x + 7 + col * 18, y + 21 + row * 18, 0xFF3E2947, 0xFF5D3F69);
            }
        }

        // Player inventory recessed bay (bottom)
        graphics.fill(x + 6, y + 146, x + 172, y + 228, 0xFF1A1020);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlotBox(graphics, x + 7 + col * 18, y + 147 + row * 18, 0xFF34243D, 0xFF523B5E);
            }
        }
        for (int col = 0; col < 9; col++) {
            drawSlotBox(graphics, x + 7 + col * 18, y + 207, 0xFF3A2844, 0xFF5B4169);
        }

        // Right-hand WOOHP Jet Fuel & Flight Control module
        graphics.fill(x + 176, y + 20, x + 243, y + 132, 0xFF1E1326);
        graphics.fill(x + 176, y + 20, x + 243, y + 21, 0xFFFF66B8);
        graphics.fill(x + 176, y + 131, x + 243, y + 132, 0xFF7A1D56);

        // Coal Fuel slot frame
        drawSlotBox(graphics, x + 201, y + 41, 0xFF47253D, 0xFFFF88CC);

        // Flame icon & animated burn progress
        int fuelTicks = menu.getFuelTicks();
        int maxFuelTicks = menu.getMaxFuelTicks();
        graphics.blit(FURNACE_TEXTURE, x + 203, y + 63, 56, 36, 14, 14);
        if (fuelTicks > 0) {
            int flameH = Math.min(13, Math.max(1, fuelTicks * 13 / maxFuelTicks));
            graphics.blit(FURNACE_TEXTURE, x + 203, y + 76 - flameH, 176, 12 - flameH, 14, flameH + 1);
        }

        // Horizontal glowing fuel bar
        int barX = x + 183;
        int barY = y + 82;
        int barW = 54;
        int barH = 7;
        graphics.fill(barX, barY, barX + barW, barY + barH, 0xFF120B16);
        if (fuelTicks > 0) {
            int fillW = Math.min(barW - 2, Math.max(1, fuelTicks * (barW - 2) / maxFuelTicks));
            int barColor = menu.isFlightModeEnabled() ? 0xFFFF7A26 : 0xFFFFC436;
            graphics.fill(barX + 1, barY + 1, barX + 1 + fillW, barY + barH - 1, barColor);
        }

        // Status info card on bottom-right next to player inventory
        graphics.fill(x + 176, y + 146, x + 243, y + 228, 0xFF1E1326);
        graphics.fill(x + 176, y + 146, x + 243, y + 147, 0xFF7E3A8A);
        int badgeColor = menu.isFlightModeEnabled() ? 0xFF22D37A : 0xFF7B6C86;
        graphics.fill(x + 182, y + 154, x + 188, y + 160, badgeColor);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, 0xFFFFFF, true);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xF5B8DA, false);

        // Fuel module labels
        graphics.drawString(font, Component.translatable("gui.totallyspies.jetpack.fuel_label"), 184, 27, 0xFFD45A, false);
        int seconds = (menu.getFuelTicks() + 19) / 20;
        graphics.drawString(font, Component.translatable("gui.totallyspies.jetpack.seconds", seconds), 185, 94, 0xE6D8F0, false);

        // Bottom-right quick status / controls legend
        graphics.drawString(font,
                Component.translatable(menu.isFlightModeEnabled()
                        ? "gui.totallyspies.jetpack.status_wings"
                        : "gui.totallyspies.jetpack.status_pack"),
                192, 153, menu.isFlightModeEnabled() ? 0x5FF5A8 : 0xC4B4CE, false);
        graphics.drawString(font, Component.translatable("gui.totallyspies.jetpack.hint_space"), 181, 168, 0xB89EC9, false);
        graphics.drawString(font, Component.translatable("gui.totallyspies.jetpack.hint_coal"), 181, 180, 0xB89EC9, false);
        graphics.drawString(font, Component.translatable("gui.totallyspies.jetpack.hint_keys"), 181, 193, 0x8F7AA0, false);
    }

    private static void drawRoundedPanel(GuiGraphics graphics, int x, int y, int w, int h,
                                         int outerBorder, int accentBorder, int fill) {
        graphics.fill(x + 1, y, x + w - 1, y + h, outerBorder);
        graphics.fill(x, y + 1, x + w, y + h - 1, outerBorder);
        graphics.fill(x + 2, y + 1, x + w - 2, y + h - 1, accentBorder);
        graphics.fill(x + 1, y + 2, x + w - 1, y + h - 2, accentBorder);
        graphics.fill(x + 3, y + 3, x + w - 3, y + h - 3, fill);
    }

    private static void drawSlotBox(GuiGraphics graphics, int x, int y, int bg, int border) {
        graphics.fill(x, y, x + 18, y + 18, border);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, bg);
    }
}
