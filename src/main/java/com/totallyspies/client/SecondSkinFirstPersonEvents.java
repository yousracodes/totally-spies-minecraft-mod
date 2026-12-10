package com.totallyspies.client;

import com.totallyspies.TotallySpies;
import com.totallyspies.item.SecondSkinItem;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderArmEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Renders the translucent baby-pink Second Skin sleeve over the player's first-person arm.
 */
@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID, value = Dist.CLIENT)
public final class SecondSkinFirstPersonEvents {
    private SecondSkinFirstPersonEvents() {
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void renderArm(RenderArmEvent event) {
        AbstractClientPlayer player = event.getPlayer();
        if (event.isCanceled() || player.isSpectator() || player.isInvisible() || !SecondSkinItem.isWearing(player)) {
            return;
        }

        boolean useSlim = "slim".equals(player.getModelName());
        SecondSkinModel.get(useSlim).renderFirstPersonArm(
                event.getArm(),
                event.getPoseStack(),
                event.getMultiBufferSource(),
                event.getPackedLight()
        );
    }
}
