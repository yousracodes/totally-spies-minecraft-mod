package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

public final class HoverboardItemRenderer extends BlockEntityWithoutLevelRenderer {
    private HoverboardItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    public static IClientItemExtensions clientExtension() {
        return new IClientItemExtensions() {
            private HoverboardItemRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new HoverboardItemRenderer();
                }
                return renderer;
            }
        };
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                             MultiBufferSource buffer, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5D, 0.35D, 0.5D);
        pose.scale(0.75F, 0.75F, 0.75F);
        HoverboardModel.get().render(pose, buffer, light, overlay, stack.hasFoil());
        pose.popPose();
    }
}
