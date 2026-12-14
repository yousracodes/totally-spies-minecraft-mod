package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.totallyspies.effect.SlipState;
import com.totallyspies.gadget.EjectabeaSlipEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Animates entities that slipped on Ejectabea Bracelet marbles: smoothly tips them backward
 * flat onto the floor, holds them sprawled with a faint dazed wobble, then stands them back up.
 */
@OnlyIn(Dist.CLIENT)
public final class EjectabeaSlipRenderer {
    private static final float FALL_ANGLE_DEGREES = 85.0F;
    private static final float STAND_UP_TICKS = 8.0F;

    private EjectabeaSlipRenderer() {
    }

    public static void applySlipRotations(LivingEntity entity, PoseStack poseStack, float partialTick) {
        if (entity.deathTime > 0) {
            return;
        }
        int remaining = ((SlipState) entity).totallyspies$getSlipTicks();
        if (remaining <= 0) {
            return;
        }

        float smoothRemaining = Math.max(0.0F, remaining - partialTick);
        float fallProgress;
        if (smoothRemaining < STAND_UP_TICKS) {
            // Smooth stand-up easing in the final 8 ticks
            float t = smoothRemaining / STAND_UP_TICKS;
            fallProgress = t * t * (3.0F - 2.0F * t);
        } else {
            // Quick fall-down transition on initial slip
            int maxDuration = Math.max(remaining, EjectabeaSlipEvents.BOSS_SLIP_DURATION_TICKS);
            float elapsed = Math.max(0.0F, maxDuration - smoothRemaining);
            fallProgress = Mth.clamp(elapsed / 4.0F, 0.25F, 1.0F);
        }

        // Subtle comical dazed rock while flat on the floor
        float wobble = Mth.sin((entity.tickCount + partialTick) * 0.7F) * 3.0F * fallProgress;

        // Slight lift so the lying body rests cleanly on top of the floor block instead of clipping into it
        poseStack.translate(0.0F, 0.22F * fallProgress, 0.0F);
        poseStack.mulPose(Axis.XP.rotationDegrees(-FALL_ANGLE_DEGREES * fallProgress));
        poseStack.mulPose(Axis.ZP.rotationDegrees(wobble));
    }
}
