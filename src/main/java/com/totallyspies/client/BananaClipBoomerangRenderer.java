package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.totallyspies.entity.BananaClipBoomerangEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Renders the thrown Banana Clip Boomerang flat and spinning rapidly through the air.
 */
@OnlyIn(Dist.CLIENT)
public final class BananaClipBoomerangRenderer extends EntityRenderer<BananaClipBoomerangEntity> {
    private static final float SPIN_DEGREES_PER_TICK = 42.0F;
    private final ItemRenderer itemRenderer;

    public BananaClipBoomerangRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(BananaClipBoomerangEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();

        // Slight lift to align with hitbox center
        poseStack.translate(0.0D, 0.15D, 0.0D);

        // Lay the banana clip boomerang flat (horizontal) with a slight aerodynamic tilt
        poseStack.mulPose(Axis.XP.rotationDegrees(82.0F));

        // Spin rapidly around the boomerang's face normal (Z axis in the model's X-Y plane)
        float spinAngle = (entity.tickCount + partialTick) * SPIN_DEGREES_PER_TICK;
        poseStack.mulPose(Axis.ZP.rotationDegrees(spinAngle));

        poseStack.scale(1.1F, 1.1F, 1.1F);

        itemRenderer.renderStatic(
                entity.getItem(),
                ItemDisplayContext.FIXED,
                packedLight,
                OverlayTexture.NO_OVERLAY,
                poseStack,
                buffer,
                entity.level(),
                entity.getId()
        );

        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(BananaClipBoomerangEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
