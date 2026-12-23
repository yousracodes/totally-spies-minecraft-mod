package com.totallyspies.client;

import com.totallyspies.TotallySpies;
import com.totallyspies.gui.WoohpElevatorScreen;
import com.totallyspies.network.ModNetworking;
import com.totallyspies.network.WoohpElevatorActionPacket;
import com.totallyspies.registry.ModBlocks;
import com.totallyspies.world.ModDimensions;
import com.totallyspies.world.WoohpElevatorService;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Client-side controller for the WOOHP Pneumatic Elevator:
 * - Detects Jump (Up) and Sneak (Down) while standing inside the glass tube pad.
 * - Smoothly interpolates client vertical motion during an active tube ride for 60+ FPS zero-jitter flight.
 */
@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID, value = Dist.CLIENT)
public final class WoohpElevatorClient {
    private static boolean riding = false;
    private static double shaftX;
    private static double shaftZ;
    private static double targetY;

    private static boolean wasJumping = false;
    private static boolean wasSneaking = false;
    private static boolean wasOnPad = false;
    private static int inputCooldownTicks = 0;

    private WoohpElevatorClient() {
    }

    public static void openElevatorScreen(BlockPos padPos) {
        Minecraft.getInstance().setScreen(new WoohpElevatorScreen(padPos));
    }

    public static void handleRideSync(boolean active, double x, double z, double destY) {
        riding = active;
        shaftX = x;
        shaftZ = z;
        targetY = destY;
        WoohpElevatorService.setClientRiding(active);

        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            player.setNoGravity(active);
            player.fallDistance = 0.0F;
            if (!active) {
                player.setDeltaMovement(Vec3.ZERO);
                player.setPos(x, destY, z);
                inputCooldownTicks = 10;
            }
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            riding = false;
            WoohpElevatorService.setClientRiding(false);
            return;
        }

        if (inputCooldownTicks > 0) {
            inputCooldownTicks--;
        }

        // 1. Smoothly drive client position while riding inside the glass tube
        if (riding) {
            if (!mc.level.dimension().equals(ModDimensions.WOOHP_LEVEL)) {
                riding = false;
                WoohpElevatorService.setClientRiding(false);
                player.setNoGravity(false);
                return;
            }
            double diff = targetY - player.getY();
            player.setNoGravity(true);
            player.fallDistance = 0.0F;
            if (Math.abs(diff) <= WoohpElevatorService.RIDE_SPEED + 0.12D) {
                player.setPos(shaftX, targetY, shaftZ);
                player.setDeltaMovement(Vec3.ZERO);
            } else {
                double stepY = Math.signum(diff) * WoohpElevatorService.RIDE_SPEED;
                player.setPos(shaftX, player.getY() + stepY, shaftZ);
                player.setDeltaMovement(0.0D, stepY, 0.0D);
            }
            wasJumping = player.input.jumping;
            wasSneaking = player.input.shiftKeyDown;
            return;
        }

        // 2. Detect standing inside the WOOHP glass elevator pad for intuitive Jump = Up / Sneak = Down
        if (mc.screen != null || !mc.level.dimension().equals(ModDimensions.WOOHP_LEVEL)) {
            wasOnPad = false;
            wasJumping = false;
            wasSneaking = false;
            return;
        }

        BlockPos belowPos = player.blockPosition().below();
        BlockPos feetPos = player.blockPosition();
        BlockPos padPos = null;
        if (mc.level.getBlockState(belowPos).is(ModBlocks.WOOHP_TUBE_PAD.get())) {
            padPos = belowPos;
        } else if (mc.level.getBlockState(feetPos).is(ModBlocks.WOOHP_TUBE_PAD.get())) {
            padPos = feetPos;
        }

        if (padPos == null) {
            wasOnPad = false;
            wasJumping = player.input.jumping;
            wasSneaking = player.input.shiftKeyDown;
            return;
        }

        // Show subtle one-time hint when stepping into the elevator
        if (!wasOnPad) {
            wasOnPad = true;
            player.displayClientMessage(
                    Component.literal("WOOHP Elevator: [Space] Up • [Shift] Down • [Right-Click] Floor Menu")
                            .withStyle(ChatFormatting.AQUA),
                    true
            );
        }

        boolean jumping = player.input.jumping;
        boolean sneaking = player.input.shiftKeyDown;

        if (inputCooldownTicks == 0) {
            if (jumping && !wasJumping) {
                inputCooldownTicks = 10;
                ModNetworking.CHANNEL.sendToServer(new WoohpElevatorActionPacket(WoohpElevatorService.ACTION_UP, padPos));
            } else if (sneaking && !wasSneaking) {
                inputCooldownTicks = 10;
                ModNetworking.CHANNEL.sendToServer(new WoohpElevatorActionPacket(WoohpElevatorService.ACTION_DOWN, padPos));
            }
        }

        wasJumping = jumping;
        wasSneaking = sneaking;
    }
}
