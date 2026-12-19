package com.totallyspies.entity;

import com.totallyspies.client.MegaFogClientEvents;
import com.totallyspies.effect.ModEffects;
import com.totallyspies.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Lingering, highly concentrated smoke fog cloud released by the Instant Highly Concentrated Mega Fog Spray.
 * Billows thick opaque fog and distracts nearby hostile mobs so the spy can slip away unseen.
 */
public final class MegaFogCloudEntity extends Entity {
    public static final int DEFAULT_LIFETIME_TICKS = 200; // 10 seconds
    public static final float DEFAULT_RADIUS = 6.0F;
    public static final double DISTRACT_RADIUS = 18.0D;
    private static final int DISTRACT_INTERVAL_TICKS = 10;

    private static final EntityDataAccessor<Optional<UUID>> DATA_OWNER_UUID =
            SynchedEntityData.defineId(MegaFogCloudEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Float> DATA_RADIUS =
            SynchedEntityData.defineId(MegaFogCloudEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_MAX_LIFETIME =
            SynchedEntityData.defineId(MegaFogCloudEntity.class, EntityDataSerializers.INT);

    public MegaFogCloudEntity(EntityType<? extends MegaFogCloudEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public MegaFogCloudEntity(Level level, Player owner, Vec3 pos, float radius, int maxLifetimeTicks) {
        this(ModEntities.MEGA_FOG_CLOUD.get(), level);
        this.setPos(pos.x, pos.y, pos.z);
        this.entityData.set(DATA_OWNER_UUID, Optional.of(owner.getUUID()));
        this.entityData.set(DATA_RADIUS, radius);
        this.entityData.set(DATA_MAX_LIFETIME, Math.max(40, maxLifetimeTicks));
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_OWNER_UUID, Optional.empty());
        this.entityData.define(DATA_RADIUS, DEFAULT_RADIUS);
        this.entityData.define(DATA_MAX_LIFETIME, DEFAULT_LIFETIME_TICKS);
    }

    @Nullable
    public UUID getOwnerUuid() {
        return this.entityData.get(DATA_OWNER_UUID).orElse(null);
    }

    public float getCloudRadius() {
        return this.entityData.get(DATA_RADIUS);
    }

    public int getMaxLifetimeTicks() {
        return this.entityData.get(DATA_MAX_LIFETIME);
    }

    @Override
    public void tick() {
        super.tick();
        int maxLife = getMaxLifetimeTicks();

        if (level().isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> MegaFogClientEvents.spawnCloudParticles(this, maxLife));
            return;
        }

        if (this.tickCount == 1 || this.tickCount % DISTRACT_INTERVAL_TICKS == 0) {
            distractNearbyHostileMobs();
        }

        if (this.tickCount >= maxLife) {
            discard();
        }
    }

    /**
     * Breaks aggro of nearby hostile mobs targeting the owner (or any concealed player)
     * and distracts them toward the dense fog cloud.
     */
    public int distractNearbyHostileMobs() {
        if (level().isClientSide) {
            return 0;
        }
        UUID ownerUuid = getOwnerUuid();
        float cloudRadius = getCloudRadius();
        double cloudRadiusSqr = cloudRadius * cloudRadius;

        AABB scanBox = getBoundingBox().inflate(DISTRACT_RADIUS, 8.0D, DISTRACT_RADIUS);
        List<Mob> nearby = level().getEntitiesOfClass(Mob.class, scanBox, mob -> isDistractableMob(mob, ownerUuid));

        int distracted = 0;
        for (Mob mob : nearby) {
            LivingEntity currentTarget = mob.getTarget();
            boolean targetingOwnerOrConcealed = currentTarget != null && isProtectedTarget(currentTarget, ownerUuid);

            if (targetingOwnerOrConcealed) {
                clearMobAggro(mob);
            }

            // Redirect hostile mobs to wander/investigate random spots inside the fog cloud
            if (targetingOwnerOrConcealed || mob.distanceToSqr(this) <= (cloudRadius + 5.0D) * (cloudRadius + 5.0D)) {
                double angle = random.nextDouble() * Math.PI * 2.0D;
                double dist = 1.0D + random.nextDouble() * Math.max(1.5D, cloudRadius - 1.5D);
                double tx = getX() + Math.cos(angle) * dist;
                double tz = getZ() + Math.sin(angle) * dist;
                mob.getNavigation().moveTo(tx, getY(), tz, 0.85D);
                distracted++;
            }

            // Hostile mobs physically inside the thick fog become briefly disoriented
            if (mob.distanceToSqr(this) <= cloudRadiusSqr) {
                mob.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, false, false, false));
                mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 0, false, false, false));
            }
        }
        return distracted;
    }

    private static boolean isDistractableMob(Mob mob, @Nullable UUID ownerUuid) {
        if (!mob.isAlive()) {
            return false;
        }
        if (mob instanceof Enemy) {
            return true;
        }
        LivingEntity target = mob.getTarget();
        return target != null && isProtectedTarget(target, ownerUuid);
    }

    private static boolean isProtectedTarget(LivingEntity target, @Nullable UUID ownerUuid) {
        if (ownerUuid != null && ownerUuid.equals(target.getUUID())) {
            return true;
        }
        return target.hasEffect(ModEffects.MEGA_FOG_CONCEALMENT.get());
    }

    public static void clearMobAggro(Mob mob) {
        mob.setTarget(null);
        mob.setLastHurtByMob(null);
        if (mob instanceof NeutralMob neutralMob) {
            neutralMob.stopBeingAngry();
        }
        Brain<?> brain = mob.getBrain();
        if (brain.checkMemory(MemoryModuleType.ATTACK_TARGET, MemoryStatus.REGISTERED)) {
            brain.eraseMemory(MemoryModuleType.ATTACK_TARGET);
        }
        if (brain.checkMemory(MemoryModuleType.ANGRY_AT, MemoryStatus.REGISTERED)) {
            brain.eraseMemory(MemoryModuleType.ANGRY_AT);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) {
            this.entityData.set(DATA_OWNER_UUID, Optional.of(tag.getUUID("Owner")));
        }
        if (tag.contains("Radius")) {
            this.entityData.set(DATA_RADIUS, tag.getFloat("Radius"));
        }
        if (tag.contains("MaxLifetime")) {
            this.entityData.set(DATA_MAX_LIFETIME, tag.getInt("MaxLifetime"));
        }
        if (tag.contains("Age")) {
            this.tickCount = tag.getInt("Age");
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        UUID owner = getOwnerUuid();
        if (owner != null) {
            tag.putUUID("Owner", owner);
        }
        tag.putFloat("Radius", getCloudRadius());
        tag.putInt("MaxLifetime", getMaxLifetimeTicks());
        tag.putInt("Age", this.tickCount);
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
