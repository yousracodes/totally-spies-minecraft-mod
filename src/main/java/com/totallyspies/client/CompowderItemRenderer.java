package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.totallyspies.item.CompowderItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

public final class CompowderItemRenderer extends BlockEntityWithoutLevelRenderer {
    private CompowderModel model;

    private CompowderItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    public static IClientItemExtensions clientExtension() {
        return new IClientItemExtensions() {
            private CompowderItemRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new CompowderItemRenderer();
                }
                return renderer;
            }
        };
    }

    private CompowderModel getModel() {
        if (model == null) {
            model = new CompowderModel(Minecraft.getInstance().getEntityModels().bakeLayer(CompowderModel.LAYER_LOCATION));
        }
        return model;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                             MultiBufferSource buffer, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        float partialTick = mc.getFrameTime();
        float timeSec = mc.level != null ? (mc.level.getGameTime() + partialTick) / 20.0F : 0.0F;

        boolean heldContext = context == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
                || context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND
                || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND
                || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;

        float openProgress = heldContext
                ? CompowderClientEvents.getHandOpenProgress(partialTick)
                : (CompowderItem.isOpen(stack) ? 1.0F : 0.0F);
        boolean alertPulse = ClientAgentData.hasPendingJerryCall();

        pose.pushPose();
        pose.translate(0.5D, 0.5D, 0.5D);

        switch (context) {
            case GUI -> {
                if (openProgress > 0.5F) {
                    pose.translate(0.0D, -0.12D, 0.0D);
                    pose.mulPose(Axis.XP.rotationDegrees(22.0F));
                    pose.mulPose(Axis.YP.rotationDegrees(-32.0F));
                    pose.scale(0.92F, 0.92F, 0.92F);
                } else {
                    pose.translate(0.0D, -0.02D, 0.0D);
                    pose.mulPose(Axis.XP.rotationDegrees(26.0F));
                    pose.mulPose(Axis.YP.rotationDegrees(-35.0F));
                    pose.scale(1.12F, 1.12F, 1.12F);
                }
            }
            case GROUND -> {
                pose.translate(0.0D, -0.04D, 0.0D);
                pose.scale(0.82F, 0.82F, 0.82F);
            }
            case FIXED -> {
                pose.mulPose(Axis.XP.rotationDegrees(90.0F));
                pose.scale(1.0F, 1.0F, 1.0F);
            }
            case FIRST_PERSON_RIGHT_HAND -> {
                // Close to the right hand, inclined toward the player so the pink top, heart & green orb (or open screen + keypad) face you naturally
                pose.translate(0.06D, 0.09D - 0.04D * openProgress, 0.06D);
                pose.mulPose(Axis.YP.rotationDegrees(148.0F));
                pose.mulPose(Axis.XP.rotationDegrees(-34.0F + 12.0F * openProgress));
                pose.mulPose(Axis.ZP.rotationDegrees(10.0F));
                pose.scale(0.52F, 0.52F, 0.52F);
            }
            case FIRST_PERSON_LEFT_HAND -> {
                pose.translate(-0.06D, 0.09D - 0.04D * openProgress, 0.06D);
                pose.mulPose(Axis.YP.rotationDegrees(-148.0F));
                pose.mulPose(Axis.XP.rotationDegrees(-34.0F + 12.0F * openProgress));
                pose.mulPose(Axis.ZP.rotationDegrees(-10.0F));
                pose.scale(0.52F, 0.52F, 0.52F);
            }
            case THIRD_PERSON_RIGHT_HAND, THIRD_PERSON_LEFT_HAND -> {
                pose.translate(0.0D, 0.08D, -0.04D);
                pose.mulPose(Axis.YP.rotationDegrees(180.0F));
                pose.mulPose(Axis.XP.rotationDegrees(-25.0F));
                pose.scale(0.68F, 0.68F, 0.68F);
            }
            default -> pose.scale(0.85F, 0.85F, 0.85F);
        }

        // Convert standard Minecraft entity model Y-down into item pose
        pose.scale(1.0F, -1.0F, -1.0F);
        getModel().render(pose, buffer, light, overlay, stack.hasFoil(), openProgress, alertPulse, timeSec);
        pose.popPose();
    }
}
