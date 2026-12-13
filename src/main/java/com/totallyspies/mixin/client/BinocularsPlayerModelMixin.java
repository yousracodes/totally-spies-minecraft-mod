package com.totallyspies.mixin.client;

import com.totallyspies.item.BinocularsItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Poses both hands raised to hold the Totally Spies Binoculars up to the player's eyes while scoping.
 */
@Mixin(HumanoidModel.class)
public abstract class BinocularsPlayerModelMixin<T extends LivingEntity> {

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void totallyspies$applyBinocularsScopingPose(
            T entity,
            float limbSwing,
            float limbSwingAmount,
            float ageInTicks,
            float netHeadYaw,
            float headPitch,
            CallbackInfo ci
    ) {
        if (!BinocularsItem.isScopingWithBinoculars(entity)) {
            return;
        }

        HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;
        float crouchOffset = entity.isCrouching() ? 0.2617994F : 0.0F;
        float armPitch = Mth.clamp(model.head.xRot - 1.9198622F - crouchOffset, -2.4F, 3.3F);

        model.rightArm.xRot = armPitch;
        model.rightArm.yRot = model.head.yRot - 0.30F;
        model.leftArm.xRot = armPitch;
        model.leftArm.yRot = model.head.yRot + 0.30F;
    }
}
