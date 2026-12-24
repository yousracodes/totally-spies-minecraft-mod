package com.totallyspies.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.totallyspies.TotallySpies;
import com.totallyspies.config.TotallySpiesConfig;
import com.totallyspies.gui.CompowderScreen;
import com.totallyspies.item.CompowderItem;
import com.totallyspies.mission.Mission;
import com.totallyspies.mission.MissionRegistry;
import com.totallyspies.network.CompowderActionPacket;
import com.totallyspies.network.ModNetworking;
import com.totallyspies.registry.ModItems;
import com.totallyspies.registry.ModSounds;
import com.totallyspies.world.WoohpTeleportService;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID, value = Dist.CLIENT)
public final class CompowderClientEvents {
    public static final KeyMapping KEY_OPEN_COMPOWDER = new KeyMapping(
            "key.totallyspies.open_compowder",
            InputConstants.Type.KEYSYM,
            InputConstants.UNKNOWN.getValue(),
            "key.categories.totallyspies"
    );

    private static final ResourceLocation CUSTOM_RING_OGG = new ResourceLocation(TotallySpies.MOD_ID, "sounds/compowder_ring.ogg");
    private static final float[] FALLBACK_RING_PITCHES = {1.19F, 1.498F, 1.782F, 1.498F, 1.782F, 2.0F};

    private static float prevHandOpenProgress;
    private static float handOpenProgress;
    private static int ringTicker;
    private static int incomingMessageRingTick = -1;
    private static boolean cachedHasCompowder;
    private static int compowderCheckCooldown;
    private static Boolean cachedHasCustomRingOgg;

    private CompowderClientEvents() {
    }

    public static void invalidateResourceCache() {
        cachedHasCustomRingOgg = null;
    }

    private static boolean hasCustomRingOgg(Minecraft mc) {
        if (cachedHasCustomRingOgg == null) {
            cachedHasCustomRingOgg = mc.getResourceManager().getResource(CUSTOM_RING_OGG).isPresent();
        }
        return cachedHasCustomRingOgg;
    }

    public static void triggerIncomingMessageRing() {
        if (ClientAgentData.isAlertsMuted()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            return;
        }
        if (hasCustomRingOgg(mc)) {
            mc.level.playLocalSound(player.getX(), player.getY(), player.getZ(),
                    ModSounds.COMPOWDER_RING.get(), SoundSource.PLAYERS, 0.85F, 1.0F, false);
        } else {
            incomingMessageRingTick = 0;
        }
    }

    public static float getHandOpenProgress(float partialTick) {
        return Mth.lerp(partialTick, prevHandOpenProgress, handOpenProgress);
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            return;
        }

        ClientAgentData.tickClient();

        // Cache Compowder ownership every 5 ticks (and immediately when held) so per-frame HUD never scans inventory/Curios
        boolean heldCompowder = player.getMainHandItem().is(ModItems.COMPOWDER.get())
                || player.getOffhandItem().is(ModItems.COMPOWDER.get());
        if (heldCompowder) {
            cachedHasCompowder = true;
            compowderCheckCooldown = 5;
        } else if (compowderCheckCooldown <= 0) {
            cachedHasCompowder = WoohpTeleportService.hasCompowder(player);
            compowderCheckCooldown = 5;
        } else {
            compowderCheckCooldown--;
        }

        // Smooth hinge open/close animation driven by the held Compowder's Open NBT state
        prevHandOpenProgress = handOpenProgress;
        boolean heldOpen = (player.getMainHandItem().is(ModItems.COMPOWDER.get()) && CompowderItem.isOpen(player.getMainHandItem()))
                || (player.getOffhandItem().is(ModItems.COMPOWDER.get()) && CompowderItem.isOpen(player.getOffhandItem()));
        float target = (heldOpen || mc.screen instanceof CompowderScreen) ? 1.0F : 0.0F;
        handOpenProgress += (target - handOpenProgress) * 0.30F;
        if (Math.abs(target - handOpenProgress) < 0.005F) {
            handOpenProgress = target;
        }

