package com.totallyspies.mixin.client;

import com.totallyspies.client.JetpackClientEvents;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adjusts limb angles into a sleek superhero jetpack flying pose
 * (arms swept back, legs extended straight behind, head looking forward).
 */
@Mixin(HumanoidModel.class)
public abstract class JetpackPlayerModelMixin<T extends LivingEntity> {

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void totallyspies$applyJetpackFlightPose(T entity, float limbSwing, float limbSwingAmount,
                                                     float ageInTicks, float netHeadYaw, float headPitch,
                                                     CallbackInfo ci) {
        if (!(entity instanceof Player player)) {
            return;
        }
        float flightFactor = JetpackClientEvents.getFlightPoseFactor(player);
        if (flightFactor <= 0.01F) {
            return;
        }

        HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;
        float flutter = Mth.sin(ageInTicks * 0.45F) * 0.06F * flightFactor;

        // Tilt head slightly up so the player looks forward along the flight path
        model.head.xRot = Mth.lerp(flightFactor, model.head.xRot, -0.55F + headPitch * 0.012F);
        model.hat.copyFrom(model.head);

        // Sweep arms slightly back & angled outward like a jetpack superhero pose
        model.rightArm.xRot = Mth.lerp(flightFactor, model.rightArm.xRot, 0.38F + flutter);
        model.rightArm.zRot = Mth.lerp(flightFactor, model.rightArm.zRot, 0.28F);
        model.leftArm.xRot = Mth.lerp(flightFactor, model.leftArm.xRot, 0.38F - flutter);
        model.leftArm.zRot = Mth.lerp(flightFactor, model.leftArm.zRot, -0.28F);

        // Straighten legs cleanly behind the body instead of walking/flailing in mid-air
        model.rightLeg.xRot = Mth.lerp(flightFactor, model.rightLeg.xRot, 0.14F + flutter * 0.8F);
        model.rightLeg.zRot = Mth.lerp(flightFactor, model.rightLeg.zRot, 0.05F);
        model.leftLeg.xRot = Mth.lerp(flightFactor, model.leftLeg.xRot, 0.14F - flutter * 0.8F);
        model.leftLeg.zRot = Mth.lerp(flightFactor, model.leftLeg.zRot, -0.05F);
    }
}
