package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.totallyspies.entity.InflatableAnvilEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;

public final class InflatableAnvilRenderer extends ThrownItemRenderer<InflatableAnvilEntity> {
    public InflatableAnvilRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(InflatableAnvilEntity entity, float yaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        poseStack.scale(entity.getRenderScale(partialTick), entity.getRenderHeightScale(partialTick),
                entity.getRenderScale(partialTick));
        super.render(entity, yaw, partialTick, poseStack, buffer, packedLight);
        poseStack.popPose();
    }
}
