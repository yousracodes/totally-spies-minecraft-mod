package com.totallyspies.block.glam;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Floating, spinning gadgets above each shelf spot, plus the glowing holographic
 * scanner-ring transformation FX inside the Mini WOOHP Dressing Pod.
 */
public class GlamGadgetRenderer implements BlockEntityRenderer<GlamGadgetBlockEntity> {
    private static final float SCALE = 0.32f;
    private final ItemRenderer items;

    public GlamGadgetRenderer(BlockEntityRendererProvider.Context ctx) {
        this.items = Minecraft.getInstance().getItemRenderer();
    }

    @Override
    public void render(GlamGadgetBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!(be.getBlockState().getBlock() instanceof GlamMultiblockBlock block) || be.getLevel() == null) return;
        Direction facing = be.getBlockState().getValue(HorizontalDirectionalBlock.FACING);
        double[][] anchors = block.gadgetAnchors();
        float time = be.getLevel().getGameTime() + partialTick;

        for (int i = 0; i < anchors.length && i < be.size(); i++) {
            ItemStack stack = be.getItem(i);
            if (stack.isEmpty()) continue;
            Vec3 p = GlamMultiblockBlock.structureToLocal(anchors[i], facing);
            float bob = Mth.sin((time + i * 7) / 10f) * 0.03f;
            pose.pushPose();
            pose.translate(p.x, p.y + bob, p.z);
            pose.mulPose(Axis.YP.rotationDegrees((time * 2f + i * 45f) % 360f));
            pose.scale(SCALE, SCALE, SCALE);
            items.renderStatic(stack, ItemDisplayContext.FIXED, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                    pose, buffers, be.getLevel(), (int) be.getBlockPos().asLong() + i);
            pose.popPose();
        }

        // Dressing Pod transformation scanner-ring FX
        if (block instanceof WoohpDressingPodBlock && be.isTransforming()) {
            renderPodTransformRing(be, facing, partialTick, pose, buffers, time);
        }
    }

    private void renderPodTransformRing(
            GlamGadgetBlockEntity be,
            Direction facing,
            float partialTick,
            PoseStack pose,
            MultiBufferSource buffers,
            float time
    ) {
        Vec3 center = GlamMultiblockBlock.structureToLocal(GlamGadgetBlockEntity.POD_STAND_ANCHOR, facing);
        float progress = be.getTransformProgress(partialTick);
        // Smooth sweep: floor -> head -> floor
        float sweep = progress < 0.5F ? (progress * 2.0F) : ((1.0F - progress) * 2.0F);
        float yCenter = 0.08F + sweep * 2.02F;

        // Fade in/out at start & end, plus bright midpoint flash
        float envelope = Mth.sin(progress * Mth.PI);
        float midFlash = Math.max(0.0F, 1.0F - Math.abs(progress - 0.5F) * 5.0F);
        float coreAlpha = Mth.clamp(envelope * 0.90F + midFlash * 0.25F, 0.0F, 1.0F);
        float trailAlpha = Mth.clamp(envelope * 0.42F, 0.0F, 0.55F);
        float auraAlpha = Mth.clamp(envelope * 0.14F + midFlash * 0.18F, 0.0F, 0.35F);

        int rgb = be.getTransformColorRgb();
        float r = ((rgb >> 16) & 0xFF) / 255.0F;
        float g = ((rgb >> 8) & 0xFF) / 255.0F;
        float b = (rgb & 0xFF) / 255.0F;

        // Blend slightly toward WOOHP pink so it always matches the glam pod aesthetic
        float pr = Mth.lerp(0.35F, r, 1.0F);
        float pg = Mth.lerp(0.35F, g, 0.42F);
        float pb = Mth.lerp(0.35F, b, 0.78F);

        pose.pushPose();
        pose.translate(center.x, center.y, center.z);
        pose.mulPose(Axis.YP.rotationDegrees(time * 5.0F));

        VertexConsumer consumer = buffers.getBuffer(RenderType.lightning());
        Matrix4f matrix = pose.last().pose();

        int segments = 24;
        float radius = 0.66F + midFlash * 0.06F;
        float coreHalfH = 0.055F;
        float trailHeight = 0.32F;
        boolean movingUp = progress < 0.5F;

        for (int i = 0; i < segments; i++) {
            float a0 = (float) (Math.PI * 2.0D * i / segments);
            float a1 = (float) (Math.PI * 2.0D * (i + 1) / segments);
            float x0 = Mth.cos(a0) * radius;
            float z0 = Mth.sin(a0) * radius;
            float x1 = Mth.cos(a1) * radius;
            float z1 = Mth.sin(a1) * radius;

            // Bright white-tinted scanner band
            addQuadDoubleSided(consumer, matrix,
                    x0, yCenter - coreHalfH, z0,
                    x1, yCenter - coreHalfH, z1,
                    x1, yCenter + coreHalfH, z1,
                    x0, yCenter + coreHalfH, z0,
                    Math.min(1.0F, pr + 0.35F), Math.min(1.0F, pg + 0.35F), Math.min(1.0F, pb + 0.35F), coreAlpha);

            // Soft holographic trail behind the sweep direction
            float tY0 = movingUp ? (yCenter - coreHalfH - trailHeight) : (yCenter + coreHalfH);
            float tY1 = movingUp ? (yCenter - coreHalfH) : (yCenter + coreHalfH + trailHeight);
            addQuadDoubleSided(consumer, matrix,
                    x0, Math.max(0.02F, tY0), z0,
                    x1, Math.max(0.02F, tY0), z1,
                    x1, Math.min(2.25F, tY1), z1,
                    x0, Math.min(2.25F, tY1), z0,
                    pr, pg, pb, trailAlpha);

            // Subtle vertical holographic pod aura cylinder
            if (auraAlpha > 0.01F) {
                float auraR = radius * 1.04F;
                float ax0 = Mth.cos(a0) * auraR;
                float az0 = Mth.sin(a0) * auraR;
                float ax1 = Mth.cos(a1) * auraR;
                float az1 = Mth.sin(a1) * auraR;
                addQuadDoubleSided(consumer, matrix,
                        ax0, 0.02F, az0,
                        ax1, 0.02F, az1,
                        ax1, 2.18F, az1,
                        ax0, 2.18F, az0,
                        pr, pg, pb, auraAlpha);
            }
        }

        pose.popPose();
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

    @Override public boolean shouldRenderOffScreen(GlamGadgetBlockEntity be) { return true; }
    @Override public int getViewDistance() { return 48; }
}
