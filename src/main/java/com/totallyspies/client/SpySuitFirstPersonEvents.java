package com.totallyspies.client;

import com.totallyspies.TotallySpies;
import com.totallyspies.spy.CustomOutfitSlot;
import com.totallyspies.spy.OutfitColor;
import com.totallyspies.spy.OutfitOuterwear;
import com.totallyspies.spy.SpyOutfit;
import com.totallyspies.spy.SpySuit;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderArmEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Renders the equipped Spy Outfit's base suit sleeve and outerwear cuff over the player's first-person arm.
 */
@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID, value = Dist.CLIENT)
public final class SpySuitFirstPersonEvents {
    private SpySuitFirstPersonEvents() {
    }

    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void renderArm(RenderArmEvent event) {
        AbstractClientPlayer player = event.getPlayer();
        if (event.isCanceled() || player.isSpectator() || player.isInvisible()) {
            return;
        }

        SpyOutfit outfit = ClientSpySuitData.getOutfit(player.getUUID());
        if (!outfit.hasAnyVisualLayer()) {
            return;
        }

        boolean useSlim = "slim".equals(player.getModelName());
        OutfitColor accent = outfit.accentColor();

        SpySuit baseSuit = outfit.baseSuit();
        if (baseSuit.hasTexture()) {
            float r = 1.0F;
            float g = 1.0F;
            float b = 1.0F;
            if (baseSuit.isTintable() && accent != OutfitColor.DEFAULT) {
                r = accent.red();
                g = accent.green();
                b = accent.blue();
            }
            SpyOutfitModel.getForSuit(baseSuit, useSlim).renderFirstPersonArm(
                    event.getArm(),
                    event.getPoseStack(),
                    event.getMultiBufferSource(),
                    baseSuit.getTexture(),
                    event.getPackedLight(),
                    r, g, b
            );
        }

        OutfitOuterwear outerwear = outfit.outerwear();
        if (outerwear.hasTexture()) {
            float r = 1.0F;
            float g = 1.0F;
            float b = 1.0F;
            if (outerwear.isTintable() && accent != OutfitColor.DEFAULT) {
                r = accent.red();
                g = accent.green();
                b = accent.blue();
            }
            SpyOutfitModel.getForOuterwear(outerwear, useSlim).renderFirstPersonArm(
                    event.getArm(),
                    event.getPoseStack(),
                    event.getMultiBufferSource(),
                    outerwear.getTexture(),
                    event.getPackedLight(),
                    r, g, b
            );
        }

        if (outfit.hasCustomLayer()) {
            ResourceLocation customTex = ClientCustomOutfitManager.resolveTexture(player.getUUID(), outfit.customTextureId(), false);
            if (customTex != null) {
                if (outfit.customSlot() == CustomOutfitSlot.BASE) {
                    SpyOutfitModel.getBase(useSlim).renderFirstPersonArm(
                            event.getArm(), event.getPoseStack(), event.getMultiBufferSource(),
                            customTex, event.getPackedLight(), 1.0F, 1.0F, 1.0F
                    );
                } else if (outfit.customSlot() == CustomOutfitSlot.OUTER) {
                    SpyOutfitModel.getOuter(useSlim).renderFirstPersonArm(
                            event.getArm(), event.getPoseStack(), event.getMultiBufferSource(),
                            customTex, event.getPackedLight(), 1.0F, 1.0F, 1.0F
                    );
                }
            }
        }
    }
}
