package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.totallyspies.spy.SpySuit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;

public class SpySuitRenderLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public SpySuitRenderLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        SpySuit suit = ClientSpySuitData.getRenderSuit(player.getUUID(), Minecraft.getInstance().screen instanceof com.totallyspies.gui.CompowderScreen);
        if (!suit.hasTexture()) {
            return;
        }

        PlayerModel<AbstractClientPlayer> model = getParentModel();
        boolean headVisible = model.head.visible;
        boolean hatVisible = model.hat.visible;
        model.head.visible = false;
        model.hat.visible = false;

        VertexConsumer consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(suit.getTexture()));
        model.renderToBuffer(
                poseStack,
                consumer,
                packedLight,
                LivingEntityRenderer.getOverlayCoords(player, 0.0F),
                1.0F,
                1.0F,
                1.0F,
                1.0F
        );

        model.head.visible = headVisible;
        model.hat.visible = hatVisible;
    }
}
