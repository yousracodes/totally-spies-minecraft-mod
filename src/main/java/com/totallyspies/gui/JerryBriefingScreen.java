package com.totallyspies.gui;

import com.totallyspies.capability.AgentRank;
import com.totallyspies.client.ClientAgentData;
import com.totallyspies.mission.Mission;
import com.totallyspies.mission.MissionRegistry;
import com.totallyspies.mission.WoohpSupplyShop;
import com.totallyspies.network.JerryActionPacket;
import com.totallyspies.network.ModNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * 4-tab WOOHP Mission Control & Jerry Briefing GUI:
 *   Tab 0: Mission Board (repeatable sandbox contracts)
 *   Tab 1: Gadget Requisition (spend Spy Credits)
 *   Tab 2: Agent Rank & Dossier
 *   Tab 3: HQ Actions & Jerry's Field Tips
 */
public class JerryBriefingScreen extends Screen {
    private static final int PANEL_W = 340;
    private static final int PANEL_H = 244;

    private static final int COL_BG = 0xEE131B2E;
    private static final int COL_CARD = 0xCC1E2A45;
    private static final int COL_CARD_ACTIVE = 0xCC243B55;
    private static final int COL_BORDER = 0xFF4ADFFF;
    private static final int COL_PINK = 0xFFFF5EB8;
    private static final int COL_CYAN = 0xFF6CEBFF;
    private static final int COL_GOLD = 0xFFFFD45A;
    private static final int COL_GREEN = 0xFF6CFF9B;
    private static final int COL_RED = 0xFFFF6B7D;
    private static final int COL_TEXT = 0xFFFFFFFF;
    private static final int COL_MUTED = 0xFFB5C7E0;

    private static final String[] TAB_NAMES = {
            "Mission Board",
            "Gadget Shop",
            "Agent Rank",
            "HQ Actions"
    };

    private static final String[] JERRY_TIPS = {
            "\"Right-click any WOOHP Tube Pad to zip between floors, or Shift-click to return to the Overworld!\"",
            "\"Visit the Training Holodeck on Floor 0 to test gadgets on Holo-Bots and earn quick Spy Credits.\"",
            "\"Sneak-right-click a Gadget Workbench while holding a damaged gadget to repair it for 15 Credits.\"",
            "\"Try combining Suction Boots with the Grappling Hook to infiltrate villain bases from above!\"",
            "\"Step into a Mini WOOHP Dressing Pod on Floor 1 to transform into Sam, Clover, or Alex style!\"",
            "\"Keep your Compowder handy to WOOHP-beam back to Headquarters from anywhere in the field.\""
    };

    private int activeTab;
    private int missionPage;
    private int shopPage;
    private int tipIndex;
    private long rerollFeedbackUntilMs;

    private int panelLeft;
    private int panelTop;

    private final List<ClickZone> clickZones = new ArrayList<>();

