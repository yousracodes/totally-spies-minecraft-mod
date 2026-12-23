package com.totallyspies.world;

import com.totallyspies.TotallySpies;
import com.totallyspies.network.ModNetworking;
import com.totallyspies.network.WoohpElevatorRideSyncPacket;
import com.totallyspies.registry.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Drives smooth, show-accurate vertical rides inside the WOOHP glass pneumatic elevator shaft.
 * Works with Jump (Up), Sneak (Down), and the 1-click Floor Selector GUI.
 */
@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID)
public final class WoohpElevatorService {
    public static final int ACTION_DOWN = -1;
    public static final int ACTION_UP = -2;
    public static final int ACTION_RETURN_FIELD = -3;

    public static final int[] FLOOR_YS = {
            WoohpHeadquartersBuilder.SUB_LEVEL_Y + 1,
            WoohpHeadquartersBuilder.FLOOR_0_Y + 1,
            WoohpHeadquartersBuilder.FLOOR_1_Y + 1,
            WoohpHeadquartersBuilder.FLOOR_2_Y + 1,
            WoohpHeadquartersBuilder.ROOF_Y + 1
    };

    public static final String[] FLOOR_CODES = {"B1", "0", "1", "2", "R"};

    public static final String[] FLOOR_NAMES = {
            "Sub-Level B1 — Containment Vault & Vehicle Bay",
            "Floor 0 — Arrival Lobby & Holodeck",
            "Floor 1 — Gadget Lab & Suit Locker",
            "Floor 2 — Jerry's Office & Mission Control",
            "Roof — Helipad & Spy Jet"
    };

    public static final double RIDE_SPEED = 0.72D; // blocks per tick (~14.4 blocks/sec)
    private static final int MAX_RIDE_TICKS = 90;

    private record RideState(double shaftX, double shaftZ, double targetY, int targetFloorIndex, int ticksElapsed) {
        RideState nextTick() {
            return new RideState(shaftX, shaftZ, targetY, targetFloorIndex, ticksElapsed + 1);
        }
    }

    private static final Map<UUID, RideState> ACTIVE_SERVER_RIDES = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> DAMAGE_GRACE_UNTIL_TICK = new ConcurrentHashMap<>();
    private static volatile boolean clientRiding = false;

    private WoohpElevatorService() {
    }

    public static int getNearestFloorIndex(double y) {
        int bestIdx = 0;
        double bestDiff = Double.MAX_VALUE;
        for (int i = 0; i < FLOOR_YS.length; i++) {
            double diff = Math.abs(y - FLOOR_YS[i]);
            if (diff < bestDiff) {
                bestDiff = diff;
                bestIdx = i;
            }
        }
        return bestIdx;
    }

    public static boolean isRiding(Entity entity) {
        if (!(entity instanceof Player player)) {
            return false;
        }
        if (player.level().isClientSide) {
            return clientRiding;
        }
        return ACTIVE_SERVER_RIDES.containsKey(player.getUUID());
    }

    public static void setClientRiding(boolean riding) {
        clientRiding = riding;
    }

