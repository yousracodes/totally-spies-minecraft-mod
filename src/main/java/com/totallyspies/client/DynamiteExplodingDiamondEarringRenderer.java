package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.totallyspies.entity.DynamiteExplodingDiamondEarringEntity;
import net.minecraft.client.renderer.LightTexture;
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
 * Renders the thrown Dynamite Exploding Diamond Earring spinning and glowing through the air.
 */
@OnlyIn(Dist.CLIENT)
public final class DynamiteExplodingDiamondEarringRenderer
        extends EntityRenderer<DynamiteExplodingDiamondEarringEntity> {
    private static final float SPIN_DEGREES_PER_TICK = 36.0F;
    private final ItemRenderer itemRenderer;

    public DynamiteExplodingDiamondEarringRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(DynamiteExplodingDiamondEarringEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        poseStack.translate(0.0D, 0.16D, 0.0D);

        float spin = (entity.tickCount + partialTick) * SPIN_DEGREES_PER_TICK;
        poseStack.mulPose(Axis.YP.rotationDegrees(spin));
        poseStack.mulPose(Axis.ZP.rotationDegrees(spin * 0.65F));
        poseStack.scale(0.85F, 0.85F, 0.85F);

        itemRenderer.renderStatic(
                entity.getItem(),
                ItemDisplayContext.FIXED,
                LightTexture.FULL_BRIGHT,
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
    public ResourceLocation getTextureLocation(DynamiteExplodingDiamondEarringEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