    public JerryBriefingScreen(int initialTab) {
        super(Component.literal("WOOHP Mission Control — Jerry"));
        this.activeTab = Math.max(0, Math.min(TAB_NAMES.length - 1, initialTab));
        this.tipIndex = (int) (System.currentTimeMillis() % JERRY_TIPS.length);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        clickZones.clear();

        panelLeft = (width - PANEL_W) / 2;
        panelTop = (height - PANEL_H) / 2;

        // Main glass panel & glowing cyan frame
        g.fill(panelLeft - 2, panelTop - 2, panelLeft + PANEL_W + 2, panelTop + PANEL_H + 2, COL_BORDER);
        g.fill(panelLeft, panelTop, panelLeft + PANEL_W, panelTop + PANEL_H, COL_BG);

        // Header bar
        g.fill(panelLeft, panelTop, panelLeft + PANEL_W, panelTop + 26, 0xFF1D2C4D);
        g.fill(panelLeft, panelTop + 25, panelLeft + PANEL_W, panelTop + 26, COL_PINK);
        g.drawString(font, "W.O.O.H.P. MISSION CONTROL", panelLeft + 10, panelTop + 5, COL_CYAN, false);
        g.drawString(font, "Jerry's Briefing Terminal", panelLeft + 10, panelTop + 15, COL_MUTED, false);

        // Live Rank & Spy Credits badge on top-right
        String creditsText = "Credits: " + ClientAgentData.getSpyCredits();
        String rankText = ClientAgentData.getRank().getDisplayName() + " (" + ClientAgentData.getXp() + " XP)";
        g.drawString(font, creditsText, panelLeft + PANEL_W - font.width(creditsText) - 10, panelTop + 5, COL_GOLD, false);
        g.drawString(font, rankText, panelLeft + PANEL_W - font.width(rankText) - 10, panelTop + 15, COL_PINK, false);

        // 4 Tabs
        int tabW = (PANEL_W - 20) / TAB_NAMES.length;
        for (int i = 0; i < TAB_NAMES.length; i++) {
            int tx = panelLeft + 10 + i * tabW;
            int ty = panelTop + 31;
            boolean selected = (i == activeTab);
            boolean hovered = isInside(mouseX, mouseY, tx, ty, tabW - 3, 18);
            int bg = selected ? 0xFF2B4C73 : (hovered ? 0xFF233554 : 0xFF18243D);
            int border = selected ? COL_PINK : 0xFF3A527A;
            drawBox(g, tx, ty, tabW - 3, 18, bg, border);
            g.drawCenteredString(font, TAB_NAMES[i], tx + (tabW - 3) / 2, ty + 5, selected ? COL_TEXT : COL_MUTED);
            final int tabIdx = i;
            clickZones.add(new ClickZone(tx, ty, tabW - 3, 18, () -> {
                activeTab = tabIdx;
                playClick();
            }));
        }

        int contentTop = panelTop + 55;
        int contentHeight = PANEL_H - 63;

        switch (activeTab) {
            case 0 -> renderMissionBoard(g, mouseX, mouseY, panelLeft + 10, contentTop, PANEL_W - 20, contentHeight);
            case 1 -> renderSupplyShop(g, mouseX, mouseY, panelLeft + 10, contentTop, PANEL_W - 20, contentHeight);
            case 2 -> renderRankDossier(g, panelLeft + 10, contentTop, PANEL_W - 20, contentHeight);
            case 3 -> renderHqActions(g, mouseX, mouseY, panelLeft + 10, contentTop, PANEL_W - 20, contentHeight);
        }

        super.render(g, mouseX, mouseY, partialTick);
    }

