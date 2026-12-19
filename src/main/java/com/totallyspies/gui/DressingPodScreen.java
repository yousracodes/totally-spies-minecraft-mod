package com.totallyspies.gui;

import com.totallyspies.block.glam.GlamGadgetBlockEntity;
import com.totallyspies.client.ClientAgentData;
import com.totallyspies.client.ClientCustomOutfitManager;
import com.totallyspies.client.ClientSpySuitData;
import com.totallyspies.client.DressingPodCameraHandler;
import com.totallyspies.network.DressingPodActionPacket;
import com.totallyspies.network.ModNetworking;
import com.totallyspies.network.SetSpySuitPacket;
import com.totallyspies.spy.CustomOutfitSlot;
import com.totallyspies.spy.OutfitColor;
import com.totallyspies.spy.OutfitHeadwear;
import com.totallyspies.spy.OutfitOuterwear;
import com.totallyspies.spy.SpyOutfit;
import com.totallyspies.spy.SpySuit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

/**
 * Compact, translucent pink-glass wardrobe HUD for the Mini WOOHP Dressing Pod.
 * Keeps the screen mostly open so your character standing inside the glowing ring
 * stays front and center, with no Compowder frame.
 */
public class DressingPodScreen extends Screen {
    private static final int PANEL_BG = 0xAE240E22;
    private static final int PANEL_INNER = 0x80381534;
    private static final int BORDER_PINK = 0xEEFF5FB8;
    private static final int BORDER_SOFT = 0x88F7A8D8;
    private static final int BTN_IDLE = 0xA64A1C46;
    private static final int BTN_HOVER = 0xCC7A2870;
    private static final int BTN_ACTIVE = 0xDDE03B96;
    private static final int BTN_EQUIP = 0xE6FF3D9A;
    private static final int BTN_EQUIP_HOVER = 0xFFFF66B2;
    private static final int TEXT_WHITE = 0xFFFFFFFF;
    private static final int TEXT_PINK = 0xFFFFB8E2;
    private static final int TEXT_GOLD = 0xFFFFE58F;
    private static final int TEXT_SOFT = 0xFFD9C0D6;

    private enum Tab {
        SUIT("Suit"),
        LAYERS("Layer"),
        STYLE("Tint"),
        CUSTOM("PNG"),
        PRESETS("Save");

        final String label;
        Tab(String label) { this.label = label; }
    }

    private record UiButton(int x, int y, int w, int h, String label, int bg, int hoverBg, int textColor, Runnable onClick) {
        boolean contains(double mx, double my) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }

    private final BlockPos controllerPos;
    private final Direction podFacing;
    private final List<UiButton> buttons = new ArrayList<>();

    private SpyOutfit selectedOutfit = SpyOutfit.EMPTY;
    private Tab activeTab = Tab.SUIT;
    private int presetPage = 0;
    private boolean draggingTurntable;
    private double lastDragX;
    private boolean equipping;

    public DressingPodScreen(BlockPos controllerPos, Direction podFacing) {
        super(Component.literal("WOOHP Dressing Pod"));
        this.controllerPos = controllerPos;
        this.podFacing = podFacing;
    }

    @Override
    protected void init() {
        super.init();
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            selectedOutfit = ClientSpySuitData.getOutfit(player.getUUID());
            ClientSpySuitData.setPreviewOutfit(selectedOutfit);
        }
        DressingPodCameraHandler.beginPodSession(podFacing);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        buttons.clear();

        // Compact floating left card
        int panelW = 148;
        int panelH = Math.min(182, this.height - 20);
        int leftX = 8;
        int top = (this.height - panelH) / 2;

        drawGlassPanel(g, leftX, top, panelW, panelH);
        drawHeader(g, leftX, top, panelW, "POD WARDROBE");

