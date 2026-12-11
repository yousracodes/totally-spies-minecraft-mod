package com.totallyspies.gui;

import com.totallyspies.capability.AgentRank;
import com.totallyspies.client.ClientAgentData;
import com.totallyspies.client.ClientSpySuitData;
import com.totallyspies.mission.Mission;
import com.totallyspies.mission.MissionRegistry;
import com.totallyspies.network.CompowderActionPacket;
import com.totallyspies.network.ModNetworking;
import com.totallyspies.network.SetSpySuitPacket;
import com.totallyspies.network.WoohpTeleportPacket;
import com.totallyspies.spy.SpySuit;
import com.totallyspies.world.WoohpTeleportService;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CompowderScreen extends Screen {
    private static final Component TITLE = Component.literal("COMPowder OS v3.0");
    private static final ResourceLocation COMPOWDER_TEXTURE = new ResourceLocation("totallyspies", "textures/gui/compowder.png");
    private static final int VIRTUAL_SIZE = 2000;
    private static final int TEXTURE_PIXEL_SIZE = 512;

    // Safe rectangular bounds strictly inside the curved blue oval screen
    private static final int SCREEN_LEFT = 590;
    private static final int SCREEN_RIGHT = 1410;
    private static final int SCREEN_TOP = 350;
    private static final int SCREEN_BOTTOM = 835;
    private static final int CONTENT_LEFT = 615;
    private static final int CONTENT_WIDTH = 770; // 615 .. 1385

    private static final int TEXT_MAIN = 0xFFFFFFFF;
    private static final int TEXT_SOFT = 0xFFE9D7FF;
    private static final int TEXT_GREEN = 0xFF9DFF9D;
    private static final int TEXT_CYAN = 0xFF7CEBFF;
    private static final int TEXT_WARNING = 0xFFFFD56A;
    private static final int TEXT_DANGER = 0xFFFF6B7D;
    private static final int TEXT_DARK = 0xFF4B2600;

    private static final int[] RADAR_RANGES = {32, 64, 128};

    private int guiLeft;
    private int guiTop;
    private int guiSize;

    private App selectedApp = App.HOME;
    private SpySuit selectedSpySuit = SpySuit.NONE;
    private int radarRangeIndex = 1;
    private long openedAtMs;

    // 3D Spy Suit drag-to-rotate state
    private float suitPreviewYawOffset;
    private boolean draggingSuitPreview;
    private double lastDragX;

    // Dynamic in-screen clickable buttons rebuilt each frame
    private final List<ScreenButton> activeButtons = new ArrayList<>();

    public CompowderScreen() {
        super(TITLE);
    }

    @Override
    protected void init() {
        super.init();
        openedAtMs = System.currentTimeMillis();
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            selectedSpySuit = ClientSpySuitData.get(player.getUUID());
        }
        if (ClientAgentData.hasPendingJerryCall()) {
            selectedApp = App.JERRY_CALL;
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        calculateLayout();
        activeButtons.clear();

        renderTexture(graphics);
        renderThemeAccent(graphics);
        renderStatusBar(graphics);
        renderSelectedApp(graphics, mouseX, mouseY, partialTick);
        renderScanlines(graphics);
        renderActiveButtons(graphics, mouseX, mouseY);
        renderLowerControls(graphics, mouseX, mouseY);
    }

    private void calculateLayout() {
        guiSize = Math.min(width - 12, height - 12);
        guiLeft = (width - guiSize) / 2;
        guiTop = (height - guiSize) / 2;
    }

    private void renderTexture(GuiGraphics graphics) {
        graphics.blit(COMPOWDER_TEXTURE, guiLeft, guiTop, guiSize, guiSize,
                0.0F, 0.0F, TEXTURE_PIXEL_SIZE, TEXTURE_PIXEL_SIZE, TEXTURE_PIXEL_SIZE, TEXTURE_PIXEL_SIZE);
    }

    private void renderThemeAccent(GuiGraphics graphics) {
        LocalPlayer player = Minecraft.getInstance().player;
        SpySuit activeSuit = player != null ? ClientSpySuitData.get(player.getUUID()) : SpySuit.NONE;
        int themeRgb = ClientAgentData.getCompowderTheme().resolveRgb(activeSuit);
        int accent = 0xAA000000 | themeRgb;
        graphics.fill(x(SCREEN_LEFT), y(SCREEN_TOP - 6), x(SCREEN_RIGHT), y(SCREEN_TOP), accent);
        graphics.fill(x(SCREEN_LEFT), y(896), x(SCREEN_RIGHT), y(902), accent);
    }

    private void renderScanlines(GuiGraphics graphics) {
        int left = x(SCREEN_LEFT);
        int right = x(SCREEN_RIGHT);
        int top = y(SCREEN_TOP);
        int bottom = y(SCREEN_BOTTOM);
        int step = Math.max(3, scaled(20));
        for (int py = top; py < bottom; py += step) {
            graphics.fill(left, py, right, py + 1, 0x18000824);
        }
    }

    private void renderStatusBar(GuiGraphics graphics) {
        int barLeft = x(SCREEN_LEFT);
        int barTop = y(844);
        int barRight = x(SCREEN_RIGHT);
        int barBottom = y(896);
        graphics.fill(barLeft, barTop, barRight, barBottom, 0xAA06105A);

        // Live signal bars
        int sigX = x(SCREEN_LEFT + 18);
        int sigBaseY = y(884);
        for (int i = 0; i < 3; i++) {
            int h = scaled(10 + i * 8);
            int w = scaled(8);
            graphics.fill(sigX + i * scaled(12), sigBaseY - h, sigX + i * scaled(12) + w, sigBaseY, TEXT_GREEN);
        }

        drawFittedString(graphics, "WOOHP OS", x(SCREEN_LEFT + 62), scaled(340), y(858), TEXT_GREEN, 0.72F, true);

        // In-game clock + mute indicator
        String clock = formatMinecraftTime();
        String muteTag = ClientAgentData.isAlertsMuted() ? " [MUTE]" : "";
        String rightText = clock + muteTag;
        float rightScale = fittedScale(rightText, scaled(340), 0.72F);
        int rightW = Math.round(font.width(rightText) * rightScale);
        drawRawScaledString(graphics, rightText, x(SCREEN_RIGHT - 18) - rightW, y(858), TEXT_SOFT, rightScale, true);
    }

    private String formatMinecraftTime() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return "12:00";
        }
        long ticks = (mc.level.getDayTime() + 6000L) % 24000L;
        int hours = (int) (ticks / 1000L);
        int minutes = (int) ((ticks % 1000L) * 60L / 1000L);
        return String.format("%02d:%02d", hours, minutes);
    }

    private void renderSelectedApp(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        switch (selectedApp) {
            case HOME -> renderHomeApp(graphics);
            case MISSIONS -> renderMissionsApp(graphics);
            case RADAR -> renderRadarApp(graphics, partialTick);
            case PROFILE -> renderProfileApp(graphics);
            case SPY_SUIT -> renderSpySuitApp(graphics, mouseX, mouseY);
            case JERRY_CALL -> renderJerryCallApp(graphics, partialTick);
            default -> renderHomeApp(graphics);
        }
    }

    private void renderHomeApp(GuiGraphics graphics) {
        graphics.fill(x(SCREEN_LEFT), y(SCREEN_TOP), x(SCREEN_RIGHT), y(SCREEN_BOTTOM), 0x77000630);
        int left = x(CONTENT_LEFT);
        int maxW = scaled(CONTENT_WIDTH);
        int top = y(SCREEN_TOP + 18);
        drawFittedString(graphics, "COMPOWDER OS v3.0", left, maxW, top, TEXT_GREEN, 0.92F, true);

        // Animated typewriter boot lines (~0.45s total)
        float elapsedSec = (System.currentTimeMillis() - openedAtMs) / 1000.0F;
        String[] bootLines = {
                "> Uplink: WOOHP Secure [OK]",
                "> Rank: " + ClientAgentData.getRank().getDisplayName() + " (Lv." + ClientAgentData.getLevel() + ")",
                "> Credits: " + ClientAgentData.getSpyCredits(),
                "> Mission: " + getActiveMissionTitleShort()
        };

        for (int i = 0; i < bootLines.length; i++) {
            float lineProgress = Mth.clamp((elapsedSec - i * 0.09F) / 0.14F, 0.0F, 1.0F);
            int chars = Math.round(bootLines[i].length() * lineProgress);
            if (chars > 0) {
                int color = i == 0 ? TEXT_GREEN : TEXT_MAIN;
                drawFittedString(graphics, bootLines[i].substring(0, chars), left, maxW,
                        top + scaled(62 + i * 50), color, 0.76F, true);
            }
        }

        if (ClientAgentData.hasPendingJerryCall()) {
            boolean pulse = ((System.currentTimeMillis() / 350L) % 2L) == 0L;
            graphics.fill(x(CONTENT_LEFT), y(638), x(CONTENT_LEFT + CONTENT_WIDTH), y(706), pulse ? 0x88155E2A : 0x660E3B1C);
            drawCenteredFittedString(graphics, "INCOMING CALL FROM JERRY!", x(1000), maxW - scaled(20), y(656), TEXT_GREEN, 0.74F, true);
            addButton(new TextureArea(770, 725, 460, 82), "ANSWER JERRY", 0xCC1E8A44, TEXT_MAIN, () -> {
                playUiBeep(1.5F);
                selectedApp = App.JERRY_CALL;
            });
        } else {
            drawCenteredFittedString(graphics, "[1-5] Apps | [J] Jerry | [Esc] Close", x(1000), maxW, y(772), TEXT_SOFT, 0.64F, true);
        }
    }

    private void renderMissionsApp(GuiGraphics graphics) {
        graphics.fill(x(SCREEN_LEFT), y(SCREEN_TOP), x(SCREEN_RIGHT), y(SCREEN_BOTTOM), 0x77000630);
        int left = x(CONTENT_LEFT);
        int maxW = scaled(CONTENT_WIDTH);
        int top = y(SCREEN_TOP + 18);
        drawFittedString(graphics, "MISSION CONTROL", left, maxW, top, TEXT_CYAN, 0.90F, true);

        if (ClientAgentData.hasActiveMission()) {
            Mission mission = MissionRegistry.get(ClientAgentData.getActiveMissionId()).orElse(null);
            if (mission != null) {
                int progress = ClientAgentData.getObjectiveProgress();
                int required = Math.max(1, mission.objective().requiredAmount());
                boolean complete = ClientAgentData.isMissionComplete();

                drawFittedString(graphics, mission.title(), left, maxW, top + scaled(58), TEXT_WARNING, 0.84F, true);
                drawFittedString(graphics, mission.objective().description(), left, maxW, top + scaled(108), TEXT_MAIN, 0.72F, true);

                // Visual progress bar
                int barLeft = x(CONTENT_LEFT);
                int barRight = x(CONTENT_LEFT + CONTENT_WIDTH);
                int barTop = top + scaled(162);
                int barBottom = barTop + scaled(36);
                graphics.fill(barLeft, barTop, barRight, barBottom, 0x8818224A);
                float ratio = Mth.clamp(progress / (float) required, 0.0F, 1.0F);
                int fillRight = barLeft + Math.round((barRight - barLeft) * ratio);
                graphics.fill(barLeft, barTop, fillRight, barBottom, complete ? 0xFF47E67A : 0xFF39C8FF);
                String pct = progress + " / " + required + (complete ? " (DONE!)" : "");
                drawCenteredFittedString(graphics, pct, x(1000), maxW - scaled(16), barTop + scaled(7), TEXT_MAIN, 0.66F, true);

                String rewardText = "Reward: " + mission.reward().xp() + " XP | " + mission.reward().spyCredits() + " Cr";
                drawFittedString(graphics, rewardText, left, maxW, top + scaled(222), TEXT_SOFT, 0.70F, true);

                String trackLabel = ClientAgentData.isMissionTracked() ? "TRACK: ON" : "TRACK: OFF";
                addButton(new TextureArea(615, 725, 240, 82), trackLabel, 0xAA245A9E, TEXT_MAIN, () -> {
                    playUiBeep(1.3F);
                    ClientAgentData.toggleMissionTracked();
                });

                if (complete) {
                    addButton(new TextureArea(875, 725, 250, 82), "TURN IN", 0xCC1E8A44, TEXT_MAIN, () -> {
                        playUiBeep(1.75F);
                        ModNetworking.CHANNEL.sendToServer(new CompowderActionPacket(CompowderActionPacket.Action.TURN_IN_MISSION));
                    });
                }

                addButton(new TextureArea(1145, 725, 240, 82), "ABANDON", 0xAA8A2434, TEXT_MAIN, () -> {
                    playUiBeep(0.75F);
                    ModNetworking.CHANNEL.sendToServer(new CompowderActionPacket(CompowderActionPacket.Action.ABANDON_MISSION));
                });
                return;
            }
        }

        // No active mission
        drawFittedString(graphics, "No active mission assigned.", left, maxW, top + scaled(68), TEXT_SOFT, 0.78F, true);
        int done = ClientAgentData.getCompletedMissions().size();
        int total = MissionRegistry.all().size();
        drawFittedString(graphics, "Completed: " + done + " / " + total, left, maxW, top + scaled(122), TEXT_MAIN, 0.72F, true);

        boolean hasMore = done < total;
        drawFittedString(graphics, hasMore ? "Jerry has a briefing ready!" : "All WOOHP missions cleared!",
                left, maxW, top + scaled(176), hasMore ? TEXT_GREEN : TEXT_WARNING, 0.70F, true);

        addButton(new TextureArea(730, 720, 540, 86), "CALL JERRY", 0xCC227858, TEXT_MAIN, () -> {
            playUiBeep(1.45F);
            selectedApp = App.JERRY_CALL;
        });
    }

    private void renderRadarApp(GuiGraphics graphics, float partialTick) {
        graphics.fill(x(SCREEN_LEFT), y(SCREEN_TOP), x(SCREEN_RIGHT), y(SCREEN_BOTTOM), 0x88021226);
        int left = x(CONTENT_LEFT);
        int top = y(SCREEN_TOP + 16);
        int range = RADAR_RANGES[radarRangeIndex];
        drawFittedString(graphics, "SPY RADAR", left, scaled(360), top, TEXT_GREEN, 0.84F, true);

        int cx = x(1000);
        int cy = y(595);
        int radius = scaled(195);

        // Concentric radar rings
        drawCircleOutline(graphics, cx, cy, radius, 0xAA2BFF8A);
        drawCircleOutline(graphics, cx, cy, (int) (radius * 0.66F), 0x552BFF8A);
        drawCircleOutline(graphics, cx, cy, (int) (radius * 0.33F), 0x442BFF8A);

        // Crosshairs
        graphics.fill(cx - radius, cy, cx + radius, cy + 1, 0x442BFF8A);
        graphics.fill(cx, cy - radius, cx + 1, cy + radius, 0x442BFF8A);

        // Rotating sweep beam
        Minecraft mc = Minecraft.getInstance();
        float timeSec = mc.level != null ? (mc.level.getGameTime() + partialTick) / 20.0F : 0.0F;
        double sweepAngle = (timeSec * 2.4D) % (Math.PI * 2.0D);
        for (int step = 0; step < 5; step++) {
            double a = sweepAngle - step * 0.09D;
            int alpha = 150 - step * 28;
            drawRadarRay(graphics, cx, cy, radius, a, (alpha << 24) | 0x38FF9C);
        }

        // Player center marker
        graphics.fill(cx - 2, cy - 2, cx + 3, cy + 3, 0xFFFFFFFF);
        drawCenteredFittedString(graphics, "N", cx, scaled(60), cy - radius - scaled(26), TEXT_CYAN, 0.58F, true);

        int hostileCount = 0;
        LocalPlayer player = mc.player;
        if (player != null && mc.level != null) {
            float yawRad = (float) Math.toRadians(player.getYRot());
            double cos = Math.cos(yawRad);
            double sin = Math.sin(yawRad);

            AABB box = player.getBoundingBox().inflate(range);
            for (Entity entity : mc.level.getEntities(player, box)) {
                int blipColor;
                if (entity instanceof Enemy) {
                    blipColor = 0xFFFF4B5C;
                    hostileCount++;
                } else if (entity instanceof Player) {
                    blipColor = 0xFF5BFF7F;
                } else if (entity instanceof AbstractVillager) {
                    blipColor = 0xFFE07BFF;
                } else {
                    continue;
                }

                double dx = entity.getX() - player.getX();
                double dz = entity.getZ() - player.getZ();
                double rx = (-dx * cos - dz * sin) / range;
                double ry = (-dx * sin + dz * cos) / range;
                if (rx * rx + ry * ry > 0.96D) {
                    continue;
                }
                int bx = cx + (int) Math.round(rx * radius);
                int by = cy + (int) Math.round(ry * radius);
                graphics.fill(bx - 2, by - 2, bx + 2, by + 2, blipColor);
            }

            BlockPos hq = ClientAgentData.getWoohpHqPos();
            if (hq != null) {
                double dx = (hq.getX() + 0.5D) - player.getX();
                double dz = (hq.getZ() + 0.5D) - player.getZ();
                double rx = (-dx * cos - dz * sin) / range;
                double ry = (-dx * sin + dz * cos) / range;
                double len = Math.hypot(rx, ry);
                if (len > 0.96D) {
                    rx = (rx / len) * 0.96D;
                    ry = (ry / len) * 0.96D;
                }
                int hx = cx + (int) Math.round(rx * radius);
                int hy = cy + (int) Math.round(ry * radius);
                graphics.fill(hx - 3, hy - 3, hx + 3, hy + 3, 0xFF4BE8FF);
            }
        }

        // Compact legend strictly inside bottom-left
        drawFittedString(graphics, "Hostiles: " + hostileCount, left, scaled(260), y(734),
                hostileCount > 0 ? TEXT_DANGER : TEXT_GREEN, 0.66F, true);
        drawFittedString(graphics, "R:Mob G:Ally", left, scaled(260), y(776), TEXT_SOFT, 0.56F, true);
        drawFittedString(graphics, "C:HQ  P:NPC", left, scaled(260), y(806), TEXT_SOFT, 0.56F, true);

        addButton(new TextureArea(1210, 362, 175, 64), range + "m", 0xAA175C4A, TEXT_GREEN, () -> {
            playUiBeep(1.35F);
            radarRangeIndex = (radarRangeIndex + 1) % RADAR_RANGES.length;
        });
    }

    private void renderProfileApp(GuiGraphics graphics) {
        graphics.fill(x(SCREEN_LEFT), y(SCREEN_TOP), x(SCREEN_RIGHT), y(SCREEN_BOTTOM), 0x77000630);
        int left = x(CONTENT_LEFT);
        int maxW = scaled(CONTENT_WIDTH);
        int top = y(SCREEN_TOP + 18);
        drawFittedString(graphics, "AGENT PROFILE", left, maxW, top, TEXT_CYAN, 0.90F, true);

        LocalPlayer player = Minecraft.getInstance().player;
        String agentName = player != null ? player.getName().getString() : "AGENT";
        AgentRank rank = ClientAgentData.getRank();
        AgentRank next = rank.nextRank();
        int xp = ClientAgentData.getXp();

        drawFittedString(graphics, "Agent: " + agentName, left, maxW, top + scaled(58), TEXT_MAIN, 0.80F, true);
        drawFittedString(graphics, "Rank: " + rank.getDisplayName() + " (Lv." + ClientAgentData.getLevel() + ")",
                left, maxW, top + scaled(108), TEXT_WARNING, 0.78F, true);

        // XP Progress Bar
        int barLeft = x(CONTENT_LEFT);
        int barRight = x(CONTENT_LEFT + CONTENT_WIDTH);
        int barTop = top + scaled(162);
        int barBottom = barTop + scaled(36);
        graphics.fill(barLeft, barTop, barRight, barBottom, 0x8818224A);

        float ratio;
        String xpLabel;
        if (next != null) {
            int span = Math.max(1, next.getRequiredXp() - rank.getRequiredXp());
            ratio = Mth.clamp((xp - rank.getRequiredXp()) / (float) span, 0.0F, 1.0F);
            xpLabel = "XP: " + xp + " / " + next.getRequiredXp();
        } else {
            ratio = 1.0F;
            xpLabel = "XP: " + xp + " (MAX)";
        }
        graphics.fill(barLeft, barTop, barLeft + Math.round((barRight - barLeft) * ratio), barBottom, 0xFF9C6BFF);
        drawCenteredFittedString(graphics, xpLabel, x(1000), maxW - scaled(16), barTop + scaled(7), TEXT_MAIN, 0.66F, true);

        drawFittedString(graphics, "Credits: " + ClientAgentData.getSpyCredits(), left, maxW, top + scaled(224), TEXT_GREEN, 0.78F, true);
        drawFittedString(graphics, "Missions: " + ClientAgentData.getCompletedMissions().size() + " / " + MissionRegistry.all().size(),
                left, maxW, top + scaled(274), TEXT_MAIN, 0.74F, true);
        drawFittedString(graphics, "Gadgets: " + ClientAgentData.getUnlockedGadgets().size(),
                left, maxW, top + scaled(322), TEXT_SOFT, 0.74F, true);
        drawFittedString(graphics, "UI Accent: " + ClientAgentData.getCompowderTheme().getDisplayName(),
                left, maxW, top + scaled(370), TEXT_SOFT, 0.70F, true);
    }

    private void renderSpySuitApp(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.fill(x(SCREEN_LEFT), y(SCREEN_TOP), x(SCREEN_RIGHT), y(SCREEN_BOTTOM), 0x77000630);
        int left = x(CONTENT_LEFT);
        int top = y(SCREEN_TOP + 16);
        drawFittedString(graphics, "SPY SUIT", left, scaled(400), top, TEXT_WARNING, 0.88F, true);

        boolean leftHover = TextureArea.SPY_SUIT_LEFT_ARROW.contains(this, mouseX, mouseY);
        boolean rightHover = TextureArea.SPY_SUIT_RIGHT_ARROW.contains(this, mouseX, mouseY);
        if (leftHover) {
            TextureArea.SPY_SUIT_LEFT_ARROW.fill(this, graphics, 0x33FFFFFF);
        }
        if (rightHover) {
            TextureArea.SPY_SUIT_RIGHT_ARROW.fill(this, graphics, 0x33FFFFFF);
        }
        drawCenteredFittedString(graphics, "<", TextureArea.SPY_SUIT_LEFT_ARROW.centerX(this), scaled(100),
                TextureArea.SPY_SUIT_LEFT_ARROW.y(this) + scaled(40), leftHover ? TEXT_WARNING : TEXT_SOFT, 1.4F, true);
        drawCenteredFittedString(graphics, ">", TextureArea.SPY_SUIT_RIGHT_ARROW.centerX(this), scaled(100),
                TextureArea.SPY_SUIT_RIGHT_ARROW.y(this) + scaled(40), rightHover ? TEXT_WARNING : TEXT_SOFT, 1.4F, true);

        LocalPlayer player = Minecraft.getInstance().player;
        SpySuit equipped = player != null ? ClientSpySuitData.get(player.getUUID()) : SpySuit.NONE;

        if (player != null) {
            float oldBodyRot = player.yBodyRot;
            float oldYRot = player.getYRot();
            float oldHeadRot = player.yHeadRot;
            float oldHeadRotO = player.yHeadRotO;
            float oldBodyRotO = player.yBodyRotO;

            ClientSpySuitData.setPreviewSuit(selectedSpySuit);
            if (Math.abs(suitPreviewYawOffset) > 0.01F) {
                float rot = 180.0F + suitPreviewYawOffset;
                player.yBodyRot = rot;
                player.yBodyRotO = rot;
                player.setYRot(rot);
                player.yHeadRot = rot;
                player.yHeadRotO = rot;
                InventoryScreen.renderEntityInInventoryFollowsMouse(
                        graphics, x(1000), y(695), scaled(195), 0.0F, 0.0F, player);
            } else {
                InventoryScreen.renderEntityInInventoryFollowsMouse(
                        graphics, x(1000), y(695), scaled(195), x(1000) - mouseX, y(545) - mouseY, player);
            }
            ClientSpySuitData.clearPreviewSuit();

            player.yBodyRot = oldBodyRot;
            player.yBodyRotO = oldBodyRotO;
            player.setYRot(oldYRot);
            player.yHeadRot = oldHeadRot;
            player.yHeadRotO = oldHeadRotO;
        }

        drawCenteredFittedString(graphics, selectedSpySuit.getDisplayName(), x(1000), scaled(CONTENT_WIDTH), y(708), TEXT_MAIN, 0.78F, true);
        drawCenteredFittedString(graphics, getSuitTagline(selectedSpySuit), x(1000), scaled(CONTENT_WIDTH), y(740), TEXT_SOFT, 0.62F, true);

        boolean isAlreadyEquipped = selectedSpySuit == equipped;
        String btnLabel = isAlreadyEquipped ? "EQUIPPED" : (selectedSpySuit == SpySuit.NONE ? "REMOVE SUIT" : "EQUIP SUIT");
        int btnColor = isAlreadyEquipped ? 0x883A4A68 : 0xCC228C4C;
        addButton(new TextureArea(810, 772, 380, 56), btnLabel, btnColor, TEXT_MAIN, () -> {
            if (!isAlreadyEquipped) {
                equipSelectedSpySuit();
            }
        });
    }

    private void renderJerryCallApp(GuiGraphics graphics, float partialTick) {
        graphics.fill(x(SCREEN_LEFT), y(SCREEN_TOP), x(SCREEN_RIGHT), y(SCREEN_BOTTOM), 0x88080A2A);
        int left = x(CONTENT_LEFT);
        int top = y(SCREEN_TOP + 16);
        drawFittedString(graphics, "WOOHP VIDEO - JERRY", left, scaled(CONTENT_WIDTH), top, TEXT_GREEN, 0.84F, true);

        // Stylized animated Jerry portrait frame on left
        int px = x(CONTENT_LEFT);
        int py = y(415);
        int pw = scaled(220);
        int ph = scaled(250);
        graphics.fill(px - 2, py - 2, px + pw + 2, py + ph + 2, 0xFF45FF8A);
        graphics.fill(px, py, px + pw, py + ph, 0xFF1A2252);

        // Jerry pixel bust
        graphics.fill(px + scaled(50), py + scaled(152), px + scaled(170), py + ph, 0xFF2B2D42);
        graphics.fill(px + scaled(100), py + scaled(152), px + scaled(120), py + ph, 0xFFE63946);
        graphics.fill(px + scaled(70), py + scaled(56), px + scaled(150), py + scaled(150), 0xFFF2C6A0);
        graphics.fill(px + scaled(66), py + scaled(42), px + scaled(154), py + scaled(70), 0xFFD8DEE9);
        graphics.fill(px + scaled(78), py + scaled(88), px + scaled(102), py + scaled(104), 0xFF1F2937);
        graphics.fill(px + scaled(118), py + scaled(88), px + scaled(142), py + scaled(104), 0xFF1F2937);
        graphics.fill(px + scaled(102), py + scaled(94), px + scaled(118), py + scaled(98), 0xFF1F2937);

        // Animated voice equalizer bars
        Minecraft mc = Minecraft.getInstance();
        float t = mc.level != null ? (mc.level.getGameTime() + partialTick) / 4.0F : 0.0F;
        for (int i = 0; i < 6; i++) {
            int eqH = scaled(10 + (int) (16 * (0.5F + 0.5F * Mth.sin(t + i * 1.1F))));
            int bx = px + scaled(18 + i * 31);
            graphics.fill(bx, py + ph - scaled(10) - eqH, bx + scaled(18), py + ph - scaled(10), 0xFF5BFF9A);
        }

        // Right-side dialogue strictly bounded to CONTENT_LEFT + 245 .. 1385 (width = 525)
        int dx = x(CONTENT_LEFT + 245);
        int dMaxW = scaled(525);
        int dy = y(420);

        if (ClientAgentData.hasActiveMission() && ClientAgentData.isMissionComplete()) {
            Mission mission = MissionRegistry.get(ClientAgentData.getActiveMissionId()).orElse(null);
            drawFittedString(graphics, "\"Splendid work, agent!\"", dx, dMaxW, dy, TEXT_WARNING, 0.78F, true);
            drawFittedString(graphics, mission != null ? mission.title() : "Mission Complete", dx, dMaxW, dy + scaled(52), TEXT_GREEN, 0.72F, true);
            drawFittedString(graphics, "Claim your XP & Credits!", dx, dMaxW, dy + scaled(102), TEXT_MAIN, 0.68F, true);

            addButton(new TextureArea(860, 720, 260, 80), "CLAIM", 0xCC1E8A44, TEXT_MAIN, () -> {
                playUiBeep(1.8F);
                ClientAgentData.setPendingJerryCallLocal(false);
                ModNetworking.CHANNEL.sendToServer(new CompowderActionPacket(CompowderActionPacket.Action.TURN_IN_MISSION));
            });
            addButton(new TextureArea(1135, 720, 245, 80), "END CALL", 0xAA4A3868, TEXT_MAIN, () -> {
                playUiBeep(0.9F);
                selectedApp = App.HOME;
            });
        } else if (!ClientAgentData.hasActiveMission()) {
            Optional<Mission> nextOpt = findNextClientMission();
            if (nextOpt.isPresent()) {
                Mission next = nextOpt.get();
                drawFittedString(graphics, "\"We have a situation!\"", dx, dMaxW, dy, TEXT_WARNING, 0.76F, true);
                drawFittedString(graphics, next.title(), dx, dMaxW, dy + scaled(52), TEXT_CYAN, 0.74F, true);
                drawFittedString(graphics, next.objective().description(), dx, dMaxW, dy + scaled(102), TEXT_MAIN, 0.66F, true);
                drawFittedString(graphics, "Reward: " + next.reward().xp() + " XP, " + next.reward().spyCredits() + " Cr",
                        dx, dMaxW, dy + scaled(150), TEXT_GREEN, 0.66F, true);

                addButton(new TextureArea(860, 720, 260, 80), "ACCEPT", 0xCC1E8A44, TEXT_MAIN, () -> {
                    playUiBeep(1.65F);
                    ClientAgentData.setPendingJerryCallLocal(false);
                    ModNetworking.CHANNEL.sendToServer(new CompowderActionPacket(CompowderActionPacket.Action.ACCEPT_JERRY_MISSION));
                    selectedApp = App.MISSIONS;
                });
                addButton(new TextureArea(1135, 720, 245, 80), "LATER", 0xAA6E3648, TEXT_MAIN, () -> {
                    playUiBeep(0.85F);
                    ClientAgentData.setPendingJerryCallLocal(false);
                    ModNetworking.CHANNEL.sendToServer(new CompowderActionPacket(CompowderActionPacket.Action.DECLINE_JERRY_CALL));
                    selectedApp = App.HOME;
                });
            } else {
                drawFittedString(graphics, "\"All quiet at WOOHP!\"", dx, dMaxW, dy, TEXT_GREEN, 0.78F, true);
                drawFittedString(graphics, "All current missions done.", dx, dMaxW, dy + scaled(56), TEXT_MAIN, 0.68F, true);
                drawFittedString(graphics, "Keep your Compowder close!", dx, dMaxW, dy + scaled(100), TEXT_SOFT, 0.66F, true);
                addButton(new TextureArea(860, 720, 340, 80), "END CALL", 0xAA4A3868, TEXT_MAIN, () -> {
                    playUiBeep(0.9F);
                    ClientAgentData.setPendingJerryCallLocal(false);
                    ModNetworking.CHANNEL.sendToServer(new CompowderActionPacket(CompowderActionPacket.Action.DECLINE_JERRY_CALL));
                    selectedApp = App.HOME;
                });
            }
        } else {
            Mission mission = MissionRegistry.get(ClientAgentData.getActiveMissionId()).orElse(null);
            drawFittedString(graphics, "\"Stay on target, agent!\"", dx, dMaxW, dy, TEXT_WARNING, 0.76F, true);
            if (mission != null) {
                drawFittedString(graphics, mission.title(), dx, dMaxW, dy + scaled(52), TEXT_CYAN, 0.72F, true);
                drawFittedString(graphics, "Progress: " + ClientAgentData.getObjectiveProgress() + " / " + mission.objective().requiredAmount(),
                        dx, dMaxW, dy + scaled(102), TEXT_MAIN, 0.68F, true);
            }
            addButton(new TextureArea(860, 720, 260, 80), "MISSIONS", 0xAA245A9E, TEXT_MAIN, () -> {
                playUiBeep(1.3F);
                selectedApp = App.MISSIONS;
            });
            addButton(new TextureArea(1135, 720, 245, 80), "END CALL", 0xAA4A3868, TEXT_MAIN, () -> {
                playUiBeep(0.9F);
                selectedApp = App.HOME;
            });
        }
    }

    private void renderLowerControls(GuiGraphics graphics, int mouseX, int mouseY) {
        // 5 Main yellow keypad keys
        for (App app : App.MAIN_APPS) {
            TextureArea area = app.buttonArea;
            boolean active = selectedApp == app;
            boolean hovered = area.contains(this, mouseX, mouseY);
            if (active || hovered) {
                area.fill(this, graphics, active ? 0x66FFFFFF : 0x33FFFFFF);
            }
            drawCenteredFittedString(graphics, app.buttonLabel, area.centerX(this), area.width(this) - scaled(16),
                    area.y(this) + scaled(48), TEXT_DARK, 0.72F, true);
        }

        // Side blue keypad clusters -> JERRY, RADAR, THEME, SOUND/MUTED
        drawSideKey(graphics, mouseX, mouseY, TextureArea.SIDE_JERRY, "JERRY",
                selectedApp == App.JERRY_CALL || ClientAgentData.hasPendingJerryCall(),
                ClientAgentData.hasPendingJerryCall() ? TEXT_GREEN : TEXT_SOFT);
        drawSideKey(graphics, mouseX, mouseY, TextureArea.SIDE_RADAR, "RADAR",
                selectedApp == App.RADAR, TEXT_CYAN);
        drawSideKey(graphics, mouseX, mouseY, TextureArea.SIDE_THEME, "ACCENT",
                false, TEXT_WARNING);
        drawSideKey(graphics, mouseX, mouseY, TextureArea.SIDE_MUTE,
                ClientAgentData.isAlertsMuted() ? "MUTED" : "SOUND",
                ClientAgentData.isAlertsMuted(), ClientAgentData.isAlertsMuted() ? TEXT_DANGER : TEXT_SOFT);

        drawOrbControl(graphics, mouseX, mouseY);

        TextureArea context = TextureArea.CONTEXT;
        drawCenteredFittedString(graphics, selectedApp.contextTitle.getString(), context.centerX(this),
                context.width(this) - scaled(20), context.y(this) + scaled(22), 0xFF10395A, 0.76F, false);
        drawCenteredFittedString(graphics, selectedApp.contextText.getString(), context.centerX(this),
                context.width(this) - scaled(20), context.y(this) + scaled(54), 0xFF194D66, 0.64F, false);
    }

    private void drawSideKey(GuiGraphics graphics, int mouseX, int mouseY, TextureArea area, String label, boolean highlight, int textColor) {
        boolean hovered = area.contains(this, mouseX, mouseY);
        if (highlight || hovered) {
            area.fill(this, graphics, highlight ? 0x554BFF9A : 0x33FFFFFF);
        }
        drawCenteredFittedString(graphics, label, area.centerX(this), area.width(this) - scaled(16),
                area.y(this) + scaled(34), textColor, 0.64F, true);
    }

    private void drawOrbControl(GuiGraphics graphics, int mouseX, int mouseY) {
        TextureArea area = App.WOOHP_TELEPORT.buttonArea;
        boolean hovered = area.contains(this, mouseX, mouseY);
        int cdTicks = ClientAgentData.getTeleportCooldownTicks();

        LocalPlayer player = Minecraft.getInstance().player;
        boolean returnMode = player != null
                && ClientAgentData.hasReturnPoint()
                && WoohpTeleportService.isAtWoohpHq(player, ClientAgentData.getWoohpHqPos());

        if (cdTicks > 0) {
            area.fill(this, graphics, 0x66000000);
            int sec = Math.max(1, (cdTicks + 19) / 20);
            drawCenteredFittedString(graphics, sec + "s", x(575), scaled(240), y(1690), TEXT_WARNING, 0.78F, true);
        } else {
            if (hovered) {
                area.fill(this, graphics, 0x38FFFFFF);
            }
            drawCenteredFittedString(graphics, returnMode ? "RETURN" : "WOOHP", x(575), scaled(240), y(1694),
                    returnMode ? TEXT_CYAN : TEXT_SOFT, 0.66F, true);
        }
    }

    private void renderActiveButtons(GuiGraphics graphics, int mouseX, int mouseY) {
        for (ScreenButton btn : activeButtons) {
            boolean hovered = btn.area.contains(this, mouseX, mouseY);
            int bg = hovered ? brighten(btn.bgColor) : btn.bgColor;
            btn.area.fill(this, graphics, bg);
            int bx = btn.area.x(this);
            int by = btn.area.y(this);
            int bw = btn.area.width(this);
            int bh = btn.area.height(this);
            int border = hovered ? 0xFFFFFFFF : 0x88FFFFFF;
            graphics.fill(bx, by, bx + bw, by + 1, border);
            graphics.fill(bx, by + bh - 1, bx + bw, by + bh, border);
            graphics.fill(bx, by, bx + 1, by + bh, border);
            graphics.fill(bx + bw - 1, by, bx + bw, by + bh, border);

            float s = fittedScale(btn.label, bw - scaled(16), 0.72F);
            int textY = by + (bh - Math.round(font.lineHeight * s)) / 2;
            int textX = btn.area.centerX(this) - Math.round(font.width(btn.label) * s) / 2;
            drawRawScaledString(graphics, btn.label, textX, textY, btn.textColor, s, true);
        }
    }

    private void addButton(TextureArea area, String label, int bgColor, int textColor, Runnable onClick) {
        activeButtons.add(new ScreenButton(area, label, bgColor, textColor, onClick));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (ScreenButton btn : activeButtons) {
                if (btn.area.contains(this, mouseX, mouseY)) {
                    btn.onClick.run();
                    return true;
                }
            }

            App clickedApp = getClickedApp(mouseX, mouseY);
            if (clickedApp != null) {
                if (clickedApp == App.WOOHP_TELEPORT) {
                    triggerWoohpTeleport();
                    return true;
                }
                playUiBeep(1.25F);
                selectedApp = clickedApp;
                return true;
            }

            if (TextureArea.SIDE_JERRY.contains(this, mouseX, mouseY)) {
                playUiBeep(1.45F);
                selectedApp = App.JERRY_CALL;
                return true;
            }
            if (TextureArea.SIDE_RADAR.contains(this, mouseX, mouseY)) {
                playUiBeep(1.35F);
                selectedApp = App.RADAR;
                return true;
            }
            if (TextureArea.SIDE_THEME.contains(this, mouseX, mouseY)) {
                playUiBeep(1.55F);
                ClientAgentData.setCompowderThemeLocal(ClientAgentData.getCompowderTheme().next());
                ModNetworking.CHANNEL.sendToServer(new CompowderActionPacket(CompowderActionPacket.Action.CYCLE_THEME));
                return true;
            }
            if (TextureArea.SIDE_MUTE.contains(this, mouseX, mouseY)) {
                boolean nextMute = !ClientAgentData.isAlertsMuted();
                playUiBeep(nextMute ? 0.7F : 1.4F);
                ClientAgentData.setAlertsMutedLocal(nextMute);
                ModNetworking.CHANNEL.sendToServer(new CompowderActionPacket(CompowderActionPacket.Action.TOGGLE_MUTE));
                return true;
            }

            if (selectedApp == App.SPY_SUIT) {
                if (TextureArea.SPY_SUIT_LEFT_ARROW.contains(this, mouseX, mouseY)) {
                    playUiBeep(1.15F);
                    selectedSpySuit = selectedSpySuit.previousForGui();
                    return true;
                }
                if (TextureArea.SPY_SUIT_RIGHT_ARROW.contains(this, mouseX, mouseY)) {
                    playUiBeep(1.3F);
                    selectedSpySuit = selectedSpySuit.nextForGui();
                    return true;
                }
                if (TextureArea.SPY_SUIT_PREVIEW.contains(this, mouseX, mouseY)) {
                    draggingSuitPreview = true;
                    lastDragX = mouseX;
                    return true;
                }
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (draggingSuitPreview && button == 0 && selectedApp == App.SPY_SUIT) {
            suitPreviewYawOffset += (float) ((mouseX - lastDragX) * 1.6D);
            lastDragX = mouseX;
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) {
            draggingSuitPreview = false;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_1) {
            playUiBeep(1.2F);
            selectedApp = App.HOME;
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_2) {
            playUiBeep(1.25F);
            selectedApp = App.MISSIONS;
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_3) {
            playUiBeep(1.3F);
            selectedApp = App.RADAR;
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_4) {
            playUiBeep(1.35F);
            selectedApp = App.PROFILE;
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_5) {
            playUiBeep(1.4F);
            selectedApp = App.SPY_SUIT;
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_J) {
            playUiBeep(1.5F);
            selectedApp = App.JERRY_CALL;
            return true;
        }
        if (selectedApp == App.SPY_SUIT) {
            if (keyCode == GLFW.GLFW_KEY_LEFT) {
                playUiBeep(1.15F);
                selectedSpySuit = selectedSpySuit.previousForGui();
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_RIGHT) {
                playUiBeep(1.3F);
                selectedSpySuit = selectedSpySuit.nextForGui();
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_SPACE) {
                equipSelectedSpySuit();
                return true;
            }
        }
        if (selectedApp == App.RADAR && (keyCode == GLFW.GLFW_KEY_LEFT || keyCode == GLFW.GLFW_KEY_RIGHT)) {
            playUiBeep(1.35F);
            radarRangeIndex = (radarRangeIndex + 1) % RADAR_RANGES.length;
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_C) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private App getClickedApp(double mouseX, double mouseY) {
        for (App app : App.values()) {
            if (app.buttonArea != null && app.buttonArea.contains(this, mouseX, mouseY)) {
                return app;
            }
        }
        return null;
    }

    private void triggerWoohpTeleport() {
        playUiBeep(1.6F);
        ModNetworking.CHANNEL.sendToServer(new WoohpTeleportPacket());
        onClose();
    }

    private void equipSelectedSpySuit() {
        ModNetworking.CHANNEL.sendToServer(new SetSpySuitPacket(selectedSpySuit.getId()));
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            ClientSpySuitData.set(player.getUUID(), selectedSpySuit);
            playUiBeep(1.75F);
            if (Minecraft.getInstance().level != null) {
                for (int i = 0; i < 16; i++) {
                    double angle = (Math.PI * 2.0D * i) / 16.0D;
                    Minecraft.getInstance().level.addParticle(ParticleTypes.END_ROD,
                            player.getX() + Math.cos(angle) * 0.65D,
                            player.getY() + 0.3D + (i % 5) * 0.35D,
                            player.getZ() + Math.sin(angle) * 0.65D,
                            0.0D, 0.04D, 0.0D);
                }
            }
        }
    }

    private void playUiBeep(float pitch) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.level != null) {
            mc.level.playLocalSound(mc.player.getX(), mc.player.getY(), mc.player.getZ(),
                    SoundEvents.NOTE_BLOCK_BIT.get(), SoundSource.PLAYERS, 0.35F, pitch, false);
        }
    }

    private Optional<Mission> findNextClientMission() {
        for (Mission mission : MissionRegistry.all()) {
            if (!ClientAgentData.getCompletedMissions().contains(mission.id())) {
                return Optional.of(mission);
            }
        }
        return Optional.empty();
    }

    private String getActiveMissionTitleShort() {
        if (!ClientAgentData.hasActiveMission()) {
            return "None";
        }
        return MissionRegistry.get(ClientAgentData.getActiveMissionId())
                .map(Mission::title)
                .orElse(ClientAgentData.getActiveMissionId());
    }

    private String getSuitTagline(SpySuit suit) {
        return switch (suit) {
            case RED -> "Clover Suit - Speed & Style";
            case SAM -> "Sam Suit - Analysis & Precision";
            case ALEX -> "Alex Suit - Strength & Rescue";
            case NONE -> "Civilian Attire (Drag to rotate)";
        };
    }

    private void drawCircleOutline(GuiGraphics graphics, int cx, int cy, int radius, int color) {
        int steps = Math.max(24, radius * 2);
        for (int i = 0; i < steps; i++) {
            double a = (Math.PI * 2.0D * i) / steps;
            int px = cx + (int) Math.round(Math.cos(a) * radius);
            int py = cy + (int) Math.round(Math.sin(a) * radius);
            graphics.fill(px, py, px + 1, py + 1, color);
        }
    }

    private void drawRadarRay(GuiGraphics graphics, int cx, int cy, int radius, double angle, int color) {
        double dx = Math.cos(angle);
        double dy = Math.sin(angle);
        for (int r = 4; r <= radius; r += 2) {
            int px = cx + (int) Math.round(dx * r);
            int py = cy + (int) Math.round(dy * r);
            graphics.fill(px, py, px + 2, py + 2, color);
        }
    }

    private int brighten(int argb) {
        int a = (argb >>> 24) & 0xFF;
        int r = Math.min(255, ((argb >>> 16) & 0xFF) + 32);
        int g = Math.min(255, ((argb >>> 8) & 0xFF) + 32);
        int b = Math.min(255, (argb & 0xFF) + 32);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private int x(int textureX) {
        return guiLeft + textureX * guiSize / VIRTUAL_SIZE;
    }

    private int y(int textureY) {
        return guiTop + textureY * guiSize / VIRTUAL_SIZE;
    }

    private int scaled(int textureLength) {
        return textureLength * guiSize / VIRTUAL_SIZE;
    }

    /** Scales text proportionally to guiSize and clamps so it NEVER overflows maxWidth. */
    private float fittedScale(String text, int maxWidth, float baseScale) {
        float s = Mth.clamp(baseScale * (guiSize / 420.0F), 0.30F, 1.35F);
        int w = font.width(text);
        if (w > 0 && maxWidth > 0 && w * s > maxWidth) {
            s = Math.max(0.25F, maxWidth / (float) w);
        }
        return s;
    }

    private void drawRawScaledString(GuiGraphics graphics, String text, int drawX, int drawY, int color, float scale, boolean shadow) {
        graphics.pose().pushPose();
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(font, text, Math.round(drawX / scale), Math.round(drawY / scale), color, shadow);
        graphics.pose().popPose();
    }

    private void drawFittedString(GuiGraphics graphics, String text, int drawX, int maxWidth, int drawY, int color, float baseScale, boolean shadow) {
        float s = fittedScale(text, maxWidth, baseScale);
        drawRawScaledString(graphics, text, drawX, drawY, color, s, shadow);
    }

    private void drawCenteredFittedString(GuiGraphics graphics, String text, int centerX, int maxWidth, int drawY, int color, float baseScale, boolean shadow) {
        float s = fittedScale(text, maxWidth, baseScale);
        int w = Math.round(font.width(text) * s);
        drawRawScaledString(graphics, text, centerX - w / 2, drawY, color, s, shadow);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private record ScreenButton(TextureArea area, String label, int bgColor, int textColor, Runnable onClick) {
    }

    private enum App {
        HOME(
                "HOME",
                "SYSTEM ONLINE",
                "WOOHP secure uplink active.",
                new TextureArea(570, 1320, 200, 150)
        ),
        MISSIONS(
                "MIS",
                "MISSION CONTROL",
                "Track, turn in, or abandon missions.",
                new TextureArea(765, 1320, 155, 150)
        ),
        RADAR(
                "RADAR",
                "SPY RADAR",
                "Live sweep for hostiles, allies & HQ.",
                new TextureArea(915, 1320, 160, 150)
        ),
        PROFILE(
                "PROF",
                "AGENT PROFILE",
                "Synced rank, XP, credits & progress.",
                new TextureArea(1075, 1320, 160, 150)
        ),
        SPY_SUIT(
                "SUIT",
                "SPY SUIT",
                "Drag preview to rotate & equip suit.",
                new TextureArea(1235, 1320, 195, 150)
        ),
        JERRY_CALL(
                "JERRY",
                "JERRY VIDEO LINK",
                "Direct encrypted call with WOOHP HQ.",
                null
        ),
        WOOHP_TELEPORT(
                "WOOHP",
                "WOOHP BEAM",
                "Green orb beams between HQ and field.",
                new TextureArea(405, 1540, 330, 330)
        );

        private static final App[] MAIN_APPS = {HOME, MISSIONS, RADAR, PROFILE, SPY_SUIT};

        private final String buttonLabel;
        private final Component contextTitle;
        private final Component contextText;
        private final TextureArea buttonArea;

        App(String buttonLabel, String contextTitle, String contextText, TextureArea buttonArea) {
            this.buttonLabel = buttonLabel;
            this.contextTitle = Component.literal(contextTitle);
            this.contextText = Component.literal(contextText);
            this.buttonArea = buttonArea;
        }
    }

    private static class TextureArea {
        private static final TextureArea CONTEXT = new TextureArea(700, 1520, 720, 100);
        private static final TextureArea SPY_SUIT_LEFT_ARROW = new TextureArea(610, 500, 115, 160);
        private static final TextureArea SPY_SUIT_RIGHT_ARROW = new TextureArea(1275, 500, 115, 160);
        private static final TextureArea SPY_SUIT_PREVIEW = new TextureArea(740, 390, 520, 310);

        private static final TextureArea SIDE_JERRY = new TextureArea(240, 1325, 285, 100);
        private static final TextureArea SIDE_RADAR = new TextureArea(240, 1438, 285, 100);
        private static final TextureArea SIDE_THEME = new TextureArea(1475, 1325, 285, 100);
        private static final TextureArea SIDE_MUTE = new TextureArea(1475, 1438, 285, 100);

        private final int textureX;
        private final int textureY;
        private final int textureWidth;
        private final int textureHeight;

        private TextureArea(int textureX, int textureY, int textureWidth, int textureHeight) {
            this.textureX = textureX;
            this.textureY = textureY;
            this.textureWidth = textureWidth;
            this.textureHeight = textureHeight;
        }

        private int x(CompowderScreen screen) {
            return screen.x(textureX);
        }

        private int y(CompowderScreen screen) {
            return screen.y(textureY);
        }

        private int width(CompowderScreen screen) {
            return screen.scaled(textureWidth);
        }

        private int height(CompowderScreen screen) {
            return screen.scaled(textureHeight);
        }

        private int centerX(CompowderScreen screen) {
            return x(screen) + width(screen) / 2;
        }

        private boolean contains(CompowderScreen screen, double mouseX, double mouseY) {
            return mouseX >= x(screen) && mouseX < x(screen) + width(screen)
                    && mouseY >= y(screen) && mouseY < y(screen) + height(screen);
        }

        private void fill(CompowderScreen screen, GuiGraphics graphics, int color) {
            graphics.fill(x(screen), y(screen), x(screen) + width(screen), y(screen) + height(screen), color);
        }
    }
}
