package com.totallyspies.movement;

import com.google.common.collect.MapMaker;
import com.totallyspies.item.SuctionBootsItem;
import net.minecraft.core.Direction;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Map;

/** Shared contact rules for server validation and local movement prediction. */
public final class SuctionBootsMovement {
    private static final String SAVED_GRAVITY = "totallyspies_suction_boots_previous_gravity";
    private static final double CONTACT_DISTANCE = 0.12D;
    private static final double ADHESION_SPEED = 0.08D;
    private static final int RELEASE_COOLDOWN = 8;
    // Minecraft compares entities by numeric ID. Client/server copies share that ID
    // in single-player, so weak identity keys must keep their runtime states apart.
    private static final Map<Player, State> STATES = new MapMaker().weakKeys().makeMap();

    private SuctionBootsMovement() {
    }

    public static boolean isWearingBoots(Player player) {
        return player.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof SuctionBootsItem;
    }

    @Nullable
    public static Direction getSurface(Player player) {
        State state = STATES.get(player);
        return state == null ? null : state.surface;
    }

    public static void setInput(Player player, float forward, float strafe, boolean jump, boolean release, boolean sprint) {
        if (!Float.isFinite(forward) || !Float.isFinite(strafe) || !isWearingBoots(player)) {
            return;
        }
        State state = STATES.computeIfAbsent(player, key -> new State());
        state.forward = Mth.clamp(forward, -1.0F, 1.0F);
        state.strafe = Mth.clamp(strafe, -1.0F, 1.0F);
        state.jump = jump;
        state.release = release;
        state.sprint = sprint;
        state.lastInputTick = player.level().getGameTime();
    }

    /** Called once per tick, on the server and on the controlling client. */
    public static void tick(Player player) {
        State state = STATES.get(player);
        if (state == null) {
            return;
        }
        if (state.cooldown > 0) {
            --state.cooldown;
        }
        if (player.level().getGameTime() - state.lastInputTick > 10L) {
            state.forward = 0.0F;
            state.strafe = 0.0F;
            state.jump = false;
            state.sprint = false;
            state.release = false;
        }

        if (!canAttach(player) || state.release || player.isShiftKeyDown()) {
            detach(player, state);
            return;
        }
        if (state.cooldown > 0) {
            return;
        }

        Direction previous = state.surface;
        Direction surface = findSurface(player, state);
        if (surface == null) {
            detach(player, state);
            return;
        }
        // A held jump used to reach a wall/ceiling must be released before jumping off.
        if (previous != null && state.jump && !state.wasJumping) {
            detach(player, state);
            player.setDeltaMovement(Vec3.atLowerCornerOf(surface.getNormal()).scale(-0.35D).add(0.0D, 0.2D, 0.0D));
            player.hurtMarked = true;
            state.wasJumping = true;
            return;
        }
        if (previous == null) {
            player.getPersistentData().putBoolean(SAVED_GRAVITY, player.isNoGravity());
        }
        state.surface = surface;
        state.wasJumping = state.jump;
        player.setNoGravity(true);
        player.fallDistance = 0.0F;
        if (player.level().isClientSide) {
            double speed = Mth.clamp(player.getAttributeValue(Attributes.MOVEMENT_SPEED) * 1.8D, 0.0D, 0.36D);
            if (state.sprint && (player.getFoodData().getFoodLevel() > 6 || player.getAbilities().mayfly)) {
                speed *= 1.3D;
            }
            if (player.isUsingItem()) {
                speed *= 0.2D;
            }
            player.setDeltaMovement(surfaceVelocity(surface, player.getYRot(), state.forward, state.strafe, speed));
        } else {
            // Player positions arrive through vanilla's collision-checked movement packets.
            // Moving again here would apply the same input twice on a dedicated server.
            player.setDeltaMovement(Vec3.ZERO);
        }
    }

    public static Vec3 surfaceVelocity(Direction surface, float yaw, float forward, float strafe, double speed) {
        Vec3 normal = Vec3.atLowerCornerOf(surface.getNormal());
        Vec3 movement;
        if (surface == Direction.UP) {
            movement = horizontalInput(yaw, forward, strafe);
        } else {
            Vec3 up = new Vec3(0.0D, 1.0D, 0.0D);
            movement = up.scale(forward).add(up.cross(normal).scale(strafe));
        }
        if (movement.lengthSqr() > 1.0D) {
            movement = movement.normalize();
        }
        return movement.scale(speed).add(normal.scale(ADHESION_SPEED));
    }

