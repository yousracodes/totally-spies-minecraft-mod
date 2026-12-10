package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.totallyspies.item.FlashlightRingItem;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.item.ItemStack;

/** Renders the worn Flashlight Ring on the player's right hand in third-person view. */
public final class FlashlightRingRenderLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public FlashlightRingRenderLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        ItemStack ring = FlashlightRingItem.getWornStack(player);
        if (player.isInvisible() || ring.isEmpty()) {
            return;
        }

        pose.pushPose();
        FlashlightRingModel.get(player.getModelName().equals("slim"))
                .renderThirdPerson(getParentModel().rightArm, ring, pose, buffer, packedLight);
        pose.popPose();
    }
}
