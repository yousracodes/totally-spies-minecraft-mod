package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** Renders the motorcycle item as a small 3D copy of the bike. */
public final class AntigravityMotorcycleItemRenderer extends BlockEntityWithoutLevelRenderer {
    private AntigravityMotorcycleModel<Entity> model;

    private AntigravityMotorcycleItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    public static IClientItemExtensions clientExtension() {
        return new IClientItemExtensions() {
            private AntigravityMotorcycleItemRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new AntigravityMotorcycleItemRenderer();
                }
                return renderer;
            }
        };
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                             MultiBufferSource buffer, int light, int overlay) {
        if (model == null) {
            model = new AntigravityMotorcycleModel<>(
                    Minecraft.getInstance().getEntityModels().bakeLayer(AntigravityMotorcycleModel.LAYER_LOCATION));
        }
        model.setupAnim(null, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        pose.pushPose();
        pose.translate(0.5D, 0.15D, 0.5D);
        pose.scale(0.5F, 0.5F, 0.5F);
        pose.scale(-1.0F, -1.0F, 1.0F);
        pose.translate(0.0F, -1.5F, 0.0F);
        model.renderToBuffer(pose, ItemRenderer.getFoilBufferDirect(buffer,
                        model.renderType(AntigravityMotorcycleRenderer.TEXTURE), false, stack.hasFoil()),
                light, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
        model.renderToBuffer(pose, buffer.getBuffer(RenderType.eyes(AntigravityMotorcycleRenderer.GLOW)),
                LightTexture.FULL_BRIGHT, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
        pose.popPose();
    }
}