    public static void handleAction(ServerPlayer player, int actionOrFloor, BlockPos padPos) {
        if (player == null || !(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (actionOrFloor == ACTION_RETURN_FIELD) {
            stopRide(player, false);
            WoohpTeleportService.executeTeleport(player, false);
            return;
        }
        if (!serverLevel.dimension().equals(ModDimensions.WOOHP_LEVEL)) {
            WoohpTeleportService.executeTeleport(player, false);
            return;
        }
        if (ACTIVE_SERVER_RIDES.containsKey(player.getUUID())) {
            return; // already riding
        }

        // Verify the pad is a real WOOHP tube pad and player is close to it
        if (!serverLevel.getBlockState(padPos).is(ModBlocks.WOOHP_TUBE_PAD.get())
                || player.distanceToSqr(padPos.getX() + 0.5D, padPos.getY() + 1.0D, padPos.getZ() + 0.5D) > 25.0D) {
            return;
        }

        int currentIdx = getNearestFloorIndex(player.getY());
        int targetIdx;
        if (actionOrFloor == ACTION_UP) {
            if (currentIdx >= FLOOR_YS.length - 1) {
                player.displayClientMessage(Component.literal("WOOHP Tube: Already at top floor (Roof).")
                        .withStyle(ChatFormatting.YELLOW), true);
                return;
            }
            targetIdx = currentIdx + 1;
        } else if (actionOrFloor == ACTION_DOWN) {
            if (currentIdx <= 0) {
                player.displayClientMessage(Component.literal("WOOHP Tube: Already at lowest floor (Sub-Level B1).")
                        .withStyle(ChatFormatting.YELLOW), true);
                return;
            }
            targetIdx = currentIdx - 1;
        } else if (actionOrFloor >= 0 && actionOrFloor < FLOOR_YS.length) {
            targetIdx = actionOrFloor;
        } else {
            return;
        }

        double targetY = FLOOR_YS[targetIdx];
        if (Math.abs(player.getY() - targetY) < 0.75D) {
            player.displayClientMessage(Component.literal("Already on " + FLOOR_NAMES[targetIdx])
                    .withStyle(ChatFormatting.AQUA), true);
            return;
        }

        double shaftX = padPos.getX() + 0.5D;
        double shaftZ = padPos.getZ() + 0.5D;
        boolean goingUp = targetY > player.getY();

        player.stopRiding();
        player.setNoGravity(true);
        player.fallDistance = 0.0F;
        player.setDeltaMovement(0.0D, goingUp ? RIDE_SPEED : -RIDE_SPEED, 0.0D);
        player.hurtMarked = true;

        ACTIVE_SERVER_RIDES.put(player.getUUID(), new RideState(shaftX, shaftZ, targetY, targetIdx, 0));
        ModNetworking.CHANNEL.send(
                PacketDistributor.PLAYER.with(() -> player),
                new WoohpElevatorRideSyncPacket(true, shaftX, shaftZ, targetY)
        );

        serverLevel.playSound(null, padPos, SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 0.45F, goingUp ? 1.6F : 1.15F);
        serverLevel.sendParticles(ParticleTypes.END_ROD, shaftX, player.getY() + 0.8D, shaftZ, 12, 0.25D, 0.4D, 0.25D, 0.04D);
        player.displayClientMessage(Component.literal((goingUp ? "▲ " : "▼ ") + "Riding to " + FLOOR_NAMES[targetIdx])
                .withStyle(ChatFormatting.LIGHT_PURPLE), true);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.side.isClient()) {
            return;
        }
        if (!(event.player instanceof ServerPlayer player)) {
            return;
        }
        RideState ride = ACTIVE_SERVER_RIDES.get(player.getUUID());
        if (ride == null) {
            return;
        }

        if (!player.isAlive() || !player.level().dimension().equals(ModDimensions.WOOHP_LEVEL)) {
            stopRide(player, false);
            return;
        }

        double currentY = player.getY();
        double diff = ride.targetY() - currentY;
        player.resetFallDistance();
        player.setNoGravity(true);

        if (Math.abs(diff) <= RIDE_SPEED + 0.12D || ride.ticksElapsed() >= MAX_RIDE_TICKS) {
            // Smooth arrival!
            player.setDeltaMovement(Vec3.ZERO);
            player.resetFallDistance();
            DAMAGE_GRACE_UNTIL_TICK.put(player.getUUID(), player.serverLevel().getGameTime() + 25L);
            player.teleportTo(player.serverLevel(), ride.shaftX(), ride.targetY(), ride.shaftZ(), player.getYRot(), player.getXRot());
            player.resetFallDistance();
            stopRide(player, true);

            ServerLevel serverLevel = player.serverLevel();
            BlockPos destPos = BlockPos.containing(ride.shaftX(), ride.targetY(), ride.shaftZ());
            serverLevel.playSound(null, destPos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.75F, 1.5F);
            serverLevel.playSound(null, destPos, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.35F, 1.8F);
            serverLevel.sendParticles(ParticleTypes.END_ROD, ride.shaftX(), ride.targetY() + 0.9D, ride.shaftZ(), 16, 0.3D, 0.5D, 0.3D, 0.04D);
            player.displayClientMessage(Component.literal("WOOHP Tube: " + FLOOR_NAMES[ride.targetFloorIndex()])
                    .withStyle(ChatFormatting.AQUA), true);
            return;
        }

        double stepY = Math.signum(diff) * RIDE_SPEED;
        double nextY = currentY + stepY;
        player.setPos(ride.shaftX(), nextY, ride.shaftZ());
        player.setDeltaMovement(0.0D, stepY, 0.0D);
        player.hurtMarked = true;

        // Swirling pneumatic tube particles around the player inside the glass shaft
        ServerLevel serverLevel = player.serverLevel();
        double angle = ride.ticksElapsed() * 0.9D;
        double px = ride.shaftX() + Math.cos(angle) * 0.45D;
        double pz = ride.shaftZ() + Math.sin(angle) * 0.45D;
        serverLevel.sendParticles(ParticleTypes.END_ROD, px, nextY + 0.6D, pz, 1, 0.0D, -stepY * 0.15D, 0.0D, 0.01D);
        if (ride.ticksElapsed() % 2 == 0) {
            serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, ride.shaftX(), nextY + 0.3D, ride.shaftZ(), 2, 0.28D, 0.2D, 0.28D, 0.02D);
        }

        ACTIVE_SERVER_RIDES.put(player.getUUID(), ride.nextTick());
    }

    private static void stopRide(ServerPlayer player, boolean sendSync) {
        RideState removed = ACTIVE_SERVER_RIDES.remove(player.getUUID());
        player.setNoGravity(false);
        player.fallDistance = 0.0F;
        if (sendSync && removed != null) {
            ModNetworking.CHANNEL.send(
                    PacketDistributor.PLAYER.with(() -> player),
                    new WoohpElevatorRideSyncPacket(false, removed.shaftX(), removed.shaftZ(), removed.targetY())
            );
        }
    }

    private static boolean hasElevatorProtection(Entity entity) {
        if (!(entity instanceof ServerPlayer player)) {
            return false;
        }
        if (ACTIVE_SERVER_RIDES.containsKey(player.getUUID())) {
            return true;
        }
        Long graceUntil = DAMAGE_GRACE_UNTIL_TICK.get(player.getUUID());
        if (graceUntil != null) {
            if (player.serverLevel().getGameTime() <= graceUntil) {
                return true;
            }
            DAMAGE_GRACE_UNTIL_TICK.remove(player.getUUID());
        }
        return false;
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        if (hasElevatorProtection(event.getEntity())) {
            event.setDistance(0.0F);
            event.setDamageMultiplier(0.0F);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        if (hasElevatorProtection(event.getEntity())
                && (event.getSource().is(DamageTypes.FALL) || event.getSource().is(DamageTypes.IN_WALL))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            DAMAGE_GRACE_UNTIL_TICK.remove(player.getUUID());
            stopRide(player, false);
        }
    }

    @SubscribeEvent
    public static void onDimChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            stopRide(player, true);
        }
    }
}
