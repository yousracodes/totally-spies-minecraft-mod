package com.totallyspies.gui;

import com.totallyspies.capability.AgentRank;
import com.totallyspies.client.ClientAgentData;
import com.totallyspies.client.ClientCommsData;
import com.totallyspies.client.ClientCustomOutfitManager;
import com.totallyspies.client.ClientSpySuitData;
import com.totallyspies.client.ClientTrackerData;
import com.totallyspies.item.CompowderItem;
import com.totallyspies.mission.Mission;
import com.totallyspies.mission.MissionRegistry;
import com.totallyspies.network.CompowderActionPacket;
import com.totallyspies.network.ModNetworking;
import com.totallyspies.network.SendCompowderMessagePacket;
import com.totallyspies.network.SetSpySuitPacket;
import com.totallyspies.network.TrackerActionPacket;
import com.totallyspies.network.WoohpTeleportPacket;
import com.totallyspies.spy.CustomOutfitSlot;
import com.totallyspies.spy.OutfitColor;
import com.totallyspies.spy.OutfitHeadwear;
import com.totallyspies.spy.OutfitOuterwear;
import com.totallyspies.spy.SpyOutfit;
import com.totallyspies.spy.SpySuit;
import com.totallyspies.tracker.TrackerEntry;
import com.totallyspies.tracker.TrackerKind;
import com.totallyspies.tracker.TrackerStatus;
import com.totallyspies.world.WoohpTeleportService;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.SharedConstants;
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
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class CompowderScreen extends Screen {
    private static final Component TITLE = Component.literal("COMPowder OS v3.0");
    private static final ResourceLocation COMPOWDER_TEXTURE = new ResourceLocation("totallyspies", "textures/gui/compowder.png");
    private static final ResourceLocation JERRY_SKIN_TEXTURE = new ResourceLocation("totallyspies", "textures/entity/jerry.png");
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
    private SpyOutfit selectedOutfit = SpyOutfit.EMPTY;
    private WardrobeTab wardrobeTab = WardrobeTab.SUIT;
    private int presetPage = 0;
    private int radarRangeIndex = 1;
    private int commsTargetIndex = 0;
    private int commsListPage = 0;
    private String commsInput = "";
    private int trackerPage = 0;
    private long lastTrackerSyncMs = 0L;
    private long openedAtMs;
    private final BlockPos compowderPos;
    private boolean editingFrequency = false;
    private String frequencyInput = "";

    // 3D Spy Suit drag-to-rotate state
    private float suitPreviewYawOffset;
    private boolean draggingSuitPreview;
    private double lastDragX;

    // Dynamic in-screen clickable buttons rebuilt each frame
    private final List<ScreenButton> activeButtons = new ArrayList<>();

    // Cached radar entity scan (refreshed every 10 ticks instead of every render frame)
    private long lastRadarScanTick = -100L;
    private int lastRadarRange = -1;
    private List<Entity> cachedRadarEntities = List.of();

    // Cached sorted online player list for Comms tab
    private long lastRecipientsScanTick = -100L;
    private int lastOnlinePlayerCount = -1;
    private List<PlayerInfo> cachedOnlineRecipients = List.of();

    public CompowderScreen() {
        this(null);
    }

    public CompowderScreen(BlockPos compowderPos) {
        super(TITLE);
        this.compowderPos = compowderPos;
    }

    @Override
    protected void init() {
        super.init();
        openedAtMs = System.currentTimeMillis();
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            selectedOutfit = ClientSpySuitData.getOutfit(player.getUUID());
        }
        if (ClientAgentData.isSpyAgentEnabled() && ClientAgentData.hasPendingJerryCall()) {
            selectedApp = App.JERRY_CALL;
        }
        lastTrackerSyncMs = System.currentTimeMillis();
        ModNetworking.CHANNEL.sendToServer(TrackerActionPacket.requestSync(compowderPos));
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
        graphics.drawManaged(() -> {
            graphics.fill(x(SCREEN_LEFT), y(SCREEN_TOP - 6), x(SCREEN_RIGHT), y(SCREEN_TOP), accent);
            graphics.fill(x(SCREEN_LEFT), y(896), x(SCREEN_RIGHT), y(902), accent);
        });
    }

    private void renderScanlines(GuiGraphics graphics) {
        int left = x(SCREEN_LEFT);
        int right = x(SCREEN_RIGHT);
        int top = y(SCREEN_TOP);
        int bottom = y(SCREEN_BOTTOM);
        int step = Math.max(3, scaled(20));
        graphics.drawManaged(() -> {
            for (int py = top; py < bottom; py += step) {
                graphics.fill(left, py, right, py + 1, 0x18000824);
            }
        });
    }

    private void renderStatusBar(GuiGraphics graphics) {
        int barLeft = x(SCREEN_LEFT);
        int barTop = y(844);
        int barRight = x(SCREEN_RIGHT);
        int barBottom = y(896);
        int sigX = x(SCREEN_LEFT + 18);
        int sigBaseY = y(884);
        int sigStep = scaled(12);
        int sigW = scaled(8);
        graphics.drawManaged(() -> {
            graphics.fill(barLeft, barTop, barRight, barBottom, 0xAA06105A);
            // Live signal bars
            for (int i = 0; i < 3; i++) {
                int h = scaled(10 + i * 8);
                graphics.fill(sigX + i * sigStep, sigBaseY - h, sigX + i * sigStep + sigW, sigBaseY, TEXT_GREEN);
            }
        });

        drawFittedString(graphics, "WOOHP OS", x(SCREEN_LEFT + 62), scaled(340), y(858), TEXT_GREEN, 0.72F, true);

        // In-game clock + vacation/mute indicator
        String clock = formatMinecraftTime();
        String dutyTag = ClientAgentData.isSpyAgentEnabled() ? "" : " [VAC]";
        String muteTag = ClientAgentData.isAlertsMuted() ? " [MUTE]" : "";
        String rightText = clock + dutyTag + muteTag;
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
            case COMMS -> renderCommsApp(graphics);
            case TRACKERS -> renderTrackersApp(graphics);
            default -> renderHomeApp(graphics);
        }
    }

    private void renderHomeApp(GuiGraphics graphics) {
        graphics.fill(x(SCREEN_LEFT), y(SCREEN_TOP), x(SCREEN_RIGHT), y(SCREEN_BOTTOM), 0x77000630);
        int left = x(CONTENT_LEFT);
        int maxW = scaled(CONTENT_WIDTH);
        int top = y(SCREEN_TOP + 18);
        drawFittedString(graphics, "COMPOWDER OS v3.0", left, scaled(490), top, TEXT_GREEN, 0.92F, true);

        boolean onDuty = ClientAgentData.isSpyAgentEnabled();
        addButton(new TextureArea(1125, 360, 260, 56),
                onDuty ? "DUTY: ON" : "VACATION",
                onDuty ? 0xCC1E8A44 : 0xCC9E6B1A,
                TEXT_MAIN,
                () -> {
                    boolean nextDuty = !ClientAgentData.isSpyAgentEnabled();
                    playUiBeep(nextDuty ? 1.55F : 0.85F);
                    ClientAgentData.setSpyAgentEnabledLocal(nextDuty);
                    ModNetworking.CHANNEL.sendToServer(new CompowderActionPacket(CompowderActionPacket.Action.TOGGLE_SPY_DUTY));
                });

        // Animated typewriter boot lines (~0.45s total)
        float elapsedSec = (System.currentTimeMillis() - openedAtMs) / 1000.0F;
        String[] bootLines = {
                onDuty ? "> Status: Spy Agent [ON DUTY]" : "> Status: VACATION [Missions Paused]",
                "> Rank: " + ClientAgentData.getRank().getDisplayName() + " (Lv." + ClientAgentData.getLevel() + ")",
                "> Credits: " + ClientAgentData.getSpyCredits(),
                "> Mission: " + getActiveMissionTitleShort()
        };

        for (int i = 0; i < bootLines.length; i++) {
            float lineProgress = Mth.clamp((elapsedSec - i * 0.09F) / 0.14F, 0.0F, 1.0F);
            int chars = Math.round(bootLines[i].length() * lineProgress);
            if (chars > 0) {
                int color = i == 0 ? (onDuty ? TEXT_GREEN : TEXT_WARNING) : TEXT_MAIN;
                drawFittedString(graphics, bootLines[i].substring(0, chars), left, maxW,
                        top + scaled(62 + i * 50), color, 0.76F, true);
            }
        }

        LocalPlayer player = Minecraft.getInstance().player;
        boolean inWoohp = player != null && WoohpTeleportService.isAtWoohpHq(player, ClientAgentData.getWoohpHqPos());

        if (onDuty && ClientAgentData.hasPendingJerryCall()) {
            boolean pulse = ((System.currentTimeMillis() / 350L) % 2L) == 0L;
            graphics.fill(x(CONTENT_LEFT), y(638), x(CONTENT_LEFT + CONTENT_WIDTH), y(706), pulse ? 0x88155E2A : 0x660E3B1C);
            drawCenteredFittedString(graphics, "INCOMING CALL FROM JERRY!", x(1000), maxW - scaled(20), y(656), TEXT_GREEN, 0.74F, true);
            addButton(new TextureArea(770, 725, 460, 82), "ANSWER JERRY", 0xCC1E8A44, TEXT_MAIN, () -> {
                playUiBeep(1.5F);
                selectedApp = App.JERRY_CALL;
            });
        } else if (inWoohp) {
            drawCenteredFittedString(graphics, "AT WOOHP HEADQUARTERS", x(1000), maxW, y(664), TEXT_CYAN, 0.70F, true);
            addButton(new TextureArea(770, 720, 460, 78), "RETURN TO FIELD", 0xCC1B7E9E, TEXT_MAIN, this::triggerWoohpTeleport);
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
        if (!ClientAgentData.isSpyAgentEnabled()) {
            drawFittedString(graphics, "VACATION MODE ACTIVE", left, maxW, top + scaled(68), TEXT_WARNING, 0.82F, true);
            drawFittedString(graphics, "Missions & surprise WOOHPing are paused.", left, maxW, top + scaled(124), TEXT_SOFT, 0.70F, true);
            drawFittedString(graphics, "Return to duty whenever you're ready!", left, maxW, top + scaled(176), TEXT_MAIN, 0.70F, true);

            addButton(new TextureArea(730, 720, 540, 86), "GO ON DUTY", 0xCC1E8A44, TEXT_MAIN, () -> {
                playUiBeep(1.55F);
                ClientAgentData.setSpyAgentEnabledLocal(true);
                ModNetworking.CHANNEL.sendToServer(new CompowderActionPacket(CompowderActionPacket.Action.TOGGLE_SPY_DUTY));
            });
            return;
        }

        drawFittedString(graphics, "No active mission assigned.", left, maxW, top + scaled(68), TEXT_SOFT, 0.78F, true);
        int done = ClientAgentData.getCompletedMissions().size();
        int total = MissionRegistry.all().size();
        drawFittedString(graphics, "Unique Ops Cleared: " + done + " / " + total, left, maxW, top + scaled(122), TEXT_MAIN, 0.72F, true);

        drawFittedString(graphics, "Jerry has a randomized briefing ready!",
                left, maxW, top + scaled(176), TEXT_GREEN, 0.70F, true);

        addButton(new TextureArea(730, 720, 540, 86), "CALL JERRY", 0xCC227858, TEXT_MAIN, () -> {
            playUiBeep(1.45F);
            selectedApp = App.JERRY_CALL;
        });
    }

    private void renderRadarApp(GuiGraphics graphics, float partialTick) {
        int left = x(CONTENT_LEFT);
        int top = y(SCREEN_TOP + 16);
        int range = RADAR_RANGES[radarRangeIndex];

        int cx = x(1000);
        int cy = y(595);
        int radius = scaled(195);

        Minecraft mc = Minecraft.getInstance();
        float timeSec = mc.level != null ? (mc.level.getGameTime() + partialTick) / 20.0F : 0.0F;
        double sweepAngle = (timeSec * 2.4D) % (Math.PI * 2.0D);

        LocalPlayer player = mc.player;
        if (player != null && mc.level != null) {
            long gameTick = mc.level.getGameTime();
            if (gameTick - lastRadarScanTick >= 10L || lastRadarRange != range) {
                AABB box = player.getBoundingBox().inflate(range);
                cachedRadarEntities = mc.level.getEntities(player, box,
                        e -> e instanceof Enemy || e instanceof Player || e instanceof AbstractVillager);
                lastRadarScanTick = gameTick;
                lastRadarRange = range;
            }
        }

        final int[] hostileCountBox = {0};
        // Batch all radar primitives (background, rings, crosshairs, sweep rays, blips) into a single draw call
        graphics.drawManaged(() -> {
            graphics.fill(x(SCREEN_LEFT), y(SCREEN_TOP), x(SCREEN_RIGHT), y(SCREEN_BOTTOM), 0x88021226);

            // Concentric radar rings
            drawCircleOutline(graphics, cx, cy, radius, 0xAA2BFF8A);
            drawCircleOutline(graphics, cx, cy, (int) (radius * 0.66F), 0x552BFF8A);
            drawCircleOutline(graphics, cx, cy, (int) (radius * 0.33F), 0x442BFF8A);

            // Crosshairs
            graphics.fill(cx - radius, cy, cx + radius, cy + 1, 0x442BFF8A);
            graphics.fill(cx, cy - radius, cx + 1, cy + radius, 0x442BFF8A);

            // Rotating sweep beam
            for (int step = 0; step < 5; step++) {
                double a = sweepAngle - step * 0.09D;
                int alpha = 150 - step * 28;
                drawRadarRay(graphics, cx, cy, radius, a, (alpha << 24) | 0x38FF9C);
            }

            // Player center marker
            graphics.fill(cx - 2, cy - 2, cx + 3, cy + 3, 0xFFFFFFFF);

            if (player != null && mc.level != null) {
                float yawRad = (float) Math.toRadians(player.getYRot());
                double cos = Math.cos(yawRad);
                double sin = Math.sin(yawRad);

                int hostiles = 0;
                for (Entity entity : cachedRadarEntities) {
                    if (entity.isRemoved()) {
                        continue;
                    }
                    int blipColor;
                    if (entity instanceof Enemy) {
                        blipColor = 0xFFFF4B5C;
                        hostiles++;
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
                hostileCountBox[0] = hostiles;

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
        });

        int hostileCount = hostileCountBox[0];
        drawFittedString(graphics, "SPY RADAR", left, scaled(360), top, TEXT_GREEN, 0.84F, true);
        drawCenteredFittedString(graphics, "N", cx, scaled(60), cy - radius - scaled(26), TEXT_CYAN, 0.58F, true);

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
        drawFittedString(graphics, "WARDROBE", left, scaled(145), top, TEXT_WARNING, 0.80F, true);

        // Sub-tabs: SUIT | LAYERS | STYLE | CUSTOM | PRESETS
        addTabButton(new TextureArea(768, 360, 118, 44), "SUIT", wardrobeTab == WardrobeTab.SUIT, () -> wardrobeTab = WardrobeTab.SUIT);
        addTabButton(new TextureArea(892, 360, 118, 44), "LAYERS", wardrobeTab == WardrobeTab.LAYERS, () -> wardrobeTab = WardrobeTab.LAYERS);
        addTabButton(new TextureArea(1016, 360, 118, 44), "STYLE", wardrobeTab == WardrobeTab.STYLE, () -> wardrobeTab = WardrobeTab.STYLE);
        addTabButton(new TextureArea(1140, 360, 118, 44), "CUSTOM", wardrobeTab == WardrobeTab.CUSTOM, () -> {
            ClientCustomOutfitManager.ensureLoaded();
            wardrobeTab = WardrobeTab.CUSTOM;
        });
        addTabButton(new TextureArea(1264, 360, 121, 44), "PRESETS", wardrobeTab == WardrobeTab.PRESETS, () -> wardrobeTab = WardrobeTab.PRESETS);

        // Left Hologram Pedestal + Live 3D Draggable Preview
        graphics.fill(x(618), y(416), x(906), y(762), 0x55061542);
        int holoAccent = 0xAA000000 | selectedOutfit.resolveHologramRgb();
        graphics.fill(x(618), y(756), x(906), y(762), holoAccent);
        graphics.fill(x(650), y(746), x(874), y(752), 0x66000000 | selectedOutfit.resolveHologramRgb());

        LocalPlayer player = Minecraft.getInstance().player;
        SpyOutfit equipped = player != null ? ClientSpySuitData.getOutfit(player.getUUID()) : SpyOutfit.EMPTY;

        if (player != null) {
            float oldBodyRot = player.yBodyRot;
            float oldYRot = player.getYRot();
            float oldHeadRot = player.yHeadRot;
            float oldHeadRotO = player.yHeadRotO;
            float oldBodyRotO = player.yBodyRotO;

            ClientSpySuitData.setPreviewOutfit(selectedOutfit);
            if (Math.abs(suitPreviewYawOffset) > 0.01F) {
                float rot = 180.0F + suitPreviewYawOffset;
                player.yBodyRot = rot;
                player.yBodyRotO = rot;
                player.setYRot(rot);
                player.yHeadRot = rot;
                player.yHeadRotO = rot;
                InventoryScreen.renderEntityInInventoryFollowsMouse(
                        graphics, x(762), y(730), scaled(168), 0.0F, 0.0F, player);
            } else {
                InventoryScreen.renderEntityInInventoryFollowsMouse(
                        graphics, x(762), y(730), scaled(168), x(762) - mouseX, y(585) - mouseY, player);
            }
            ClientSpySuitData.clearPreviewSuit();

            player.yBodyRot = oldBodyRot;
            player.yBodyRotO = oldBodyRotO;
            player.setYRot(oldYRot);
            player.yHeadRot = oldHeadRot;
            player.yHeadRotO = oldHeadRotO;
        }

        drawCenteredFittedString(graphics, "Drag to rotate", x(762), scaled(270), y(776), TEXT_SOFT, 0.56F, true);
        if (selectedOutfit.hideArmor()) {
            drawCenteredFittedString(graphics, "[Armor Hidden]", x(762), scaled(270), y(802), TEXT_CYAN, 0.54F, true);
        }

        // Right Panel: Tab-specific controls
        switch (wardrobeTab) {
            case SUIT -> renderWardrobeSuitTab(graphics);
            case LAYERS -> renderWardrobeLayersTab(graphics);
            case STYLE -> renderWardrobeStyleTab(graphics);
            case CUSTOM -> renderWardrobeCustomTab(graphics);
            case PRESETS -> renderWardrobePresetsTab(graphics);
        }

        // Bottom Action Buttons: EQUIP OUTFIT + CLEAR
        boolean isAlreadyEquipped = selectedOutfit.equals(equipped);
        String btnLabel = isAlreadyEquipped ? "EQUIPPED" : (selectedOutfit.hasAnyVisualLayer() ? "EQUIP OUTFIT" : "REMOVE OUTFIT");
        int btnColor = isAlreadyEquipped ? 0x883A4A68 : 0xCC228C4C;
        addButton(new TextureArea(922, 772, 315, 54), btnLabel, btnColor, TEXT_MAIN, () -> {
            if (!isAlreadyEquipped) {
                equipSelectedOutfit();
            }
        });
        addButton(new TextureArea(1247, 772, 138, 54), "CLEAR", 0xAA6E3648, TEXT_MAIN, () -> {
            playUiBeep(0.9F);
            updateDraftOutfit(SpyOutfit.EMPTY);
        });
    }

    private void addTabButton(TextureArea area, String label, boolean active, Runnable onClick) {
        int bg = active ? 0xCC2D6AC4 : 0x8815234E;
        int txt = active ? TEXT_WARNING : TEXT_SOFT;
        addButton(area, label, bg, txt, () -> {
            playUiBeep(1.3F);
            onClick.run();
        });
    }

    private void renderWardrobeSuitTab(GuiGraphics graphics) {
        int rx = x(926);
        int rw = scaled(456);
        SpySuit currentSuit = selectedOutfit.baseSuit();
        String header = "OUTFIT & SPY SUIT (" + (currentSuit.guiIndex() + 1) + "/" + SpySuit.guiCount() + ")";
        drawFittedString(graphics, header, rx, rw, y(424), TEXT_CYAN, 0.68F, true);

        addButton(new TextureArea(922, 466, 74, 62), "<", 0xAA203670, TEXT_WARNING, () -> {
            playUiBeep(1.15F);
            updateDraftOutfit(selectedOutfit.withBaseSuit(selectedOutfit.baseSuit().previousForGui()));
        });
        graphics.fill(x(1002), y(466), x(1305), y(528), 0x77091746);
        drawCenteredFittedString(graphics, currentSuit.getDisplayName(), x(1153), scaled(286), y(486), TEXT_MAIN, 0.72F, true);
        addButton(new TextureArea(1311, 466, 74, 62), ">", 0xAA203670, TEXT_WARNING, () -> {
            playUiBeep(1.3F);
            updateDraftOutfit(selectedOutfit.withBaseSuit(selectedOutfit.baseSuit().nextForGui()));
        });

        drawFittedString(graphics, getSuitTagline(currentSuit), rx, rw, y(542), TEXT_SOFT, 0.60F, true);
        if (currentSuit.hasCreatorCredit()) {
            drawFittedString(graphics, "Credit: " + currentSuit.getCreatorCredit() + " (PlanetMinecraft)",
                    rx, rw, y(570), TEXT_WARNING, 0.56F, true);
        }

        graphics.fill(x(922), y(602), x(1385), y(752), 0x55061542);
        drawFittedString(graphics, "ACTIVE LAYERS", x(936), scaled(430), y(614), TEXT_WARNING, 0.62F, true);
        drawFittedString(graphics, "Outer: " + selectedOutfit.outerwear().getDisplayName(), x(936), scaled(430), y(650), TEXT_MAIN, 0.62F, true);
        drawFittedString(graphics, "Head:  " + selectedOutfit.headwear().getDisplayName(), x(936), scaled(430), y(684), TEXT_MAIN, 0.62F, true);
        drawFittedString(graphics, "Tint:  " + selectedOutfit.accentColor().getDisplayName(), x(936), scaled(430), y(718), TEXT_CYAN, 0.62F, true);
    }

    private void renderWardrobeLayersTab(GuiGraphics graphics) {
        int rx = x(926);
        int rw = scaled(456);

        drawFittedString(graphics, "OUTERWEAR LAYER (3D)", rx, rw, y(424), TEXT_CYAN, 0.68F, true);
        addButton(new TextureArea(922, 466, 74, 62), "<", 0xAA203670, TEXT_WARNING, () -> {
            playUiBeep(1.15F);
            updateDraftOutfit(selectedOutfit.withOuterwear(selectedOutfit.outerwear().previous()));
        });
        graphics.fill(x(1002), y(466), x(1305), y(528), 0x77091746);
        drawCenteredFittedString(graphics, selectedOutfit.outerwear().getDisplayName(), x(1153), scaled(286), y(486), TEXT_MAIN, 0.72F, true);
        addButton(new TextureArea(1311, 466, 74, 62), ">", 0xAA203670, TEXT_WARNING, () -> {
            playUiBeep(1.3F);
            updateDraftOutfit(selectedOutfit.withOuterwear(selectedOutfit.outerwear().next()));
        });

        if (selectedOutfit.outerwear().hasCreatorCredit()) {
            drawFittedString(graphics, "Credit: " + selectedOutfit.outerwear().getCreatorCredit() + " (PlanetMinecraft)",
                    rx, rw, y(538), TEXT_WARNING, 0.56F, true);
        }

        drawFittedString(graphics, "HEADWEAR & ACCESSORIES", rx, rw, y(568), TEXT_CYAN, 0.68F, true);
        addButton(new TextureArea(922, 610, 74, 62), "<", 0xAA203670, TEXT_WARNING, () -> {
            playUiBeep(1.15F);
            updateDraftOutfit(selectedOutfit.withHeadwear(selectedOutfit.headwear().previous()));
        });
        graphics.fill(x(1002), y(610), x(1305), y(672), 0x77091746);
        drawCenteredFittedString(graphics, selectedOutfit.headwear().getDisplayName(), x(1153), scaled(286), y(630), TEXT_MAIN, 0.72F, true);
        addButton(new TextureArea(1311, 610, 74, 62), ">", 0xAA203670, TEXT_WARNING, () -> {
            playUiBeep(1.3F);
            updateDraftOutfit(selectedOutfit.withHeadwear(selectedOutfit.headwear().next()));
        });

        drawFittedString(graphics, "Tip: Cyber Jacket, Parka & Beret take Tint!", rx, rw, y(706), TEXT_SOFT, 0.56F, true);
    }

    private void renderWardrobeStyleTab(GuiGraphics graphics) {
        int rx = x(926);
        int rw = scaled(456);
        drawFittedString(graphics, "COLOR TINT & HOLO BEAM: " + selectedOutfit.accentColor().getDisplayName(), rx, rw, y(424), TEXT_CYAN, 0.64F, true);

        OutfitColor[] colors = OutfitColor.values();
        int cols = 3;
        int cellW = 148;
        int cellH = 54;
        int gapX = 9;
        int gapY = 10;
        for (int i = 0; i < colors.length; i++) {
            OutfitColor color = colors[i];
            int col = i % cols;
            int row = i / cols;
            int bx = 922 + col * (cellW + gapX);
            int by = 466 + row * (cellH + gapY);
            boolean active = selectedOutfit.accentColor() == color;
            int swatchBg = 0xCC000000 | color.getBeamRgb();
            int labelColor = color == OutfitColor.PEARL || color == OutfitColor.ALEX_GOLD || color == OutfitColor.CYBER_CYAN
                    ? 0xFF101830 : TEXT_MAIN;
            String label = active ? "[" + color.getDisplayName() + "]" : color.getDisplayName();
            addButton(new TextureArea(bx, by, cellW, cellH), label, swatchBg, labelColor, () -> {
                playUiBeep(1.45F);
                updateDraftOutfit(selectedOutfit.withAccentColor(color));
            });
        }

        boolean hideArmor = selectedOutfit.hideArmor();
        addButton(new TextureArea(922, 676, 463, 62),
                hideArmor ? "HIDE VANILLA ARMOR: ON" : "HIDE VANILLA ARMOR: OFF",
                hideArmor ? 0xCC1E8A44 : 0xAA3A4A68,
                TEXT_MAIN,
                () -> {
                    playUiBeep(hideArmor ? 0.9F : 1.5F);
                    updateDraftOutfit(selectedOutfit.withHideArmor(!hideArmor));
                });
    }

    private void renderWardrobeCustomTab(GuiGraphics graphics) {
        ClientCustomOutfitManager.ensureLoaded();
        int rx = x(926);
        int rw = scaled(456);
        List<String> localIds = ClientCustomOutfitManager.getLocalIds();
        int count = localIds.size();

        drawFittedString(graphics, "CUSTOM PNG (" + count + " / " + SpyOutfit.MAX_CUSTOM_IMPORTS + ")", rx, rw, y(424), TEXT_CYAN, 0.68F, true);

        // Cycle through None + imported PNG files
        addButton(new TextureArea(922, 462, 74, 58), "<", 0xAA203670, TEXT_WARNING, () -> {
            playUiBeep(1.15F);
            cycleCustomTexture(localIds, -1);
        });
        graphics.fill(x(1002), y(462), x(1305), y(520), 0x77091746);
        String activeName = selectedOutfit.hasCustomLayer()
                ? ClientCustomOutfitManager.getDisplayName(selectedOutfit.customTextureId())
                : (count == 0 ? "No PNGs Imported" : "None");
        drawCenteredFittedString(graphics, activeName, x(1153), scaled(286), y(480), TEXT_MAIN, 0.68F, true);
        addButton(new TextureArea(1311, 462, 74, 58), ">", 0xAA203670, TEXT_WARNING, () -> {
            playUiBeep(1.3F);
            cycleCustomTexture(localIds, 1);
        });

        // Target layer selector (Base Suit / Outerwear 3D / Headwear)
        drawFittedString(graphics, "RENDER LAYER", rx, rw, y(534), TEXT_CYAN, 0.62F, true);
        String slotLabel = selectedOutfit.hasCustomLayer()
                ? "LAYER: " + selectedOutfit.customSlot().getDisplayName()
                : "LAYER: Select a PNG first";
        int slotColor = selectedOutfit.hasCustomLayer() ? 0xCC2D6AC4 : 0x883A4A68;
        addButton(new TextureArea(922, 568, 463, 52), slotLabel, slotColor, TEXT_MAIN, () -> {
            if (!selectedOutfit.customTextureId().isEmpty()) {
                playUiBeep(1.4F);
                CustomOutfitSlot next = switch (selectedOutfit.customSlot()) {
                    case BASE -> CustomOutfitSlot.OUTER;
                    case OUTER -> CustomOutfitSlot.HEAD;
                    case HEAD, NONE -> CustomOutfitSlot.BASE;
                };
                updateDraftOutfit(selectedOutfit.withCustomSlot(next));
            }
        });

        // Open Folder & Reload buttons
        addButton(new TextureArea(922, 634, 226, 56), "OPEN FOLDER", 0xCC1E8A44, TEXT_MAIN, () -> {
            playUiBeep(1.45F);
            ClientCustomOutfitManager.openOutfitsFolder();
        });
        addButton(new TextureArea(1159, 634, 226, 56), "RELOAD PNGS", 0xCC8A5E1E, TEXT_MAIN, () -> {
            playUiBeep(1.6F);
            ClientCustomOutfitManager.reloadLocalOutfits();
        });

        int skipped = ClientCustomOutfitManager.getLastSkippedCount();
        String hint = skipped > 0
                ? "Skipped " + skipped + " file(s) (must be 64x64 PNG, <=32KB, max 16)"
                : "Drop 64x64 PNGs in totallyspies/outfits/ & hit Reload";
        drawFittedString(graphics, hint, rx, rw, y(706), skipped > 0 ? TEXT_WARNING : TEXT_SOFT, 0.54F, true);
    }

    private void cycleCustomTexture(List<String> localIds, int delta) {
        if (localIds.isEmpty()) {
            updateDraftOutfit(selectedOutfit.withCustomLayer("", CustomOutfitSlot.NONE));
            return;
        }
        int total = localIds.size() + 1; // index 0 = None
        int currentIndex = 0;
        if (!selectedOutfit.customTextureId().isEmpty()) {
            int found = localIds.indexOf(selectedOutfit.customTextureId());
            if (found >= 0) {
                currentIndex = found + 1;
            }
        }
        int nextIndex = (currentIndex + delta + total) % total;
        if (nextIndex == 0) {
            updateDraftOutfit(selectedOutfit.withCustomLayer("", CustomOutfitSlot.NONE));
        } else {
            String nextId = localIds.get(nextIndex - 1);
            CustomOutfitSlot slot = selectedOutfit.customSlot() == CustomOutfitSlot.NONE
                    ? CustomOutfitSlot.OUTER
                    : selectedOutfit.customSlot();
            updateDraftOutfit(selectedOutfit.withCustomLayer(nextId, slot));
        }
    }

    private void renderWardrobePresetsTab(GuiGraphics graphics) {
        int rx = x(926);
        int totalPages = (SpyOutfit.PRESET_COUNT + 2) / 3;
        presetPage = Mth.clamp(presetPage, 0, Math.max(0, totalPages - 1));

        drawFittedString(graphics, "PRESETS (" + (presetPage + 1) + "/" + totalPages + ")", rx, scaled(260), y(424), TEXT_CYAN, 0.68F, true);
        addButton(new TextureArea(1204, 416, 86, 42), "<", 0xAA203670, TEXT_WARNING, () -> {
            playUiBeep(1.15F);
            presetPage = (presetPage - 1 + totalPages) % totalPages;
        });
        addButton(new TextureArea(1299, 416, 86, 42), ">", 0xAA203670, TEXT_WARNING, () -> {
            playUiBeep(1.3F);
            presetPage = (presetPage + 1) % totalPages;
        });

        int startSlot = presetPage * 3;
        for (int row = 0; row < 3; row++) {
            int slot = startSlot + row;
            if (slot >= SpyOutfit.PRESET_COUNT) {
                break;
            }
            final int presetSlot = slot;
            SpyOutfit preset = ClientAgentData.getOutfitPreset(slot);
            int rowY = 470 + row * 94;
            graphics.fill(x(922), y(rowY), x(1385), y(rowY + 82), 0x66091746);

            String title = "SLOT " + (slot + 1) + ": " + preset.baseSuit().getDisplayName();
            String customTag = preset.hasCustomLayer() ? " +PNG" : "";
            String sub = preset.outerwear().getDisplayName() + " | " + preset.headwear().getDisplayName() + customTag;
            drawFittedString(graphics, title, x(934), scaled(240), y(rowY + 12), TEXT_MAIN, 0.62F, true);
            drawFittedString(graphics, sub, x(934), scaled(240), y(rowY + 46), TEXT_SOFT, 0.54F, true);

            addButton(new TextureArea(1182, rowY + 13, 94, 56), "LOAD", 0xCC228C4C, TEXT_MAIN, () -> {
                playUiBeep(1.55F);
                updateDraftOutfit(ClientAgentData.getOutfitPreset(presetSlot));
            });
            addButton(new TextureArea(1284, rowY + 13, 94, 56), "SAVE", 0xCC2D6AC4, TEXT_MAIN, () -> {
                playUiBeep(1.75F);
                ClientAgentData.setOutfitPresetLocal(presetSlot, selectedOutfit);
                ModNetworking.CHANNEL.sendToServer(new SetSpySuitPacket(selectedOutfit, presetSlot));
            });
        }
    }

    private void updateDraftOutfit(SpyOutfit next) {
        SpyOutfit safe = next == null ? SpyOutfit.EMPTY : next;
        if (!safe.equals(selectedOutfit)) {
            ClientSpySuitData.triggerPreviewTransition(selectedOutfit, safe);
            selectedOutfit = safe;
        }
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

        // Jerry portrait rendered directly from textures/entity/jerry.png (64x64 player skin UV)
        int headSize = scaled(128);
        int headX = px + (pw - headSize) / 2;
        int headY = py + scaled(18);
        int bodyH = scaled(66);
        int bodyY = headY + headSize;

        // Upper suit torso + jacket overlay
        graphics.blit(JERRY_SKIN_TEXTURE, headX, bodyY, headSize, bodyH, 20.0F, 20.0F, 8, 5, 64, 64);
        graphics.blit(JERRY_SKIN_TEXTURE, headX, bodyY, headSize, bodyH, 20.0F, 36.0F, 8, 5, 64, 64);

        // Head base + hat/glasses overlay
        graphics.blit(JERRY_SKIN_TEXTURE, headX, headY, headSize, headSize, 8.0F, 8.0F, 8, 8, 64, 64);
        int hatPad = scaled(4);
        graphics.blit(JERRY_SKIN_TEXTURE, headX - hatPad, headY - hatPad, headSize + hatPad * 2, headSize + hatPad * 2, 40.0F, 8.0F, 8, 8, 64, 64);

        // Animated voice equalizer bars
        Minecraft mc = Minecraft.getInstance();
        float t = mc.level != null ? (mc.level.getGameTime() + partialTick) / 4.0F : 0.0F;
        int eqBottom = py + ph - scaled(10);
        int eqWidth = scaled(18);
        graphics.drawManaged(() -> {
            for (int i = 0; i < 6; i++) {
                int eqH = scaled(10 + (int) (16 * (0.5F + 0.5F * Mth.sin(t + i * 1.1F))));
                int bx = px + scaled(18 + i * 31);
                graphics.fill(bx, eqBottom - eqH, bx + eqWidth, eqBottom, 0xFF5BFF9A);
            }
        });

        // Right-side dialogue strictly bounded to CONTENT_LEFT + 245 .. 1385 (width = 525)
        int dx = x(CONTENT_LEFT + 245);
        int dMaxW = scaled(525);
        int dy = y(420);

        if (!ClientAgentData.isSpyAgentEnabled() && !ClientAgentData.hasActiveMission()) {
            drawFittedString(graphics, "\"Enjoy your vacation, agent!\"", dx, dMaxW, dy, TEXT_WARNING, 0.76F, true);
            drawFittedString(graphics, "Missions & WOOHPing are paused.", dx, dMaxW, dy + scaled(56), TEXT_MAIN, 0.68F, true);
            drawFittedString(graphics, "Go On Duty when ready for action!", dx, dMaxW, dy + scaled(102), TEXT_SOFT, 0.66F, true);

            addButton(new TextureArea(860, 720, 260, 80), "GO ON DUTY", 0xCC1E8A44, TEXT_MAIN, () -> {
                playUiBeep(1.55F);
                ClientAgentData.setSpyAgentEnabledLocal(true);
                ModNetworking.CHANNEL.sendToServer(new CompowderActionPacket(CompowderActionPacket.Action.TOGGLE_SPY_DUTY));
            });
            addButton(new TextureArea(1135, 720, 245, 80), "END CALL", 0xAA4A3868, TEXT_MAIN, () -> {
                playUiBeep(0.9F);
                selectedApp = App.HOME;
            });
        } else if (ClientAgentData.hasActiveMission() && ClientAgentData.isMissionComplete()) {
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
                addButton(new TextureArea(1135, 720, 245, 80), "DECLINE", 0xAA6E3648, TEXT_MAIN, () -> {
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

    private void renderCommsApp(GuiGraphics graphics) {
        graphics.fill(x(SCREEN_LEFT), y(SCREEN_TOP), x(SCREEN_RIGHT), y(SCREEN_BOTTOM), 0x88060B2E);
        int left = x(CONTENT_LEFT);
        int top = y(SCREEN_TOP + 12);
        drawFittedString(graphics, "WOOHP COMMS", left, scaled(380), top, TEXT_CYAN, 0.80F, true);

        List<PlayerInfo> recipients = getOnlineRecipients();
        PlayerInfo selectedRecipient = null;
        if (!recipients.isEmpty()) {
            commsTargetIndex = ((commsTargetIndex % recipients.size()) + recipients.size()) % recipients.size();
            selectedRecipient = recipients.get(commsTargetIndex);
            UUID selectedId = selectedRecipient.getProfile().getId();
            if (ClientCommsData.getUnreadCountFrom(selectedId) > 0) {
                ClientCommsData.markReadFor(selectedId);
            }
        } else if (ClientCommsData.getUnreadCount() > 0) {
            ClientCommsData.markAllRead();
        }

        UUID selfId = Minecraft.getInstance().player != null ? Minecraft.getInstance().player.getUUID() : null;
        int otherOnlineCount = 0;
        for (PlayerInfo info : recipients) {
            if (selfId == null || !selfId.equals(info.getProfile().getId())) {
                otherOnlineCount++;
            }
        }
        String onlineTag = otherOnlineCount == 1 ? "1 AGENT ONLINE" : otherOnlineCount + " AGENTS ONLINE";
        drawFittedString(graphics, onlineTag, x(1090), scaled(290), y(SCREEN_TOP + 16), otherOnlineCount > 0 ? TEXT_GREEN : TEXT_SOFT, 0.62F, true);

        // Left Pane: Online Player Roster (x = 615 .. 838)
        graphics.fill(x(615), y(408), x(838), y(822), 0x77040A24);
        drawFittedString(graphics, "PLAYERS", x(625), scaled(130), y(416), TEXT_WARNING, 0.58F, true);

        int perPage = 5;
        int totalPages = Math.max(1, (recipients.size() + perPage - 1) / perPage);
        commsListPage = Mth.clamp(commsListPage, 0, totalPages - 1);
        if (totalPages > 1) {
            addButton(new TextureArea(756, 412, 36, 30), "<", 0xAA203670, TEXT_WARNING, () -> {
                playUiBeep(1.15F);
                commsListPage = (commsListPage - 1 + totalPages) % totalPages;
            });
            addButton(new TextureArea(796, 412, 36, 30), ">", 0xAA203670, TEXT_WARNING, () -> {
                playUiBeep(1.3F);
                commsListPage = (commsListPage + 1) % totalPages;
            });
        }

        if (recipients.isEmpty()) {
            drawFittedString(graphics, "No players", x(626), scaled(200), y(470), TEXT_SOFT, 0.56F, true);
        } else {
            int startIdx = commsListPage * perPage;
            for (int row = 0; row < perPage; row++) {
                int idx = startIdx + row;
                if (idx >= recipients.size()) {
                    break;
                }
                final int targetIdx = idx;
                PlayerInfo info = recipients.get(idx);
                UUID id = info.getProfile().getId();
                boolean isSelected = idx == commsTargetIndex;
                boolean isSelf = selfId != null && selfId.equals(id);
                int unread = ClientCommsData.getUnreadCountFrom(id);

                int btnY = 450 + row * 72;
                int bg = isSelected ? 0xCC245AA8 : (unread > 0 ? 0xAA195E38 : 0x88101C48);
                String name = info.getProfile().getName();
                String label = (isSelf ? name + " (Self)" : name) + (unread > 0 ? " [" + unread + "]" : "");
                addButton(new TextureArea(622, btnY, 209, 64), label, bg, isSelected ? TEXT_WARNING : TEXT_MAIN, () -> {
                    playUiBeep(1.35F);
                    commsTargetIndex = targetIdx;
                    ClientCommsData.markReadFor(id);
                });
                // Small green online indicator dot on left of row
                graphics.fill(x(627), y(btnY + 26), x(635), y(btnY + 38), isSelf ? 0xFF7CEBFF : 0xFF45FF8A);
            }
        }

        // Right Pane: Active Chat (x = 848 .. 1385)
        graphics.fill(x(848), y(408), x(1385), y(452), 0x88091746);
        String targetLabel = selectedRecipient == null
                ? "Select an agent"
                : "TO: " + selectedRecipient.getProfile().getName()
                + (selfId != null && selectedRecipient.getProfile().getId().equals(selfId) ? " (Self)" : "");
        drawFittedString(graphics, targetLabel, x(862), scaled(510), y(420), TEXT_MAIN, 0.68F, true);

        // Message history feed
        graphics.fill(x(848), y(458), x(1385), y(748), 0x77040A24);
        UUID peerId = selectedRecipient != null ? selectedRecipient.getProfile().getId() : null;
        List<ClientCommsData.CommsEntry> history = ClientCommsData.getMessagesFor(peerId);
        if (history.isEmpty()) {
            drawCenteredFittedString(graphics, "Encrypted channel ready. Type & press Enter!", x(1116), scaled(510), y(590), TEXT_SOFT, 0.58F, true);
        } else {
            int maxLines = 5;
            int start = Math.max(0, history.size() - maxLines);
            int lineY = y(472);
            int lineStep = scaled(52);
            for (int i = start; i < history.size(); i++) {
                ClientCommsData.CommsEntry entry = history.get(i);
                String prefix = entry.incoming() ? entry.senderName() + ": " : "You: ";
                int color = entry.incoming() ? TEXT_CYAN : TEXT_SOFT;
                drawFittedString(graphics, prefix + entry.message(), x(862), scaled(510), lineY, color, 0.60F, true);
                lineY += lineStep;
            }
        }

        // Input box + SEND button
        graphics.fill(x(848), y(758), x(1246), y(822), 0xCC0C1844);
        graphics.fill(x(848), y(758), x(1246), y(760), 0xFF4CEBFF);
        graphics.fill(x(848), y(820), x(1246), y(822), 0xFF4CEBFF);
        boolean cursorBlink = ((System.currentTimeMillis() / 450L) % 2L) == 0L;
        String displayInput = commsInput.isEmpty()
                ? (cursorBlink ? "| Type message..." : "  Type message...")
                : commsInput + (cursorBlink ? "_" : "");
        int inputColor = commsInput.isEmpty() ? 0xAA9BB0D8 : TEXT_MAIN;
        drawFittedString(graphics, displayInput, x(860), scaled(376), y(778), inputColor, 0.64F, true);

        final PlayerInfo sendTarget = selectedRecipient;
        boolean canSend = sendTarget != null && !commsInput.trim().isEmpty();
        addButton(new TextureArea(1254, 758, 131, 64), "SEND",
                canSend ? 0xCC1E8A44 : 0x883A4A68, TEXT_MAIN, () -> sendCurrentCommsMessage(sendTarget));
    }

    private List<PlayerInfo> getOnlineRecipients() {
        Minecraft mc = Minecraft.getInstance();
        ClientPacketListener connection = mc.getConnection();
        if (connection == null) {
            return List.of();
        }
        var onlinePlayers = connection.getOnlinePlayers();
        long gameTick = mc.level != null ? mc.level.getGameTime() : 0L;
        if (onlinePlayers.size() == lastOnlinePlayerCount && gameTick - lastRecipientsScanTick < 10L) {
            return cachedOnlineRecipients;
        }
        UUID selfId = mc.player != null ? mc.player.getUUID() : null;
        List<PlayerInfo> others = new ArrayList<>();
        PlayerInfo selfInfo = null;
        for (PlayerInfo info : onlinePlayers) {
            if (info.getProfile() == null || info.getProfile().getId() == null) {
                continue;
            }
            if (selfId != null && selfId.equals(info.getProfile().getId())) {
                selfInfo = info;
            } else {
                others.add(info);
            }
        }
        others.sort(Comparator.comparing(i -> i.getProfile().getName().toLowerCase()));
        cachedOnlineRecipients = !others.isEmpty() ? others : (selfInfo != null ? List.of(selfInfo) : List.of());
        lastOnlinePlayerCount = onlinePlayers.size();
        lastRecipientsScanTick = gameTick;
        return cachedOnlineRecipients;
    }

    private void sendCurrentCommsMessage(PlayerInfo recipient) {
        if (recipient == null || recipient.getProfile() == null) {
            return;
        }
        String text = commsInput.trim();
        if (text.isEmpty()) {
            return;
        }
        playUiBeep(1.6F);
        ModNetworking.CHANNEL.sendToServer(new SendCompowderMessagePacket(recipient.getProfile().getId(), text));
        commsInput = "";
    }

    private void renderTrackersApp(GuiGraphics graphics) {
        graphics.fill(x(SCREEN_LEFT), y(SCREEN_TOP), x(SCREEN_RIGHT), y(SCREEN_BOTTOM), 0x88060B2E);

        long now = System.currentTimeMillis();
        if (now - lastTrackerSyncMs >= 1000L) {
            lastTrackerSyncMs = now;
            ModNetworking.CHANNEL.sendToServer(TrackerActionPacket.requestSync(compowderPos));
        }

        int left = x(CONTENT_LEFT);
        int top = y(SCREEN_TOP + 12);
        List<TrackerEntry> trackers = ClientTrackerData.getTrackers();
        String activeFreq = ClientTrackerData.getActiveFrequency();
        String freqDisplay = CompowderItem.isValidFrequency(activeFreq) ? "CH-" + activeFreq : "CH-----";

        drawFittedString(graphics, "TRACKERS (" + trackers.size() + ")", left, scaled(290), top, TEXT_CYAN, 0.78F, true);

        if (editingFrequency) {
            boolean blink = ((System.currentTimeMillis() / 450L) % 2L) == 0L;
            String editText = "CH-" + frequencyInput + (frequencyInput.length() < 4 && blink ? "_" : "");
            graphics.fill(x(912), y(358), x(1070), y(396), 0xCC0C1844);
            graphics.fill(x(912), y(358), x(1070), y(360), 0xFF4CEBFF);
            graphics.fill(x(912), y(394), x(1070), y(396), 0xFF4CEBFF);
            drawCenteredFittedString(graphics, editText, x(991), scaled(146), y(368), TEXT_WARNING, 0.64F, true);

            boolean valid = CompowderItem.isValidFrequency(frequencyInput);
            addButton(new TextureArea(1076, 358, 86, 38), "SET", valid ? 0xCC1E8A44 : 0x883A4A68, TEXT_MAIN, this::commitFrequencyEdit);
            addButton(new TextureArea(1168, 358, 86, 38), "RND", 0xAA245A9E, TEXT_CYAN, () -> {
                playUiBeep(1.5F);
                frequencyInput = CompowderItem.generateRandomFrequency();
            });
        } else {
            addButton(new TextureArea(912, 358, 160, 38), freqDisplay, 0xAA24488A, TEXT_WARNING, () -> {
                playUiBeep(1.4F);
                editingFrequency = true;
                frequencyInput = CompowderItem.isValidFrequency(activeFreq) ? activeFreq : "";
            });

            int perPage = 4;
            int totalPages = Math.max(1, (trackers.size() + perPage - 1) / perPage);
            trackerPage = Mth.clamp(trackerPage, 0, totalPages - 1);

            if (totalPages > 1) {
                addButton(new TextureArea(1080, 358, 44, 38), "<", 0xAA203670, TEXT_WARNING, () -> {
                    playUiBeep(1.15F);
                    trackerPage = (trackerPage - 1 + totalPages) % totalPages;
                });
                drawCenteredFittedString(graphics, (trackerPage + 1) + "/" + totalPages, x(1164), scaled(70), y(368), TEXT_SOFT, 0.62F, true);
                addButton(new TextureArea(1204, 358, 44, 38), ">", 0xAA203670, TEXT_WARNING, () -> {
                    playUiBeep(1.3F);
                    trackerPage = (trackerPage + 1) % totalPages;
                });
            }
        }

        addButton(new TextureArea(1260, 358, 125, 38), editingFrequency ? "BACK" : "SYNC", 0xAA1B6B7E, TEXT_MAIN, () -> {
            if (editingFrequency) {
                playUiBeep(0.9F);
                editingFrequency = false;
            } else {
                playUiBeep(1.45F);
                lastTrackerSyncMs = System.currentTimeMillis();
                ModNetworking.CHANNEL.sendToServer(TrackerActionPacket.requestSync(compowderPos));
            }
        });

        int perPage = 4;
        int totalPages = Math.max(1, (trackers.size() + perPage - 1) / perPage);
        trackerPage = Mth.clamp(trackerPage, 0, totalPages - 1);

        if (trackers.isEmpty()) {
            graphics.fill(x(615), y(420), x(1385), y(816), 0x66040A24);
            drawCenteredFittedString(graphics, "NO CHIPS ON " + freqDisplay, x(1000), scaled(720), y(490), TEXT_WARNING, 0.78F, true);
            drawCenteredFittedString(graphics, "Click " + freqDisplay + " above to tune to a squad channel!", x(1000), scaled(720), y(556), TEXT_MAIN, 0.64F, true);
            drawCenteredFittedString(graphics, "- R-Click AIR or a placed Compowder to pair a Chip", x(1000), scaled(720), y(614), TEXT_CYAN, 0.62F, true);
            drawCenteredFittedString(graphics, "- R-Click a MOB or BLOCK to plant, or slip in a PLAYER's bag", x(1000), scaled(720), y(662), TEXT_CYAN, 0.60F, true);
            drawCenteredFittedString(graphics, "- All agents tuned to " + freqDisplay + " share live signals!", x(1000), scaled(720), y(710), TEXT_GREEN, 0.60F, true);
            return;
        }

        LocalPlayer localPlayer = Minecraft.getInstance().player;
        ResourceLocation playerDim = localPlayer != null ? localPlayer.level().dimension().location() : null;

        int startIdx = trackerPage * perPage;
        for (int row = 0; row < perPage; row++) {
            int idx = startIdx + row;
            if (idx >= trackers.size()) {
                break;
            }
            TrackerEntry entry = trackers.get(idx);
            int cardY = 412 + row * 102;
            int cardBottom = cardY + 92;

            int statusColor = switch (entry.status()) {
                case ONLINE -> TEXT_GREEN;
                case LAST_KNOWN -> TEXT_WARNING;
                case LOST -> TEXT_DANGER;
            };
            int barColor = switch (entry.status()) {
                case ONLINE -> 0xFF45FF8A;
                case LAST_KNOWN -> 0xFFFFD56A;
                case LOST -> 0xFFFF5566;
            };
            int badgeColor = switch (entry.kind()) {
                case MOB -> 0xFFFF9E5E;
                case PLAYER -> 0xFF7CEBFF;
                case BLOCK -> 0xFFB89CFF;
            };

            // Card background + left status stripe
            graphics.fill(x(615), y(cardY), x(1385), y(cardBottom), 0x77091438);
            graphics.fill(x(615), y(cardY), x(625), y(cardBottom), barColor);

            // Line 1: [TYPE] Name (holder) + status
            String badge = "[" + entry.kind().getShortTag() + "]";
            drawFittedString(graphics, badge, x(636), scaled(90), y(cardY + 12), badgeColor, 0.64F, true);

            String title = entry.name();
            if (entry.kind() == TrackerKind.PLAYER
                    && entry.holderName() != null
                    && !entry.holderName().isBlank()
                    && !entry.holderName().equalsIgnoreCase(title)) {
                title = title + " (" + entry.holderName() + ")";
            }
            drawFittedString(graphics, title, x(730), scaled(390), y(cardY + 12), TEXT_MAIN, 0.68F, true);
            drawFittedString(graphics, entry.status().getLabel(), x(1130), scaled(165), y(cardY + 14), statusColor, 0.56F, true);

            // Line 2: X, Y, Z + Dimension + Distance
            String coords = "X: " + entry.x() + "  Y: " + entry.y() + "  Z: " + entry.z();
            String dimName = formatDimensionName(entry.dimension());
            String distStr = "";
            if (localPlayer != null && playerDim != null && playerDim.equals(entry.dimension())) {
                double dx = entry.x() + 0.5D - localPlayer.getX();
                double dy = entry.y() + 0.5D - localPlayer.getY();
                double dz = entry.z() + 0.5D - localPlayer.getZ();
                int dist = (int) Math.round(Math.sqrt(dx * dx + dy * dy + dz * dz));
                distStr = " (" + dist + "m)";
            }
            drawFittedString(graphics, coords + "  |  " + dimName + distStr, x(636), scaled(655), y(cardY + 52), TEXT_SOFT, 0.58F, true);

            // Remove / Unlink button
            UUID trackerId = entry.trackerId();
            addButton(new TextureArea(1312, cardY + 20, 60, 52), "X", 0xAA8A2034, TEXT_MAIN, () -> {
                playUiBeep(0.8F);
                ClientTrackerData.removeLocal(trackerId);
                ModNetworking.CHANNEL.sendToServer(TrackerActionPacket.removeTracker(trackerId, compowderPos));
            });
        }
    }

    private void commitFrequencyEdit() {
        if (!CompowderItem.isValidFrequency(frequencyInput)) {
            playUiBeep(0.65F);
            return;
        }
        playUiBeep(1.65F);
        editingFrequency = false;
        ClientTrackerData.setActiveFrequencyLocal(frequencyInput);
        lastTrackerSyncMs = System.currentTimeMillis();
        ModNetworking.CHANNEL.sendToServer(TrackerActionPacket.setFrequency(frequencyInput, compowderPos));
    }

    private static String formatDimensionName(ResourceLocation dim) {
        if (dim == null) {
            return "Unknown";
        }
        String path = dim.getPath();
        return switch (path) {
            case "overworld" -> "Overworld";
            case "the_nether" -> "Nether";
            case "the_end" -> "The End";
            case "woohp_hq" -> "WOOHP HQ";
            default -> path.replace('_', ' ');
        };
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

        // Side blue keypad clusters -> JERRY, COMMS (/msg), TRACK (chips), SOUND/MUTED
        drawSideKey(graphics, mouseX, mouseY, TextureArea.SIDE_JERRY, "JERRY",
                selectedApp == App.JERRY_CALL || ClientAgentData.hasPendingJerryCall(),
                ClientAgentData.hasPendingJerryCall() ? TEXT_GREEN : TEXT_SOFT);
        int unreadComms = ClientCommsData.getUnreadCount();
        drawSideKey(graphics, mouseX, mouseY, TextureArea.SIDE_COMMS,
                unreadComms > 0 ? "MSG(" + unreadComms + ")" : "COMMS",
                selectedApp == App.COMMS || unreadComms > 0,
                unreadComms > 0 ? TEXT_GREEN : TEXT_CYAN);
        int trackerCount = ClientTrackerData.getCount();
        drawSideKey(graphics, mouseX, mouseY, TextureArea.SIDE_TRACK,
                trackerCount > 0 ? "TRK(" + trackerCount + ")" : "TRACK",
                selectedApp == App.TRACKERS,
                selectedApp == App.TRACKERS ? TEXT_GREEN : TEXT_WARNING);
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
                && WoohpTeleportService.isAtWoohpHq(player, ClientAgentData.getWoohpHqPos());

        if (!returnMode && cdTicks > 0) {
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
        if (activeButtons.isEmpty()) {
            return;
        }
        // Pass 1: batch all button backgrounds and 1px borders into a single draw call
        graphics.drawManaged(() -> {
            for (ScreenButton btn : activeButtons) {
                boolean hovered = btn.area.contains(this, mouseX, mouseY);
                int bg = hovered ? brighten(btn.bgColor) : btn.bgColor;
                int bx = btn.area.x(this);
                int by = btn.area.y(this);
                int bw = btn.area.width(this);
                int bh = btn.area.height(this);
                int border = hovered ? 0xFFFFFFFF : 0x88FFFFFF;
                graphics.fill(bx, by, bx + bw, by + bh, bg);
                graphics.fill(bx, by, bx + bw, by + 1, border);
                graphics.fill(bx, by + bh - 1, bx + bw, by + bh, border);
                graphics.fill(bx, by, bx + 1, by + bh, border);
                graphics.fill(bx + bw - 1, by, bx + bw, by + bh, border);
            }
        });
        // Pass 2: draw all button labels
        for (ScreenButton btn : activeButtons) {
            int by = btn.area.y(this);
            int bw = btn.area.width(this);
            int bh = btn.area.height(this);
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
            if (TextureArea.SIDE_COMMS.contains(this, mouseX, mouseY)) {
                playUiBeep(1.35F);
                selectedApp = App.COMMS;
                ClientCommsData.markAllRead();
                return true;
            }
            if (TextureArea.SIDE_TRACK.contains(this, mouseX, mouseY)) {
                playUiBeep(1.55F);
                selectedApp = App.TRACKERS;
                editingFrequency = false;
                lastTrackerSyncMs = System.currentTimeMillis();
                ModNetworking.CHANNEL.sendToServer(TrackerActionPacket.requestSync(compowderPos));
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
    public boolean charTyped(char codePoint, int modifiers) {
        if (selectedApp == App.TRACKERS && editingFrequency) {
            if (codePoint >= '0' && codePoint <= '9' && frequencyInput.length() < 4) {
                frequencyInput += codePoint;
                playUiBeep(1.3F + frequencyInput.length() * 0.08F);
                return true;
            }
            return true;
        }
        if (selectedApp == App.COMMS) {
            if (SharedConstants.isAllowedChatCharacter(codePoint) && commsInput.length() < SendCompowderMessagePacket.MAX_MESSAGE_LENGTH) {
                commsInput += codePoint;
                return true;
            }
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (selectedApp == App.TRACKERS && editingFrequency) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                editingFrequency = false;
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
                if (!frequencyInput.isEmpty()) {
                    frequencyInput = frequencyInput.substring(0, frequencyInput.length() - 1);
                }
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                commitFrequencyEdit();
                return true;
            }
            return true;
        }
        if (selectedApp == App.COMMS) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                onClose();
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
                if (!commsInput.isEmpty()) {
                    commsInput = commsInput.substring(0, commsInput.length() - 1);
                }
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                List<PlayerInfo> recipients = getOnlineRecipients();
                if (!recipients.isEmpty()) {
                    int idx = ((commsTargetIndex % recipients.size()) + recipients.size()) % recipients.size();
                    sendCurrentCommsMessage(recipients.get(idx));
                }
                return true;
            }
            if (commsInput.isEmpty() && (keyCode == GLFW.GLFW_KEY_LEFT || keyCode == GLFW.GLFW_KEY_RIGHT)) {
                List<PlayerInfo> recipients = getOnlineRecipients();
                if (!recipients.isEmpty()) {
                    int delta = keyCode == GLFW.GLFW_KEY_LEFT ? -1 : 1;
                    commsTargetIndex = (commsTargetIndex + delta + recipients.size()) % recipients.size();
                    playUiBeep(1.25F);
                }
                return true;
            }
            return true;
        }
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
        if (keyCode == GLFW.GLFW_KEY_T) {
            playUiBeep(1.55F);
            selectedApp = App.TRACKERS;
            editingFrequency = false;
            lastTrackerSyncMs = System.currentTimeMillis();
            ModNetworking.CHANNEL.sendToServer(TrackerActionPacket.requestSync(compowderPos));
            return true;
        }
        if (selectedApp == App.SPY_SUIT) {
            if (keyCode == GLFW.GLFW_KEY_LEFT) {
                playUiBeep(1.15F);
                updateDraftOutfit(selectedOutfit.withBaseSuit(selectedOutfit.baseSuit().previousForGui()));
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_RIGHT) {
                playUiBeep(1.3F);
                updateDraftOutfit(selectedOutfit.withBaseSuit(selectedOutfit.baseSuit().nextForGui()));
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_SPACE) {
                equipSelectedOutfit();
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

    private void equipSelectedOutfit() {
        byte[] customBytes = selectedOutfit.hasCustomLayer()
                ? ClientCustomOutfitManager.getLocalPngBytes(selectedOutfit.customTextureId())
                : new byte[0];
        ModNetworking.CHANNEL.sendToServer(new SetSpySuitPacket(selectedOutfit, customBytes));
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            ClientSpySuitData.setOutfit(player.getUUID(), selectedOutfit, true);
            playUiBeep(1.75F);
        }
    }

    @Override
    public void onClose() {
        ClientSpySuitData.clearPreviewSuit();
        ClientSpySuitData.clearPreviewTransition();
        super.onClose();
    }

    private void playUiBeep(float pitch) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.level != null) {
            mc.level.playLocalSound(mc.player.getX(), mc.player.getY(), mc.player.getZ(),
                    SoundEvents.NOTE_BLOCK_BIT.get(), SoundSource.PLAYERS, 0.35F, pitch, false);
        }
    }

    private Optional<Mission> findNextClientMission() {
        String offeredId = ClientAgentData.getOfferedMissionId();
        if (!offeredId.isBlank()) {
            Optional<Mission> offered = MissionRegistry.get(offeredId);
            if (offered.isPresent()) {
                return offered;
            }
        }
        for (Mission mission : MissionRegistry.all()) {
            if (!ClientAgentData.getCompletedMissions().contains(mission.id())) {
                return Optional.of(mission);
            }
        }
        return MissionRegistry.all().stream().findFirst();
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
            case STEALTH -> "Stealth Ops - Shadow Infiltration";
            case ARCTIC -> "Arctic Ops - Sub-Zero Missions";
            case CUSTOM -> "Custom Catsuit - Use Style tab to dye!";
            case SEA_ANGEL -> "Oceanic Ribbon Gown & Angel Wings";
            case SAKURA_DRESS -> "Cherry Blossom Dress & Lace Trim";
            case PURPLE_POTION -> "Mystic Violet Alchemist Outfit";
            case RUBY_RED -> "Regal Crimson & Gold Dress";
            case DEARY_GREEN -> "Emerald Forest Couture Gown";
            case FLOWERY_SWEATER -> "Cozy Floral Knit Sweater";
            case SUMMERGAL -> "Breezy Sunny Coastal Look";
            case CALL_ME_ANYTIME -> "Retro Chic Casual Ensemble";
            case FLURRY_VEST -> "Frosty Winter Layered Vest";
            case DARK_ACADEMIA -> "Scholarly Blazer, Tie & Ribbon";
            case DRIFTING_THOUGHTS -> "Dreamy Twilight Blue Dress";
            case NONE -> "Civilian Attire - Mix layers or stay casual";
        };
    }

    private void drawCircleOutline(GuiGraphics graphics, int cx, int cy, int radius, int color) {
        if (radius <= 0) {
            return;
        }
        // Integer midpoint circle algorithm (8-way symmetry, zero trig, no duplicate pixels)
        int dx = radius;
        int dy = 0;
        int err = 1 - dx;
        while (dx >= dy) {
            graphics.fill(cx + dx, cy + dy, cx + dx + 1, cy + dy + 1, color);
            graphics.fill(cx - dx, cy + dy, cx - dx + 1, cy + dy + 1, color);
            if (dy != 0) {
                graphics.fill(cx + dx, cy - dy, cx + dx + 1, cy - dy + 1, color);
                graphics.fill(cx - dx, cy - dy, cx - dx + 1, cy - dy + 1, color);
            }
            if (dx != dy) {
                graphics.fill(cx + dy, cy + dx, cx + dy + 1, cy + dx + 1, color);
                graphics.fill(cx - dy, cy + dx, cx - dy + 1, cy + dx + 1, color);
                graphics.fill(cx + dy, cy - dx, cx + dy + 1, cy - dx + 1, color);
                graphics.fill(cx - dy, cy - dx, cx - dy + 1, cy - dx + 1, color);
            }
            dy++;
            if (err < 0) {
                err += 2 * dy + 1;
            } else {
                dx--;
                err += 2 * (dy - dx + 1);
            }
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

    private enum WardrobeTab {
        SUIT,
        LAYERS,
        STYLE,
        CUSTOM,
        PRESETS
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
        COMMS(
                "COMMS",
                "WOOHP COMMS",
                "Encrypted direct chat with online agents.",
                null
        ),
        TRACKERS(
                "TRACK",
                "TRACKING CHIPS",
                "Live coords for mob, player & block chips.",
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
        private static final TextureArea SPY_SUIT_PREVIEW = new TextureArea(618, 416, 288, 346);

        private static final TextureArea SIDE_JERRY = new TextureArea(240, 1325, 285, 100);
        private static final TextureArea SIDE_COMMS = new TextureArea(240, 1438, 285, 100);
        private static final TextureArea SIDE_TRACK = new TextureArea(1475, 1325, 285, 100);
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
