package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.totallyspies.entity.HologramCloneEntity;
import com.totallyspies.spy.OutfitColor;
import com.totallyspies.spy.OutfitOuterwear;
import com.totallyspies.spy.SpyOutfit;
import com.totallyspies.spy.SpySuit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Matrix4f;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Renders the HologramCloneEntity as a stationary glowing translucent holographic clone
 * of the owner player (matching their skin, arm width, and active Spy Suit) with a base
 * projector ring, sweeping scanline beam, and hit-glitch visual feedback.
 */
@OnlyIn(Dist.CLIENT)
public final class HologramCloneRenderer extends EntityRenderer<HologramCloneEntity> {
    private static final float PLAYER_SCALE = 0.9375F;

    private final PlayerModel<HologramCloneEntity> wideModel;
    private final PlayerModel<HologramCloneEntity> slimModel;

    public HologramCloneRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.wideModel = new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false);
        this.slimModel = new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(HologramCloneEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        UUID ownerUuid = entity.getOwnerUuid();
        SkinResolution skin = resolveOwnerSkin(ownerUuid);
        PlayerModel<HologramCloneEntity> model = skin.slim() ? this.slimModel : this.wideModel;

        float age = entity.getAgeTicks() + partialTick;
        float maxLife = Math.max(20.0F, entity.getMaxLifetimeTicks());
        float remaining = Math.max(0.0F, maxLife - age);

        // Materialize fade-in (first 10 ticks) and flicker fade-out (last 24 ticks)
        float spawnIn = Mth.clamp(age / 10.0F, 0.0F, 1.0F);
        float fadeOut = remaining < 24.0F
                ? Mth.clamp(remaining / 24.0F, 0.0F, 1.0F) * (0.65F + 0.35F * Mth.sin(age * 2.1F))
                : 1.0F;
        float pulse = 0.90F + 0.10F * Mth.sin(age * 0.28F);
        float alpha = Mth.clamp(0.54F * spawnIn * fadeOut * pulse, 0.05F, 0.72F);

        boolean glitching = entity.hurtTime > 0;
        float glitchShiftX = glitching ? Mth.sin(age * 42.0F) * 0.08F : 0.0F;
        float r = glitching ? 0.85F : 0.44F;
        float g = glitching ? 0.98F : 0.92F;
        float b = 1.0F;

        // 1. Render glowing holographic base emitter ring and sweeping vertical scan ring
        poseStack.pushPose();
        renderHologramRing(poseStack, buffer, 0.04F, 0.46F, 0.025F, 0.44F, 0.92F, 1.0F, 0.52F * spawnIn * fadeOut);
        float scanPhase = (age * 0.032F) % 1.0F;
        float scanY = Mth.lerp(scanPhase, 0.08F, 1.76F);
        float scanFade = Mth.sin(scanPhase * Mth.PI);
        renderHologramRing(poseStack, buffer, scanY, 0.50F, 0.032F, 0.55F, 0.96F, 1.0F, 0.48F * scanFade * spawnIn * fadeOut);
        poseStack.popPose();

        // 2. Render translucent player clone model
        poseStack.pushPose();
        poseStack.translate(glitchShiftX, 0.0D, 0.0D);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - entity.getYRot()));
        poseStack.scale(-PLAYER_SCALE, -PLAYER_SCALE * Mth.lerp(spawnIn, 0.15F, 1.0F), PLAYER_SCALE);
        poseStack.translate(0.0D, -1.501D, 0.0D);

        model.young = false;
        model.crouching = false;
        model.setAllVisible(true);
        model.setupAnim(entity, 0.0F, 0.0F, age, 0.0F, 0.0F);
        // Gentle idle breathing sway while remaining completely stationary
        float breath = Mth.sin(age * 0.09F) * 0.045F;
        model.rightArm.zRot = 0.04F + breath;
        model.leftArm.zRot = -0.04F - breath;
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftSleeve.copyFrom(model.leftArm);

        VertexConsumer skinConsumer = buffer.getBuffer(RenderType.entityTranslucentCull(skin.texture()));
        model.renderToBuffer(poseStack, skinConsumer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                r, g, b, alpha);

        // 3. Mirror owner's equipped Spy Suit / Outerwear onto the hologram clone if active
        if (ownerUuid != null) {
            renderHologramSpyOutfit(ownerUuid, skin.slim(), model, poseStack, buffer, r, g, b, alpha * 0.9F);
        }

        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    private static void renderHologramSpyOutfit(UUID ownerUuid, boolean useSlim,
                                                PlayerModel<HologramCloneEntity> cloneModel,
                                                PoseStack poseStack, MultiBufferSource buffer,
                                                float r, float g, float b, float alpha) {
        SpyOutfit outfit = ClientSpySuitData.getOutfit(ownerUuid);
        if (outfit == null || !outfit.hasAnyVisualLayer()) {
            return;
        }
        OutfitColor accent = outfit.accentColor();

        SpySuit baseSuit = outfit.baseSuit();
        if (baseSuit.hasTexture()) {
            float sr = r, sg = g, sb = b;
            if (baseSuit.isTintable() && accent != OutfitColor.DEFAULT) {
                sr = Mth.lerp(0.45F, r, accent.red());
                sg = Mth.lerp(0.45F, g, accent.green());
                sb = Mth.lerp(0.45F, b, accent.blue());
            }
            renderOutfitModelCopy(SpyOutfitModel.getForSuit(baseSuit, useSlim), cloneModel, baseSuit.getTexture(),
                    poseStack, buffer, sr, sg, sb, alpha);
        }

        OutfitOuterwear outerwear = outfit.outerwear();
        if (outerwear.hasTexture()) {
            float or = r, og = g, ob = b;
            if (outerwear.isTintable() && accent != OutfitColor.DEFAULT) {
                or = Mth.lerp(0.45F, r, accent.red());
                og = Mth.lerp(0.45F, g, accent.green());
                ob = Mth.lerp(0.45F, b, accent.blue());
            }
            renderOutfitModelCopy(SpyOutfitModel.getForOuterwear(outerwear, useSlim), cloneModel, outerwear.getTexture(),
                    poseStack, buffer, or, og, ob, alpha);
        }
    }

    private static void renderOutfitModelCopy(SpyOutfitModel outfitModel,
                                              PlayerModel<HologramCloneEntity> source,
                                              ResourceLocation texture,
                                              PoseStack poseStack, MultiBufferSource buffer,
                                              float r, float g, float b, float alpha) {
        outfitModel.head.visible = false;
        outfitModel.hat.visible = false;
        outfitModel.body.visible = true;
        outfitModel.rightArm.visible = true;
        outfitModel.leftArm.visible = true;
        outfitModel.rightLeg.visible = true;
        outfitModel.leftLeg.visible = true;

        outfitModel.body.copyFrom(source.body);
        outfitModel.rightArm.copyFrom(source.rightArm);
        outfitModel.leftArm.copyFrom(source.leftArm);
        outfitModel.rightLeg.copyFrom(source.rightLeg);
        outfitModel.leftLeg.copyFrom(source.leftLeg);

        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucentCull(texture));
        outfitModel.renderToBuffer(poseStack, consumer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                r, g, b, alpha);
    }

    private static final int RING_SEGMENTS = 16;
    private static final float[] RING_COS = new float[RING_SEGMENTS + 1];
    private static final float[] RING_SIN = new float[RING_SEGMENTS + 1];

    static {
        for (int i = 0; i <= RING_SEGMENTS; i++) {
            float angle = (i / (float) RING_SEGMENTS) * Mth.TWO_PI;
            RING_COS[i] = Mth.cos(angle);
            RING_SIN[i] = Mth.sin(angle);
        }
    }

    private static void renderHologramRing(PoseStack poseStack, MultiBufferSource buffer,
                                           float y, float radius, float halfHeight,
                                           float r, float g, float b, float alpha) {
        if (alpha <= 0.02F) {
            return;
        }
        // RenderType.lightning() already disables backface culling, so a single quad pass is double-sided.
        VertexConsumer consumer = buffer.getBuffer(RenderType.lightning());
        Matrix4f matrix = poseStack.last().pose();
        float y0 = y - halfHeight;
        float y1 = y + halfHeight;

        for (int i = 0; i < RING_SEGMENTS; i++) {
            float x0 = RING_COS[i] * radius;
            float z0 = RING_SIN[i] * radius;
            float x1 = RING_COS[i + 1] * radius;
            float z1 = RING_SIN[i + 1] * radius;

            consumer.vertex(matrix, x0, y0, z0).color(r, g, b, alpha).endVertex();
            consumer.vertex(matrix, x1, y0, z1).color(r, g, b, alpha).endVertex();
            consumer.vertex(matrix, x1, y1, z1).color(r, g, b, alpha).endVertex();
            consumer.vertex(matrix, x0, y1, z0).color(r, g, b, alpha).endVertex();
        }
    }

    @Override
    public ResourceLocation getTextureLocation(HologramCloneEntity entity) {
        return resolveOwnerSkin(entity.getOwnerUuid()).texture();
    }

    private static SkinResolution resolveOwnerSkin(@Nullable UUID ownerUuid) {
        if (ownerUuid != null) {
            ClientPacketListener connection = Minecraft.getInstance().getConnection();
            if (connection != null) {
                PlayerInfo info = connection.getPlayerInfo(ownerUuid);
                if (info != null) {
                    return new SkinResolution(info.getSkinLocation(), "slim".equals(info.getModelName()));
                }
            }
            return new SkinResolution(
                    DefaultPlayerSkin.getDefaultSkin(ownerUuid),
                    "slim".equals(DefaultPlayerSkin.getSkinModelName(ownerUuid))
            );
        }
        return new SkinResolution(DefaultPlayerSkin.getDefaultSkin(), false);
    }

    private record SkinResolution(ResourceLocation texture, boolean slim) {
    }
}
