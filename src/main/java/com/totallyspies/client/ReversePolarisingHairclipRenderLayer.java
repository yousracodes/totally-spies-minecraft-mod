package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.totallyspies.item.ReversePolarisingHairclipItem;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.item.ItemStack;

/** Renders the worn Reverse Polarising Hairclip on the side of the player's head. */
public final class ReversePolarisingHairclipRenderLayer
        extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public ReversePolarisingHairclipRenderLayer(
            RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        ItemStack clip = ReversePolarisingHairclipItem.getWornStack(player);
        if (player.isInvisible() || clip.isEmpty()) {
            return;
        }

        pose.pushPose();
        ReversePolarisingHairclipModel.get()
                .renderOnHead(getParentModel().head, clip, pose, buffer, packedLight);
        pose.popPose();
    }
}
