package com.totallyspies.client;

import com.totallyspies.entity.HoverboardEntity;
import com.totallyspies.menu.HoverboardMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public final class HoverboardScreen extends AbstractContainerScreen<HoverboardMenu> {
    private static final ResourceLocation INVENTORY_TEXTURE = new ResourceLocation("minecraft", "textures/gui/container/generic_54.png");
    private static final ResourceLocation FURNACE_TEXTURE = new ResourceLocation("minecraft", "textures/gui/container/furnace.png");
    public HoverboardScreen(HoverboardMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 166;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(INVENTORY_TEXTURE, leftPos, topPos, 0, 0, imageWidth, 17);
        graphics.fill(leftPos + 7, topPos + 17, leftPos + 169, topPos + 70, 0xFFC6C6C6);
        graphics.blit(INVENTORY_TEXTURE, leftPos, topPos + 17, 0, 17, 7, 53);
        graphics.blit(INVENTORY_TEXTURE, leftPos + 169, topPos + 17, 169, 17, 7, 53);
        graphics.blit(INVENTORY_TEXTURE, leftPos, topPos + 70, 0, 126, imageWidth, 96);
        graphics.blit(INVENTORY_TEXTURE, leftPos + 43, topPos + 34, 7, 17, 18, 18);
        graphics.blit(FURNACE_TEXTURE, leftPos + 79, topPos + 35, 56, 36, 14, 14);
        int height = Math.min(13, menu.getBurnTicks() * 13 / HoverboardEntity.COAL_BURN_TICKS);
        if (height > 0) {
            graphics.blit(FURNACE_TEXTURE, leftPos + 79, topPos + 48 - height,
                    176, 12 - height, 14, height + 1);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        graphics.drawString(font, Component.translatable("container.totallyspies.hoverboard.coal"), 8, 22, 0x404040, false);
        graphics.drawString(font, Component.translatable("container.totallyspies.hoverboard.remaining",
                (menu.getBurnTicks() + 19) / 20), 78, 53, 0x404040, false);
    }
}
