package com.totallyspies.entity;

import com.totallyspies.registry.ModEntities;
import com.totallyspies.registry.ModItems;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Thrown Dynamite Exploding Diamond Earring projectile.
 * Flies rapidly with sparkling cyan glints and detonates on impact for high explosion damage
 * to nearby mobs without breaking any blocks.
 */
public final class DynamiteExplodingDiamondEarringEntity extends ThrowableItemProjectile {
    public static final float THROW_SPEED = 1.65F;
    public static final double BLAST_RADIUS = 4.5D;
    public static final float MAX_BLAST_DAMAGE = 22.0F;
    public static final float MIN_BLAST_DAMAGE = 10.0F;
    public static final int MAX_FLIGHT_TICKS = 80;

    private static final DustParticleOptions DIAMOND_CYAN_DUST =
            new DustParticleOptions(new Vector3f(0.25F, 0.86F, 1.0F), 1.15F);
    private static final DustParticleOptions DIAMOND_WHITE_DUST =
            new DustParticleOptions(new Vector3f(0.92F, 0.99F, 1.0F), 0.95F);

    private int flightTicks;
    private boolean detonated;

    public DynamiteExplodingDiamondEarringEntity(
            EntityType<? extends DynamiteExplodingDiamondEarringEntity> entityType, Level level) {
        super(entityType, level);
    }

    public DynamiteExplodingDiamondEarringEntity(Level level, LivingEntity owner) {
        super(ModEntities.DYNAMITE_EXPLODING_DIAMOND_EARRING.get(), owner, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.DYNAMITE_EXPLODING_DIAMOND_EARRINGS.get();
    }

    @Override
    protected float getGravity() {
        return 0.028F;
    }

    public void launchFrom(LivingEntity thrower) {
        Vec3 look = thrower.getLookAngle().normalize();
        Vec3 start = thrower.getEyePosition().add(look.scale(0.45D)).add(0.0D, -0.08D, 0.0D);
        setPos(start.x, start.y, start.z);
        shootFromRotation(thrower, thrower.getXRot(), thrower.getYRot(), 0.0F, THROW_SPEED, 0.4F);
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        Entity owner = getOwner();
        return super.canHitEntity(target)
                && target != owner
                && (owner == null || !owner.isAlliedTo(target));
    }

    @Override
    public void tick() {
        super.tick();
        if (isRemoved()) {
            return;
        }

        if (level().isClientSide) {
            if (tickCount % 2 == 0) {
                level().addParticle(DIAMOND_CYAN_DUST, getX(), getY() + 0.1D, getZ(), 0.0D, 0.01D, 0.0D);
            }
            if (tickCount % 4 == 0) {
                level().addParticle(ParticleTypes.END_ROD, getX(), getY() + 0.1D, getZ(), 0.0D, 0.0D, 0.0D);
            }
            return;
        }

        flightTicks++;
        if (flightTicks >= MAX_FLIGHT_TICKS) {
            detonate(position(), null);
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult hitResult) {
        super.onHitEntity(hitResult);
        if (!level().isClientSide) {
            detonate(hitResult.getLocation(), hitResult.getEntity());
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult hitResult) {
        super.onHitBlock(hitResult);
        if (!level().isClientSide) {
            detonate(hitResult.getLocation(), null);
        }
    }

    public void detonate(Vec3 center, @Nullable Entity directTarget) {
        if (detonated || level().isClientSide) {
            return;
        }
        detonated = true;

        if (level() instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, center.x, center.y, center.z,
                    SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.35F, 1.15F);
            serverLevel.playSound(null, center.x, center.y, center.z,
                    SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.1F, 1.4F);

            serverLevel.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y, center.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            serverLevel.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y, center.z, 10, 1.25D, 1.25D, 1.25D, 0.06D);
            serverLevel.sendParticles(ParticleTypes.FLASH, center.x, center.y, center.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            serverLevel.sendParticles(ParticleTypes.END_ROD, center.x, center.y, center.z, 24, 1.3D, 1.3D, 1.3D, 0.14D);
            serverLevel.sendParticles(DIAMOND_CYAN_DUST, center.x, center.y, center.z, 40, 1.5D, 1.5D, 1.5D, 0.14D);
            serverLevel.sendParticles(DIAMOND_WHITE_DUST, center.x, center.y, center.z, 22, 1.1D, 1.1D, 1.1D, 0.12D);

            // Strictly no block destruction — deal high explosion damage & knockback to mobs only
            damageMobsInRadius(serverLevel, center, directTarget);
        }

        discard();
    }

    private void damageMobsInRadius(ServerLevel level, Vec3 center, @Nullable Entity directTarget) {
        Entity owner = getOwner();
        AABB area = new AABB(center, center).inflate(BLAST_RADIUS);
        double radiusSq = BLAST_RADIUS * BLAST_RADIUS;
        DamageSource source = level.damageSources().explosion(this, owner);

        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, area,
                entity -> entity.isAlive() && !entity.isSpectator());

        for (LivingEntity target : targets) {
            if (target == owner) {
                continue;
            }
            if (owner != null && owner.isAlliedTo(target)) {
                continue;
            }
            if (target instanceof Player player && player.getAbilities().invulnerable) {
                continue;
            }

            Vec3 targetCenter = target.getBoundingBox().getCenter();
            double distSq = targetCenter.distanceToSqr(center);
            boolean isDirect = target == directTarget;
            if (!isDirect && distSq > radiusSq) {
                continue;
            }

            double factor = isDirect ? 1.0D : Math.max(0.0D, 1.0D - (Math.sqrt(distSq) / BLAST_RADIUS));
            float damage = (float) (MIN_BLAST_DAMAGE + (MAX_BLAST_DAMAGE - MIN_BLAST_DAMAGE) * factor);
            target.hurt(source, damage);

            Vec3 pushDir = targetCenter.subtract(center);
            if (pushDir.lengthSqr() < 1.0E-4D) {
                pushDir = new Vec3(0.0D, 1.0D, 0.0D);
            } else {
                pushDir = pushDir.normalize();
            }
            double strength = 0.65D + 0.75D * factor;
            target.push(pushDir.x * strength, Math.max(0.30D, pushDir.y * strength + 0.32D), pushDir.z * strength);
            target.hurtMarked = true;
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("FlightTicks", flightTicks);
        tag.putBoolean("Detonated", detonated);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        flightTicks = tag.getInt("FlightTicks");
        detonated = tag.getBoolean("Detonated");
    }
}
