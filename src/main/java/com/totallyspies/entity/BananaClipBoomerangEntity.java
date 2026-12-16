package com.totallyspies.entity;

import com.totallyspies.registry.ModEntities;
import com.totallyspies.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/**
 * Thrown Banana Clip Boomerang projectile.
 * Flies outward with a slight boomerang arc, pierces and damages entities it hits,
 * bounces back on solid blocks or after reaching max range, and homes back to its thrower.
 */
public final class BananaClipBoomerangEntity extends ThrowableItemProjectile {
    public static final int PHASE_OUTBOUND = 0;
    public static final int PHASE_RETURNING = 1;

    public static final float BOOMERANG_DAMAGE = 6.0F;
    public static final float THROW_SPEED = 1.45F;
    public static final int MAX_OUTBOUND_TICKS = 14;
    public static final int MAX_RETURN_TICKS = 60;

    private static final double RETURN_SPEED = 1.55D;
    private static final double CATCH_DISTANCE = 1.45D;
    private static final double KNOCKBACK_STRENGTH = 0.65D;
    private static final double KNOCKBACK_LIFT = 0.22D;
    private static final double OUTBOUND_CURVE_ACCEL = 0.018D;

    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(
            BananaClipBoomerangEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PHASE_TICKS = SynchedEntityData.defineId(
            BananaClipBoomerangEntity.class, EntityDataSerializers.INT);

    private final Set<Integer> hitEntityIds = new HashSet<>();
    private boolean returnItemToOwner;
    private int preferredHand = -1;
    private double curveRightX;
    private double curveRightZ;

    public BananaClipBoomerangEntity(EntityType<? extends BananaClipBoomerangEntity> entityType, Level level) {
        super(entityType, level);
    }

    public BananaClipBoomerangEntity(Level level, LivingEntity owner) {
        super(ModEntities.BANANA_CLIP_BOOMERANG.get(), owner, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(PHASE, PHASE_OUTBOUND);
        entityData.define(PHASE_TICKS, 0);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.BANANA_CLIP_BOOMERANG.get();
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

    public boolean isReturning() {
        return getPhase() == PHASE_RETURNING;
    }

    public void configureReturn(boolean shouldReturnItem, InteractionHand hand) {
        this.returnItemToOwner = shouldReturnItem;
        if (hand == InteractionHand.MAIN_HAND) {
            this.preferredHand = 0;
        } else if (hand == InteractionHand.OFF_HAND) {
            this.preferredHand = 1;
        } else {
            this.preferredHand = -1;
        }
    }

    public void launchFrom(LivingEntity thrower) {
        Vec3 look = thrower.getLookAngle().normalize();
        Vec3 start = thrower.getEyePosition().add(look.scale(0.55D)).add(0.0D, -0.1D, 0.0D);
        setPos(start.x, start.y, start.z);
        shootFromRotation(thrower, thrower.getXRot(), thrower.getYRot(), 0.0F, THROW_SPEED, 0.5F);

        Vec3 horizontalLook = new Vec3(look.x, 0.0D, look.z);
        if (horizontalLook.lengthSqr() > 1.0E-4D) {
            Vec3 right = new Vec3(-horizontalLook.z, 0.0D, horizontalLook.x).normalize();
            this.curveRightX = right.x;
            this.curveRightZ = right.z;
        }
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        Entity owner = getOwner();
        return super.canHitEntity(target)
                && target != owner
                && (owner == null || !owner.isAlliedTo(target))
                && !hitEntityIds.contains(target.getId());
    }

    @Override
    public void tick() {
        if (isReturning()) {
            super.baseTick();
            returnTick();
            return;
        }

        super.tick();

        if (level().isClientSide || isRemoved() || !isOutbound()) {
            return;
        }

        int phaseTicks = entityData.get(PHASE_TICKS) + 1;
        entityData.set(PHASE_TICKS, phaseTicks);

        // Subtle boomerang deceleration & lateral arc on the outbound leg
        Vec3 velocity = getDeltaMovement();
        double lateralFactor = phaseTicks < MAX_OUTBOUND_TICKS / 2 ? OUTBOUND_CURVE_ACCEL : -OUTBOUND_CURVE_ACCEL;
        Vec3 curved = velocity.scale(0.955D).add(curveRightX * lateralFactor, 0.0D, curveRightZ * lateralFactor);
        setDeltaMovement(curved);

        if (phaseTicks % 4 == 0) {
            level().playSound(null, getX(), getY(), getZ(),
                    SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.35F, 1.65F);
        }

        if (phaseTicks >= MAX_OUTBOUND_TICKS) {
            beginReturning();
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult hitResult) {
        super.onHitEntity(hitResult);
        if (level().isClientSide) {
            return;
        }
        strikeEntity(hitResult.getEntity());
    }

    private void strikeEntity(Entity target) {
        if (!canHitEntity(target)) {
            return;
        }
        hitEntityIds.add(target.getId());

        Entity owner = getOwner();
        Vec3 knockbackDirection = resolveKnockbackDirection(target, owner);

        boolean hurt = target.hurt(damageSources().thrown(this, owner), BOOMERANG_DAMAGE);
        if (hurt) {
            target.push(
                    knockbackDirection.x * KNOCKBACK_STRENGTH,
                    KNOCKBACK_LIFT,
                    knockbackDirection.z * KNOCKBACK_STRENGTH
            );
            target.hurtMarked = true;
        }

        level().playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 0.9F, 1.25F);

        if (level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(
                    ParticleTypes.CRIT,
                    target.getX(),
                    target.getY(0.55D),
                    target.getZ(),
                    6,
                    0.25D,
                    0.25D,
                    0.25D,
                    0.12D
            );
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult hitResult) {
        super.onHitBlock(hitResult);
        if (level().isClientSide || !isOutbound()) {
            return;
        }

        Vec3 hitPos = hitResult.getLocation();
        level().playSound(null, hitPos.x, hitPos.y, hitPos.z,
                SoundEvents.WOOD_HIT, SoundSource.PLAYERS, 0.75F, 1.35F);

        beginReturning();
    }

    public void beginReturning() {
        if (isReturning()) {
            return;
        }
        entityData.set(PHASE, PHASE_RETURNING);
        entityData.set(PHASE_TICKS, 0);
        hitEntityIds.clear();
        noPhysics = true;
    }

    private void returnTick() {
        Entity owner = getOwner();
        if (owner == null || !owner.isAlive() || owner.level() != level()) {
            if (!level().isClientSide) {
                dropCarriedItemAtCurrentPos();
                discard();
            }
            return;
        }

        Vec3 returnTarget = owner.getEyePosition().add(0.0D, -0.35D, 0.0D);
        Vec3 currentPos = position();
        Vec3 toOwner = returnTarget.subtract(currentPos);
        double distance = toOwner.length();

        int phaseTicks = entityData.get(PHASE_TICKS) + 1;
        if (!level().isClientSide) {
            entityData.set(PHASE_TICKS, phaseTicks);
        }

        if (distance <= CATCH_DISTANCE || phaseTicks >= MAX_RETURN_TICKS) {
            if (!level().isClientSide) {
                catchByOwner(owner);
            }
            return;
        }

        double speed = Math.min(distance, RETURN_SPEED);
        Vec3 step = toOwner.scale(speed / distance);
        Vec3 nextPos = currentPos.add(step);

        // Allow hitting entities on the return flight too
        if (!level().isClientSide) {
            AABB searchBox = getBoundingBox().expandTowards(step).inflate(0.35D);
            EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
                    level(), this, currentPos, nextPos, searchBox, this::canHitEntity);
            if (entityHit != null) {
                strikeEntity(entityHit.getEntity());
            }
            if (phaseTicks % 4 == 0) {
                level().playSound(null, getX(), getY(), getZ(),
                        SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.35F, 1.85F);
            }
        }

        setDeltaMovement(step);
        setPos(nextPos.x, nextPos.y, nextPos.z);
    }

    private void catchByOwner(Entity owner) {
        if (returnItemToOwner) {
            ItemStack carried = getItem().copy();
            if (!carried.isEmpty()) {
                if (owner instanceof Player player) {
                    boolean placed = false;
                    if (preferredHand == 0 && player.getMainHandItem().isEmpty()) {
                        player.setItemInHand(InteractionHand.MAIN_HAND, carried);
                        placed = true;
                    } else if (preferredHand == 1 && player.getOffhandItem().isEmpty()) {
                        player.setItemInHand(InteractionHand.OFF_HAND, carried);
                        placed = true;
                    }
                    if (!placed && !player.getInventory().add(carried)) {
                        player.drop(carried, false);
                    }
                } else {
                    dropStackAt(owner.position(), carried);
                }
            }
            returnItemToOwner = false;
        }

        level().playSound(null, owner.getX(), owner.getY(), owner.getZ(),
                SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.65F, 1.35F);
        discard();
    }

    private void dropCarriedItemAtCurrentPos() {
        if (!returnItemToOwner) {
            return;
        }
        ItemStack carried = getItem().copy();
        if (!carried.isEmpty()) {
            dropStackAt(position(), carried);
        }
        returnItemToOwner = false;
    }

    private void dropStackAt(Vec3 pos, ItemStack stack) {
        ItemEntity drop = new ItemEntity(level(), pos.x, pos.y + 0.15D, pos.z, stack);
        drop.setDefaultPickUpDelay();
        level().addFreshEntity(drop);
    }

    private Vec3 resolveKnockbackDirection(Entity target, Entity owner) {
        Vec3 horizontalVelocity = new Vec3(getDeltaMovement().x, 0.0D, getDeltaMovement().z);
        if (horizontalVelocity.lengthSqr() > 1.0E-5D) {
            return horizontalVelocity.normalize();
        }
        Vec3 fromBoomerang = new Vec3(target.getX() - getX(), 0.0D, target.getZ() - getZ());
        if (fromBoomerang.lengthSqr() > 1.0E-5D) {
            return fromBoomerang.normalize();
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

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Phase", getPhase());
        tag.putInt("PhaseTicks", entityData.get(PHASE_TICKS));
        tag.putBoolean("ReturnItemToOwner", returnItemToOwner);
        tag.putInt("PreferredHand", preferredHand);
        tag.putDouble("CurveRightX", curveRightX);
        tag.putDouble("CurveRightZ", curveRightZ);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        int phase = tag.getInt("Phase");
        entityData.set(PHASE, phase);
        entityData.set(PHASE_TICKS, tag.getInt("PhaseTicks"));
        returnItemToOwner = tag.getBoolean("ReturnItemToOwner");
        preferredHand = tag.getInt("PreferredHand");
        curveRightX = tag.getDouble("CurveRightX");
        curveRightZ = tag.getDouble("CurveRightZ");
        noPhysics = phase == PHASE_RETURNING;
    }
}
