package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.totallyspies.gui.CompowderScreen;
import com.totallyspies.gui.DressingPodScreen;
import com.totallyspies.spy.CustomOutfitSlot;
import com.totallyspies.spy.OutfitColor;
import com.totallyspies.spy.OutfitHeadwear;
import com.totallyspies.spy.OutfitOuterwear;
import com.totallyspies.spy.SpyOutfit;
import com.totallyspies.spy.SpySuit;
import net.minecraft.resources.ResourceLocation;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

public class SpySuitRenderLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public SpySuitRenderLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (player.isInvisible()) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        boolean allowPreview = mc.screen instanceof CompowderScreen
                || (mc.screen instanceof DressingPodScreen && player == mc.player);
        boolean useSlim = "slim".equals(player.getModelName());
        int overlay = LivingEntityRenderer.getOverlayCoords(player, 0.0F);
        PlayerModel<AbstractClientPlayer> parentModel = getParentModel();

        ClientSpySuitData.OutfitTransition transition = ClientSpySuitData.getActiveTransition(player.getUUID(), allowPreview);
        if (transition != null) {
            float progress = transition.progress();
            SpyOutfit headOutfit = progress >= 0.22F ? transition.to() : transition.from();
            SpyOutfit torsoOutfit = progress >= 0.56F ? transition.to() : transition.from();
            SpyOutfit legsOutfit = progress >= 0.84F ? transition.to() : transition.from();

            renderOutfitZones(parentModel, poseStack, buffer, packedLight, overlay, player.getUUID(), allowPreview, useSlim, headOutfit, true, false, false);
            renderOutfitZones(parentModel, poseStack, buffer, packedLight, overlay, player.getUUID(), allowPreview, useSlim, torsoOutfit, false, true, false);
            renderOutfitZones(parentModel, poseStack, buffer, packedLight, overlay, player.getUUID(), allowPreview, useSlim, legsOutfit, false, false, true);

            renderHologramScanRing(poseStack, buffer, progress, transition.to().resolveHologramRgb());
            return;
        }

        SpyOutfit outfit = ClientSpySuitData.getRenderOutfit(player.getUUID(), allowPreview);
        if (!outfit.hasAnyVisualLayer()) {
            return;
        }

        renderOutfitZones(parentModel, poseStack, buffer, packedLight, overlay, player.getUUID(), allowPreview, useSlim, outfit, true, true, true);
    }

    private void renderOutfitZones(
            PlayerModel<AbstractClientPlayer> parentModel,
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight,
            int overlay,
            UUID playerId,
            boolean allowPreview,
            boolean useSlim,
            SpyOutfit outfit,
            boolean renderHead,
            boolean renderTorsoAndArms,
            boolean renderLegs
    ) {
        if (outfit == null || !outfit.hasAnyVisualLayer()) {
            return;
        }

        OutfitColor accent = outfit.accentColor();

        // Layer 1: Base Spy Suit / Outfit (includes 2nd layer jacket/sleeves/pants & optional head/hat overlay)
        SpySuit baseSuit = outfit.baseSuit();
        if (baseSuit.hasTexture() && (renderTorsoAndArms || renderLegs)) {
            float r = 1.0F;
            float g = 1.0F;
            float b = 1.0F;
            if (baseSuit.isTintable() && accent != OutfitColor.DEFAULT) {
                r = accent.red();
                g = accent.green();
                b = accent.blue();
            }
            SpyOutfitModel.getForSuit(baseSuit, useSlim).renderBodyZones(
                    parentModel, poseStack, buffer, baseSuit.getTexture(),
                    packedLight, overlay, r, g, b, 1.0F,
                    renderTorsoAndArms, renderLegs
            );
        }
        if (baseSuit.hasTexture() && baseSuit.hasHeadOverlay() && renderHead) {
            SpyOutfitModel.getHeadWithHatModel().renderHeadZone(
                    parentModel, poseStack, buffer, baseSuit.getTexture(),
                    packedLight, overlay, 1.0F, 1.0F, 1.0F, 1.0F,
                    false
            );
        }

        // Layer 2: 3D Inflated Outerwear (belts, coats, jackets, parkas, hooded cloaks)
        OutfitOuterwear outerwear = outfit.outerwear();
        if (outerwear.hasTexture() && (renderTorsoAndArms || renderLegs)) {
            float r = 1.0F;
            float g = 1.0F;
            float b = 1.0F;
            if (outerwear.isTintable() && accent != OutfitColor.DEFAULT) {
                r = accent.red();
                g = accent.green();
                b = accent.blue();
            }
            SpyOutfitModel.getForOuterwear(outerwear, useSlim).renderBodyZones(
                    parentModel, poseStack, buffer, outerwear.getTexture(),
                    packedLight, overlay, r, g, b, 1.0F,
                    renderTorsoAndArms, renderLegs
            );
        }
        if (outerwear.hasTexture() && outerwear.hasHeadOverlay() && renderHead) {
            SpyOutfitModel.getHeadWithHatModel().renderHeadZone(
                    parentModel, poseStack, buffer, outerwear.getTexture(),
                    packedLight, overlay, 1.0F, 1.0F, 1.0F, 1.0F,
                    false
            );
        }

        // Layer 3: Headwear & Accessories (shades, headset, beret, holo visor)
        OutfitHeadwear headwear = outfit.headwear();
        if (headwear.hasTexture() && renderHead) {
            float r = 1.0F;
            float g = 1.0F;
            float b = 1.0F;
            if (headwear.isTintable() && accent != OutfitColor.DEFAULT) {
                r = accent.red();
                g = accent.green();
                b = accent.blue();
            }
            SpyOutfitModel.getHeadModel().renderHeadZone(
                    parentModel, poseStack, buffer, headwear.getTexture(),
                    packedLight, overlay, r, g, b, 1.0F,
                    headwear.isEmissive()
            );
        }

        // Layer 4: Custom Imported 64x64 PNG Layer (Base, 3D Outerwear, or Headwear)
        if (outfit.hasCustomLayer()) {
            ResourceLocation customTex = ClientCustomOutfitManager.resolveTexture(playerId, outfit.customTextureId(), allowPreview);
            if (customTex != null) {
                CustomOutfitSlot slot = outfit.customSlot();
                if (slot == CustomOutfitSlot.BASE && (renderTorsoAndArms || renderLegs)) {
                    SpyOutfitModel.getBase(useSlim).renderBodyZones(
                            parentModel, poseStack, buffer, customTex,
                            packedLight, overlay, 1.0F, 1.0F, 1.0F, 1.0F,
                            renderTorsoAndArms, renderLegs
                    );
                } else if (slot == CustomOutfitSlot.OUTER && (renderTorsoAndArms || renderLegs)) {
                    SpyOutfitModel.getOuter(useSlim).renderBodyZones(
                            parentModel, poseStack, buffer, customTex,
                            packedLight, overlay, 1.0F, 1.0F, 1.0F, 1.0F,
                            renderTorsoAndArms, renderLegs
                    );
                } else if (slot == CustomOutfitSlot.HEAD && renderHead) {
                    SpyOutfitModel.getHeadModel().renderHeadZone(
                            parentModel, poseStack, buffer, customTex,
                            packedLight, overlay, 1.0F, 1.0F, 1.0F, 1.0F,
                            false
                    );
                }
            }
        }
    }

    /**
     * Renders a glowing Totally Spies holographic laser ring sweeping vertically down the player model.
     */
    private void renderHologramScanRing(PoseStack poseStack, MultiBufferSource buffer, float progress, int rgb) {
        float yCenter = Mth.lerp(progress, -0.58F, 1.56F);
        float fade = Mth.sin(progress * Mth.PI);
        float coreAlpha = Mth.clamp(fade * 0.92F, 0.0F, 0.92F);
        float trailAlpha = Mth.clamp(fade * 0.36F, 0.0F, 0.36F);
        if (coreAlpha <= 0.02F) {
            return;
        }

        float r = ((rgb >> 16) & 0xFF) / 255.0F;
        float g = ((rgb >> 8) & 0xFF) / 255.0F;
        float b = (rgb & 0xFF) / 255.0F;

        VertexConsumer consumer = buffer.getBuffer(RenderType.lightning());
        Matrix4f matrix = poseStack.last().pose();

        int segments = 20;
        float radius = 0.56F;
        float coreHalfH = 0.045F;
        float trailHeight = 0.24F;

        for (int i = 0; i < segments; i++) {
            float a0 = (float) (Math.PI * 2.0D * i / segments);
            float a1 = (float) (Math.PI * 2.0D * (i + 1) / segments);
            float x0 = Mth.cos(a0) * radius;
            float z0 = Mth.sin(a0) * radius;
            float x1 = Mth.cos(a1) * radius;
            float z1 = Mth.sin(a1) * radius;

            // Bright horizontal laser band (double-sided)
            addQuadDoubleSided(consumer, matrix,
                    x0, yCenter - coreHalfH, z0,
                    x1, yCenter - coreHalfH, z1,
                    x1, yCenter + coreHalfH, z1,
                    x0, yCenter + coreHalfH, z0,
                    Math.min(1.0F, r + 0.25F), Math.min(1.0F, g + 0.25F), Math.min(1.0F, b + 0.25F), coreAlpha);

            // Soft holographic energy trail above the sweeping laser
            addQuadDoubleSided(consumer, matrix,
                    x0, yCenter - coreHalfH - trailHeight, z0,
                    x1, yCenter - coreHalfH - trailHeight, z1,
                    x1, yCenter - coreHalfH, z1,
                    x0, yCenter - coreHalfH, z0,
                    r, g, b, trailAlpha);
        }
    }

    private static void addQuadDoubleSided(
            VertexConsumer consumer, Matrix4f matrix,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float x3, float y3, float z3,
            float r, float g, float b, float a
    ) {
        consumer.vertex(matrix, x0, y0, z0).color(r, g, b, a).endVertex();
        consumer.vertex(matrix, x1, y1, z1).color(r, g, b, a).endVertex();
        consumer.vertex(matrix, x2, y2, z2).color(r, g, b, a).endVertex();
        consumer.vertex(matrix, x3, y3, z3).color(r, g, b, a).endVertex();

        consumer.vertex(matrix, x3, y3, z3).color(r, g, b, a).endVertex();
        consumer.vertex(matrix, x2, y2, z2).color(r, g, b, a).endVertex();
        consumer.vertex(matrix, x1, y1, z1).color(r, g, b, a).endVertex();
        consumer.vertex(matrix, x0, y0, z0).color(r, g, b, a).endVertex();
    }
}
