package com.totallyspies.client;

import com.totallyspies.entity.AntigravityMotorcycleEntity;
import com.totallyspies.menu.AntigravityMotorcycleMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Simple pink fuel screen for the anti-gravity motorcycle: one coal slot, a flame and a fuel bar. */
public final class AntigravityMotorcycleScreen extends AbstractContainerScreen<AntigravityMotorcycleMenu> {
    private static final ResourceLocation FURNACE_TEXTURE =
            new ResourceLocation("minecraft", "textures/gui/container/furnace.png");
    private static final int OUTER = 0xFF8C0D52;
    private static final int ACCENT = 0xFFE8268F;
    private static final int FILL = 0xFFF9B7D9;
    private static final int HEADER = 0xFFD81E82;
    private static final int SLOT_BORDER = 0xFFA0185F;
    private static final int SLOT_BG = 0xFFE58BBE;
    private static final int TEXT = 0x6A0B40;
    private static final int BAR_X = 44;
    private static final int BAR_Y = 43;
    private static final int BAR_W = 88;
    private static final int BAR_H = 6;

    public AntigravityMotorcycleScreen(AntigravityMotorcycleMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 204;
        titleLabelY = 6;
        inventoryLabelY = AntigravityMotorcycleMenu.PLAYER_INV_Y - 11;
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

        // Rounded hot-pink frame with a soft pink body.
        graphics.fill(x + 1, y, x + imageWidth - 1, y + imageHeight, OUTER);
        graphics.fill(x, y + 1, x + imageWidth, y + imageHeight - 1, OUTER);
        graphics.fill(x + 2, y + 1, x + imageWidth - 2, y + imageHeight - 1, ACCENT);
        graphics.fill(x + 1, y + 2, x + imageWidth - 1, y + imageHeight - 2, ACCENT);
        graphics.fill(x + 3, y + 3, x + imageWidth - 3, y + imageHeight - 3, FILL);
        graphics.fill(x + 3, y + 3, x + imageWidth - 3, y + 17, HEADER);
        graphics.fill(x + 3, y + 17, x + imageWidth - 3, y + 18, 0xFFFF88CC);

        // Coal slot.
        drawSlot(graphics, x + AntigravityMotorcycleMenu.FUEL_SLOT_X - 1, y + AntigravityMotorcycleMenu.FUEL_SLOT_Y - 1);

        // Flame that empties as the current piece of coal burns.
        int burn = menu.getBurnTicks();
        graphics.blit(FURNACE_TEXTURE, x + 102, y + 24, 56, 36, 14, 14);
        if (burn > 0) {
            int flame = Math.min(13, Math.max(1, burn * 13 / AntigravityMotorcycleEntity.COAL_BURN_TICKS));
            graphics.blit(FURNACE_TEXTURE, x + 102, y + 37 - flame, 176, 12 - flame, 14, flame + 1);
        }

        // Fuel bar.
        graphics.fill(x + BAR_X, y + BAR_Y, x + BAR_X + BAR_W, y + BAR_Y + BAR_H, SLOT_BORDER);
        graphics.fill(x + BAR_X + 1, y + BAR_Y + 1, x + BAR_X + BAR_W - 1, y + BAR_Y + BAR_H - 1, 0xFF5A0A36);
        if (burn > 0) {
            int width = Math.min(BAR_W - 2, Math.max(1, burn * (BAR_W - 2) / AntigravityMotorcycleEntity.COAL_BURN_TICKS));
            int color = menu.isPowered() ? 0xFFFF4FB0 : 0xFFFF9AD2;
            graphics.fill(x + BAR_X + 1, y + BAR_Y + 1, x + BAR_X + 1 + width, y + BAR_Y + BAR_H - 1, color);
        }

        // Trunk storage slots (2x9).
        for (int row = 0; row < AntigravityMotorcycleEntity.STORAGE_ROWS; row++) {
            for (int column = 0; column < AntigravityMotorcycleEntity.STORAGE_COLS; column++) {
                drawSlot(graphics,
                        x + AntigravityMotorcycleMenu.STORAGE_X - 1 + column * 18,
                        y + AntigravityMotorcycleMenu.STORAGE_Y - 1 + row * 18);
            }
        }

        // Player inventory.
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                drawSlot(graphics, x + 7 + column * 18, y + AntigravityMotorcycleMenu.PLAYER_INV_Y - 1 + row * 18);
            }
        }
        for (int column = 0; column < 9; column++) {
            drawSlot(graphics, x + 7 + column * 18, y + AntigravityMotorcycleMenu.PLAYER_HOTBAR_Y - 1);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, 0xFFFFFF, true);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, TEXT, false);
        Component coal = Component.translatable("container.totallyspies.antigravity_motorcycle.coal");
        graphics.drawString(font, coal, 8, 27, TEXT, false);
        Component remaining = Component.translatable("container.totallyspies.antigravity_motorcycle.remaining",
                (menu.getBurnTicks() + 19) / 20);
        graphics.drawString(font, remaining, 120, 27, TEXT, false);
        Component storage = Component.translatable("container.totallyspies.antigravity_motorcycle.storage");
        graphics.drawString(font, storage, 8, AntigravityMotorcycleMenu.STORAGE_Y - 11, TEXT, false);
    }

    private static void drawSlot(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y, x + 18, y + 18, SLOT_BORDER);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, SLOT_BG);
    }
}
