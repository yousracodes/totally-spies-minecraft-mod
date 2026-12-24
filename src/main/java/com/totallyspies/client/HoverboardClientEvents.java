package com.totallyspies.client;

import com.totallyspies.TotallySpies;
import com.totallyspies.entity.AntigravityMotorcycleEntity;
import com.totallyspies.entity.HoverboardEntity;
import com.totallyspies.network.HoverboardInputPacket;
import com.totallyspies.network.ModNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID, value = Dist.CLIENT)
public final class HoverboardClientEvents {
    private static final float MOTORCYCLE_TURN_DEGREES = 5.0F;
    /** Well under the server's 10-tick input timeout in HoverboardEntity / AntigravityMotorcycleEntity. */
    private static final int KEEPALIVE_TICKS = 5;

    private static int lastVehicleId = -1;
    private static float lastForward;
    private static float lastStrafe;
    private static boolean lastJump;
    private static boolean lastBoost;
    private static int ticksSinceSent;

    private HoverboardClientEvents() {
    }

    @SubscribeEvent
    public static void input(MovementInputUpdateEvent event) {
        net.minecraft.world.entity.Entity vehicle = event.getEntity().getVehicle();
        if (vehicle instanceof HoverboardEntity || vehicle instanceof AntigravityMotorcycleEntity) {
            Input input = event.getInput();
            boolean inGame = Minecraft.getInstance().screen == null;
            if (vehicle instanceof AntigravityMotorcycleEntity && inGame) {
                // Left/right steer the motorcycle instead of sliding sideways: turn the rider (and the camera),
                // and the bike follows the rider's heading. Only yRot changes, so the camera eases into the turn.
                float turn = input.leftImpulse * MOTORCYCLE_TURN_DEGREES;
                event.getEntity().setYRot(event.getEntity().getYRot() - turn);
                event.getEntity().setYHeadRot(event.getEntity().getYHeadRot() - turn);
                input.leftImpulse = 0.0F;
            }
            float forward = inGame ? input.forwardImpulse : 0.0F;
            float strafe = inGame ? input.leftImpulse : 0.0F;
            boolean jump = inGame && input.jumping;
            boolean boost = inGame && Minecraft.getInstance().options.keySprint.isDown();
            // Send on change, plus a periodic refresh: the server treats input older than 10 ticks as released.
            ticksSinceSent++;
            if (vehicle.getId() != lastVehicleId || forward != lastForward || strafe != lastStrafe
                    || jump != lastJump || boost != lastBoost || ticksSinceSent >= KEEPALIVE_TICKS) {
                ModNetworking.CHANNEL.sendToServer(new HoverboardInputPacket(vehicle.getId(), forward, strafe, jump, boost));
                lastVehicleId = vehicle.getId();
                lastForward = forward;
                lastStrafe = strafe;
                lastJump = jump;
                lastBoost = boost;
                ticksSinceSent = 0;
            }
        } else {
            lastVehicleId = -1;
        }
    }
}
