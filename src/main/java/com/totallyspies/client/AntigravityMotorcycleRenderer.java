package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.totallyspies.TotallySpies;
import com.totallyspies.entity.AntigravityMotorcycleEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Draws the bike, then its glow map at full brightness. */
public final class AntigravityMotorcycleRenderer extends EntityRenderer<AntigravityMotorcycleEntity> {
    public static final ResourceLocation TEXTURE =
            new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/antigravity_motorcycle.png");
    public static final ResourceLocation GLOW =
            new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/antigravity_motorcycle_glow.png");

    private final AntigravityMotorcycleModel<AntigravityMotorcycleEntity> model;

    public AntigravityMotorcycleRenderer(EntityRendererProvider.Context context) {
        super(context);
        model = new AntigravityMotorcycleModel<>(context.bakeLayer(AntigravityMotorcycleModel.LAYER_LOCATION));
        shadowRadius = 0.6F;
    }

    @Override
    public void render(AntigravityMotorcycleEntity bike, float entityYaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int light) {
        float yaw = Mth.rotLerp(partialTick, bike.yRotO, bike.getYRot());
        float steer = Mth.wrapDegrees(bike.getYRot() - bike.yRotO) * 3.0F;
        float speed = bike.getSpeed() * 2.0F;
        float distance = bike.getTravelled(partialTick) * 2.0F;

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
        pose.scale(-1.0F, -1.0F, 1.0F);
        pose.translate(0.0F, -1.5F, 0.0F);
        model.setupAnim(bike, distance, speed, bike.tickCount + partialTick, steer, 0.0F);
        model.renderToBuffer(pose, buffer.getBuffer(model.renderType(TEXTURE)),
                light, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        model.renderToBuffer(pose, buffer.getBuffer(RenderType.eyes(GLOW)),
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        pose.popPose();
        super.render(bike, entityYaw, partialTick, pose, buffer, light);
    }

    @Override
    public ResourceLocation getTextureLocation(AntigravityMotorcycleEntity bike) {
        return TEXTURE;
    }
}