        // Hotkey to open Compowder from Curios or anywhere in inventory
        while (KEY_OPEN_COMPOWDER.consumeClick()) {
            if (mc.screen == null) {
                cachedHasCompowder = WoohpTeleportService.hasCompowder(player);
                compowderCheckCooldown = 5;
                if (cachedHasCompowder) {
                    mc.level.playLocalSound(player.getX(), player.getY(), player.getZ(),
                            SoundEvents.NOTE_BLOCK_CHIME.get(), SoundSource.PLAYERS, 0.55F, 1.45F, false);
                    ModNetworking.CHANNEL.sendToServer(new CompowderActionPacket(CompowderActionPacket.Action.OPEN_SYNC));
                    mc.setScreen(new CompowderScreen());
                }
            }
        }

        if (incomingMessageRingTick >= 0) {
            int noteIndex = incomingMessageRingTick / 3;
            if (incomingMessageRingTick % 3 == 0 && noteIndex < FALLBACK_RING_PITCHES.length) {
                float pitch = FALLBACK_RING_PITCHES[noteIndex];
                mc.level.playLocalSound(player.getX(), player.getY(), player.getZ(),
                        SoundEvents.NOTE_BLOCK_CHIME.get(), SoundSource.PLAYERS, 0.55F, pitch, false);
                mc.level.playLocalSound(player.getX(), player.getY(), player.getZ(),
                        SoundEvents.NOTE_BLOCK_PLING.get(), SoundSource.PLAYERS, 0.30F, pitch, false);
            }
            incomingMessageRingTick++;
            if (incomingMessageRingTick >= FALLBACK_RING_PITCHES.length * 3) {
                incomingMessageRingTick = -1;
            }
        }

