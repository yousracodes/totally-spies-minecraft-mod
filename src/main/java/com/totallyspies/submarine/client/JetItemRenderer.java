package com.totallyspies.submarine.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.totallyspies.submarine.JetEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** Renders the jet item as a tiny copy of the jet, in its own paint. */
public final class JetItemRenderer extends BlockEntityWithoutLevelRenderer {
    // Nose to tail the jet is about 21 blocks long and 21 wide.
    private static final float FIT = 1.0F / 20.0F, CENTRE_Y = 3.0F, CENTRE_Z = 1.0F;

    private JetItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    public static IClientItemExtensions clientExtension() {
        return new IClientItemExtensions() {
            private JetItemRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) renderer = new JetItemRenderer();
                return renderer;
            }
        };
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5D, 0.5D, 0.5D);
        pose.scale(FIT, FIT, FIT);
        pose.translate(0.0F, -CENTRE_Y, -CENTRE_Z);
        JetRenderer.renderIcon(JetEntity.skinOf(stack), pose, buffer, light, overlay);
        pose.popPose();
    }
}
