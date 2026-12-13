package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.totallyspies.item.UpwatiItem;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/** Renders the worn 3D UPWATI breathing helmet on the player's head. */
@OnlyIn(Dist.CLIENT)
public final class UpwatiRenderLayer
        extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public UpwatiRenderLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        ItemStack helmet = UpwatiItem.getWornStack(player);
        if (player.isInvisible() || helmet.isEmpty()) {
            return;
        }

        pose.pushPose();
        UpwatiModel.get().renderOnHead(
                getParentModel().head,
                pose,
                buffer,
                packedLight,
                LivingEntityRenderer.getOverlayCoords(player, 0.0F),
                helmet.hasFoil()
        );
        pose.popPose();
    }
}
