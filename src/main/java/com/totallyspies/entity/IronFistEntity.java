package com.totallyspies.entity;

import com.totallyspies.registry.ModEntities;
import com.totallyspies.registry.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class IronFistEntity extends ThrowableItemProjectile {
    public static final int PHASE_OUTBOUND = 0;
    public static final int PHASE_RETRACTING = 1;
    public static final float PUNCH_DAMAGE = 8.0F;
    public static final int MAX_OUTBOUND_TICKS = 11;
    public static final int MAX_RETRACT_TICKS = 8;

    private static final double RETRACT_SPEED = 2.6D;
    private static final double KNOCKBACK_STRENGTH = 1.25D;
    private static final double KNOCKBACK_LIFT = 0.32D;

    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(
            IronFistEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PHASE_TICKS = SynchedEntityData.defineId(
            IronFistEntity.class, EntityDataSerializers.INT);

    public IronFistEntity(EntityType<? extends IronFistEntity> entityType, Level level) {
        super(entityType, level);
    }

    public IronFistEntity(Level level, LivingEntity owner) {
        super(ModEntities.IRON_FIST.get(), owner, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(PHASE, PHASE_OUTBOUND);
        entityData.define(PHASE_TICKS, 0);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.IRON_FIST.get();
    }

    @Override
    protected float getGravity() {
        return 0.0F;
    }

    public int getPhase() {
        return entityData.get(PHASE);
    }

    public boolean isOutbound() {
        return getPhase() == PHASE_OUTBOUND;
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        if (!isOutbound()) {
            return false;
        }
        Entity owner = getOwner();
        return super.canHitEntity(target)
                && target != owner
                && (owner == null || !owner.isAlliedTo(target));
    }

    @Override
    public void tick() {
        if (getPhase() == PHASE_RETRACTING) {
            super.baseTick();
            retractTick();
            return;
        }

        super.tick();

        if (level().isClientSide || isRemoved() || !isOutbound()) {
            return;
        }

        int phaseTicks = entityData.get(PHASE_TICKS) + 1;
        entityData.set(PHASE_TICKS, phaseTicks);
        if (phaseTicks >= MAX_OUTBOUND_TICKS) {
            beginRetracting();
        }
    }

    @Override
    protected void onHit(HitResult hitResult) {
        if (!isOutbound()) {
            return;
        }
        super.onHit(hitResult);
    }

    @Override
    protected void onHitEntity(EntityHitResult hitResult) {
        super.onHitEntity(hitResult);
        if (level().isClientSide || !isOutbound()) {
            return;
        }

        Entity target = hitResult.getEntity();
        Entity owner = getOwner();
        Vec3 knockbackDirection = resolveKnockbackDirection(target, owner);

        target.hurt(damageSources().thrown(this, owner), PUNCH_DAMAGE);
        target.push(
                knockbackDirection.x * KNOCKBACK_STRENGTH,
                KNOCKBACK_LIFT,
                knockbackDirection.z * KNOCKBACK_STRENGTH
        );
        target.hurtMarked = true;

        level().playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, 1.0F, 0.9F);
        level().playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, SoundSource.PLAYERS, 0.45F, 1.35F);

        beginRetracting();
    }

    @Override
    protected void onHitBlock(BlockHitResult hitResult) {
        super.onHitBlock(hitResult);
        if (level().isClientSide || !isOutbound()) {
            return;
        }

        Vec3 hitPos = hitResult.getLocation();
        level().playSound(null, hitPos.x, hitPos.y, hitPos.z,
                SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.7F, 1.25F);

        beginRetracting();
    }

    private Vec3 resolveKnockbackDirection(Entity target, Entity owner) {
        Vec3 horizontalVelocity = new Vec3(getDeltaMovement().x, 0.0D, getDeltaMovement().z);
        if (horizontalVelocity.lengthSqr() > 1.0E-5D) {
            return horizontalVelocity.normalize();
        }
        Vec3 fromFist = new Vec3(target.getX() - getX(), 0.0D, target.getZ() - getZ());
        if (fromFist.lengthSqr() > 1.0E-5D) {
            return fromFist.normalize();
        }
        if (owner != null) {
            Vec3 ownerLook = owner.getLookAngle();
            Vec3 horizontalLook = new Vec3(ownerLook.x, 0.0D, ownerLook.z);
            if (horizontalLook.lengthSqr() > 1.0E-5D) {
                return horizontalLook.normalize();
            }
        }
        return new Vec3(0.0D, 0.0D, 1.0D);
    }

    private void beginRetracting() {
        if (!isOutbound()) {
            return;
        }
        entityData.set(PHASE, PHASE_RETRACTING);
        entityData.set(PHASE_TICKS, 0);
        noPhysics = true;
        level().playSound(null, getX(), getY(), getZ(),
                SoundEvents.PISTON_CONTRACT, SoundSource.PLAYERS, 0.55F, 1.4F);
    }

    private void retractTick() {
        Entity owner = getOwner();
        if (owner == null || !owner.isAlive() || owner.level() != level()) {
            if (!level().isClientSide) {
                discard();
            }
            return;
        }

        Vec3 returnTarget = owner.getEyePosition().add(0.0D, -0.35D, 0.0D);
        Vec3 toOwner = returnTarget.subtract(position());
        double distance = toOwner.length();
        int phaseTicks = entityData.get(PHASE_TICKS) + 1;
        if (!level().isClientSide) {
            entityData.set(PHASE_TICKS, phaseTicks);
        }

        if (distance <= RETRACT_SPEED * 0.85D || phaseTicks >= MAX_RETRACT_TICKS) {
            if (!level().isClientSide) {
                discard();
            }
            return;
        }

        Vec3 step = toOwner.scale(RETRACT_SPEED / distance);
        setDeltaMovement(step);
        setPos(getX() + step.x, getY() + step.y, getZ() + step.z);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Phase", getPhase());
        tag.putInt("PhaseTicks", entityData.get(PHASE_TICKS));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        int phase = tag.getInt("Phase");
        entityData.set(PHASE, phase);
        entityData.set(PHASE_TICKS, tag.getInt("PhaseTicks"));
        noPhysics = phase == PHASE_RETRACTING;
    }
}
