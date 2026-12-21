package com.totallyspies.client;

import com.totallyspies.TotallySpies;
import com.totallyspies.entity.HairbrushGrappleEntity;
import com.totallyspies.item.HairbrushItem;
import com.totallyspies.network.HairbrushGrappleInputPacket;
import com.totallyspies.network.ModNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Syncs Right-click vertical reeling and WASD/ZQSD slide-swing inputs from the client
 * while the player is latched onto a block with the Pink Hairbrush.
 */
@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID, value = Dist.CLIENT)
public final class HairbrushClientEvents {
    private static boolean lastReelUp;
    private static float lastForward;
    private static float lastStrafe;
    private static int heartbeatTicks;

    private HairbrushClientEvents() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.isPaused()) {
            return;
        }

        HairbrushGrappleEntity hook = HairbrushGrappleEntity.getActiveHook(player);
        if (hook == null || !hook.isLatchedToBlock()) {
            heartbeatTicks = 0;
            return;
        }

        boolean reelUp = HairbrushItem.isReelingUp(player);
        float forward = player.input.forwardImpulse;
        float strafe = player.input.leftImpulse;

        hook.setPlayerInput(reelUp, forward, strafe);

        boolean changed = reelUp != lastReelUp
                || Math.abs(forward - lastForward) > 0.01F
                || Math.abs(strafe - lastStrafe) > 0.01F;

        if (changed || ++heartbeatTicks >= 4) {
            lastReelUp = reelUp;
            lastForward = forward;
            lastStrafe = strafe;
            heartbeatTicks = 0;
            ModNetworking.CHANNEL.sendToServer(new HairbrushGrappleInputPacket(reelUp, forward, strafe));
        }
    }
}
