package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.totallyspies.block.WoohpLaserEmitterBlock;
import com.totallyspies.blockentity.WoohpLaserEmitterBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;

/**
 * Renders a crisp glowing magenta/white laser security beam from the emitter to the first solid block.
 * Pure batched quads, zero texture binds, 32-block view distance.
 */
public final class WoohpLaserEmitterRenderer implements BlockEntityRenderer<WoohpLaserEmitterBlockEntity> {
    public WoohpLaserEmitterRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(WoohpLaserEmitterBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        BlockState state = blockEntity.getBlockState();
        if (!state.hasProperty(WoohpLaserEmitterBlock.ACTIVE) || !state.getValue(WoohpLaserEmitterBlock.ACTIVE)) {
            return;
        }
        Level level = blockEntity.getLevel();
        if (level == null) {
            return;
        }

        Direction facing = state.getValue(WoohpLaserEmitterBlock.FACING);
        int length = WoohpLaserEmitterBlockEntity.computeBeamLength(level, blockEntity.getBlockPos(), facing);
        if (length <= 0) {
            return;
        }

        float time = level.getGameTime() + partialTick;
        float pulse = 0.85F + 0.15F * Mth.sin(time * 0.4F);

        float endX = 0.5F + facing.getStepX() * (length + 0.5F);
        float endZ = 0.5F + facing.getStepZ() * (length + 0.5F);
        float startX = 0.5F + facing.getStepX() * 0.25F;
        float startZ = 0.5F + facing.getStepZ() * 0.25F;

        float x0 = Math.min(startX, endX);
        float x1 = Math.max(startX, endX);
        float z0 = Math.min(startZ, endZ);
        float z1 = Math.max(startZ, endZ);

        VertexConsumer consumer = buffer.getBuffer(RenderType.lightning());
        Matrix4f mat = pose.last().pose();

        boolean alongX = facing.getAxis() == Direction.Axis.X;
        // Outer magenta glow + bright inner core
        drawBeam(mat, consumer, alongX, x0, x1, z0, z1, 0.055F, 1.0F, 0.12F, 0.62F, 0.52F * pulse);
        drawBeam(mat, consumer, alongX, x0, x1, z0, z1, 0.022F, 1.0F, 0.85F, 0.96F, 0.95F);
    }

    private static void drawBeam(Matrix4f mat, VertexConsumer c, boolean alongX,
                                 float x0, float x1, float z0, float z1, float rBeam,
                                 float r, float g, float b, float a) {
        float y0 = 0.5F - rBeam;
        float y1 = 0.5F + rBeam;
        if (alongX) {
            float bz0 = 0.5F - rBeam;
            float bz1 = 0.5F + rBeam;
            // Top & bottom
            quad(mat, c, x0, y1, bz0, x1, y1, bz0, x1, y1, bz1, x0, y1, bz1, r, g, b, a);
            quad(mat, c, x0, y0, bz1, x1, y0, bz1, x1, y0, bz0, x0, y0, bz0, r, g, b, a);
            // Front & back
            quad(mat, c, x0, y0, bz1, x1, y0, bz1, x1, y1, bz1, x0, y1, bz1, r, g, b, a);
            quad(mat, c, x1, y0, bz0, x0, y0, bz0, x0, y1, bz0, x1, y1, bz0, r, g, b, a);
        } else {
            float bx0 = 0.5F - rBeam;
            float bx1 = 0.5F + rBeam;
            // Top & bottom
            quad(mat, c, bx0, y1, z0, bx0, y1, z1, bx1, y1, z1, bx1, y1, z0, r, g, b, a);
            quad(mat, c, bx1, y0, z0, bx1, y0, z1, bx0, y0, z1, bx0, y0, z0, r, g, b, a);
            // Left & right
            quad(mat, c, bx0, y0, z0, bx0, y0, z1, bx0, y1, z1, bx0, y1, z0, r, g, b, a);
            quad(mat, c, bx1, y0, z1, bx1, y0, z0, bx1, y1, z0, bx1, y1, z1, r, g, b, a);
        }
    }

    private static void quad(Matrix4f mat, VertexConsumer c,
                             float x0, float y0, float z0,
                             float x1, float y1, float z1,
                             float x2, float y2, float z2,
                             float x3, float y3, float z3,
                             float r, float g, float b, float a) {
        c.vertex(mat, x0, y0, z0).color(r, g, b, a).endVertex();
        c.vertex(mat, x1, y1, z1).color(r, g, b, a).endVertex();
        c.vertex(mat, x2, y2, z2).color(r, g, b, a).endVertex();
        c.vertex(mat, x3, y3, z3).color(r, g, b, a).endVertex();
    }

    @Override
    public int getViewDistance() {
        return 32;
    }
}
