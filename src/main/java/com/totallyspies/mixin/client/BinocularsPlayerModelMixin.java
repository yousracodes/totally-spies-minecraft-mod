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
 * Raises both arms to grip the sides of the Totally Spies Binoculars at eye level
 * while scoping in third-person.
 */
@Mixin(HumanoidModel.class)
public abstract class BinocularsPlayerModelMixin<T extends LivingEntity> {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void totallyspies$poseBothArmsForBinoculars(
            T entity, float limbSwing, float limbSwingAmount,
            float ageInTicks, float netHeadYaw, float headPitch,
            CallbackInfo ci) {
        if (!BinocularsItem.isScopingWithBinoculars(entity)) {
            return;
        }
        HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;
        float crouchOffset = entity.isCrouching() ? 0.2617994F : 0.0F;
        float armPitch = Mth.clamp(model.head.xRot - 1.88F - crouchOffset, -2.4F, 3.3F);

        model.rightArm.xRot = armPitch;
        model.rightArm.yRot = model.head.yRot - 0.28F;
        model.rightArm.zRot = 0.08F;

        model.leftArm.xRot = armPitch;
        model.leftArm.yRot = model.head.yRot + 0.28F;
        model.leftArm.zRot = -0.08F;
    }
}