        // Compact 5-tab strip
        Tab[] tabs = Tab.values();
        int tabGap = 2;
        int innerW = panelW - 12;
        int tabW = (innerW - tabGap * (tabs.length - 1)) / tabs.length;
        int tabY = top + 19;
        for (int i = 0; i < tabs.length; i++) {
            Tab tab = tabs[i];
            int tx = leftX + 6 + i * (tabW + tabGap);
            boolean active = tab == activeTab;
            addBtn(tx, tabY, tabW, 13, tab.label,
                    active ? BTN_ACTIVE : BTN_IDLE,
                    active ? BTN_ACTIVE : BTN_HOVER,
                    active ? TEXT_WHITE : TEXT_PINK,
                    () -> {
                        playBeep(1.3F);
                        if (tab == Tab.CUSTOM) ClientCustomOutfitManager.ensureLoaded();
                        activeTab = tab;
                    });
        }

        int bodyX = leftX + 6;
        int bodyY = tabY + 17;

        switch (activeTab) {
            case SUIT -> buildSuitTab(g, bodyX, bodyY, innerW);
            case LAYERS -> buildLayersTab(g, bodyX, bodyY, innerW);
            case STYLE -> buildStyleTab(g, bodyX, bodyY, innerW);
            case CUSTOM -> buildCustomTab(g, bodyX, bodyY, innerW);
            case PRESETS -> buildPresetsTab(g, bodyX, bodyY, innerW);
        }

        // Compact Equip + Clear footer inside the left card
        int footerY = top + panelH - 22;
        int clearW = 42;
        int equipW = innerW - clearW - 3;
        String equipLabel = selectedOutfit.hasAnyVisualLayer() ? "EQUIP" : "REMOVE";
        addBtn(bodyX, footerY, equipW, 16, equipLabel, BTN_EQUIP, BTN_EQUIP_HOVER, TEXT_WHITE, this::equipInPod);
        addBtn(bodyX + equipW + 3, footerY, clearW, 16, "CLEAR", 0xAA6E2A48, 0xCC9A3864, TEXT_WHITE, () -> {
            playBeep(0.95F);
            updateDraft(SpyOutfit.EMPTY);
        });

        // Tiny floating bottom-right turntable & close pill
        int pillW = 94;
        int pillH = 38;
        int pillX = this.width - pillW - 8;
        int pillY = this.height - pillH - 8;
        drawGlassPanel(g, pillX, pillY, pillW, pillH);
        int spinW = (pillW - 14) / 3;
        addBtn(pillX + 5, pillY + 5, spinW, 13, "<", BTN_IDLE, BTN_HOVER, TEXT_GOLD, () -> {
            playBeep(1.2F);
            DressingPodCameraHandler.addYawOffset(-45.0F);
        });
        addBtn(pillX + 7 + spinW, pillY + 5, spinW, 13, "FRONT", BTN_IDLE, BTN_HOVER, TEXT_WHITE, () -> {
            playBeep(1.3F);
            DressingPodCameraHandler.resetYawOffset();
        });
        addBtn(pillX + 9 + spinW * 2, pillY + 5, spinW, 13, ">", BTN_IDLE, BTN_HOVER, TEXT_GOLD, () -> {
            playBeep(1.2F);
            DressingPodCameraHandler.addYawOffset(45.0F);
        });
        addBtn(pillX + 5, pillY + 21, pillW - 10, 12, "CLOSE (Esc)", BTN_IDLE, BTN_HOVER, TEXT_SOFT, this::onClose);

        // Render all buttons with crisp scaled text
        for (UiButton b : buttons) {
            boolean hover = b.contains(mouseX, mouseY);
            g.fill(b.x, b.y, b.x + b.w, b.y + b.h, hover ? b.hoverBg : b.bg);
            g.renderOutline(b.x, b.y, b.w, b.h, hover ? BORDER_PINK : BORDER_SOFT);
            drawCenteredSmall(g, b.label, b.x + b.w / 2, b.y + (b.h - 6) / 2, b.w - 4, b.textColor);
        }

