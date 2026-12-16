package com.totallyspies.entity;

import com.totallyspies.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public class GrapplingHookEntity extends Projectile {
    private static final int MAX_FLIGHT_TICKS = 60;
    private static final int LATCH_DISPLAY_TICKS = 14;
    private static final double RETRACT_DISTANCE_SQR = 3.2D;

    private static final EntityDataAccessor<Boolean> DATA_LATCHED =
            SynchedEntityData.defineId(GrapplingHookEntity.class, EntityDataSerializers.BOOLEAN);

    private int latchedTicks;

    public GrapplingHookEntity(EntityType<? extends GrapplingHookEntity> entityType, Level level) {
        super(entityType, level);
        this.noCulling = true;
    }

    public GrapplingHookEntity(Level level, LivingEntity owner) {
        this(ModEntities.GRAPPLING_HOOK.get(), level);
        setOwner(owner);
        setPos(owner.getX(), owner.getEyeY() - 0.1D, owner.getZ());
    }

    public boolean isLatched() {
        return this.entityData.get(DATA_LATCHED);
    }

    private void setLatched(boolean latched) {
        this.entityData.set(DATA_LATCHED, latched);
    }

    @Override
    public void tick() {
        super.tick();

        Entity owner = getOwner();
        if (owner == null || !owner.isAlive() || owner.level() != this.level()) {
            if (!level().isClientSide) {
                discard();
            }
            return;
        }

        if (isLatched()) {
            latchedTicks++;
            if (!level().isClientSide) {
                if (latchedTicks >= LATCH_DISPLAY_TICKS
                        || owner.distanceToSqr(this) <= RETRACT_DISTANCE_SQR) {
                    discard();
                }
            }
            return;
        }

        HitResult hitResult = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (hitResult.getType() != HitResult.Type.MISS) {
            onHit(hitResult);
            if (isLatched()) {
                return;
            }
        }

        Vec3 delta = getDeltaMovement();
        setPos(getX() + delta.x, getY() + delta.y, getZ() + delta.z);
        ProjectileUtil.rotateTowardsMovement(this, 0.2F);

        if (!level().isClientSide && (tickCount > MAX_FLIGHT_TICKS || isInWater())) {
            discard();
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult hitResult) {
        super.onHitBlock(hitResult);
        latchAt(hitResult.getLocation());
    }

    @Override
    protected void onHitEntity(EntityHitResult hitResult) {
        super.onHitEntity(hitResult);
        latchAt(hitResult.getLocation());
    }

    private void latchAt(Vec3 targetPosition) {
        if (isLatched()) {
            return;
        }
        setPos(targetPosition.x, targetPosition.y, targetPosition.z);
        setDeltaMovement(Vec3.ZERO);
        setLatched(true);
        latchedTicks = 0;

        if (!level().isClientSide) {
            level().playSound(null, targetPosition.x, targetPosition.y, targetPosition.z,
                    SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 0.75F, 1.45F);
            pullOwner(targetPosition);
        }
    }

    private void pullOwner(Vec3 targetPosition) {
        Entity owner = getOwner();
        if (!(owner instanceof Player player) || level().isClientSide) {
            return;
        }

        Vec3 pull = targetPosition.subtract(player.position()).normalize().scale(1.55D);
        player.setDeltaMovement(pull.x, Math.max(0.45D, pull.y + 0.25D), pull.z);
        player.hurtMarked = true;
        player.fallDistance = 0.0F;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 4096.0D;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_LATCHED, false);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        setLatched(tag.getBoolean("Latched"));
        latchedTicks = tag.getInt("LatchedTicks");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putBoolean("Latched", isLatched());
        tag.putInt("LatchedTicks", latchedTicks);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
