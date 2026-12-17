package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.totallyspies.blockentity.WoohpHoloGlobeBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;

/**
 * Renders a glowing 3D holographic rotating Earth wireframe + orbital ring + pulsing red mission alert marker.
 * Uses pure batched quads (zero textures, zero allocations, 32-block view distance).
 */
public final class WoohpHoloGlobeRenderer implements BlockEntityRenderer<WoohpHoloGlobeBlockEntity> {
    private static final int SEGMENTS = 16;

    public WoohpHoloGlobeRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(WoohpHoloGlobeBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        Level level = blockEntity.getLevel();
        float time = level != null ? (level.getGameTime() + partialTick) : 0.0F;
        float bob = Mth.sin(time * 0.07F) * 0.04F;
        float spin = (time * 1.4F) % 360.0F;
        float pulse = 0.65F + 0.35F * Mth.sin(time * 0.25F);

        VertexConsumer consumer = buffer.getBuffer(RenderType.lightning());

        pose.pushPose();
        pose.translate(0.5D, 1.28D + bob, 0.5D);

        // Tilted outer orbital ring
        pose.pushPose();
        pose.mulPose(Axis.XP.rotationDegrees(22.0F));
        pose.mulPose(Axis.YP.rotationDegrees(-spin * 0.65F));
        drawRing(pose.last().pose(), consumer, 0.56F, 0.022F, 0.15F, 0.88F, 1.0F, 0.55F);
        pose.popPose();

        // Main rotating holographic globe (3 latitude rings + 3 meridian rings)
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotationDegrees(15.0F));
        pose.mulPose(Axis.YP.rotationDegrees(spin));

        // Equator & tropics
        drawRing(pose.last().pose(), consumer, 0.40F, 0.025F, 0.12F, 0.85F, 1.0F, 0.72F);
        pose.pushPose();
        pose.translate(0.0D, 0.21D, 0.0D);
        drawRing(pose.last().pose(), consumer, 0.33F, 0.018F, 0.18F, 0.92F, 0.95F, 0.55F);
        pose.popPose();
        pose.pushPose();
        pose.translate(0.0D, -0.21D, 0.0D);
        drawRing(pose.last().pose(), consumer, 0.33F, 0.018F, 0.18F, 0.92F, 0.95F, 0.55F);
        pose.popPose();

        // Meridians (vertical longitude rings)
        for (int m = 0; m < 3; m++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(m * 60.0F));
            pose.mulPose(Axis.XP.rotationDegrees(90.0F));
            drawRing(pose.last().pose(), consumer, 0.40F, 0.018F, 0.10F, 0.78F, 1.0F, 0.55F);
            pose.popPose();
        }

        // Pulsing red/magenta crime hotspot dot positioned by active alertIndex
        int alertIdx = blockEntity.getAlertIndex();
        float alertAngle = alertIdx * 1.25F;
        float alertY = ((alertIdx % 3) - 1) * 0.14F;
        float alertRadius = Mth.sqrt(Math.max(0.01F, 0.41F * 0.41F - alertY * alertY));
        float hx = Mth.cos(alertAngle) * alertRadius;
        float hz = Mth.sin(alertAngle) * alertRadius;

        pose.pushPose();
        pose.translate(hx, alertY, hz);
        drawMiniCube(pose.last().pose(), consumer, 0.048F + 0.018F * pulse, 1.0F, 0.18F, 0.52F, 0.92F);
        pose.popPose();

        pose.popPose(); // globe
        pose.popPose(); // root
    }

    private static void drawRing(Matrix4f mat, VertexConsumer consumer, float radius, float halfWidth,
                                 float r, float g, float b, float a) {
        float inner = radius - halfWidth;
        float outer = radius + halfWidth;
        for (int i = 0; i < SEGMENTS; i++) {
            float a0 = (float) (i * Math.PI * 2.0D / SEGMENTS);
            float a1 = (float) ((i + 1) * Math.PI * 2.0D / SEGMENTS);
            float c0 = Mth.cos(a0);
            float s0 = Mth.sin(a0);
            float c1 = Mth.cos(a1);
            float s1 = Mth.sin(a1);

            // Top face
            consumer.vertex(mat, c0 * inner, 0.0F, s0 * inner).color(r, g, b, a).endVertex();
            consumer.vertex(mat, c0 * outer, 0.0F, s0 * outer).color(r, g, b, a).endVertex();
            consumer.vertex(mat, c1 * outer, 0.0F, s1 * outer).color(r, g, b, a).endVertex();
            consumer.vertex(mat, c1 * inner, 0.0F, s1 * inner).color(r, g, b, a).endVertex();

            // Bottom face (visible from below)
            consumer.vertex(mat, c0 * inner, 0.0F, s0 * inner).color(r, g, b, a).endVertex();
            consumer.vertex(mat, c1 * inner, 0.0F, s1 * inner).color(r, g, b, a).endVertex();
            consumer.vertex(mat, c1 * outer, 0.0F, s1 * outer).color(r, g, b, a).endVertex();
            consumer.vertex(mat, c0 * outer, 0.0F, s0 * outer).color(r, g, b, a).endVertex();
        }
    }

    private static void drawMiniCube(Matrix4f mat, VertexConsumer consumer, float s,
                                     float r, float g, float b, float a) {
        // Front (+Z) & Back (-Z)
        quad(mat, consumer, -s, -s, s, s, -s, s, s, s, s, -s, s, s, r, g, b, a);
        quad(mat, consumer, s, -s, -s, -s, -s, -s, -s, s, -s, s, s, -s, r, g, b, a);
        // Left (-X) & Right (+X)
        quad(mat, consumer, -s, -s, -s, -s, -s, s, -s, s, s, -s, s, -s, r, g, b, a);
        quad(mat, consumer, s, -s, s, s, -s, -s, s, s, -s, s, s, s, r, g, b, a);
        // Top (+Y) & Bottom (-Y)
        quad(mat, consumer, -s, s, s, s, s, s, s, s, -s, -s, s, -s, r, g, b, a);
        quad(mat, consumer, -s, -s, -s, s, -s, -s, s, -s, s, -s, -s, s, r, g, b, a);
    }

    private static void quad(Matrix4f mat, VertexConsumer consumer,
                             float x0, float y0, float z0,
                             float x1, float y1, float z1,
                             float x2, float y2, float z2,
                             float x3, float y3, float z3,
                             float r, float g, float b, float a) {
        consumer.vertex(mat, x0, y0, z0).color(r, g, b, a).endVertex();
        consumer.vertex(mat, x1, y1, z1).color(r, g, b, a).endVertex();
        consumer.vertex(mat, x2, y2, z2).color(r, g, b, a).endVertex();
        consumer.vertex(mat, x3, y3, z3).color(r, g, b, a).endVertex();
    }

    @Override
    public int getViewDistance() {
        return 32;
    }
}