    private void renderMissionBoard(GuiGraphics g, int mouseX, int mouseY, int x, int y, int w, int h) {
        // Active contract status bar
        int barH = 30;
        drawBox(g, x, y, w, barH, COL_CARD_ACTIVE, COL_CYAN);
        if (ClientAgentData.hasActiveMission()) {
            Mission active = MissionRegistry.get(ClientAgentData.getActiveMissionId()).orElse(null);
            String title = active != null ? active.title() : ClientAgentData.getActiveMissionId();
            int req = active != null ? active.objective().requiredAmount() : 1;
            int prog = ClientAgentData.getObjectiveProgress();
            g.drawString(font, "ACTIVE: " + title, x + 8, y + 5, COL_CYAN, false);
            g.drawString(font, "Progress: " + prog + "/" + req + (ClientAgentData.isMissionComplete() ? " (READY!)" : ""), x + 8, y + 17,
                    ClientAgentData.isMissionComplete() ? COL_GREEN : COL_GOLD, false);

            if (ClientAgentData.isMissionComplete()) {
                drawButton(g, mouseX, mouseY, x + w - 122, y + 6, 62, 18, "TURN IN", 0xFF1F6E43, COL_GREEN, () -> {
                    ModNetworking.CHANNEL.sendToServer(new JerryActionPacket(JerryActionPacket.Action.TURN_IN_CONTRACT));
                    playClick();
                });
            }
            drawButton(g, mouseX, mouseY, x + w - 56, y + 6, 50, 18, "DROP", 0xFF6B2232, COL_RED, () -> {
                ModNetworking.CHANNEL.sendToServer(new JerryActionPacket(JerryActionPacket.Action.ABANDON_CONTRACT));
                playClick();
            });
        } else {
            g.drawString(font, "No active contract — pick any repeatable WOOHP mission below!", x + 8, y + 11, COL_MUTED, false);
        }

        // Rotating contracts from Jerry's Mission Board (fallback to full list if not yet synced)
        List<Mission> missions = new ArrayList<>();
        for (String id : ClientAgentData.getBoardMissionIds()) {
            MissionRegistry.get(id).ifPresent(missions::add);
        }
        if (missions.isEmpty()) {
            missions = MissionRegistry.allList();
        }
        int perPage = 3;
        int totalPages = Math.max(1, (missions.size() + perPage - 1) / perPage);
        missionPage = Math.max(0, Math.min(totalPages - 1, missionPage));

        int listTop = y + barH + 6;
        int rowH = 36;
        int start = missionPage * perPage;
        for (int i = 0; i < perPage && (start + i) < missions.size(); i++) {
            Mission m = missions.get(start + i);
            int ry = listTop + i * (rowH + 4);
            boolean isCurrent = m.id().equals(ClientAgentData.getActiveMissionId());
            boolean doneBefore = ClientAgentData.getCompletedMissions().contains(m.id());

            boolean isPriority = m.title().startsWith("[PRIORITY]");
            boolean isHighRisk = m.title().startsWith("[HIGH-RISK]");
            int cardBorder = isCurrent ? COL_PINK : (isPriority ? COL_PINK : (isHighRisk ? COL_GOLD : 0xFF33476B));
            int titleColor = isPriority ? COL_PINK : (isHighRisk ? COL_GOLD : COL_TEXT);

            drawBox(g, x, ry, w, rowH, isCurrent ? COL_CARD_ACTIVE : COL_CARD, cardBorder);
            g.drawString(font, m.title() + (doneBefore ? " [★]" : ""), x + 8, ry + 5, titleColor, false);
            g.drawString(font, m.objective().description(), x + 8, ry + 16, COL_MUTED, false);
            String rewardStr = "+" + m.reward().xp() + " XP  +" + m.reward().spyCredits() + " Credits";
            g.drawString(font, rewardStr, x + 8, ry + 26, COL_GOLD, false);

            String btnLabel = isCurrent ? "ACTIVE" : "ACCEPT";
            int btnBg = isCurrent ? 0xFF3A3F54 : 0xFF1F5D78;
            int btnBorder = isCurrent ? COL_MUTED : COL_CYAN;
            drawButton(g, mouseX, mouseY, x + w - 64, ry + 9, 56, 18, btnLabel, btnBg, btnBorder, () -> {
                if (!isCurrent) {
                    ModNetworking.CHANNEL.sendToServer(new JerryActionPacket(JerryActionPacket.Action.ACCEPT_CONTRACT, m.id()));
                    playClick();
                }
            });
        }

        // Pagination + Reroll footer
        int footY = y + h - 18;
        drawButton(g, mouseX, mouseY, x, footY, 50, 16, "< Prev", 0xFF1E2D4A, COL_CYAN, () -> {
            missionPage = (missionPage - 1 + totalPages) % totalPages;
            playClick();
        });
        boolean recentlyRerolled = System.currentTimeMillis() < rerollFeedbackUntilMs;
        String rerollLabel = recentlyRerolled ? "REROLLED!" : "REROLL OPS";
        int rerollBg = recentlyRerolled ? 0xFF1F6E43 : 0xFF42275A;
        int rerollBorder = recentlyRerolled ? COL_GREEN : COL_PINK;
        drawButton(g, mouseX, mouseY, x + (w - 86) / 2, footY, 86, 16, rerollLabel, rerollBg, rerollBorder, () -> {
            ModNetworking.CHANNEL.sendToServer(new JerryActionPacket(JerryActionPacket.Action.REROLL_CONTRACTS));
            missionPage = 0;
            rerollFeedbackUntilMs = System.currentTimeMillis() + 1200L;
            playClick();
        });
        String pageStr = (missionPage + 1) + "/" + totalPages;
        g.drawString(font, pageStr, x + w - 54 - font.width(pageStr) - 6, footY + 4, COL_MUTED, false);
        drawButton(g, mouseX, mouseY, x + w - 50, footY, 50, 16, "Next >", 0xFF1E2D4A, COL_CYAN, () -> {
            missionPage = (missionPage + 1) % totalPages;
            playClick();
        });
    }

