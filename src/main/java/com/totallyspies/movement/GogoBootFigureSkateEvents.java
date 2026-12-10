package com.totallyspies.movement;

import com.totallyspies.TotallySpies;
import com.totallyspies.item.GogoBootFigureSkateItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID)
public final class GogoBootFigureSkateEvents {
    public static final double WALK_SKATE_SPEED = 0.68D;
    public static final double SPRINT_SKATE_SPEED = 1.08D;
    public static final double MIN_SKATE_SPEED = 0.34D;
    public static final double ACCEL_PER_TICK = 0.14D;
    public static final double CARVE_RETENTION = 0.94D;
    public static final double CARVE_TURN_DOT_THRESHOLD = 0.90D;
    public static final double HOCKEY_STOP_DAMPING = 0.52D;
    public static final double GLIDE_DAMPING = 0.86D;

    private static final UUID ICE_SPEED_MODIFIER_UUID =
            UUID.fromString("9d5a3b2c-7e41-4c8d-b219-6f8e2a104c73");
    private static final AttributeModifier ICE_SPEED_MODIFIER = new AttributeModifier(
            ICE_SPEED_MODIFIER_UUID,
            "Gogo Boot Figure Skate ice speed",
            0.65D,
            AttributeModifier.Operation.MULTIPLY_TOTAL
    );

    private GogoBootFigureSkateEvents() {
    }

    public static boolean isWearingSkates(Player player) {
        return player.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof GogoBootFigureSkateItem;
    }

    public static boolean isOnIce(Player player) {
        BlockPos below = BlockPos.containing(player.getX(), player.getBoundingBox().minY - 0.500001D, player.getZ());
        if (player.level().getBlockState(below).is(BlockTags.ICE)) {
            return true;
        }
        BlockPos feet = BlockPos.containing(player.getX(), player.getBoundingBox().minY - 0.15D, player.getZ());
        return player.level().getBlockState(feet).is(BlockTags.ICE);
    }

    public static boolean canSkate(Player player) {
        return isWearingSkates(player)
                && player.isAlive()
                && player.onGround()
                && !player.isSpectator()
                && !player.isPassenger()
                && !player.getAbilities().flying
                && !player.isFallFlying()
                && !player.isInWaterOrBubble()
                && !player.isInLava()
                && isOnIce(player);
    }

