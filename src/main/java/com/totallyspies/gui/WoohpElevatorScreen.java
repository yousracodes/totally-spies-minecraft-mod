package com.totallyspies.gui;

import com.totallyspies.network.ModNetworking;
import com.totallyspies.network.WoohpElevatorActionPacket;
import com.totallyspies.world.WoohpElevatorService;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Sleek neon WOOHP Pneumatic Elevator Floor-Selector Screen.
 * Clicking any floor launches a smooth in-shaft pneumatic ride straight to that floor.
 */
@OnlyIn(Dist.CLIENT)
public class WoohpElevatorScreen extends Screen {
    private static final int PANEL_WIDTH = 276;
    private static final int PANEL_HEIGHT = 216;

    private final BlockPos padPos;
    private int currentFloorIdx;

    public WoohpElevatorScreen(BlockPos padPos) {
        super(Component.literal("WOOHP Pneumatic Elevator"));
        this.padPos = padPos;
    }

    @Override
    protected void init() {
        super.init();
        Minecraft mc = Minecraft.getInstance();
        this.currentFloorIdx = mc.player != null
                ? WoohpElevatorService.getNearestFloorIndex(mc.player.getY())
                : 1;

        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;
        int btnX = left + 16;
        int btnW = PANEL_WIDTH - 32;
        int btnH = 22;

        // Render floors top-to-bottom like a real skyscraper elevator panel (Roof -> Floor 2 -> 1 -> 0 -> B1)
        int floorCount = WoohpElevatorService.FLOOR_NAMES.length;
        for (int row = 0; row < floorCount; row++) {
            final int floorIdx = floorCount - 1 - row;
            boolean isHere = (floorIdx == this.currentFloorIdx);
            String label = "[" + WoohpElevatorService.FLOOR_CODES[floorIdx] + "]  "
                    + WoohpElevatorService.FLOOR_NAMES[floorIdx]
                    + (isHere ? "  ●" : "");

            int y = top + 38 + row * 26;
            Button floorBtn = Button.builder(Component.literal(label), b -> {
                ModNetworking.CHANNEL.sendToServer(new WoohpElevatorActionPacket(floorIdx, this.padPos));
                this.onClose();
            }).bounds(btnX, y, btnW, btnH).build();
            floorBtn.active = !isHere;
            this.addRenderableWidget(floorBtn);
        }

        // Bottom quick-exit button back to field coordinates
        int exitY = top + PANEL_HEIGHT - 34;
        this.addRenderableWidget(Button.builder(
                Component.literal("✦ Beam Back to Field (Overworld)"),
                b -> {
                    ModNetworking.CHANNEL.sendToServer(new WoohpElevatorActionPacket(WoohpElevatorService.ACTION_RETURN_FIELD, this.padPos));
                    this.onClose();
                }
        ).bounds(btnX, exitY, btnW, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);

        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;

        // Outer neon cyan glow border
        graphics.fill(left - 2, top - 2, left + PANEL_WIDTH + 2, top + PANEL_HEIGHT + 2, 0xCC35E6FF);
        // Inner dark WOOHP spy-tech panel
        graphics.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0xF010182B);
        // Header bar accent
        graphics.fill(left, top, left + PANEL_WIDTH, top + 28, 0xFF1A2542);
        graphics.fill(left, top + 28, left + PANEL_WIDTH, top + 30, 0xFFFF55B8);

        graphics.drawCenteredString(this.font, "WOOHP PNEUMATIC ELEVATOR", left + PANEL_WIDTH / 2, top + 9, 0xFF66F4FF);
        graphics.drawCenteredString(this.font, "Tip: [Space] Up • [Shift] Down inside the tube", left + PANEL_WIDTH / 2, top + PANEL_HEIGHT - 12, 0xFF9EB4D0);

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
