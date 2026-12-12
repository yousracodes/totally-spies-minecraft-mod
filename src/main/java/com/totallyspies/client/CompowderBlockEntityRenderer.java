package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.totallyspies.block.CompowderBlock;
import com.totallyspies.blockentity.CompowderBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public final class CompowderBlockEntityRenderer implements BlockEntityRenderer<CompowderBlockEntity> {
    private final CompowderModel model;

    public CompowderBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
        this.model = new CompowderModel(context.bakeLayer(CompowderModel.LAYER_LOCATION));
    }

    @Override
    public void render(CompowderBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        BlockState state = blockEntity.getBlockState();
        Direction facing = state.hasProperty(CompowderBlock.FACING)
                ? state.getValue(CompowderBlock.FACING)
                : Direction.NORTH;

        float openProgress = blockEntity.getOpenProgress(partialTick);
        boolean alertPulse = ClientAgentData.hasPendingJerryCall();
        Level level = blockEntity.getLevel();
        float timeSec = level != null ? (level.getGameTime() + partialTick) / 20.0F : 0.0F;

        pose.pushPose();
        // Rest the bottom cap of the Compowder (entity y = +2.0px) flush on y = 0.0
        pose.translate(0.5D, 2.0D / 16.0D, 0.5D);
        pose.mulPose(Axis.YP.rotationDegrees(facingYawDegrees(facing)));
        // Convert entity model Y-down (+Z front) into world Y-up (-Z front = NORTH)
        pose.scale(1.0F, -1.0F, -1.0F);
        model.render(pose, buffer, packedLight, packedOverlay, false, openProgress, alertPulse, timeSec);
        pose.popPose();
    }

    @Override
    public int getViewDistance() {
        return 32;
    }

    private static float facingYawDegrees(Direction facing) {
        return switch (facing) {
            case SOUTH -> 180.0F;
            case WEST -> 90.0F;
            case EAST -> -90.0F;
            default -> 0.0F;
        };
    }
}
