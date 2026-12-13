package com.totallyspies.entity;

import com.totallyspies.gadget.HologramMoodRingEvents;
import com.totallyspies.registry.ModEntities;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Stationary translucent clone hologram projected by the Hologram Projecting Mood Ring.
 * Draws and holds aggression from nearby hostile and angered mobs so the owner can escape.
 */
public final class HologramCloneEntity extends LivingEntity {
    public static final int DEFAULT_LIFETIME_TICKS = 240; // 12 seconds
    public static final double TAUNT_RADIUS = 20.0D;
    public static final int DEFAULT_HOLOGRAM_COLOR = 0x4CE8FF;

    private static final int TAUNT_INTERVAL_TICKS = 10;
    private static final DustParticleOptions HOLOGRAM_DUST =
            new DustParticleOptions(new Vector3f(0.28F, 0.90F, 1.0F), 0.72F);

    private static final EntityDataAccessor<Optional<UUID>> DATA_OWNER_UUID =
            SynchedEntityData.defineId(HologramCloneEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<String> DATA_OWNER_NAME =
            SynchedEntityData.defineId(HologramCloneEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_AGE_TICKS =
            SynchedEntityData.defineId(HologramCloneEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_MAX_LIFETIME =
            SynchedEntityData.defineId(HologramCloneEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_HOLOGRAM_COLOR =
            SynchedEntityData.defineId(HologramCloneEntity.class, EntityDataSerializers.INT);

    private float lockedYaw;

    public HologramCloneEntity(EntityType<? extends HologramCloneEntity> type, Level level) {
        super(type, level);
        this.noPhysics = false;
        this.setNoGravity(true);
    }

    public HologramCloneEntity(Level level, Player owner, Vec3 pos, float yaw, int maxLifetimeTicks, int hologramColor) {
        this(ModEntities.HOLOGRAM_CLONE.get(), level);
        this.setPos(pos.x, pos.y, pos.z);
        this.lockedYaw = yaw;
        this.setYRot(yaw);
        this.setYBodyRot(yaw);
        this.setYHeadRot(yaw);
        this.yRotO = yaw;
        this.yBodyRotO = yaw;
        this.yHeadRotO = yaw;
        this.setXRot(0.0F);
        this.xRotO = 0.0F;
        this.entityData.set(DATA_OWNER_UUID, Optional.of(owner.getUUID()));
        this.entityData.set(DATA_OWNER_NAME, owner.getScoreboardName());
        this.entityData.set(DATA_AGE_TICKS, 0);
        this.entityData.set(DATA_MAX_LIFETIME, Math.max(20, maxLifetimeTicks));
        this.entityData.set(DATA_HOLOGRAM_COLOR, hologramColor);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return LivingEntity.createLivingAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_OWNER_UUID, Optional.empty());
        this.entityData.define(DATA_OWNER_NAME, "");
        this.entityData.define(DATA_AGE_TICKS, 0);
        this.entityData.define(DATA_MAX_LIFETIME, DEFAULT_LIFETIME_TICKS);
        this.entityData.define(DATA_HOLOGRAM_COLOR, DEFAULT_HOLOGRAM_COLOR);
    }

    @Nullable
    public UUID getOwnerUuid() {
        return this.entityData.get(DATA_OWNER_UUID).orElse(null);
    }

    public String getOwnerName() {
        return this.entityData.get(DATA_OWNER_NAME);
    }

    public int getAgeTicks() {
        return this.entityData.get(DATA_AGE_TICKS);
    }

    public int getMaxLifetimeTicks() {
        return this.entityData.get(DATA_MAX_LIFETIME);
    }

    public int getHologramColor() {
        return this.entityData.get(DATA_HOLOGRAM_COLOR);
    }

    public boolean isOwnedBy(@Nullable Entity entity) {
        if (entity == null) {
            return false;
        }
        UUID owner = getOwnerUuid();
        return owner != null && owner.equals(entity.getUUID());
    }

    @Override
    public void tick() {
        super.tick();
        this.setDeltaMovement(Vec3.ZERO);
        this.setYRot(this.lockedYaw);
        this.setYBodyRot(this.lockedYaw);
        this.setYHeadRot(this.lockedYaw);
        this.yBodyRotO = this.lockedYaw;
        this.yHeadRotO = this.lockedYaw;

        if (level().isClientSide) {
            spawnAmbientClientParticles();
            return;
        }

        if (!isAlive()) {
            return;
        }

        int age = getAgeTicks() + 1;
        this.entityData.set(DATA_AGE_TICKS, age);

        if (age > 1 && age % TAUNT_INTERVAL_TICKS == 0) {
            tauntNearbyEnemies();
        }

        if (age >= getMaxLifetimeTicks()) {
            dissolve(true);
        }
    }

    private void spawnAmbientClientParticles() {
        if (tickCount % 8 == 0) {
            double angle = (tickCount * 0.35D) % (Math.PI * 2.0D);
            double px = getX() + Math.cos(angle) * 0.42D;
            double pz = getZ() + Math.sin(angle) * 0.42D;
            double py = getY() + 0.15D + random.nextDouble() * 1.55D;
            level().addParticle(HOLOGRAM_DUST, px, py, pz, 0.0D, 0.025D, 0.0D);
        }
    }

    /**
     * Redirects aggression of nearby hostile mobs (and any mob currently targeting the owner)
     * onto this stationary hologram clone.
     */
    public int tauntNearbyEnemies() {
        if (level().isClientSide || !isAlive()) {
            return 0;
        }
        UUID ownerUuid = getOwnerUuid();
        List<Mob> nearby = level().getEntitiesOfClass(
                Mob.class,
                getBoundingBox().inflate(TAUNT_RADIUS),
                mob -> shouldRedirectMob(mob, ownerUuid)
        );

        int redirected = 0;
        for (Mob mob : nearby) {
            if (redirectMob(mob, ownerUuid)) {
                redirected++;
            }
        }
        return redirected;
    }

    public boolean shouldRedirectMob(Mob mob, @Nullable UUID ownerUuid) {
        if (mob == null || !mob.isAlive() || mob.isNoAi() || !mob.canAttack(this)) {
            return false;
        }
        if (ownerUuid != null && mob instanceof TamableAnimal tamable && ownerUuid.equals(tamable.getOwnerUUID())) {
            return false;
        }
        if (mob instanceof Enemy) {
            return true;
        }
        LivingEntity currentTarget = mob.getTarget();
        if (currentTarget != null && ownerUuid != null && ownerUuid.equals(currentTarget.getUUID())) {
            return true;
        }
        LivingEntity hurtBy = mob.getLastHurtByMob();
        if (hurtBy != null && ownerUuid != null && ownerUuid.equals(hurtBy.getUUID())) {
            return true;
        }
        return mob instanceof NeutralMob neutral
                && ownerUuid != null
                && ownerUuid.equals(neutral.getPersistentAngerTarget());
    }

    private boolean redirectMob(Mob mob, @Nullable UUID ownerUuid) {
        mob.setTarget(this);

        if (ownerUuid != null) {
            LivingEntity hurtBy = mob.getLastHurtByMob();
            if (hurtBy != null && ownerUuid.equals(hurtBy.getUUID())) {
                mob.setLastHurtByMob(this);
            }
            if (mob instanceof NeutralMob neutral && ownerUuid.equals(neutral.getPersistentAngerTarget())) {
                neutral.setPersistentAngerTarget(this.getUUID());
            }
        }

        Brain<?> brain = mob.getBrain();
        if (brain.checkMemory(MemoryModuleType.ATTACK_TARGET, MemoryStatus.REGISTERED)) {
            brain.setMemory(MemoryModuleType.ATTACK_TARGET, this);
        }
        if (brain.checkMemory(MemoryModuleType.ANGRY_AT, MemoryStatus.REGISTERED)) {
            brain.setMemory(MemoryModuleType.ANGRY_AT, this.getUUID());
        }
        return true;
    }

    /** Cleanly powers down and removes this hologram with particles and sound. */
    public void dissolve(boolean playSound) {
        if (!level().isClientSide && level() instanceof ServerLevel serverLevel) {
            HologramMoodRingEvents.untrackActiveHologram(getOwnerUuid(), this);
            spawnBurstParticles(serverLevel, 8);
            if (playSound) {
                serverLevel.playSound(null, getX(), getY() + 0.9D, getZ(),
                        SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.55F, 1.85F);
            }
        }
        discard();
    }

    @Override
    public void onRemovedFromWorld() {
        super.onRemovedFromWorld();
        if (!level().isClientSide) {
            HologramMoodRingEvents.untrackActiveHologram(getOwnerUuid(), this);
        }
    }

    @Override
    public void onAddedToWorld() {
        super.onAddedToWorld();
        if (!level().isClientSide) {
            UUID owner = getOwnerUuid();
            if (owner != null) {
                HologramMoodRingEvents.trackActiveHologram(owner, this);
            }
        }
    }

    private void spawnBurstParticles(ServerLevel serverLevel, int count) {
        serverLevel.sendParticles(HOLOGRAM_DUST,
                getX(), getY() + 0.95D, getZ(),
                count, 0.32D, 0.62D, 0.32D, 0.03D);
        serverLevel.sendParticles(ParticleTypes.END_ROD,
                getX(), getY() + 0.95D, getZ(),
                Math.max(2, count / 3), 0.22D, 0.52D, 0.22D, 0.04D);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isRemoved()) {
            return false;
        }
        if (source.is(DamageTypes.FELL_OUT_OF_WORLD) || source.is(DamageTypes.GENERIC_KILL)) {
            dissolve(false);
            return true;
        }
        if (isIgnoredHazard(source)) {
            return false;
        }
        Entity attacker = source.getEntity();
        if (attacker != null && isOwnedBy(attacker)) {
            return false;
        }

        boolean damaged = super.hurt(source, amount);
        if (damaged && level() instanceof ServerLevel serverLevel) {
            spawnBurstParticles(serverLevel, 5);
            serverLevel.playSound(null, getX(), getY() + 0.9D, getZ(),
                    SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.65F, 1.6F + random.nextFloat() * 0.3F);
            if (getHealth() <= 0.0F) {
                dissolve(true);
            }
        }
        return damaged;
    }

    private static boolean isIgnoredHazard(DamageSource source) {
        return source.is(DamageTypes.DROWN)
                || source.is(DamageTypes.IN_WALL)
                || source.is(DamageTypes.FALL)
                || source.is(DamageTypes.STARVE)
                || source.is(DamageTypes.CRAMMING)
                || source.is(DamageTypes.FREEZE)
                || source.is(DamageTypes.DRY_OUT)
                || source.is(DamageTypes.SWEET_BERRY_BUSH)
                || source.is(DamageTypes.CACTUS);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (player.isShiftKeyDown() && isOwnedBy(player)) {
            if (!level().isClientSide) {
                dissolve(true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.interact(player, hand);
    }

    @Override
    protected void tickDeath() {
        dissolve(false);
    }

    @Override
    public boolean attackable() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
        // Stationary projection cannot be pushed.
    }

    @Override
    public void push(Entity entity) {
        // Stationary projection cannot be pushed.
    }

    @Override
    public void push(double x, double y, double z) {
        // Stationary projection cannot be pushed.
    }

    @Override
    public void knockback(double strength, double x, double z) {
        // Stationary projection ignores knockback.
    }

    @Override
    public void travel(Vec3 travelVector) {
        setDeltaMovement(Vec3.ZERO);
    }

    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return false;
    }

    @Override
    public boolean isAffectedByPotions() {
        return false;
    }

    @Override
    public boolean shouldDropExperience() {
        return false;
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    @Override
    public boolean shouldShowName() {
        return false;
    }

    @Override
    public boolean displayFireAnimation() {
        return false;
    }

    @Nullable
    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.AMETHYST_CLUSTER_HIT;
    }

    @Nullable
    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BEACON_DEACTIVATE;
    }

    @Override
    public Iterable<ItemStack> getArmorSlots() {
        return Collections.emptyList();
    }

    @Override
    public ItemStack getItemBySlot(EquipmentSlot slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public void setItemSlot(EquipmentSlot slot, ItemStack stack) {
        // Hologram does not store equipment items.
    }

    @Override
    public HumanoidArm getMainArm() {
        return HumanoidArm.RIGHT;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        UUID owner = getOwnerUuid();
        if (owner != null) {
            tag.putUUID("OwnerUuid", owner);
        }
        tag.putString("OwnerName", getOwnerName());
        tag.putInt("AgeTicks", getAgeTicks());
        tag.putInt("MaxLifetimeTicks", getMaxLifetimeTicks());
        tag.putInt("HologramColor", getHologramColor());
        tag.putFloat("LockedYaw", this.lockedYaw);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("OwnerUuid")) {
            this.entityData.set(DATA_OWNER_UUID, Optional.of(tag.getUUID("OwnerUuid")));
        }
        if (tag.contains("OwnerName")) {
            this.entityData.set(DATA_OWNER_NAME, tag.getString("OwnerName"));
        }
        if (tag.contains("AgeTicks")) {
            this.entityData.set(DATA_AGE_TICKS, tag.getInt("AgeTicks"));
        }
        if (tag.contains("MaxLifetimeTicks")) {
            this.entityData.set(DATA_MAX_LIFETIME, Math.max(20, tag.getInt("MaxLifetimeTicks")));
        }
        if (tag.contains("HologramColor")) {
            this.entityData.set(DATA_HOLOGRAM_COLOR, tag.getInt("HologramColor"));
        }
        if (tag.contains("LockedYaw")) {
            this.lockedYaw = tag.getFloat("LockedYaw");
            this.setYRot(this.lockedYaw);
            this.setYBodyRot(this.lockedYaw);
            this.setYHeadRot(this.lockedYaw);
        }
    }
}
