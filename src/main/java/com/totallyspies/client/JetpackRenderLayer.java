package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.totallyspies.item.JetpackData;
import com.totallyspies.item.JetpackItem;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/**
 * Renders the Heart Jetpack Backpack on the player's back in third-person view,
 * seamlessly switching between the closed heart backpack and the split-heart winged jetpack.
 */
public final class JetpackRenderLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public JetpackRenderLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        ItemStack stack = JetpackItem.getWornStack(player);
        if (player.isInvisible() || stack.isEmpty()) {
            return;
        }

        boolean flightMode = ClientJetpackState.isFlightMode(player.getId()) || JetpackData.isFlightModeEnabled(stack);
        boolean thrusting = ClientJetpackState.isThrusting(player.getId());

        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);

        // PlayerModel body has +Y downward, +Z backward (behind torso)
        // Flip ZP 180 so our +Y-up Blockbench mesh stands upright, and shift onto the player's back
        pose.translate(0.0D, 0.34D, 0.24D);
        pose.mulPose(Axis.ZP.rotationDegrees(180.0F));

        if (thrusting) {
            float rumble = Mth.sin(ageInTicks * 2.4F) * 0.012F;
            pose.translate(0.0D, rumble, 0.0D);
            pose.mulPose(Axis.XP.rotationDegrees(-8.0F));
        }

        float scale = flightMode ? 0.92F : 0.88F;
        pose.scale(scale, scale, scale);

        JetpackModel.get().render(
                flightMode,
                pose,
                buffer,
                packedLight,
                LivingEntityRenderer.getOverlayCoords(player, 0.0F),
                stack.hasFoil()
        );
        pose.popPose();
    }
}
