package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.totallyspies.registry.ModItems;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** Renders the cached glove mesh as a child of the animated right arm. */
public final class CatFightGloveRenderLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public CatFightGloveRenderLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        ItemStack glove = player.getItemBySlot(EquipmentSlot.CHEST);
        if (player.isInvisible() || !glove.is(ModItems.CAT_FIGHT_GLOVE.get())) {
            return;
        }

        pose.pushPose();
        CatFightGloveModel.get(player.getModelName().equals("slim"))
                .renderThirdPerson(getParentModel().rightArm, glove, pose, buffer, packedLight);
        pose.popPose();
    }
}