        // Periodic Compowder ringtone when a Jerry call is pending
        // Uses custom compowder_ring.ogg if present, otherwise plays a 6-note spy chime melody
        if (ClientAgentData.isSpyAgentEnabled()
                && ClientAgentData.hasPendingJerryCall()
                && !ClientAgentData.isAlertsMuted()
                && mc.screen == null
                && cachedHasCompowder) {
            int cycleTick = ringTicker % 160;
            if (hasCustomRingOgg(mc)) {
                if (cycleTick == 0) {
                    mc.level.playLocalSound(player.getX(), player.getY(), player.getZ(),
                            ModSounds.COMPOWDER_RING.get(), SoundSource.PLAYERS, 0.75F, 1.0F, false);
                }
            } else if (cycleTick % 3 == 0 && (cycleTick / 3) < FALLBACK_RING_PITCHES.length) {
                float pitch = FALLBACK_RING_PITCHES[cycleTick / 3];
                mc.level.playLocalSound(player.getX(), player.getY(), player.getZ(),
                        SoundEvents.NOTE_BLOCK_CHIME.get(), SoundSource.PLAYERS, 0.50F, pitch, false);
                mc.level.playLocalSound(player.getX(), player.getY(), player.getZ(),
                        SoundEvents.NOTE_BLOCK_PLING.get(), SoundSource.PLAYERS, 0.25F, pitch, false);
            }
            ringTicker++;
        } else {
            ringTicker = 0;
        }
    }

    @SubscribeEvent
    public static void onRenderHud(RenderGuiOverlayEvent.Post event) {
        if (event.getOverlay() != VanillaGuiOverlay.HOTBAR.type() || !TotallySpiesConfig.renderCompowderHud()) {
            return;
        }
        boolean showJerryCall = ClientAgentData.isSpyAgentEnabled() && ClientAgentData.hasPendingJerryCall();
        boolean showMissionTracker = ClientAgentData.hasActiveMission() && ClientAgentData.isMissionTracked();
        if (!showJerryCall && !showMissionTracker) {
            return;
        }
        if (!cachedHasCompowder) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.screen != null || mc.options.hideGui) {
            return;
        }

        GuiGraphics graphics = event.getGuiGraphics();
        Font font = mc.font;
        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int topY = 10;

        // Incoming Jerry call badge
        if (showJerryCall) {
            float timeSec = (mc.level.getGameTime() + event.getPartialTick()) / 20.0F;
            float pulse = 0.5F + 0.5F * Mth.sin(timeSec * 7.0F);
            String title = "INCOMING WOOHP CALL";
            String sub;
            if (!KEY_OPEN_COMPOWDER.isUnbound()) {
                String keyName = KEY_OPEN_COMPOWDER.getTranslatedKeyMessage().getString().toUpperCase();
                sub = "Jerry calling - Press [" + keyName + "]";
            } else {
                String wheelKey = GadgetWheelClientEvents.KEY_GADGET_WHEEL.getTranslatedKeyMessage().getString().toUpperCase();
                String useKey = GadgetWheelClientEvents.KEY_USE_ACTIVE_GADGET.getTranslatedKeyMessage().getString().toUpperCase();
                sub = "Jerry calling - [" + wheelKey + "] / [" + useKey + "]";
            }
            int boxW = Math.max(font.width(title), font.width(sub)) + 28;
            int boxH = 26;
            int boxX = screenWidth - boxW - 10;

            int borderAlpha = 160 + (int) (95 * pulse);
            int borderColor = (borderAlpha << 24) | 0x45FF8A;
            int orbColor = 0xFF000000 | (pulse > 0.5F ? 0x6BFF9B : 0x22C85E);
            final int callTopY = topY;
            graphics.drawManaged(() -> {
                graphics.fill(boxX - 1, callTopY - 1, boxX + boxW + 1, callTopY + boxH + 1, borderColor);
                graphics.fill(boxX, callTopY, boxX + boxW, callTopY + boxH, 0xCC1B0A38);
                // Pulsing green orb icon
                graphics.fill(boxX + 6, callTopY + 7, boxX + 18, callTopY + 19, orbColor);
                graphics.fill(boxX + 8, callTopY + 9, boxX + 12, callTopY + 13, 0xFFE6FFEE);
            });

            graphics.drawString(font, title, boxX + 23, topY + 4, 0xFF9DFF9D, true);
            graphics.drawString(font, sub, boxX + 23, topY + 14, 0xFFE9D7FF, true);
            topY += boxH + 6;
        }

        // Pinned mission tracker pill
        if (showMissionTracker) {
            Mission mission = MissionRegistry.get(ClientAgentData.getActiveMissionId()).orElse(null);
            if (mission != null) {
                int progress = ClientAgentData.getObjectiveProgress();
                int req = Math.max(1, mission.objective().requiredAmount());
                boolean done = ClientAgentData.isMissionComplete();
                String line1 = mission.title();
                String line2 = done ? "READY! Call Jerry to turn in" : (progress + " / " + req + " " + mission.objective().description());
                int boxW = Math.min(200, Math.max(font.width(line1), font.width(line2)) + 14);
                int boxH = 28;
                int boxX = screenWidth - boxW - 10;
                int barW = boxW - 12;
                int filled = Math.round(barW * Mth.clamp(progress / (float) req, 0.0F, 1.0F));
                final int trackerTopY = topY;

                graphics.drawManaged(() -> {
                    graphics.fill(boxX - 1, trackerTopY - 1, boxX + boxW + 1, trackerTopY + boxH + 1, done ? 0xCC9DFF9D : 0xAA6B4CFF);
                    graphics.fill(boxX, trackerTopY, boxX + boxW, trackerTopY + boxH, 0xBB0D123A);
                    // Mini progress bar
                    graphics.fill(boxX + 6, trackerTopY + 24, boxX + 6 + barW, trackerTopY + 26, 0x66FFFFFF);
                    graphics.fill(boxX + 6, trackerTopY + 24, boxX + 6 + filled, trackerTopY + 26, done ? 0xFF6BFF9B : 0xFF5CE1FF);
                });
                graphics.drawString(font, font.plainSubstrByWidth(line1, boxW - 10), boxX + 6, topY + 4, 0xFFFFD56A, true);
                graphics.drawString(font, font.plainSubstrByWidth(line2, boxW - 10), boxX + 6, topY + 14, done ? 0xFF9DFF9D : 0xFFE9D7FF, true);
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientAgentData.clear();
        ClientTrackerData.clear();
        prevHandOpenProgress = 0.0F;
        handOpenProgress = 0.0F;
        ringTicker = 0;
        incomingMessageRingTick = -1;
        cachedHasCompowder = false;
        compowderCheckCooldown = 0;
    }
}
