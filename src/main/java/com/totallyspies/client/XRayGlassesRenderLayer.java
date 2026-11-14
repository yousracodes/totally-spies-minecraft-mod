package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.totallyspies.registry.ModItems;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public final class XRayGlassesRenderLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public XRayGlassesRenderLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        ItemStack glasses = player.getItemBySlot(EquipmentSlot.HEAD);
        if (player.isInvisible() || !glasses.is(ModItems.X_RAY_GLASSES.get())) {
            return;
        }

        pose.pushPose();
        getParentModel().head.translateAndRotate(pose);
        XRayGlassesModel.get().render(
                pose,
                buffer,
                packedLight,
                LivingEntityRenderer.getOverlayCoords(player, 0.0F),
                glasses.hasFoil()
        );
        pose.popPose();
    }
}
