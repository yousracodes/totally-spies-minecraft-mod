package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.totallyspies.compat.CuriosIntegration;
import com.totallyspies.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Renders the Butterfly Barrette Bomb clipped on the side of the player's hair when worn in a Curios head slot.
 * (When equipped in the vanilla helmet slot, vanilla CustomHeadLayer already renders it with the same HEAD transform.)
 */
@OnlyIn(Dist.CLIENT)
public final class ButterflyBarretteBombRenderLayer
        extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public ButterflyBarretteBombRenderLayer(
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
        // Vanilla CustomHeadLayer handles rendering when worn in EquipmentSlot.HEAD
        if (player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.BUTTERFLY_BARRETTE_BOMB.get())) {
            return;
        }
        ItemStack worn = CuriosIntegration.findEquippedCurio(player, ModItems.BUTTERFLY_BARRETTE_BOMB.get())
                .orElse(ItemStack.EMPTY);
        if (worn.isEmpty()) {
            return;
        }

        pose.pushPose();
        getParentModel().getHead().translateAndRotate(pose);
        CustomHeadLayer.translateToHead(pose, false);
        Minecraft.getInstance().getItemRenderer().renderStatic(
                player,
                worn,
                ItemDisplayContext.HEAD,
                false,
                pose,
                buffer,
                player.level(),
                packedLight,
                OverlayTexture.NO_OVERLAY,
                player.getId()
        );
        pose.popPose();
    }
}
