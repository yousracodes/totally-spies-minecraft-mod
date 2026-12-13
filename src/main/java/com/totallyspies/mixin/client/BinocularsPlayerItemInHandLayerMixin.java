package com.totallyspies.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.totallyspies.item.BinocularsItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.PlayerItemInHandLayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Renders the 3D Binoculars centered across both eyes (HEAD display transform) when a player
 * is scoping in third-person, mirroring vanilla Spyglass's head-attached scoping without the
 * single-eye horizontal offset.
 */
@Mixin(PlayerItemInHandLayer.class)
public abstract class BinocularsPlayerItemInHandLayerMixin {

    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void totallyspies$renderBinocularsAtEyes(
            LivingEntity livingEntity,
            ItemStack itemStack,
            ItemDisplayContext displayContext,
            HumanoidArm arm,
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight,
            CallbackInfo ci
    ) {
        if (itemStack.getItem() instanceof BinocularsItem
                && livingEntity.getUseItem() == itemStack
                && livingEntity.swingTime == 0) {
            PlayerItemInHandLayer<?, ?> self = (PlayerItemInHandLayer<?, ?>) (Object) this;
            poseStack.pushPose();
            ModelPart head = self.getParentModel().getHead();
            float originalXRot = head.xRot;
            head.xRot = Mth.clamp(head.xRot, -((float) Math.PI / 6.0F), ((float) Math.PI / 2.0F));
            head.translateAndRotate(poseStack);
            head.xRot = originalXRot;
            CustomHeadLayer.translateToHead(poseStack, false);
            poseStack.translate(0.0F, -0.0625F, 0.0F);
            Minecraft.getInstance().getEntityRenderDispatcher().getItemInHandRenderer().renderItem(
                    livingEntity,
                    itemStack,
                    ItemDisplayContext.HEAD,
                    false,
                    poseStack,
                    buffer,
                    packedLight
            );
            poseStack.popPose();
            ci.cancel();
        }
    }
}
