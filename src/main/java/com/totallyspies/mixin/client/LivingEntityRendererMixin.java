package com.totallyspies.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.totallyspies.client.EjectabeaSlipRenderer;
import com.totallyspies.client.GoldenPetrificationRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
abstract class LivingEntityRendererMixin {
    @Inject(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", at = @At("HEAD"))
    private void totallyspies$freezePose(LivingEntity entity, float yaw, float partialTick,
                                          PoseStack poseStack, MultiBufferSource buffers,
                                          int packedLight, CallbackInfo callback) {
        GoldenPetrificationRenderer.beginRender(entity);
    }

    @ModifyVariable(
            method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0
    )
    private MultiBufferSource totallyspies$useGoldenMaterial(MultiBufferSource original,
                                                              LivingEntity entity) {
        return GoldenPetrificationRenderer.wrap(entity, original);
    }

    @Inject(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", at = @At("RETURN"))
    private void totallyspies$restorePose(LivingEntity entity, float yaw, float partialTick,
                                           PoseStack poseStack, MultiBufferSource buffers,
                                           int packedLight, CallbackInfo callback) {
        GoldenPetrificationRenderer.endRender(entity);
    }

    @Inject(method = "setupRotations(Lnet/minecraft/world/entity/LivingEntity;Lcom/mojang/blaze3d/vertex/PoseStack;FFF)V", at = @At("TAIL"))
    private void totallyspies$applySlipRotations(LivingEntity entity, PoseStack poseStack,
                                                 float ageInTicks, float rotationYaw,
                                                 float partialTick, CallbackInfo callback) {
        EjectabeaSlipRenderer.applySlipRotations(entity, poseStack, partialTick);
    }
}
