package com.totallyspies.client;

import com.mojang.math.Axis;
import com.totallyspies.TotallySpies;
import com.totallyspies.block.glam.GlamGadgetBlockEntity;
import com.totallyspies.gui.DressingPodScreen;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Locks the front-facing 3rd-person camera cleanly in front of the Mini WOOHP Dressing Pod
 * while visually spinning ONLY the player model on the turntable via RenderPlayerEvent,
 * so the camera never swings or clips into the pod walls.
 */
@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class DressingPodCameraHandler {
    private static CameraType savedCameraType;
    private static int showcaseTicksRemaining;
    private static int transformSpinTicksRemaining;
    private static float baseFacingYaw;
    private static float manualYawOffset;
    private static boolean pushedSpinPose;

    private DressingPodCameraHandler() {
    }

    public static void beginPodSession(Direction podFacing) {
        Minecraft mc = Minecraft.getInstance();
        if (savedCameraType == null) {
            savedCameraType = mc.options.getCameraType();
        }
        baseFacingYaw = podFacing.toYRot();
        manualYawOffset = 0.0F;
        showcaseTicksRemaining = 0;
        transformSpinTicksRemaining = 0;
        mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        lockCameraOrientation();
    }

    public static void addYawOffset(float deltaDegrees) {
        manualYawOffset = (manualYawOffset + deltaDegrees) % 360.0F;
    }

    public static void resetYawOffset() {
        manualYawOffset = 0.0F;
    }

    /** Keeps the camera locked in front of the pod while the player spins 360° on the turntable. */
    public static void keepCameraForTransform(int ticks) {
        Minecraft mc = Minecraft.getInstance();
        if (savedCameraType == null) {
            savedCameraType = mc.options.getCameraType();
        }
        mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        showcaseTicksRemaining = Math.max(showcaseTicksRemaining, ticks);
        transformSpinTicksRemaining = GlamGadgetBlockEntity.TRANSFORM_DURATION;
        manualYawOffset = 0.0F;
        lockCameraOrientation();
    }

    public static void endPodSessionIfNotTransforming() {
        if (showcaseTicksRemaining <= 0) {
            restoreCamera();
        }
    }

    private static void restoreCamera() {
        Minecraft mc = Minecraft.getInstance();
        if (savedCameraType != null) {
            mc.options.setCameraType(savedCameraType);
            savedCameraType = null;
        }
        showcaseTicksRemaining = 0;
        transformSpinTicksRemaining = 0;
        manualYawOffset = 0.0F;
    }

    private static void lockCameraOrientation() {
        Player player = Minecraft.getInstance().player;
        if (player == null) return;
        player.setYRot(baseFacingYaw);
        player.yRotO = baseFacingYaw;
        player.setYBodyRot(baseFacingYaw);
        player.yBodyRotO = baseFacingYaw;
        player.setYHeadRot(baseFacingYaw);
        player.yHeadRotO = baseFacingYaw;
        player.setXRot(8.0F);
        player.xRotO = 8.0F;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            savedCameraType = null;
            showcaseTicksRemaining = 0;
            transformSpinTicksRemaining = 0;
            return;
        }

        if (mc.screen instanceof DressingPodScreen) {
            if (mc.options.getCameraType() != CameraType.THIRD_PERSON_FRONT) {
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            }
            lockCameraOrientation();
            return;
        }

        if (transformSpinTicksRemaining > 0) {
            transformSpinTicksRemaining--;
        }

        if (showcaseTicksRemaining > 0) {
            if (mc.options.getCameraType() != CameraType.THIRD_PERSON_FRONT) {
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            }
            lockCameraOrientation();
            showcaseTicksRemaining--;
            if (showcaseTicksRemaining == 0) {
                restoreCamera();
            }
        } else if (savedCameraType != null) {
            restoreCamera();
        }
    }

    @SubscribeEvent
    public static void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        pushedSpinPose = false;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || event.getEntity() != mc.player) {
            return;
        }

        float spinDegrees = 0.0F;
        if (mc.screen instanceof DressingPodScreen) {
            spinDegrees = manualYawOffset;
        } else if (transformSpinTicksRemaining > 0) {
            float remaining = Math.max(0.0F, transformSpinTicksRemaining - event.getPartialTick());
            float progress = Mth.clamp(1.0F - (remaining / (float) GlamGadgetBlockEntity.TRANSFORM_DURATION), 0.0F, 1.0F);
            // Smooth ease-in-out 360-degree turntable spin
            float eased = progress * progress * (3.0F - 2.0F * progress);
            spinDegrees = eased * 360.0F;
        }

        if (Math.abs(spinDegrees) > 0.01F) {
            event.getPoseStack().pushPose();
            event.getPoseStack().mulPose(Axis.YP.rotationDegrees(spinDegrees));
            pushedSpinPose = true;
        }
    }

    @SubscribeEvent
    public static void onRenderPlayerPost(RenderPlayerEvent.Post event) {
        if (pushedSpinPose) {
            event.getPoseStack().popPose();
            pushedSpinPose = false;
        }
    }
}
