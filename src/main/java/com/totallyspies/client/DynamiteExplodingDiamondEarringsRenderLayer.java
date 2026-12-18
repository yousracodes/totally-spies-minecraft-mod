package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.totallyspies.item.DynamiteExplodingDiamondEarringsItem;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Renders the Dynamite Exploding Diamond Earrings on both of the player's ears
 * whenever equipped in the Curios ear slot (or helmet fallback slot).
 */
@OnlyIn(Dist.CLIENT)
public final class DynamiteExplodingDiamondEarringsRenderLayer
        extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public DynamiteExplodingDiamondEarringsRenderLayer(
            RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        if (player.isInvisible()) {
            return;
        }
        ItemStack worn = DynamiteExplodingDiamondEarringsItem.getWornStack(player);
        if (worn.isEmpty()) {
            return;
        }

        pose.pushPose();
        DynamiteExplodingDiamondEarringsModel.get()
                .renderOnHead(getParentModel().head, worn, pose, buffer, packedLight);
        pose.popPose();
    }
}
