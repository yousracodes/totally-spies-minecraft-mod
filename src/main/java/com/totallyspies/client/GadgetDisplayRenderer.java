package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.totallyspies.block.GadgetDisplayBlock;
import com.totallyspies.blockentity.GadgetDisplayBlockEntity;
import com.totallyspies.gadget.GadgetPlacement;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Draws a placed gadget with its own item model, resting on the floor of the block. */
public final class GadgetDisplayRenderer implements BlockEntityRenderer<GadgetDisplayBlockEntity> {
    private final ItemRenderer itemRenderer;

    public GadgetDisplayRenderer(BlockEntityRendererProvider.Context context) {
        itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(GadgetDisplayBlockEntity display, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int light, int overlay) {
        ItemStack stack = display.getGadget();
        GadgetPlacement.Pose pose = GadgetPlacement.poseFor(stack);
        if (pose == null) {
            return;
        }
        float yaw = -display.getBlockState().getValue(GadgetDisplayBlock.FACING).toYRot();
        poseStack.pushPose();
        poseStack.translate(0.5F, pose.height() / 32.0F, 0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees(pose.frontIsNorth() ? yaw + 180.0F : yaw));
        if (pose.lying()) {
            poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
        }
        poseStack.scale(pose.scale(), pose.scale(), pose.scale());
        // Move the model's centre to the origin; ItemRenderer itself shifts models by -0.5
        poseStack.translate(
                0.5F - (pose.minX() + pose.sizeX() / 2.0F) / 16.0F,
                0.5F - (pose.minY() + pose.sizeY() / 2.0F) / 16.0F,
                0.5F - (pose.minZ() + pose.sizeZ() / 2.0F) / 16.0F
        );
        itemRenderer.renderStatic(stack, ItemDisplayContext.NONE, light, overlay, poseStack, buffer, display.getLevel(), 0);
        poseStack.popPose();
    }
}