    /** Probes only block collision shapes; entities, water and decorative plants cannot support suction. */
    public static boolean hasSupport(Player player, Direction direction) {
        AABB box = player.getBoundingBox().deflate(0.02D);
        AABB probe = switch (direction) {
            case EAST -> new AABB(box.maxX, box.minY, box.minZ, box.maxX + CONTACT_DISTANCE + 0.02D, box.maxY, box.maxZ);
            case WEST -> new AABB(box.minX - CONTACT_DISTANCE - 0.02D, box.minY, box.minZ, box.minX, box.maxY, box.maxZ);
            case UP -> new AABB(box.minX, box.maxY, box.minZ, box.maxX, box.maxY + CONTACT_DISTANCE + 0.02D, box.maxZ);
            case DOWN -> new AABB(box.minX, box.minY - CONTACT_DISTANCE - 0.02D, box.minZ, box.maxX, box.minY, box.maxZ);
            case SOUTH -> new AABB(box.minX, box.minY, box.maxZ, box.maxX, box.maxY, box.maxZ + CONTACT_DISTANCE + 0.02D);
            case NORTH -> new AABB(box.minX, box.minY, box.minZ - CONTACT_DISTANCE - 0.02D, box.maxX, box.maxY, box.minZ);
        };
        return player.level().getBlockCollisions(player, probe).iterator().hasNext();
    }

    public static void reset(Player player) {
        State state = STATES.remove(player);
        restoreGravity(player);
        if (state != null) {
            state.surface = null;
        }
    }

    /** Applies server attachment state to a tracked client player without accepting client-chosen faces. */
    public static void applySyncedSurface(Player player, @Nullable Direction surface) {
        State state = STATES.computeIfAbsent(player, key -> new State());
        if (surface == null) {
            detach(player, state);
        } else {
            if (state.surface == null && !player.getPersistentData().contains(SAVED_GRAVITY, Tag.TAG_BYTE)) {
                // NoGravity may already have arrived via vanilla entity data.
                player.getPersistentData().putBoolean(SAVED_GRAVITY, false);
            }
            state.surface = surface;
            state.cooldown = 0;
            player.setNoGravity(true);
        }
    }

    private static boolean canAttach(Player player) {
        return isWearingBoots(player) && player.isAlive() && !player.isSpectator()
                && !player.isPassenger() && !player.isSleeping() && !player.isFallFlying()
                && !player.getAbilities().flying && !player.isInWaterOrBubble() && !player.isInLava()
                && !player.level().containsAnyLiquid(player.getBoundingBox().deflate(0.01D));
    }

    @Nullable
    private static Direction findSurface(Player player, State state) {
        if (state.surface != null) {
            // W carries the wearer from a wall onto a ceiling at an inside corner.
            if (state.surface.getAxis().isHorizontal() && state.forward > 0.0F && hasSupport(player, Direction.UP)) {
                return Direction.UP;
            }
            if (state.surface.getAxis().isHorizontal() && state.forward < 0.0F && hasSupport(player, Direction.DOWN)) {
                return null;
            }
            if (hasSupport(player, state.surface)) {
                return state.surface;
            }
            return null;
        }
        if (!player.onGround() && hasSupport(player, Direction.UP)) {
            return Direction.UP;
        }
        return wallInDirection(player, horizontalInput(player.getYRot(), state.forward, state.strafe));
    }

    @Nullable
    private static Direction wallInDirection(Player player, Vec3 desired) {
        Direction result = null;
        double best = 0.1D;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            double score = desired.dot(Vec3.atLowerCornerOf(direction.getNormal()));
            if (score > best && hasSupport(player, direction)) {
                best = score;
                result = direction;
            }
        }
        return result;
    }

    private static Vec3 horizontalInput(float yaw, float forward, float strafe) {
        double radians = Math.toRadians(yaw);
        return new Vec3(-Math.sin(radians) * forward + Math.cos(radians) * strafe, 0.0D,
                Math.cos(radians) * forward + Math.sin(radians) * strafe);
    }

    private static void detach(Player player, State state) {
        if (state.surface != null) {
            state.surface = null;
            state.cooldown = RELEASE_COOLDOWN;
            restoreGravity(player);
        }
        state.wasJumping = state.jump;
    }

    private static void restoreGravity(Player player) {
        if (player.getPersistentData().contains(SAVED_GRAVITY, Tag.TAG_BYTE)) {
            player.setNoGravity(player.getPersistentData().getBoolean(SAVED_GRAVITY));
            player.getPersistentData().remove(SAVED_GRAVITY);
        }
    }

    private static final class State {
        private Direction surface;
        private float forward;
        private float strafe;
        private boolean jump;
        private boolean wasJumping;
        private boolean release;
        private boolean sprint;
        private int cooldown;
        private long lastInputTick;
    }
}
