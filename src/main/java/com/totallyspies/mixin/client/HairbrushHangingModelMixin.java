package com.totallyspies.mixin.client;

import com.totallyspies.entity.HairbrushGrappleEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Poses the player as hanging from the Pink Hairbrush grappling rope:
 * holding arm raised straight up gripping the rope, free arm out for balance,
 * and legs dangling with a natural pendulum sway matching swing velocity.
 */
@Mixin(HumanoidModel.class)
public abstract class HairbrushHangingModelMixin<T extends LivingEntity> {

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void totallyspies$applyHairbrushHangingPose(T entity, float limbSwing, float limbSwingAmount,
                                                        float ageInTicks, float netHeadYaw, float headPitch,
                                                        CallbackInfo ci) {
        if (!(entity instanceof Player player)) {
            return;
        }
        HairbrushGrappleEntity hook = HairbrushGrappleEntity.getActiveHook(player);
        if (hook == null || !hook.isHangingInAir(player)) {
            return;
        }

        HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;
        boolean rightArmHolding = (player.getMainArm() == HumanoidArm.RIGHT) == hook.isMainHand();

        // Compute gentle leg/arm sway from the player's horizontal swinging velocity
        Vec3 vel = player.getDeltaMovement();
        float bodyYawRad = player.yBodyRot * Mth.DEG_TO_RAD;
        double forwardSpeed = -Mth.sin(bodyYawRad) * vel.x + Mth.cos(bodyYawRad) * vel.z;
        double strafeSpeed = Mth.cos(bodyYawRad) * vel.x + Mth.sin(bodyYawRad) * vel.z;

        float legForwardTilt = (float) Mth.clamp(-forwardSpeed * 0.95D, -0.55D, 0.55D);
        float legSideTilt = (float) Mth.clamp(strafeSpeed * 0.85D, -0.42D, 0.42D);
        float idleSway = Mth.sin(ageInTicks * 0.14F) * 0.05F;

        if (rightArmHolding) {
            // Right arm raised straight up gripping the pink rope
            model.rightArm.xRot = -2.95F;
            model.rightArm.yRot = -0.08F;
            model.rightArm.zRot = 0.08F;
            // Left arm slightly out for spy balance
            model.leftArm.xRot = -0.35F + legForwardTilt * 0.4F;
            model.leftArm.zRot = -0.45F - idleSway;
        } else {
            // Left arm raised straight up gripping the pink rope
            model.leftArm.xRot = -2.95F;
            model.leftArm.yRot = 0.08F;
            model.leftArm.zRot = -0.08F;
            // Right arm slightly out for spy balance
            model.rightArm.xRot = -0.35F + legForwardTilt * 0.4F;
            model.rightArm.zRot = 0.45F + idleSway;
        }

        // Dangling legs swaying smoothly with swing momentum
        model.rightLeg.xRot = 0.14F + legForwardTilt + idleSway;
        model.rightLeg.zRot = 0.06F + legSideTilt;
        model.leftLeg.xRot = 0.22F + legForwardTilt - idleSway;
        model.leftLeg.zRot = -0.06F + legSideTilt;
    }
}
