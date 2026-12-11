package com.totallyspies.movement;

import com.totallyspies.TotallySpies;
import com.totallyspies.item.JetpackData;
import com.totallyspies.item.JetpackItem;
import com.totallyspies.network.ModNetworking;
import com.totallyspies.network.SyncJetpackStatePacket;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID)
public final class JetpackFlightHandler {
    private static final int FUEL_FLUSH_INTERVAL = 20;

    private static final Map<UUID, Boolean> THRUST_INPUTS = new ConcurrentHashMap<>();
    private static final Map<UUID, Byte> SYNCED_STATE = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> PENDING_FUEL_DRAIN = new ConcurrentHashMap<>();

    private JetpackFlightHandler() {
    }

    public static void setThrustInput(ServerPlayer player, boolean holdingJump, float forward, float strafe) {
        THRUST_INPUTS.put(player.getUUID(), holdingJump);
    }

    /**
     * Client-side flight velocity calculation for responsive local movement
     * (holding Forward [Z/W] + Space works simultaneously with zero rubberbanding).
     */
    public static void applyClientFlightMotion(Player player, float forward, float strafe, boolean holdingJump, boolean sprinting) {
        ItemStack stack = JetpackItem.getWornStack(player);
        if (stack.isEmpty() || !JetpackData.isFlightModeEnabled(stack)) {
            return;
        }
        if (player.isSpectator() || player.isSleeping() || player.getAbilities().flying) {
            return;
        }
        boolean hasFuel = player.isCreative() || JetpackData.hasAnyFuelAvailable(stack);
        if (!hasFuel) {
            return;
        }

        Vec3 motion = player.getDeltaMovement();
        float yawRad = player.getYRot() * ((float) Math.PI / 180.0F);
        double forwardX = -Math.sin(yawRad);
        double forwardZ = Math.cos(yawRad);
        double leftX = Math.cos(yawRad);
        double leftZ = Math.sin(yawRad);

        if (holdingJump) {
            double nextY = Math.min(0.62D, Math.max(motion.y + 0.13D, 0.20D));
            double accel = sprinting ? 0.12D : 0.085D;
            double maxHoriz = sprinting ? 0.95D : 0.68D;

            double wishX = forwardX * forward + leftX * strafe;
            double wishZ = forwardZ * forward + leftZ * strafe;
            double wishLen = Math.hypot(wishX, wishZ);
            if (wishLen > 1.0D) {
                wishX /= wishLen;
                wishZ /= wishLen;
            }

            double nextX = motion.x * 0.92D + wishX * accel;
            double nextZ = motion.z * 0.92D + wishZ * accel;
            double horizLen = Math.hypot(nextX, nextZ);
            if (horizLen > maxHoriz) {
                double scale = maxHoriz / horizLen;
                nextX *= scale;
                nextZ *= scale;
            }

            player.setDeltaMovement(nextX, nextY, nextZ);
            player.fallDistance = 0.0F;
        } else if (!player.onGround()) {
            double nextY = Math.max(motion.y, -0.32D);
            double accel = 0.055D;
            double maxHoriz = 0.65D;

            double wishX = forwardX * forward + leftX * strafe;
            double wishZ = forwardZ * forward + leftZ * strafe;
            double wishLen = Math.hypot(wishX, wishZ);
            if (wishLen > 1.0D) {
                wishX /= wishLen;
                wishZ /= wishLen;
            }

            double nextX = motion.x * 0.95D + wishX * accel;
            double nextZ = motion.z * 0.95D + wishZ * accel;
            double horizLen = Math.hypot(nextX, nextZ);
            if (horizLen > maxHoriz) {
                double scale = maxHoriz / horizLen;
                nextX *= scale;
                nextZ *= scale;
            }

            player.setDeltaMovement(nextX, nextY, nextZ);
            player.fallDistance = 0.0F;
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) {
            return;
        }
        if (!(event.player instanceof ServerPlayer player)) {
            return;
        }

        UUID id = player.getUUID();
        ItemStack stack = JetpackItem.getWornStack(player);
        boolean wearing = !stack.isEmpty();
        boolean flightMode = wearing && JetpackData.isFlightModeEnabled(stack);
        boolean holdingJump = Boolean.TRUE.equals(THRUST_INPUTS.get(id));
        boolean thrusting = false;

        if (flightMode && !player.isSpectator() && !player.isSleeping() && !player.getAbilities().flying) {
            if (holdingJump) {
                boolean hasFuel = player.isCreative() || consumeBatchedFuel(id, stack);
                if (hasFuel) {
                    thrusting = true;
                    player.fallDistance = 0.0F;

                    if (player.tickCount % 8 == 0) {
                        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                                SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.28F,
                                1.45F + player.getRandom().nextFloat() * 0.25F);
                    }
                } else if (player.tickCount % 40 == 0) {
                    player.displayClientMessage(
                            Component.translatable("message.totallyspies.jetpack.no_fuel").withStyle(ChatFormatting.RED),
                            true
                    );
                    player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 0.5F, 1.2F);
                }
            } else {
                flushPendingFuel(id, stack);
                if (!player.onGround() && (player.isCreative() || JetpackData.hasAnyFuelAvailable(stack))) {
                    player.fallDistance = 0.0F;
                }
            }
        } else if (wearing) {
            flushPendingFuel(id, stack);
        } else {
            PENDING_FUEL_DRAIN.remove(id);
        }

        byte stateCode = (byte) ((flightMode ? 1 : 0) | (thrusting ? 2 : 0));
        Byte previous = SYNCED_STATE.get(id);
        if (previous == null || previous != stateCode) {
            SYNCED_STATE.put(id, stateCode);
            ModNetworking.CHANNEL.send(
                    PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                    new SyncJetpackStatePacket(player.getId(), flightMode, thrusting)
            );
        }
    }

    /**
     * Batches fuel NBT writes to once per second (20 ticks) so Minecraft does not re-serialize
     * and broadcast the entire 54-slot backpack NBT on every tick while flying.
     */
    private static boolean consumeBatchedFuel(UUID playerId, ItemStack stack) {
        int pending = PENDING_FUEL_DRAIN.getOrDefault(playerId, 0) + 1;
        int currentTicks = JetpackData.getFuelTicks(stack);

        if (currentTicks >= pending) {
            if (pending >= FUEL_FLUSH_INTERVAL) {
                JetpackData.setFuelTicks(stack, currentTicks - pending);
                PENDING_FUEL_DRAIN.remove(playerId);
            } else {
                PENDING_FUEL_DRAIN.put(playerId, pending);
            }
            return true;
        }

        // Need to burn the next coal item from the fuel slot
        PENDING_FUEL_DRAIN.remove(playerId);
        return JetpackData.consumeFuelTicks(stack, pending);
    }

    private static void flushPendingFuel(UUID playerId, ItemStack stack) {
        Integer pending = PENDING_FUEL_DRAIN.remove(playerId);
        if (pending != null && pending > 0 && !stack.isEmpty()) {
            JetpackData.consumeFuelTicks(stack, pending);
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer tracker && event.getTarget() instanceof Player target) {
            Byte state = SYNCED_STATE.get(target.getUUID());
            if (state != null && state != 0) {
                ModNetworking.CHANNEL.send(
                        PacketDistributor.PLAYER.with(() -> tracker),
                        new SyncJetpackStatePacket(target.getId(), (state & 1) != 0, (state & 2) != 0)
                );
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        ItemStack stack = JetpackItem.getWornStack(event.getEntity());
        flushPendingFuel(id, stack);
        THRUST_INPUTS.remove(id);
        SYNCED_STATE.remove(id);
    }
}
