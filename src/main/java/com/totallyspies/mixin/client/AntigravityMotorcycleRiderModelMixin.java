package com.totallyspies.mixin.client;

import com.totallyspies.entity.AntigravityMotorcycleEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Motorcycle riding pose: torso leaned forward over the tank, hands on the handlebar grips,
 * legs straddling the engine down to the footpegs. The hips land on the seat because the
 * bike seats its rider at {@link AntigravityMotorcycleEntity#RIDER_Y_OFFSET}.
 */
@Mixin(HumanoidModel.class)
public abstract class AntigravityMotorcycleRiderModelMixin<T extends LivingEntity> {

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void totallyspies$applyMotorcycleRidingPose(T entity, float limbSwing, float limbSwingAmount,
                                                         float ageInTicks, float netHeadYaw, float headPitch,
                                                         CallbackInfo ci) {
        if (!(entity.getVehicle() instanceof AntigravityMotorcycleEntity bike)) {
            return;
        }
        HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;

        // Lean forward from the hips (same geometry as the vanilla crouch, so the hips stay on the seat).
        model.body.xRot = 0.5F;
        model.body.yRot = 0.0F;
        model.body.y = 3.2F;
        model.head.y = 4.2F;
        model.hat.copyFrom(model.head);

        // Arms reach forward and down to the grips; turning pushes one grip forward and pulls the other.
        float steer = Mth.clamp(Mth.wrapDegrees(bike.getYRot() - bike.yRotO), -10.0F, 10.0F) * 0.02F;
        float idle = Mth.sin(ageInTicks * 0.08F) * 0.02F;
        model.rightArm.y = 5.2F;
        model.leftArm.y = 5.2F;
        if (model.attackTime <= 0.0F) {
            model.rightArm.xRot = -0.8F - steer + idle;
            model.rightArm.yRot = -0.05F;
            model.rightArm.zRot = 0.04F;
            model.leftArm.xRot = -0.8F + steer + idle;
            model.leftArm.yRot = 0.05F;
            model.leftArm.zRot = -0.04F;
        }

        // Legs angle slightly forward and spread wide enough to clear the engine and cylinders.
        model.rightLeg.x = -2.6F;
        model.leftLeg.x = 2.6F;
        model.rightLeg.z = 4.0F;
        model.leftLeg.z = 4.0F;
        model.rightLeg.y = 12.2F;
        model.leftLeg.y = 12.2F;
        model.rightLeg.xRot = -0.55F;
        model.rightLeg.yRot = 0.1F;
        model.rightLeg.zRot = 0.3F;
        model.leftLeg.xRot = -0.55F;
        model.leftLeg.yRot = -0.1F;
        model.leftLeg.zRot = -0.3F;
    }
}
