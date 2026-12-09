package com.totallyspies.client;

import com.totallyspies.TotallySpies;
import com.totallyspies.item.IronFistItem;
import com.totallyspies.network.LaunchIronFistPacket;
import com.totallyspies.network.ModNetworking;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Sends a launch packet when the player left-clicks air (aiming at distant mobs). */
@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID, value = Dist.CLIENT)
public final class IronFistClientEvents {
    private IronFistClientEvents() {
    }

    @SubscribeEvent
    public static void onLeftClickEmpty(PlayerInteractEvent.LeftClickEmpty event) {
        Player player = event.getEntity();
        if (!IronFistItem.canLaunchFromAttack(player)) {
            return;
        }
        ModNetworking.CHANNEL.sendToServer(new LaunchIronFistPacket());
    }
}
