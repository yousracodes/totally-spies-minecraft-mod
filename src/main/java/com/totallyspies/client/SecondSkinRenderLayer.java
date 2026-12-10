package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.totallyspies.item.SecondSkinItem;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;

/**
 * Renders the translucent baby-pink Second Skin layer covering the player's body.
 */
public final class SecondSkinRenderLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public SecondSkinRenderLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        if (player.isInvisible() || !SecondSkinItem.isWearing(player)) {
            return;
        }

        boolean useSlim = "slim".equals(player.getModelName());
        SecondSkinModel.get(useSlim).renderThirdPerson(
                getParentModel(),
                poseStack,
                buffer,
                packedLight,
                LivingEntityRenderer.getOverlayCoords(player, 0.0F)
        );
    }
}
