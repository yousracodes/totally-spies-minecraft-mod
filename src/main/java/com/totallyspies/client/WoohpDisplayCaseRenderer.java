package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.totallyspies.blockentity.WoohpDisplayCaseBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Renders the stored gadget or trophy floating and spinning smoothly inside the WOOHP Display Case.
 * Distance-culled to 24 blocks for maximum FPS.
 */
public final class WoohpDisplayCaseRenderer implements BlockEntityRenderer<WoohpDisplayCaseBlockEntity> {
    public WoohpDisplayCaseRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(WoohpDisplayCaseBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        ItemStack stack = blockEntity.getDisplayItem();
        if (stack.isEmpty()) {
            return;
        }
        Level level = blockEntity.getLevel();
        float time = level != null ? (level.getGameTime() + partialTick) : 0.0F;
        float bob = Mth.sin(time * 0.08F) * 0.055F;
        float spin = (time * 2.2F) % 360.0F;

        pose.pushPose();
        pose.translate(0.5D, 0.54D + bob, 0.5D);
        pose.mulPose(Axis.YP.rotationDegrees(spin));
        pose.scale(0.62F, 0.62F, 0.62F);

        ItemRenderer itemRenderer = Minecraft.getInstance().getItemRenderer();
        itemRenderer.renderStatic(
                stack,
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

    @Override
    public int getViewDistance() {
        return 24;
    }
}
