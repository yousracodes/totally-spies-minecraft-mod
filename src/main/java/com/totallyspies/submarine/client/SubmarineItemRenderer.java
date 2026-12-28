package com.totallyspies.submarine.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** Renders the submarine item as a tiny copy of the hull, reusing the entity's already-loaded Blockbench model. */
public final class SubmarineItemRenderer extends BlockEntityWithoutLevelRenderer {
    // Hull, wings and nose span about 239 x 92 x 218 pixels; centred by eye for the 45 degree inventory view.
    private static final float FIT = 1.0F / 250.0F;
    private static final float CENTRE_Y = 44.0F, CENTRE_Z = -12.0F;

    private SubmarineItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    public static IClientItemExtensions clientExtension() {
        return new IClientItemExtensions() {
            private SubmarineItemRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new SubmarineItemRenderer();
                }
                return renderer;
            }
        };
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                             MultiBufferSource buffer, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5D, 0.5D, 0.5D);
        pose.scale(FIT, FIT, FIT);
        pose.translate(0.0F, -CENTRE_Y, -CENTRE_Z);
        SubmarineRenderer.renderExterior(pose, buffer, light, overlay);
        pose.popPose();
    }
}