    private void renderSupplyShop(GuiGraphics g, int mouseX, int mouseY, int x, int y, int w, int h) {
        List<WoohpSupplyShop.Offer> offers = WoohpSupplyShop.all();
        int perPage = 8; // 2 columns x 4 rows
        int totalPages = Math.max(1, (offers.size() + perPage - 1) / perPage);
        shopPage = Math.max(0, Math.min(totalPages - 1, shopPage));

        int colW = (w - 6) / 2;
        int rowH = 34;
        int start = shopPage * perPage;

        for (int i = 0; i < perPage && (start + i) < offers.size(); i++) {
            WoohpSupplyShop.Offer offer = offers.get(start + i);
            int col = i % 2;
            int row = i / 2;
            int cx = x + col * (colW + 6);
            int cy = y + row * (rowH + 4);
            boolean canAfford = ClientAgentData.getSpyCredits() >= offer.costCredits();

            drawBox(g, cx, cy, colW, rowH, COL_CARD, canAfford ? 0xFF3A5B82 : 0xFF2B3548);
            ItemStack icon = offer.createStack();
            g.renderItem(icon, cx + 5, cy + 9);

            String shortName = offer.displayName();
            if (font.width(shortName) > colW - 72) {
                shortName = font.plainSubstrByWidth(shortName, colW - 76) + "..";
            }
            g.drawString(font, shortName, cx + 25, cy + 6, COL_TEXT, false);
            g.drawString(font, offer.costCredits() + " Cr", cx + 25, cy + 18, canAfford ? COL_GOLD : COL_RED, false);

            drawButton(g, mouseX, mouseY, cx + colW - 42, cy + 8, 36, 18, "BUY",
                    canAfford ? 0xFF1E6A44 : 0xFF3A2D38,
                    canAfford ? COL_GREEN : 0xFF6E4B5A, () -> {
                        ModNetworking.CHANNEL.sendToServer(new JerryActionPacket(JerryActionPacket.Action.BUY_OFFER, offer.id()));
                        playClick();
                    });
        }

        // Pagination footer
        int footY = y + h - 18;
        drawButton(g, mouseX, mouseY, x, footY, 54, 16, "< Prev", 0xFF1E2D4A, COL_CYAN, () -> {
            shopPage = (shopPage - 1 + totalPages) % totalPages;
            playClick();
        });
        g.drawCenteredString(font, "Requisition Page " + (shopPage + 1) + " / " + totalPages, x + w / 2, footY + 4, COL_MUTED);
        drawButton(g, mouseX, mouseY, x + w - 54, footY, 54, 16, "Next >", 0xFF1E2D4A, COL_CYAN, () -> {
            shopPage = (shopPage + 1) % totalPages;
            playClick();
        });
    }

    private void renderRankDossier(GuiGraphics g, int x, int y, int w, int h) {
        AgentRank current = ClientAgentData.getRank();
        AgentRank next = current.nextRank();
        int xp = ClientAgentData.getXp();

        drawBox(g, x, y, w, 52, COL_CARD_ACTIVE, COL_PINK);
        g.drawString(font, "AGENT DOSSIER — " + current.getDisplayName().toUpperCase(), x + 10, y + 7, COL_CYAN, false);
        g.drawString(font, "Agent XP: " + xp + "   |   Spy Credits: " + ClientAgentData.getSpyCredits(), x + 10, y + 20, COL_GOLD, false);
        g.drawString(font, "Unique Contracts Cleared: " + ClientAgentData.getCompletedMissions().size() + " / " + MissionRegistry.all().size(), x + 10, y + 32, COL_GREEN, false);

        // Progress bar to next rank
        int barX = x + 10;
        int barY = y + 43;
        int barW = w - 20;
        g.fill(barX, barY, barX + barW, barY + 5, 0xFF0E1525);
        float pct = 1.0F;
        if (next != null) {
            int span = Math.max(1, next.getRequiredXp() - current.getRequiredXp());
            pct = Math.max(0.0F, Math.min(1.0F, (float) (xp - current.getRequiredXp()) / span));
        }
        g.fill(barX, barY, barX + (int) (barW * pct), barY + 5, COL_PINK);

        // Rank Ladder
        int listY = y + 60;
        AgentRank[] ranks = AgentRank.values();
        for (int i = 0; i < ranks.length; i++) {
            AgentRank r = ranks[i];
            int ry = listY + i * 17;
            boolean achieved = xp >= r.getRequiredXp();
            boolean isCurrent = (r == current);
            int bg = isCurrent ? 0xFF284266 : COL_CARD;
            g.fill(x, ry, x + w, ry + 15, bg);
            String mark = achieved ? "[✓] " : "[ ] ";
            g.drawString(font, mark + r.getDisplayName(), x + 8, ry + 4, achieved ? COL_GREEN : COL_MUTED, false);
            String reqText = r.getRequiredXp() + " XP";
            g.drawString(font, reqText, x + w - font.width(reqText) - 8, ry + 4, achieved ? COL_GOLD : COL_MUTED, false);
        }
    }

