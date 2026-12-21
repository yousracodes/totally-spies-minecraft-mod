package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.totallyspies.blockentity.WoohpCraftingTableBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;

/**
 * Renders the animated holographic fabrication field above the WOOHP Crafting Table:
 * dual counter-rotating cyan & magenta energy rings, vertical holo-cone,
 * floating rotating 3D model of the active/last-crafted gadget, and an expanding craft shockwave.
 */
public final class WoohpCraftingTableRenderer implements BlockEntityRenderer<WoohpCraftingTableBlockEntity> {
    private static final int RING_SEGMENTS = 24;
    private static final float[] RING_COS = new float[RING_SEGMENTS + 1];
    private static final float[] RING_SIN = new float[RING_SEGMENTS + 1];

    static {
        for (int i = 0; i <= RING_SEGMENTS; i++) {
            float angle = (float) (i * Math.PI * 2.0D / RING_SEGMENTS);
            RING_COS[i] = Mth.cos(angle);
            RING_SIN[i] = Mth.sin(angle);
        }
    }

    public WoohpCraftingTableRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(WoohpCraftingTableBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        Level level = blockEntity.getLevel();
        float time = level != null ? (level.getGameTime() + partialTick) : 0.0F;
        float bob = Mth.sin(time * 0.09F) * 0.045F;
        float spin = (time * 2.4F) % 360.0F;
        float pulse = 0.72F + 0.28F * Mth.sin(time * 0.18F);

        // Check if a craft pulse shockwave is active (lasts 24 ticks)
        float craftElapsed = level != null ? (time - blockEntity.getCraftPulseGameTime()) : 999.0F;
        boolean pulsing = craftElapsed >= 0.0F && craftElapsed < 24.0F;
        float pulseProgress = pulsing ? (craftElapsed / 24.0F) : 0.0F;

        VertexConsumer holo = buffer.getBuffer(RenderType.lightning());

        pose.pushPose();
        pose.translate(0.5D, 1.03D, 0.5D);

        // Lower cyan emitter ring
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(spin * 0.8F));
        drawRing(pose.last().pose(), holo, 0.30F, 0.016F, 0.12F, 0.90F, 1.0F, 0.65F * pulse);
        pose.popPose();

        // Upper tilted hot-pink accent ring
        pose.pushPose();
        pose.translate(0.0D, 0.28D + bob * 0.6D, 0.0D);
        pose.mulPose(Axis.XP.rotationDegrees(16.0F));
        pose.mulPose(Axis.YP.rotationDegrees(-spin * 1.15F));
        drawRing(pose.last().pose(), holo, 0.24F, 0.014F, 0.96F, 0.22F, 0.65F, 0.58F * pulse);
        pose.popPose();

        // Expanding holographic shockwave on craft!
        if (pulsing) {
            float waveRadius = 0.20F + pulseProgress * 0.68F;
            float waveAlpha = (1.0F - pulseProgress) * 0.85F;
            pose.pushPose();
            pose.translate(0.0D, 0.06D + pulseProgress * 0.45D, 0.0D);
            drawRing(pose.last().pose(), holo, waveRadius, 0.032F * (1.0F - pulseProgress * 0.5F),
                    0.20F, 0.98F, 1.0F, waveAlpha);
            pose.popPose();
        }

        // Render floating 3D model of the active/previewed gadget (culled beyond 18 blocks for FPS)
        ItemStack preview = blockEntity.getPreviewItem();
        Minecraft mc = Minecraft.getInstance();
        boolean nearCamera = mc.gameRenderer.getMainCamera().getPosition()
                .distanceToSqr(blockEntity.getBlockPos().getX() + 0.5D, blockEntity.getBlockPos().getY() + 1.0D, blockEntity.getBlockPos().getZ() + 0.5D) <= 324.0D;
        if (!preview.isEmpty() && nearCamera) {
            float itemScale = 0.58F + (pulsing ? Mth.sin(pulseProgress * Mth.PI) * 0.22F : 0.0F);
            float itemSpin = spin + (pulsing ? pulseProgress * 360.0F : 0.0F);

            pose.pushPose();
            pose.translate(0.0D, 0.34D + bob, 0.0D);
            pose.mulPose(Axis.YP.rotationDegrees(itemSpin));
            pose.scale(itemScale, itemScale, itemScale);

            ItemRenderer itemRenderer = mc.getItemRenderer();
            itemRenderer.renderStatic(
                    preview,
                    ItemDisplayContext.FIXED,
                    LightTexture.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY,
                    pose,
                    buffer,
                    level,
                    0
            );
            pose.popPose();
        }

        pose.popPose();
    }

    private static void drawRing(Matrix4f mat, VertexConsumer consumer, float radius, float halfWidth,
                                 float r, float g, float b, float a) {
        float inner = Math.max(0.01F, radius - halfWidth);
        float outer = radius + halfWidth;
        for (int i = 0; i < RING_SEGMENTS; i++) {
            float c0 = RING_COS[i];
            float s0 = RING_SIN[i];
            float c1 = RING_COS[i + 1];
            float s1 = RING_SIN[i + 1];

            // Top face
            consumer.vertex(mat, c0 * inner, 0.0F, s0 * inner).color(r, g, b, a).endVertex();
            consumer.vertex(mat, c0 * outer, 0.0F, s0 * outer).color(r, g, b, a).endVertex();
            consumer.vertex(mat, c1 * outer, 0.0F, s1 * outer).color(r, g, b, a).endVertex();
            consumer.vertex(mat, c1 * inner, 0.0F, s1 * inner).color(r, g, b, a).endVertex();

            // Bottom face (visible from underneath)
            consumer.vertex(mat, c1 * inner, 0.0F, s1 * inner).color(r, g, b, a).endVertex();
            consumer.vertex(mat, c1 * outer, 0.0F, s1 * outer).color(r, g, b, a).endVertex();
            consumer.vertex(mat, c0 * outer, 0.0F, s0 * outer).color(r, g, b, a).endVertex();
            consumer.vertex(mat, c0 * inner, 0.0F, s0 * inner).color(r, g, b, a).endVertex();
        }
    }

    @Override
    public int getViewDistance() {
        return 24;
    }
}
