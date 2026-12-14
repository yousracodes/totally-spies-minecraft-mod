package com.totallyspies.entity;

import com.totallyspies.gadget.EjectabeaSlipEvents;
import com.totallyspies.registry.ModEntities;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/**
 * Individual glossy ruby-red marble released onto the floor by the Ejectabea Bracelet.
 * Bounces, rolls, settles on the floor, and causes pursuing entities to slip and fall.
 */
public class EjectabeaMarbleEntity extends Entity {
    public static final int MAX_LIFETIME_TICKS = 200; // 10 seconds
    private static final double GRAVITY = 0.045D;
    private static final double BOUNCE_RESTITUTION = 0.42D;
    private static final double WALL_RESTITUTION = 0.55D;
    private static final double GROUND_FRICTION = 0.87D;
    private static final double AIR_DRAG = 0.98D;
    private static final double SLIP_SCAN_HORIZONTAL = 0.52D;
    private static final double SLIP_SCAN_VERTICAL = 0.40D;

    private static final DustParticleOptions RED_MARBLE_DUST =
            new DustParticleOptions(new Vector3f(0.88F, 0.12F, 0.18F), 0.55F);

    @Nullable
    private UUID ownerUuid;
    @Nullable
    private Entity cachedOwner;
    private int age;
    private int bounceCount;

    // Client-side visual rolling state
    private float rollAngle;
    private float prevRollAngle;
    private float rollYaw;

    public EjectabeaMarbleEntity(EntityType<? extends EjectabeaMarbleEntity> entityType, Level level) {
        super(entityType, level);
        this.blocksBuilding = false;
    }

    public EjectabeaMarbleEntity(Level level, @Nullable Entity owner, Vec3 pos, Vec3 velocity) {
        this(ModEntities.EJECTABEA_MARBLE.get(), level);
        setOwner(owner);
        setPos(pos.x, pos.y, pos.z);
        setDeltaMovement(velocity);
        this.xo = pos.x;
        this.yo = pos.y;
        this.zo = pos.z;
    }

    public void setOwner(@Nullable Entity owner) {
        if (owner != null) {
            this.ownerUuid = owner.getUUID();
            this.cachedOwner = owner;
        }
    }

    @Nullable
    public Entity getOwner() {
        if (cachedOwner != null && !cachedOwner.isRemoved()) {
            return cachedOwner;
        }
        if (ownerUuid != null && level() instanceof ServerLevel serverLevel) {
            cachedOwner = serverLevel.getEntity(ownerUuid);
            return cachedOwner;
        }
        return null;
    }

    @Nullable
    public UUID getOwnerUuid() {
        return ownerUuid;
    }

    public float getRollAngle(float partialTick) {
        return prevRollAngle + (rollAngle - prevRollAngle) * partialTick;
    }

    public float getRollYaw() {
        return rollYaw;
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    public void tick() {
        super.tick();
        age++;

        Vec3 prevVel = getDeltaMovement();
        double vx = prevVel.x;
        double vy = prevVel.y;
        double vz = prevVel.z;

        if (!isNoGravity()) {
            vy -= GRAVITY;
        }

        setDeltaMovement(vx, vy, vz);
        move(MoverType.SELF, getDeltaMovement());

        Vec3 afterMove = getDeltaMovement();
        double nextX = afterMove.x;
        double nextY = afterMove.y;
        double nextZ = afterMove.z;

        // Bounce off floor
        if (verticalCollision && vy < -0.075D) {
            nextY = -vy * BOUNCE_RESTITUTION;
            nextX *= 0.86D;
            nextZ *= 0.86D;
            bounceCount++;
            if (!level().isClientSide && bounceCount <= 2) {
                level().playSound(null, getX(), getY(), getZ(),
                        SoundEvents.AMETHYST_BLOCK_STEP, SoundSource.NEUTRAL,
                        0.30F, 1.72F + random.nextFloat() * 0.35F);
            }
        }

        // Bounce off walls
        if (horizontalCollision) {
            if (Math.abs(nextX) < 1.0E-4D && Math.abs(vx) > 0.03D) {
                nextX = -vx * WALL_RESTITUTION;
            }
            if (Math.abs(nextZ) < 1.0E-4D && Math.abs(vz) > 0.03D) {
                nextZ = -vz * WALL_RESTITUTION;
            }
        }

        // Drag / rolling friction
        if (isInWater()) {
            nextX *= 0.82D;
            nextY *= 0.85D;
            nextZ *= 0.82D;
        } else if (onGround()) {
            nextX *= GROUND_FRICTION;
            nextZ *= GROUND_FRICTION;
            if (nextX * nextX + nextZ * nextZ < 0.00008D) {
                nextX = 0.0D;
                nextZ = 0.0D;
            }
        } else {
            nextX *= AIR_DRAG;
            nextZ *= AIR_DRAG;
        }

        setDeltaMovement(nextX, nextY, nextZ);

        // Update visual rolling spin on client
        prevRollAngle = rollAngle;
        double horizSpeed = Math.hypot(getX() - xo, getZ() - zo);
        if (horizSpeed > 0.002D) {
            rollAngle += (float) (horizSpeed / 0.11D);
            rollYaw = (float) Math.atan2(getX() - xo, getZ() - zo);
        }

        if (level().isClientSide) {
            return;
        }

        // Check for pursuing entities stepping onto this marble
        if (onGround() || age >= 4) {
            if (tryTripNearbyPursuer()) {
                return;
            }
        }

        if (age >= MAX_LIFETIME_TICKS) {
            popMarble();
        }
    }

    private boolean tryTripNearbyPursuer() {
        Entity owner = getOwner();
        AABB hazardBox = getBoundingBox().inflate(SLIP_SCAN_HORIZONTAL, SLIP_SCAN_VERTICAL, SLIP_SCAN_HORIZONTAL);
        List<LivingEntity> candidates = level().getEntitiesOfClass(
                LivingEntity.class,
                hazardBox,
                entity -> EjectabeaSlipEvents.canSlip(entity, owner)
                        && Math.abs(entity.getY() - getY()) <= 0.65D
                        && (entity.onGround() || Math.abs(entity.getDeltaMovement().y) < 0.25D)
        );

        for (LivingEntity target : candidates) {
            if (EjectabeaSlipEvents.triggerSlip(target, position(), getDeltaMovement())) {
                popMarble();
                return true;
            }
        }
        return false;
    }

    private void popMarble() {
        if (level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(RED_MARBLE_DUST,
                    getX(), getY() + 0.10D, getZ(),
                    3, 0.08D, 0.06D, 0.08D, 0.01D);
        }
        discard();
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) {
            ownerUuid = tag.getUUID("Owner");
        }
        age = tag.getInt("Age");
        bounceCount = tag.getInt("Bounces");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (ownerUuid != null) {
            tag.putUUID("Owner", ownerUuid);
        }
        tag.putInt("Age", age);
        tag.putInt("Bounces", bounceCount);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