    /**
     * Applies one tick of figure-skate propulsion, rapid carving turns, or hockey-stop braking.
     * Returns true if a sharp carving turn was executed on this tick.
     */
    public static boolean applySkatingStep(Player player, float forwardInput, float strafeInput) {
        Vec3 motion = player.getDeltaMovement();
        double vx = motion.x;
        double vz = motion.z;
        double currentSpeed = Math.hypot(vx, vz);

        if (player.isShiftKeyDown()) {
            double nextVx = vx * HOCKEY_STOP_DAMPING;
            double nextVz = vz * HOCKEY_STOP_DAMPING;
            if (Math.hypot(nextVx, nextVz) < 0.02D) {
                nextVx = 0.0D;
                nextVz = 0.0D;
            }
            player.setDeltaMovement(nextVx, motion.y, nextVz);
            if (currentSpeed > 0.25D) {
                spawnIceSpray(player, 6);
                if (player.tickCount % 5 == 0) {
                    player.level().playSound(player, player.blockPosition(),
                            SoundEvents.POWDER_SNOW_STEP, SoundSource.PLAYERS, 0.65F, 1.55F);
                }
            }
            return false;
        }

        boolean hasInput = Math.abs(forwardInput) > 0.01F || Math.abs(strafeInput) > 0.01F;
        if (!hasInput) {
            double nextVx = vx * GLIDE_DAMPING;
            double nextVz = vz * GLIDE_DAMPING;
            if (Math.hypot(nextVx, nextVz) < 0.02D) {
                nextVx = 0.0D;
                nextVz = 0.0D;
            }
            player.setDeltaMovement(nextVx, motion.y, nextVz);
            return false;
        }

        double yawRad = Math.toRadians(player.getYRot());
        double sin = Math.sin(yawRad);
        double cos = Math.cos(yawRad);
        double rawX = strafeInput * cos - forwardInput * sin;
        double rawZ = forwardInput * cos + strafeInput * sin;
        double rawLen = Math.hypot(rawX, rawZ);
        if (rawLen < 1.0E-6D) {
            return false;
        }
        double dirX = rawX / rawLen;
        double dirZ = rawZ / rawLen;

        double targetSpeed = player.isSprinting() ? SPRINT_SKATE_SPEED : WALK_SKATE_SPEED;
        boolean sharpTurn = false;
        double nextSpeed;
        double nextDirX = dirX;
        double nextDirZ = dirZ;

        if (currentSpeed > 0.08D) {
            double dot = (vx * dirX + vz * dirZ) / currentSpeed;
            if (dot < CARVE_TURN_DOT_THRESHOLD) {
                // Rapid figure-skate carve: immediately redirect momentum into the new heading
                // while retaining nearly all skating speed instead of drifting on ice.
                sharpTurn = true;
                nextSpeed = Math.min(targetSpeed, Math.max(currentSpeed * CARVE_RETENTION, MIN_SKATE_SPEED));
                double blendX = (vx / currentSpeed) * 0.12D + dirX * 0.88D;
                double blendZ = (vz / currentSpeed) * 0.12D + dirZ * 0.88D;
                double blendLen = Math.hypot(blendX, blendZ);
                if (blendLen > 1.0E-5D) {
                    nextDirX = blendX / blendLen;
                    nextDirZ = blendZ / blendLen;
                }
                spawnIceSpray(player, 5);
                if (player.tickCount % 4 == 0) {
                    player.level().playSound(player, player.blockPosition(),
                            SoundEvents.GLASS_HIT, SoundSource.PLAYERS, 0.35F, 1.85F);
                }
            } else {
                nextSpeed = Math.min(targetSpeed, Math.max(currentSpeed, MIN_SKATE_SPEED) + ACCEL_PER_TICK);
                double blendX = (vx / currentSpeed) * 0.15D + dirX * 0.85D;
                double blendZ = (vz / currentSpeed) * 0.15D + dirZ * 0.85D;
                double blendLen = Math.hypot(blendX, blendZ);
                if (blendLen > 1.0E-5D) {
                    nextDirX = blendX / blendLen;
                    nextDirZ = blendZ / blendLen;
                }
            }
        } else {
            nextSpeed = Math.min(targetSpeed, MIN_SKATE_SPEED);
        }

        player.setDeltaMovement(nextDirX * nextSpeed, motion.y, nextDirZ * nextSpeed);

        if (nextSpeed > 0.45D && player.tickCount % 2 == 0) {
            spawnIceSpray(player, 2);
        }

        return sharpTurn;
    }

    @SubscribeEvent
    public static void playerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.START) {
            return;
        }
        Player player = event.player;
        boolean skating = canSkate(player);

        if (!player.level().isClientSide) {
            updateSpeedAttribute(player, skating);
            return;
        }

        if (skating && player.isLocalPlayer()) {
            applySkatingStep(player, player.zza, player.xxa);
        }
    }

    @SubscribeEvent
    public static void leave(EntityLeaveLevelEvent event) {
        if (event.getEntity() instanceof Player player && !player.level().isClientSide) {
            updateSpeedAttribute(player, false);
        }
    }

    @SubscribeEvent
    public static void clonePlayer(PlayerEvent.Clone event) {
        updateSpeedAttribute(event.getOriginal(), false);
        updateSpeedAttribute(event.getEntity(), false);
    }

    private static void updateSpeedAttribute(Player player, boolean active) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        boolean hasModifier = speed.getModifier(ICE_SPEED_MODIFIER_UUID) != null;
        if (active && !hasModifier) {
            speed.addTransientModifier(ICE_SPEED_MODIFIER);
        } else if (!active && hasModifier) {
            speed.removeModifier(ICE_SPEED_MODIFIER_UUID);
        }
    }

    private static void spawnIceSpray(Player player, int count) {
        if (!player.level().isClientSide) {
            return;
        }
        for (int i = 0; i < count; i++) {
            double ox = (player.getRandom().nextDouble() - 0.5D) * 0.5D;
            double oz = (player.getRandom().nextDouble() - 0.5D) * 0.5D;
            double vx = (player.getRandom().nextDouble() - 0.5D) * 0.14D;
            double vy = 0.04D + player.getRandom().nextDouble() * 0.08D;
            double vz = (player.getRandom().nextDouble() - 0.5D) * 0.14D;
            player.level().addParticle(
                    ParticleTypes.SNOWFLAKE,
                    player.getX() + ox,
                    player.getY() + 0.08D,
                    player.getZ() + oz,
                    vx, vy, vz
            );
        }
    }
}
