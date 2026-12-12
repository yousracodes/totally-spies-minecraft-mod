package com.totallyspies.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.totallyspies.client.ClientSpySuitData;
import com.totallyspies.gui.CompowderScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Allows players to cosmetically hide vanilla armor in the Compowder Wardrobe so their spy outfit stays visible.
 */
@Mixin(HumanoidArmorLayer.class)
public abstract class HumanoidArmorLayerMixin {
    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
            at = @At("HEAD"), cancellable = true)
    private void totallyspies$hideVanillaArmorWhenOutfitActive(
            PoseStack poseStack, MultiBufferSource buffer, int packedLight, LivingEntity entity,
            float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch,
            CallbackInfo ci) {
        if (entity instanceof AbstractClientPlayer player) {
            boolean allowPreview = Minecraft.getInstance().screen instanceof CompowderScreen;
            if (ClientSpySuitData.shouldHideVanillaArmor(player.getUUID(), allowPreview)) {
                ci.cancel();
            }
        }
    }
}
