package com.totallyspies.entity;

import com.totallyspies.registry.ModEntities;
import com.totallyspies.registry.ModItems;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.List;

public final class InflatableAnvilEntity extends ThrowableItemProjectile {
    public static final int PHASE_MINIATURE = 0;
    public static final int PHASE_INFLATING = 1;
    public static final int PHASE_FALLING = 2;
    public static final int PHASE_IMPACT = 3;

    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(
            InflatableAnvilEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PHASE_TICKS = SynchedEntityData.defineId(
            InflatableAnvilEntity.class, EntityDataSerializers.INT);

    private static final int INFLATION_TICKS = 6;
    private static final int IMPACT_TICKS = 5;
    private static final int MAX_LIFETIME_TICKS = 100;
    private static final float MAX_ANVIL_DAMAGE = 40.0F;
    private static final double IMPACT_HALF_WIDTH = 0.6D;
    private static final double KNOCKBACK_RADIUS = 2.0D;
    private static final DustParticleOptions MAGENTA_DUST = new DustParticleOptions(
            new Vector3f(1.0F, 0.05F, 0.65F), 1.15F);

    private float fallingDistance;
    private double tickStartY;

    public InflatableAnvilEntity(EntityType<? extends InflatableAnvilEntity> entityType, Level level) {
        super(entityType, level);
    }

    public InflatableAnvilEntity(Level level, LivingEntity owner) {
        super(ModEntities.INFLATABLE_ANVIL.get(), owner, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(PHASE, PHASE_MINIATURE);
        entityData.define(PHASE_TICKS, 0);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.INFLATABLE_LEAD_ANVIL.get();
    }

    @Override
    protected float getGravity() {
        return getPhase() == PHASE_FALLING ? 0.12F : 0.03F;
    }

    @Override
    public void tick() {
        int phaseBeforeTick = getPhase();
        tickStartY = getY();
        super.tick();

        if (level().isClientSide) {
            return;
        }

        if (tickCount > MAX_LIFETIME_TICKS) {
            discard();
            return;
        }

        int phaseTicks = getPhaseTicks() + 1;
        entityData.set(PHASE_TICKS, phaseTicks);

        if (phaseBeforeTick == PHASE_MINIATURE
                && (getDeltaMovement().y <= 0.02D || tickCount >= 12)) {
            beginInflating();
        } else if (phaseBeforeTick == PHASE_INFLATING && phaseTicks >= INFLATION_TICKS) {
            beginFalling();
        } else if (phaseBeforeTick == PHASE_FALLING && getPhase() == PHASE_FALLING) {
            fallingDistance += (float) Math.max(0.0D, tickStartY - getY());
        } else if (phaseBeforeTick == PHASE_IMPACT && phaseTicks >= IMPACT_TICKS) {
            discard();
        }
    }

    @Override
    protected void onHit(HitResult hitResult) {
        int phase = getPhase();
        if (level().isClientSide || phase == PHASE_IMPACT) {
            return;
        }

        if (phase == PHASE_MINIATURE || phase == PHASE_INFLATING) {
            if (hitResult instanceof BlockHitResult blockHit) {
                Vec3 normal = Vec3.atLowerCornerOf(blockHit.getDirection().getNormal());
                setPos(blockHit.getLocation().add(normal.scale(0.08D)));
                beginInflating();
            } else if (hitResult instanceof EntityHitResult) {
                beginInflating();
            }
            return;
        }

        if (phase == PHASE_FALLING) {
            fallingDistance += (float) Math.max(0.0D, tickStartY - hitResult.getLocation().y);
            setPos(hitResult.getLocation());
            impact();
        }
    }

    private void beginInflating() {
        if (getPhase() >= PHASE_INFLATING) {
            return;
        }
        setPhase(PHASE_INFLATING);
        setNoGravity(true);
        setDeltaMovement(Vec3.ZERO);
        level().playSound(null, blockPosition(), SoundEvents.SLIME_SQUISH_SMALL,
                SoundSource.PLAYERS, 0.8F, 1.5F);
    }

    private void beginFalling() {
        setPhase(PHASE_FALLING);
        setNoGravity(false);
        setDeltaMovement(0.0D, -0.28D, 0.0D);
        fallingDistance = 0.0F;
    }

    private void impact() {
        setPhase(PHASE_IMPACT);
        setNoGravity(true);
        setDeltaMovement(Vec3.ZERO);

        float damage = calculateAnvilDamage(fallingDistance);
        AABB crushArea = new AABB(
                getX() - IMPACT_HALF_WIDTH, getY() - 0.15D, getZ() - IMPACT_HALF_WIDTH,
                getX() + IMPACT_HALF_WIDTH, getY() + 1.0D, getZ() + IMPACT_HALF_WIDTH);
        List<LivingEntity> crushed = level().getEntitiesOfClass(LivingEntity.class, crushArea, this::canCrush);
        for (LivingEntity target : crushed) {
            if (damage > 0.0F) {
                target.hurt(damageSources().anvil(this), damage);
            }
        }

        AABB knockbackArea = getBoundingBox().inflate(KNOCKBACK_RADIUS, 0.75D, KNOCKBACK_RADIUS);
        for (LivingEntity target : level().getEntitiesOfClass(LivingEntity.class, knockbackArea, this::canCrush)) {
            Vec3 away = target.position().subtract(position());
            double horizontalLength = Math.max(0.001D, away.horizontalDistance());
            double strength = 0.35D * (1.0D - Math.min(1.0D, horizontalLength / KNOCKBACK_RADIUS));
            target.push(away.x / horizontalLength * strength, 0.12D, away.z / horizontalLength * strength);
            target.hurtMarked = true;
        }

        level().playSound(null, blockPosition(), SoundEvents.ANVIL_LAND,
                SoundSource.PLAYERS, 1.0F, 1.15F);
        if (level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(MAGENTA_DUST, getX(), getY() + 0.25D, getZ(),
                    20, 0.55D, 0.18D, 0.55D, 0.02D);
        }
    }

    private boolean canCrush(LivingEntity target) {
        Entity owner = getOwner();
        return target.isAlive()
                && target != owner
                && (owner == null || !owner.isAlliedTo(target));
    }

    private static float calculateAnvilDamage(float distance) {
        int damagingSteps = Mth.ceil(distance - 1.0F);
        if (damagingSteps <= 0) {
            return 0.0F;
        }
        return Math.min(MAX_ANVIL_DAMAGE, Mth.floor(damagingSteps * 2.0F));
    }

    public int getPhase() {
        return entityData.get(PHASE);
    }

    public int getPhaseTicks() {
        return entityData.get(PHASE_TICKS);
    }

    public float getRenderScale(float partialTick) {
        return switch (getPhase()) {
            case PHASE_MINIATURE -> 0.28F;
            case PHASE_INFLATING -> Mth.lerp(
                    Mth.clamp((getPhaseTicks() + partialTick) / INFLATION_TICKS, 0.0F, 1.0F),
                    0.28F, 1.15F);
            case PHASE_FALLING -> 1.15F;
            case PHASE_IMPACT -> Mth.lerp(
                    Mth.clamp((getPhaseTicks() + partialTick) / IMPACT_TICKS, 0.0F, 1.0F),
                    1.15F, 1.3F);
            default -> 1.0F;
        };
    }

    public float getRenderHeightScale(float partialTick) {
        if (getPhase() != PHASE_IMPACT) {
            return getRenderScale(partialTick);
        }
        float progress = Mth.clamp((getPhaseTicks() + partialTick) / IMPACT_TICKS, 0.0F, 1.0F);
        return Mth.lerp(progress, 1.15F, 0.18F);
    }

    private void setPhase(int phase) {
        entityData.set(PHASE, phase);
        entityData.set(PHASE_TICKS, 0);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("AnvilPhase", getPhase());
        tag.putInt("AnvilPhaseTicks", getPhaseTicks());
        tag.putFloat("AnvilFallDistance", fallingDistance);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(PHASE, tag.getInt("AnvilPhase"));
        entityData.set(PHASE_TICKS, tag.getInt("AnvilPhaseTicks"));
        fallingDistance = tag.getFloat("AnvilFallDistance");
        setNoGravity(getPhase() == PHASE_INFLATING || getPhase() == PHASE_IMPACT);
    }
}
