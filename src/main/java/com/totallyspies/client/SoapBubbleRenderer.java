package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.totallyspies.entity.SoapBubbleEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

public class SoapBubbleRenderer extends EntityRenderer<SoapBubbleEntity> {
    public SoapBubbleRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.35F;
        this.shadowStrength = 0.25F;
    }

    @Override
    public void render(
            SoapBubbleEntity entity,
            float entityYaw,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight
    ) {
        float scale = entity.getBubbleScale();
        this.shadowRadius = scale * 0.35F;

        poseStack.pushPose();
        // Center the sphere vertically on the entity's bounding box
        poseStack.translate(0.0D, scale * 0.5D, 0.0D);
        float timeSeconds = (entity.tickCount + partialTick) / 20.0F;
        SoapBubbleModelRenderer.renderBubble(
                poseStack,
                buffer,
                packedLight,
                scale,
                timeSeconds,
                entity.getPopUrgency()
        );
        poseStack.popPose();

        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(SoapBubbleEntity entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
