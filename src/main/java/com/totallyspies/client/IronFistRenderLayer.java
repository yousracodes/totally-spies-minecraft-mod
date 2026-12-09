package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.totallyspies.item.IronFistItem;
import com.totallyspies.registry.ModItems;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.item.ItemStack;

/** Renders the worn Iron Fist on the player's right arm in third-person view. */
public final class IronFistRenderLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public IronFistRenderLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        ItemStack fist = IronFistItem.getWornStack(player);
        if (player.isInvisible() || fist.isEmpty()) {
            return;
        }

        boolean fistDetached = player.getCooldowns().getCooldownPercent(ModItems.IRON_FIST.get(), partialTick) > 0.55F;
        pose.pushPose();
        IronFistModel.get(player.getModelName().equals("slim"))
                .renderThirdPerson(getParentModel().rightArm, fist, fistDetached, pose, buffer, packedLight);
        pose.popPose();
    }
}
