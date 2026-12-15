package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.totallyspies.item.GrapplingHookItem;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Renders the 3D chrome-and-indigo-heart Grappling Hook Belt around the player's waist
 * whenever equipped in the Curios "belt" slot or the vanilla chestplate fallback slot.
 */
@OnlyIn(Dist.CLIENT)
public final class GrapplingHookBeltRenderLayer
        extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    public GrapplingHookBeltRenderLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        if (player.isInvisible() || player.isSpectator()) {
            return;
        }

        ItemStack worn = GrapplingHookItem.getWornStack(player);
        if (worn.isEmpty()) {
            return;
        }

        pose.pushPose();
        GrapplingHookBeltModel.get().renderOnBody(getParentModel().body, worn, pose, buffer, packedLight);
        pose.popPose();
    }
}
