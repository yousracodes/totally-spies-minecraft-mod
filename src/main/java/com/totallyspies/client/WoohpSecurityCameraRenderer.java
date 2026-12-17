package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.totallyspies.block.WoohpSecurityCameraBlock;
import com.totallyspies.blockentity.WoohpSecurityCameraBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;

/**
 * Renders the rotating head & glowing lens LED of the WOOHP Security Camera.
 * Smoothly sweeps back and forth, and locks onto the local player when within 10 blocks!
 * Zero server tick, 24-block view distance.
 */
public final class WoohpSecurityCameraRenderer implements BlockEntityRenderer<WoohpSecurityCameraBlockEntity> {
    public WoohpSecurityCameraRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(WoohpSecurityCameraBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        BlockState state = blockEntity.getBlockState();
        Direction facing = state.hasProperty(WoohpSecurityCameraBlock.FACING)
                ? state.getValue(WoohpSecurityCameraBlock.FACING)
                : Direction.NORTH;

        Level level = blockEntity.getLevel();
        float time = level != null ? (level.getGameTime() + partialTick) : 0.0F;
        BlockPos pos = blockEntity.getBlockPos();

        float baseYaw = switch (facing) {
            case SOUTH -> 0.0F;
            case WEST -> -90.0F;
            case EAST -> 90.0F;
            default -> 180.0F;
        };

        // Default smooth sinusoidal patrol sweep
        float panOffset = Mth.sin(time * 0.035F + (pos.getX() + pos.getZ()) * 0.7F) * 38.0F;
        boolean lockedOn = false;

        Player player = Minecraft.getInstance().player;
        if (player != null) {
            double dx = player.getX() - (pos.getX() + 0.5D);
            double dy = (player.getEyeY() - 0.3D) - (pos.getY() + 0.65D);
            double dz = player.getZ() - (pos.getZ() + 0.5D);
            double distSq = dx * dx + dy * dy + dz * dz;
            if (distSq < 100.0D) {
                float targetYaw = (float) (Mth.atan2(dx, dz) * (180.0D / Math.PI));
                float diff = Mth.wrapDegrees(targetYaw - baseYaw);
                if (Math.abs(diff) <= 70.0F) {
                    panOffset = Mth.clamp(diff, -55.0F, 55.0F);
                    lockedOn = true;
                }
            }
        }

        pose.pushPose();
        // Pivot at the camera bracket mount point
        pose.translate(0.5D, 0.68D, 0.5D);
        pose.mulPose(Axis.YP.rotationDegrees(baseYaw + panOffset));
        pose.mulPose(Axis.XP.rotationDegrees(18.0F)); // slight downward tilt

        VertexConsumer consumer = buffer.getBuffer(RenderType.lightning());
        Matrix4f mat = pose.last().pose();

        // Sleek glowing camera visor / lens bezel on front (+Z)
        drawBox(mat, consumer, -0.14F, -0.09F, -0.10F, 0.14F, 0.09F, 0.24F, 0.78F, 0.84F, 0.92F, 0.92F);
        // Dark lens aperture
        drawBox(mat, consumer, -0.08F, -0.05F, 0.24F, 0.08F, 0.05F, 0.27F, 0.10F, 0.14F, 0.22F, 0.95F);
        // Glowing status LED (green patrol / bright magenta-red when tracking player)
        if (lockedOn) {
            drawBox(mat, consumer, 0.07F, 0.03F, 0.245F, 0.12F, 0.075F, 0.28F, 1.0F, 0.18F, 0.45F, 1.0F);
        } else {
            drawBox(mat, consumer, 0.07F, 0.03F, 0.245F, 0.12F, 0.075F, 0.28F, 0.15F, 0.95F, 0.55F, 0.95F);
        }

        pose.popPose();
    }

    private static void drawBox(Matrix4f mat, VertexConsumer c,
                                float x0, float y0, float z0,
                                float x1, float y1, float z1,
                                float r, float g, float b, float a) {
        // +Z
        quad(mat, c, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, g, b, a);
        // -Z
        quad(mat, c, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, r, g, b, a);
        // -X
        quad(mat, c, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r * 0.9F, g * 0.9F, b * 0.9F, a);
        // +X
        quad(mat, c, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, r * 0.9F, g * 0.9F, b * 0.9F, a);
        // +Y
        quad(mat, c, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, r, g, b, a);
        // -Y
        quad(mat, c, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, r * 0.8F, g * 0.8F, b * 0.8F, a);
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
        return 24;
    }
}