        super.render(g, mouseX, mouseY, partialTick);
    }

    private void buildSuitTab(GuiGraphics g, int x, int y, int w) {
        SpySuit current = selectedOutfit.baseSuit();
        drawSmall(g, "SUIT (" + (current.guiIndex() + 1) + "/" + SpySuit.guiCount() + ")", x, y, w, TEXT_PINK);

        int rowY = y + 10;
        addBtn(x, rowY, 16, 16, "<", BTN_IDLE, BTN_HOVER, TEXT_GOLD, () -> {
            playBeep(1.15F);
            updateDraft(selectedOutfit.withBaseSuit(selectedOutfit.baseSuit().previousForGui()));
        });
        g.fill(x + 18, rowY, x + w - 18, rowY + 16, PANEL_INNER);
        g.renderOutline(x + 18, rowY, w - 36, 16, BORDER_SOFT);
        drawCenteredSmall(g, current.getDisplayName(), x + w / 2, rowY + 5, w - 40, TEXT_WHITE);
        addBtn(x + w - 16, rowY, 16, 16, ">", BTN_IDLE, BTN_HOVER, TEXT_GOLD, () -> {
            playBeep(1.3F);
            updateDraft(selectedOutfit.withBaseSuit(selectedOutfit.baseSuit().nextForGui()));
        });

        int qY = rowY + 22;
        drawSmall(g, "QUICK PICK", x, qY, w, TEXT_SOFT);
        int qW = (w - 6) / 3;
        addBtn(x, qY + 10, qW, 15, "Sam", 0xAA1B6E3A, 0xCC269A52, TEXT_WHITE, () -> {
            playBeep(1.4F);
            updateDraft(selectedOutfit.withBaseSuit(SpySuit.SAM));
        });
        addBtn(x + qW + 3, qY + 10, qW, 15, "Clover", 0xAA8E1F3A, 0xCCBF2A4E, TEXT_WHITE, () -> {
            playBeep(1.4F);
            updateDraft(selectedOutfit.withBaseSuit(SpySuit.RED));
        });
        addBtn(x + (qW + 3) * 2, qY + 10, qW, 15, "Alex", 0xAA997A18, 0xCCC9A222, TEXT_WHITE, () -> {
            playBeep(1.4F);
            updateDraft(selectedOutfit.withBaseSuit(SpySuit.ALEX));
        });

        int infoY = qY + 31;
        g.fill(x, infoY, x + w, infoY + 42, PANEL_INNER);
        g.renderOutline(x, infoY, w, 42, BORDER_SOFT);
        drawSmall(g, "Outer: " + selectedOutfit.outerwear().getDisplayName(), x + 4, infoY + 4, w - 8, TEXT_WHITE);
        drawSmall(g, "Head: " + selectedOutfit.headwear().getDisplayName(), x + 4, infoY + 16, w - 8, TEXT_WHITE);
        drawSmall(g, "Tint: " + selectedOutfit.accentColor().getDisplayName(), x + 4, infoY + 28, w - 8, TEXT_PINK);
    }

    private void buildLayersTab(GuiGraphics g, int x, int y, int w) {
        drawSmall(g, "OUTERWEAR (3D)", x, y, w, TEXT_PINK);
        int row1 = y + 10;
        addBtn(x, row1, 16, 16, "<", BTN_IDLE, BTN_HOVER, TEXT_GOLD, () -> {
            playBeep(1.15F);
            updateDraft(selectedOutfit.withOuterwear(selectedOutfit.outerwear().previous()));
        });
        g.fill(x + 18, row1, x + w - 18, row1 + 16, PANEL_INNER);
        g.renderOutline(x + 18, row1, w - 36, 16, BORDER_SOFT);
        drawCenteredSmall(g, selectedOutfit.outerwear().getDisplayName(), x + w / 2, row1 + 5, w - 40, TEXT_WHITE);
        addBtn(x + w - 16, row1, 16, 16, ">", BTN_IDLE, BTN_HOVER, TEXT_GOLD, () -> {
            playBeep(1.3F);
            updateDraft(selectedOutfit.withOuterwear(selectedOutfit.outerwear().next()));
        });

        int hY = row1 + 26;
        drawSmall(g, "HEADWEAR", x, hY, w, TEXT_PINK);
        int row2 = hY + 10;
        addBtn(x, row2, 16, 16, "<", BTN_IDLE, BTN_HOVER, TEXT_GOLD, () -> {
            playBeep(1.15F);
            updateDraft(selectedOutfit.withHeadwear(selectedOutfit.headwear().previous()));
        });
        g.fill(x + 18, row2, x + w - 18, row2 + 16, PANEL_INNER);
        g.renderOutline(x + 18, row2, w - 36, 16, BORDER_SOFT);
        drawCenteredSmall(g, selectedOutfit.headwear().getDisplayName(), x + w / 2, row2 + 5, w - 40, TEXT_WHITE);
        addBtn(x + w - 16, row2, 16, 16, ">", BTN_IDLE, BTN_HOVER, TEXT_GOLD, () -> {
            playBeep(1.3F);
            updateDraft(selectedOutfit.withHeadwear(selectedOutfit.headwear().next()));
        });

        drawSmall(g, "Drag center to spin!", x, row2 + 28, w, TEXT_SOFT);
    }

    private void buildStyleTab(GuiGraphics g, int x, int y, int w) {
        drawSmall(g, "TINT: " + selectedOutfit.accentColor().getDisplayName(), x, y, w, TEXT_PINK);
        OutfitColor[] colors = OutfitColor.values();
        int cols = 3;
        int gap = 3;
        int cellW = (w - gap * (cols - 1)) / cols;
        int cellH = 15;
        for (int i = 0; i < colors.length; i++) {
            OutfitColor color = colors[i];
            int col = i % cols;
            int row = i / cols;
            int bx = x + col * (cellW + gap);
            int by = y + 10 + row * (cellH + gap);
            boolean active = selectedOutfit.accentColor() == color;
            int bg = 0xCC000000 | color.getBeamRgb();
            int labelCol = (color == OutfitColor.PEARL || color == OutfitColor.ALEX_GOLD || color == OutfitColor.CYBER_CYAN)
                    ? 0xFF181020 : TEXT_WHITE;
            String label = active ? "*" + color.getDisplayName() : color.getDisplayName();
            addBtn(bx, by, cellW, cellH, label, bg, bg, labelCol, () -> {
                playBeep(1.45F);
                updateDraft(selectedOutfit.withAccentColor(color));
            });
        }

        int rows = (colors.length + cols - 1) / cols;
        int hideY = y + 15 + rows * (cellH + gap);
        boolean hideArmor = selectedOutfit.hideArmor();
        addBtn(x, hideY, w, 16,
                hideArmor ? "HIDE ARMOR: ON" : "HIDE ARMOR: OFF",
                hideArmor ? 0xCC1E8A44 : BTN_IDLE,
                hideArmor ? 0xEE28AA56 : BTN_HOVER,
                TEXT_WHITE,
                () -> {
                    playBeep(hideArmor ? 0.9F : 1.5F);
                    updateDraft(selectedOutfit.withHideArmor(!hideArmor));
                });
    }

    private void buildCustomTab(GuiGraphics g, int x, int y, int w) {
        ClientCustomOutfitManager.ensureLoaded();
        List<String> localIds = ClientCustomOutfitManager.getLocalIds();
        drawSmall(g, "CUSTOM PNG (" + localIds.size() + "/" + SpyOutfit.MAX_CUSTOM_IMPORTS + ")", x, y, w, TEXT_PINK);

        int row1 = y + 10;
        addBtn(x, row1, 16, 16, "<", BTN_IDLE, BTN_HOVER, TEXT_GOLD, () -> {
            playBeep(1.15F);
            cycleCustomTexture(localIds, -1);
        });
        g.fill(x + 18, row1, x + w - 18, row1 + 16, PANEL_INNER);
        g.renderOutline(x + 18, row1, w - 36, 16, BORDER_SOFT);
        String activeName = selectedOutfit.hasCustomLayer()
                ? ClientCustomOutfitManager.getDisplayName(selectedOutfit.customTextureId())
                : (localIds.isEmpty() ? "No PNGs" : "None");
        drawCenteredSmall(g, activeName, x + w / 2, row1 + 5, w - 40, TEXT_WHITE);
        addBtn(x + w - 16, row1, 16, 16, ">", BTN_IDLE, BTN_HOVER, TEXT_GOLD, () -> {
            playBeep(1.3F);
            cycleCustomTexture(localIds, 1);
        });

        String slotLabel = selectedOutfit.hasCustomLayer()
                ? "LAYER: " + selectedOutfit.customSlot().getDisplayName()
                : "LAYER: Pick PNG";
        addBtn(x, row1 + 22, w, 15, slotLabel,
                selectedOutfit.hasCustomLayer() ? BTN_ACTIVE : BTN_IDLE,
                BTN_HOVER, TEXT_WHITE, () -> {
                    if (!selectedOutfit.customTextureId().isEmpty()) {
                        playBeep(1.4F);
                        CustomOutfitSlot next = switch (selectedOutfit.customSlot()) {
                            case BASE -> CustomOutfitSlot.OUTER;
                            case OUTER -> CustomOutfitSlot.HEAD;
                            case HEAD, NONE -> CustomOutfitSlot.BASE;
                        };
                        updateDraft(selectedOutfit.withCustomSlot(next));
                    }
                });

        int half = (w - 3) / 2;
        addBtn(x, row1 + 42, half, 15, "FOLDER", 0xCC1E8A44, 0xEE28AA56, TEXT_WHITE, () -> {
            playBeep(1.45F);
            ClientCustomOutfitManager.openOutfitsFolder();
        });
        addBtn(x + half + 3, row1 + 42, half, 15, "RELOAD", 0xCC8A5E1E, 0xEEB07A28, TEXT_WHITE, () -> {
            playBeep(1.6F);
            ClientCustomOutfitManager.reloadLocalOutfits();
        });
    }

    private void buildPresetsTab(GuiGraphics g, int x, int y, int w) {
        int totalPages = (SpyOutfit.PRESET_COUNT + 2) / 3;
        presetPage = Mth.clamp(presetPage, 0, Math.max(0, totalPages - 1));
        drawSmall(g, "PRESETS (" + (presetPage + 1) + "/" + totalPages + ")", x, y + 2, w - 36, TEXT_PINK);
        addBtn(x + w - 34, y, 16, 12, "<", BTN_IDLE, BTN_HOVER, TEXT_GOLD, () -> {
            playBeep(1.15F);
            presetPage = (presetPage - 1 + totalPages) % totalPages;
        });
        addBtn(x + w - 16, y, 16, 12, ">", BTN_IDLE, BTN_HOVER, TEXT_GOLD, () -> {
            playBeep(1.3F);
            presetPage = (presetPage + 1) % totalPages;
        });

        int start = presetPage * 3;
        for (int row = 0; row < 3; row++) {
            int slot = start + row;
            if (slot >= SpyOutfit.PRESET_COUNT) break;
            final int presetSlot = slot;
            SpyOutfit preset = ClientAgentData.getOutfitPreset(slot);
            int ry = y + 16 + row * 33;
            g.fill(x, ry, x + w, ry + 30, PANEL_INNER);
            g.renderOutline(x, ry, w, 30, BORDER_SOFT);
            drawSmall(g, "Slot " + (slot + 1) + ": " + preset.baseSuit().getDisplayName(), x + 4, ry + 3, w - 8, TEXT_WHITE);

            int bW = (w - 11) / 2;
            addBtn(x + 4, ry + 14, bW, 13, "LOAD", 0xCC1E8A44, 0xEE28AA56, TEXT_WHITE, () -> {
                playBeep(1.55F);
                updateDraft(ClientAgentData.getOutfitPreset(presetSlot));
            });
            addBtn(x + 7 + bW, ry + 14, bW, 13, "SAVE", BTN_ACTIVE, BTN_EQUIP_HOVER, TEXT_WHITE, () -> {
                playBeep(1.75F);
                ClientAgentData.setOutfitPresetLocal(presetSlot, selectedOutfit);
                ModNetworking.CHANNEL.sendToServer(new SetSpySuitPacket(selectedOutfit, presetSlot));
            });
        }
    }

    private void equipInPod() {
        equipping = true;
        playBeep(1.65F);
        byte[] customBytes = selectedOutfit.hasCustomLayer()
                ? ClientCustomOutfitManager.getLocalPngBytes(selectedOutfit.customTextureId())
                : new byte[0];
        ClientSpySuitData.clearPreviewSuit();
        DressingPodCameraHandler.keepCameraForTransform(GlamGadgetBlockEntity.TRANSFORM_DURATION + 8);
        ModNetworking.CHANNEL.sendToServer(new DressingPodActionPacket(controllerPos, selectedOutfit, customBytes));
        Minecraft.getInstance().setScreen(null);
    }

    private void updateDraft(SpyOutfit next) {
        SpyOutfit safe = next == null ? SpyOutfit.EMPTY : next;
        if (!safe.equals(selectedOutfit)) {
            ClientSpySuitData.triggerPreviewTransition(selectedOutfit, safe);
            selectedOutfit = safe;
            ClientSpySuitData.setPreviewOutfit(selectedOutfit);
        }
    }

    private void cycleCustomTexture(List<String> localIds, int delta) {
        if (localIds.isEmpty()) {
            updateDraft(selectedOutfit.withCustomLayer("", CustomOutfitSlot.NONE));
            return;
        }
        int total = localIds.size() + 1;
        int currentIndex = 0;
        if (!selectedOutfit.customTextureId().isEmpty()) {
            int found = localIds.indexOf(selectedOutfit.customTextureId());
            if (found >= 0) currentIndex = found + 1;
        }
        int nextIndex = (currentIndex + delta + total) % total;
        if (nextIndex == 0) {
            updateDraft(selectedOutfit.withCustomLayer("", CustomOutfitSlot.NONE));
        } else {
            String nextId = localIds.get(nextIndex - 1);
            CustomOutfitSlot slot = selectedOutfit.customSlot() == CustomOutfitSlot.NONE
                    ? CustomOutfitSlot.OUTER : selectedOutfit.customSlot();
            updateDraft(selectedOutfit.withCustomLayer(nextId, slot));
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (UiButton b : buttons) {
                if (b.contains(mouseX, mouseY)) {
                    b.onClick.run();
                    return true;
                }
            }
            draggingTurntable = true;
            lastDragX = mouseX;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (draggingTurntable && button == 0) {
            double dx = mouseX - lastDragX;
            lastDragX = mouseX;
            DressingPodCameraHandler.addYawOffset((float) (-dx * 0.9D));
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) draggingTurntable = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public void onClose() {
        ClientSpySuitData.clearPreviewSuit();
        if (!equipping) {
            DressingPodCameraHandler.endPodSessionIfNotTransforming();
        }
        super.onClose();
    }

    @Override
    public void removed() {
        ClientSpySuitData.clearPreviewSuit();
        if (!equipping) {
            DressingPodCameraHandler.endPodSessionIfNotTransforming();
        }
        super.removed();
    }

    private void addBtn(int x, int y, int w, int h, String label, int bg, int hoverBg, int textColor, Runnable onClick) {
        buttons.add(new UiButton(x, y, w, h, label, bg, hoverBg, textColor, onClick));
    }

    private void drawGlassPanel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, PANEL_BG);
        g.fill(x, y, x + w, y + 2, BORDER_PINK);
        g.renderOutline(x, y, w, h, BORDER_SOFT);
    }

    private void drawHeader(GuiGraphics g, int x, int y, int w, String title) {
        g.fill(x + 1, y + 2, x + w - 1, y + 15, 0x99701B5E);
        drawCenteredSmall(g, title, x + w / 2, y + 5, w - 8, TEXT_WHITE);
    }

    private void drawSmall(GuiGraphics g, String text, int x, int y, int maxW, int color) {
        float scale = 0.78F;
        String trimmed = font.plainSubstrByWidth(text, Math.max(8, (int) (maxW / scale)));
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1.0F);
        g.drawString(font, trimmed, 0, 0, color, true);
        g.pose().popPose();
    }

    private void drawCenteredSmall(GuiGraphics g, String text, int cx, int y, int maxW, int color) {
        float scale = 0.78F;
        String trimmed = font.plainSubstrByWidth(text, Math.max(8, (int) (maxW / scale)));
        int scaledW = Math.round(font.width(trimmed) * scale);
        g.pose().pushPose();
        g.pose().translate(cx - scaledW / 2.0F, y, 0);
        g.pose().scale(scale, scale, 1.0F);
        g.drawString(font, trimmed, 0, 0, color, true);
        g.pose().popPose();
    }

    private void playBeep(float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), pitch, 0.35F));
    }
}