    private void renderHqActions(GuiGraphics g, int mouseX, int mouseY, int x, int y, int w, int h) {
        // Jerry tip card
        drawBox(g, x, y, w, 54, COL_CARD_ACTIVE, COL_CYAN);
        g.drawString(font, "JERRY'S FIELD BRIEFING:", x + 10, y + 7, COL_PINK, false);
        g.drawWordWrap(font, Component.literal(JERRY_TIPS[tipIndex]), x + 10, y + 20, w - 20, COL_TEXT);

        // Action buttons
        int btnY = y + 66;
        drawButton(g, mouseX, mouseY, x, btnY, w, 24, "WOOHP-Beam: Return to Field Coordinates", 0xFF1F4E75, COL_CYAN, () -> {
            ModNetworking.CHANNEL.sendToServer(new JerryActionPacket(JerryActionPacket.Action.TELEPORT_RETURN));
            playClick();
            onClose();
        });

        drawButton(g, mouseX, mouseY, x, btnY + 32, w, 24, "WOOHP Med-Bay: Full Health & Hunger Restore", 0xFF1D6242, COL_GREEN, () -> {
            ModNetworking.CHANNEL.sendToServer(new JerryActionPacket(JerryActionPacket.Action.MEDBAY_RESTORE));
            playClick();
        });

        drawButton(g, mouseX, mouseY, x, btnY + 64, w, 24, "Ask Jerry for Another Spy Tip", 0xFF3D2757, COL_PINK, () -> {
            tipIndex = (tipIndex + 1) % JERRY_TIPS.length;
            playClick();
        });
    }

    private void drawBox(GuiGraphics g, int x, int y, int w, int h, int bg, int border) {
        g.fill(x, y, x + w, y + h, bg);
        g.fill(x, y, x + w, y + 1, border);
        g.fill(x, y + h - 1, x + w, y + h, border);
        g.fill(x, y, x + 1, y + h, border);
        g.fill(x + w - 1, y, x + w, y + h, border);
    }

    private void drawButton(GuiGraphics g, int mouseX, int mouseY, int x, int y, int w, int h, String label, int bg, int border, Runnable onClick) {
        boolean hovered = isInside(mouseX, mouseY, x, y, w, h);
        int drawBg = hovered ? brighten(bg) : bg;
        drawBox(g, x, y, w, h, drawBg, hovered ? COL_TEXT : border);
        g.drawCenteredString(font, label, x + w / 2, y + (h - 8) / 2, COL_TEXT);
        clickZones.add(new ClickZone(x, y, w, h, onClick));
    }

    private static int brighten(int argb) {
        int a = (argb >>> 24) & 0xFF;
        int r = Math.min(255, ((argb >>> 16) & 0xFF) + 26);
        int g = Math.min(255, ((argb >>> 8) & 0xFF) + 26);
        int b = Math.min(255, (argb & 0xFF) + 26);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static boolean isInside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private static void playClick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.5F, 1.15F);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (int i = clickZones.size() - 1; i >= 0; i--) {
                ClickZone zone = clickZones.get(i);
                if (isInside(mouseX, mouseY, zone.x, zone.y, zone.w, zone.h)) {
                    zone.onClick.run();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private record ClickZone(int x, int y, int w, int h, Runnable onClick) {
    }
}
