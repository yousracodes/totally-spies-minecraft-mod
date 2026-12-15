package com.totallyspies.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.totallyspies.client.GadgetWheelClientEvents.GadgetId;
import com.totallyspies.client.GadgetWheelClientEvents.WheelEntry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Totally Spies WOOHP radial Gadget Wheel.
 * Hold Tab to pick which worn/equipped spy gadget is armed on your Use Active Gadget keybind (default C).
 * Release Tab, left-click a slice, or press 1-9 to select it; then press C anytime to fire/open/toggle it.
 */
@OnlyIn(Dist.CLIENT)
public final class GadgetWheelScreen extends Screen {
    private static final float OUTER_RADIUS = 92.0F;
    private static final float INNER_RADIUS = 34.0F;
    private static final float DEADZONE_RADIUS = 24.0F;
    private static final float ICON_RADIUS = 64.0F;

    private final List<WheelEntry> entries = new ArrayList<>();
    private int hoveredIndex = -1;
    private float openProgress = 0.0F;
    private boolean finished;

    public GadgetWheelScreen() {
        super(Component.translatable("gui.totallyspies.gadget_wheel.title"));
    }

    @Override
    protected void init() {
        super.init();
        entries.clear();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            entries.addAll(GadgetWheelClientEvents.getAvailableGadgets(mc.player));
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !mc.player.isAlive()) {
            onClose();
            return;
        }
        // Release the wheel key to select the hovered gadget as active (for C) and close
        if (!isWheelKeyHeld(mc)) {
            if (!finished && hoveredIndex >= 0 && hoveredIndex < entries.size()) {
                selectEntry(hoveredIndex);
            } else {
                onClose();
            }
        }
    }

    private static boolean isWheelKeyHeld(Minecraft mc) {
        InputConstants.Key key = GadgetWheelClientEvents.KEY_GADGET_WHEEL.getKey();
        long window = mc.getWindow().getWindow();
        if (key.getType() == InputConstants.Type.KEYSYM) {
            return InputConstants.isKeyDown(window, key.getValue());
        }
        if (key.getType() == InputConstants.Type.MOUSE) {
            return GLFW.glfwGetMouseButton(window, key.getValue()) == GLFW.GLFW_PRESS;
        }
        return false;
    }

    private void selectEntry(int index) {
        if (finished || index < 0 || index >= entries.size()) {
            return;
        }
        finished = true;
        Minecraft mc = Minecraft.getInstance();
        GadgetWheelClientEvents.selectGadget(mc, entries.get(index));
        mc.setScreen(null);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            finished = true;
            onClose();
            return true;
        }
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            updateHoveredIndex(mouseX, mouseY);
            if (hoveredIndex >= 0 && hoveredIndex < entries.size()) {
                selectEntry(hoveredIndex);
                return true;
            }
            finished = true;
            onClose();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            finished = true;
            onClose();
            return true;
        }
        // Number keys 1..9 select the corresponding gadget immediately
        if (keyCode >= GLFW.GLFW_KEY_1 && keyCode <= GLFW.GLFW_KEY_9) {
            int idx = keyCode - GLFW.GLFW_KEY_1;
            if (idx < entries.size()) {
                selectEntry(idx);
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void updateHoveredIndex(double mouseX, double mouseY) {
        if (entries.isEmpty()) {
            hoveredIndex = -1;
            return;
        }
        float cx = this.width / 2.0F;
        float cy = this.height / 2.0F;
        double dx = mouseX - cx;
        double dy = mouseY - cy;
        double dist = Math.hypot(dx, dy);
        if (dist < DEADZONE_RADIUS) {
            hoveredIndex = -1;
            return;
        }
        double angle = Math.atan2(dy, dx) + Math.PI / 2.0D;
        if (angle < 0.0D) {
            angle += Math.PI * 2.0D;
        }
        double sliceAngle = (Math.PI * 2.0D) / entries.size();
        double shifted = (angle + sliceAngle / 2.0D) % (Math.PI * 2.0D);
        hoveredIndex = Mth.clamp((int) (shifted / sliceAngle), 0, entries.size() - 1);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        openProgress = Math.min(1.0F, openProgress + Math.max(0.14F, partialTick * 0.35F));
        float ease = 1.0F - (float) Math.pow(1.0F - openProgress, 3.0D);

        updateHoveredIndex(mouseX, mouseY);

        float cx = this.width / 2.0F;
        float cy = this.height / 2.0F;
        float outerR = OUTER_RADIUS * (0.78F + 0.22F * ease);
        float innerR = INNER_RADIUS * (0.78F + 0.22F * ease);
        float iconR = ICON_RADIUS * (0.78F + 0.22F * ease);

        Matrix4f pose = guiGraphics.pose().last().pose();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        drawRing(pose, cx, cy, outerR, outerR + 2.6F, 64, 0xCCFF5CB8);
        drawRing(pose, cx, cy, innerR - 1.8F, innerR, 48, 0xCC5CE1FF);

        if (entries.isEmpty()) {
            drawRing(pose, cx, cy, innerR, outerR, 64, 0xB818122B);
            drawDisc(pose, cx, cy, innerR - 1.8F, 48, 0xD4140E24);
            RenderSystem.disableBlend();

            guiGraphics.drawCenteredString(this.font,
                    Component.translatable("gui.totallyspies.gadget_wheel.empty"),
                    (int) cx, (int) cy - 4, 0xFFE6F4FF);
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        WheelEntry currentlyArmed = player != null ? GadgetWheelClientEvents.resolveActiveEntry(player) : null;
        GadgetId armedId = currentlyArmed != null ? currentlyArmed.id() : null;

        int count = entries.size();
        float sliceArc = (float) (Math.PI * 2.0D / count);
        float gap = count > 1 ? 0.032F : 0.0F;

        for (int i = 0; i < count; i++) {
            WheelEntry entry = entries.get(i);
            boolean hovered = (i == hoveredIndex);
            boolean armed = (entry.id() == armedId);
            float centerAngle = (float) (-Math.PI / 2.0D) + i * sliceArc;
            float startAngle = centerAngle - sliceArc / 2.0F + gap / 2.0F;
            float endAngle = centerAngle + sliceArc / 2.0F - gap / 2.0F;

            float sliceOuter = hovered ? outerR + 6.0F : outerR;
            int fillColor;
            if (hovered) {
                fillColor = 0xDC000000 | darkenColor(entry.accentRgb(), 0.58F);
            } else if (armed) {
                fillColor = 0xCC000000 | darkenColor(entry.accentRgb(), 0.34F);
            } else {
                fillColor = 0xB819132E;
            }
            int rimColor = (hovered || armed)
                    ? (0xFF000000 | entry.accentRgb())
                    : 0x77FFFFFF;

            drawWedge(pose, cx, cy, innerR, sliceOuter, startAngle, endAngle, 28, fillColor);
            drawWedge(pose, cx, cy, sliceOuter - 2.6F, sliceOuter, startAngle, endAngle, 28, rimColor);
        }

        drawDisc(pose, cx, cy, innerR - 1.8F, 48, 0xDE160E28);
        RenderSystem.disableBlend();

        for (int i = 0; i < count; i++) {
            WheelEntry entry = entries.get(i);
            boolean hovered = (i == hoveredIndex);
            boolean armed = (entry.id() == armedId);
            float centerAngle = (float) (-Math.PI / 2.0D) + i * sliceArc;
            float r = hovered ? iconR + 3.0F : iconR;
            int ix = Math.round(cx + Mth.cos(centerAngle) * r) - 8;
            int iy = Math.round(cy + Mth.sin(centerAngle) * r) - 8;

            guiGraphics.renderItem(entry.icon(), ix, iy);

            if (player != null && entry.cooldownItem() != null) {
                float cd = player.getCooldowns().getCooldownPercent(entry.cooldownItem(), partialTick);
                if (cd > 0.0F) {
                    int barW = Math.round(16 * cd);
                    guiGraphics.fill(ix, iy + 15, ix + 16, iy + 17, 0xAA000000);
                    guiGraphics.fill(ix, iy + 15, ix + barW, iy + 17, 0xFF5CE1FF);
                }
            }

            if (i < 9) {
                String num = armed ? "★" : String.valueOf(i + 1);
                int nx = Math.round(cx + Mth.cos(centerAngle) * (innerR + 10.5F));
                int ny = Math.round(cy + Mth.sin(centerAngle) * (innerR + 10.5F)) - 4;
                guiGraphics.drawCenteredString(this.font, num, nx, ny,
                        armed ? 0xFFFFE066 : (hovered ? 0xFFFFFFFF : 0xAAC8D6F0));
            }
        }

        String useKey = GadgetWheelClientEvents.KEY_USE_ACTIVE_GADGET.getTranslatedKeyMessage().getString().toUpperCase();
        if (hoveredIndex >= 0 && hoveredIndex < count) {
            WheelEntry sel = entries.get(hoveredIndex);
            guiGraphics.drawCenteredString(this.font, sel.label(),
                    (int) cx, (int) (cy - outerR - 23), 0xFFFFFFFF);
            guiGraphics.drawCenteredString(this.font,
                    Component.translatable("gui.totallyspies.gadget_wheel.bind_hint", useKey, sel.actionHint()),
                    (int) cx, (int) (cy - outerR - 12), 0xFF000000 | sel.accentRgb());
            guiGraphics.drawCenteredString(this.font,
                    Component.literal("WOOHP"), (int) cx, (int) cy - 4, 0xFFFF7AD9);
        } else {
            guiGraphics.drawCenteredString(this.font,
                    Component.literal("WOOHP"), (int) cx, (int) cy - 8, 0xFFFF7AD9);
            guiGraphics.drawCenteredString(this.font,
                    Component.literal("[" + useKey + "]"), (int) cx, (int) cy + 3, 0xFF5CE1FF);
        }
    }

    private static int darkenColor(int rgb, float factor) {
        int r = Math.min(255, Math.round(((rgb >> 16) & 0xFF) * factor));
        int g = Math.min(255, Math.round(((rgb >> 8) & 0xFF) * factor));
        int b = Math.min(255, Math.round((rgb & 0xFF) * factor));
        return (r << 16) | (g << 8) | b;
    }

    private static void drawRing(Matrix4f pose, float cx, float cy, float rInner, float rOuter, int segments, int argb) {
        drawWedge(pose, cx, cy, rInner, rOuter, 0.0F, (float) (Math.PI * 2.0D), segments, argb);
    }

    private static void drawDisc(Matrix4f pose, float cx, float cy, float radius, int segments, int argb) {
        int a = (argb >>> 24) & 0xFF;
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;

        BufferBuilder buf = Tesselator.getInstance().getBuilder();
        buf.begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
        buf.vertex(pose, cx, cy, 0.0F).color(r, g, b, a).endVertex();
        for (int i = 0; i <= segments; i++) {
            float angle = (float) (i * Math.PI * 2.0D / segments);
            buf.vertex(pose, cx + Mth.cos(angle) * radius, cy + Mth.sin(angle) * radius, 0.0F)
                    .color(r, g, b, a).endVertex();
        }
        Tesselator.getInstance().end();
    }

    private static void drawWedge(Matrix4f pose, float cx, float cy, float rInner, float rOuter,
                                  float startAngle, float endAngle, int segments, int argb) {
        int a = (argb >>> 24) & 0xFF;
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;

        BufferBuilder buf = Tesselator.getInstance().getBuilder();
        buf.begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i <= segments; i++) {
            float t = (float) i / segments;
            float angle = startAngle + (endAngle - startAngle) * t;
            float cos = Mth.cos(angle);
            float sin = Mth.sin(angle);
            buf.vertex(pose, cx + cos * rOuter, cy + sin * rOuter, 0.0F).color(r, g, b, a).endVertex();
            buf.vertex(pose, cx + cos * rInner, cy + sin * rInner, 0.0F).color(r, g, b, a).endVertex();
        }
        Tesselator.getInstance().end();
    }
}
