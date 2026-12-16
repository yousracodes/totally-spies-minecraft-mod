package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.totallyspies.item.EjectabeaBraceletItem;
import com.totallyspies.item.TitaniumSpiderWebItem;
import com.totallyspies.registry.ModItems;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Renders the 3D Titanium Spider Web wrist bracelet on the player's wrist in third-person view
 * whether held in either hand or equipped in the Curios "bracelet" (or chestplate fallback) slot.
 */
@OnlyIn(Dist.CLIENT)
public final class TitaniumSpiderWebRenderLayer
        extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    public TitaniumSpiderWebRenderLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        if (player.isInvisible() || player.isSpectator()) {
            return;
        }

        HumanoidArm mainArm = player.getMainArm();
        HumanoidArm offArm = mainArm.getOpposite();
        ItemStack rightStack = ItemStack.EMPTY;
        ItemStack leftStack = ItemStack.EMPTY;

        ItemStack mainHand = player.getMainHandItem();
        if (mainHand.is(ModItems.TITANIUM_SPIDER_WEB.get())) {
            if (mainArm == HumanoidArm.RIGHT) {
                rightStack = mainHand;
            } else {
                leftStack = mainHand;
            }
        }

        ItemStack offHand = player.getOffhandItem();
        if (offHand.is(ModItems.TITANIUM_SPIDER_WEB.get())) {
            if (offArm == HumanoidArm.RIGHT) {
                rightStack = offHand;
            } else {
                leftStack = offHand;
            }
        }

        ItemStack worn = TitaniumSpiderWebItem.getWornStack(player);
        if (!worn.isEmpty()) {
            HumanoidArm wornArm = resolveWornArm(player);
            if (wornArm == HumanoidArm.RIGHT && rightStack.isEmpty()) {
                rightStack = worn;
            } else if (wornArm == HumanoidArm.LEFT && leftStack.isEmpty()) {
                leftStack = worn;
            }
        }

        if (rightStack.isEmpty() && leftStack.isEmpty()) {
            return;
        }

        TitaniumSpiderWebModel model = TitaniumSpiderWebModel.get("slim".equals(player.getModelName()));
        if (!rightStack.isEmpty()) {
            pose.pushPose();
            model.renderThirdPerson(HumanoidArm.RIGHT, getParentModel().rightArm, rightStack, pose, buffer, packedLight);
            pose.popPose();
        }
        if (!leftStack.isEmpty()) {
            pose.pushPose();
            model.renderThirdPerson(HumanoidArm.LEFT, getParentModel().leftArm, leftStack, pose, buffer, packedLight);
            pose.popPose();
        }
    }

    /**
     * Uses the off-arm when the Ejectabea Bracelet occupies the main wrist so both bracelets stay cleanly visible.
     */
    public static HumanoidArm resolveWornArm(AbstractClientPlayer player) {
        return EjectabeaBraceletItem.isWearing(player)
                ? player.getMainArm().getOpposite()
                : player.getMainArm();
    }
}
