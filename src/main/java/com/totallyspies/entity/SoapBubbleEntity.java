package com.totallyspies.entity;

import com.totallyspies.registry.ModEntities;
import com.totallyspies.registry.ModParticles;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

public class SoapBubbleEntity extends Entity {
    public static final int PHASE_FLYING = 0;
    public static final int PHASE_TRAPPING = 1;

    public static final int MAX_FLY_TICKS = 90;
    public static final int DEFAULT_TRAP_TICKS = 120;
    public static final int BOSS_TRAP_TICKS = 60;
    private static final double FLOAT_RISE_HEIGHT = 2.6D;
    private static final double FLOAT_RISE_SPEED = 0.036D;

    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(
            SoapBubbleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> BUBBLE_SCALE = SynchedEntityData.defineId(
            SoapBubbleEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> REMAINING_TICKS = SynchedEntityData.defineId(
            SoapBubbleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MAX_PHASE_TICKS = SynchedEntityData.defineId(
            SoapBubbleEntity.class, EntityDataSerializers.INT);

    @Nullable
    private UUID ownerUuid;
    private double captureStartY;
    private float targetScale = 1.0F;
    private boolean popped;

    public SoapBubbleEntity(EntityType<? extends SoapBubbleEntity> entityType, Level level) {
        super(entityType, level);
        this.noPhysics = true;
    }

    public SoapBubbleEntity(Level level, LivingEntity owner, float initialScale) {
        this(ModEntities.SOAP_BUBBLE.get(), level);
        this.ownerUuid = owner.getUUID();
        this.targetScale = Mth.clamp(initialScale, 0.65F, 1.25F);
        this.entityData.set(BUBBLE_SCALE, this.targetScale);
        this.entityData.set(REMAINING_TICKS, MAX_FLY_TICKS);
        this.entityData.set(MAX_PHASE_TICKS, MAX_FLY_TICKS);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(PHASE, PHASE_FLYING);
        this.entityData.define(BUBBLE_SCALE, 1.0F);
        this.entityData.define(REMAINING_TICKS, MAX_FLY_TICKS);
        this.entityData.define(MAX_PHASE_TICKS, MAX_FLY_TICKS);
    }

    public int getPhase() {
        return this.entityData.get(PHASE);
    }

    public boolean isTrapping() {
        return getPhase() == PHASE_TRAPPING;
    }

    public float getBubbleScale() {
        return this.entityData.get(BUBBLE_SCALE);
    }

    public int getRemainingTicks() {
        return this.entityData.get(REMAINING_TICKS);
    }

    public int getMaxPhaseTicks() {
        return Math.max(1, this.entityData.get(MAX_PHASE_TICKS));
    }

    public float getPopUrgency() {
        if (!isTrapping()) {
            return 0.0F;
        }
        int remaining = getRemainingTicks();
        if (remaining > 20) {
            return 0.0F;
        }
        return Mth.clamp(1.0F - remaining / 20.0F, 0.0F, 1.0F);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (BUBBLE_SCALE.equals(key)) {
            refreshDimensions();
        }
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        float scale = getBubbleScale();
        return EntityDimensions.scalable(scale, scale);
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    @Override
    public boolean canRiderInteract() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isInvulnerableTo(source) || this.popped) {
            return false;
        }
        if (!level().isClientSide) {
            // Allow popping the bubble early by attacking it (ignore trapped passenger self-hits)
            Entity attacker = source.getEntity();
            if (attacker != null && hasPassenger(attacker)) {
                return false;
            }
            pop();
        }
        return true;
    }

    @Override
    public void positionRider(Entity passenger, MoveFunction moveFunction) {
        if (!hasPassenger(passenger)) {
            return;
        }
        float diameter = getBubbleScale();
        double yOffset = Math.max(0.08D, (diameter - passenger.getBbHeight()) * 0.5D);
        moveFunction.accept(passenger, getX(), getY() + yOffset, getZ());
    }

    @Override
    public void tick() {
        super.tick();
        if (this.popped) {
            return;
        }

        if (level().isClientSide) {
            tickClient();
            return;
        }

        int remaining = getRemainingTicks() - 1;
        this.entityData.set(REMAINING_TICKS, remaining);
        if (remaining <= 0) {
            pop();
            return;
        }

        if (isTrapping()) {
            tickTrapping();
        } else {
            tickFlying();
        }
    }

    private void tickClient() {
        Vec3 motion = getDeltaMovement();
        setPos(getX() + motion.x, getY() + motion.y, getZ() + motion.z);

        // Occasional subtle pink sparkle around the floating bubble
        if (this.tickCount % 7 == 0) {
            float radius = getBubbleScale() * 0.55F;
            double angle = this.random.nextDouble() * Math.PI * 2.0D;
            double ox = Math.cos(angle) * radius;
            double oz = Math.sin(angle) * radius;
            double oy = this.random.nextDouble() * getBubbleScale();
            level().addParticle(ModParticles.SOAP_BUBBLE_POP.get(),
                    getX() + ox, getY() + oy, getZ() + oz,
                    ox * 0.02D, 0.015D, oz * 0.02D);
        }
    }

    private void tickFlying() {
        Vec3 currentPos = position();
        Vec3 velocity = getDeltaMovement();
        // Slight buoyancy and gentle drag so it feels like a giant floating soap bubble
        velocity = velocity.scale(0.985D).add(0.0D, 0.0025D, 0.0D);
        Vec3 nextPos = currentPos.add(velocity);

        // Check block collision along the travel path
        BlockHitResult blockHit = level().clip(new ClipContext(
                currentPos.add(0.0D, getBbHeight() * 0.5D, 0.0D),
                nextPos.add(0.0D, getBbHeight() * 0.5D, 0.0D),
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,
                this
        ));
        if (blockHit.getType() == HitResult.Type.BLOCK) {
            setPos(blockHit.getLocation().x, blockHit.getLocation().y - getBbHeight() * 0.5D, blockHit.getLocation().z);
            pop();
            return;
        }

        // Check entity capture along the swept box
        AABB searchBox = getBoundingBox().expandTowards(velocity).inflate(0.28D);
        List<LivingEntity> candidates = level().getEntitiesOfClass(LivingEntity.class, searchBox, this::canTrap);
        if (!candidates.isEmpty()) {
            LivingEntity target = candidates.get(0);
            trapTarget(target);
            return;
        }

        setDeltaMovement(velocity);
        setPos(nextPos.x, nextPos.y, nextPos.z);
    }

    private void tickTrapping() {
        List<Entity> passengers = getPassengers();
        if (passengers.isEmpty()) {
            pop();
            return;
        }

        Entity passenger = passengers.get(0);
        if (!passenger.isAlive() || passenger.isRemoved()) {
            pop();
            return;
        }

        // Smoothly grow bubble to wrap the trapped mob
        float currentScale = getBubbleScale();
        if (currentScale < this.targetScale) {
            float nextScale = Math.min(this.targetScale, currentScale + 0.16F);
            this.entityData.set(BUBBLE_SCALE, nextScale);
        }

        // Keep mob pacified while floating inside the bubble
        passenger.fallDistance = 0.0F;
        passenger.setDeltaMovement(Vec3.ZERO);
        if (passenger instanceof Mob mob) {
            mob.getNavigation().stop();
        }

        // Float slowly upward until reaching captureStartY + FLOAT_RISE_HEIGHT, then bob gently
        double targetY = this.captureStartY + FLOAT_RISE_HEIGHT;
        double desiredVy;
        if (getY() < targetY) {
            desiredVy = Math.min(FLOAT_RISE_SPEED, targetY - getY());
        } else {
            desiredVy = Math.sin(this.tickCount * 0.12D) * 0.012D;
        }

        // Stop rising if there's a solid ceiling directly above the bubble
        Vec3 topCheckStart = new Vec3(getX(), getY() + getBubbleScale(), getZ());
        Vec3 topCheckEnd = topCheckStart.add(0.0D, Math.max(0.15D, desiredVy + 0.1D), 0.0D);
        BlockHitResult ceilingHit = level().clip(new ClipContext(
                topCheckStart, topCheckEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (ceilingHit.getType() == HitResult.Type.BLOCK && desiredVy > 0.0D) {
            desiredVy = 0.0D;
        }

        Vec3 drift = getDeltaMovement();
        Vec3 nextVelocity = new Vec3(drift.x * 0.92D, desiredVy, drift.z * 0.92D);
        setDeltaMovement(nextVelocity);
        setPos(getX() + nextVelocity.x, getY() + nextVelocity.y, getZ() + nextVelocity.z);
    }

    private boolean canTrap(LivingEntity target) {
        if (!target.isAlive() || target.isSpectator() || target.isPassenger()) {
            return false;
        }
        if (this.ownerUuid != null && this.ownerUuid.equals(target.getUUID())) {
            return false;
        }
        if (target instanceof Player || target instanceof EnderDragon || target instanceof WitherBoss) {
            return false;
        }
        return true;
    }

    private void trapTarget(LivingEntity target) {
        int trapDuration = target instanceof BaseVillainBossEntity ? BOSS_TRAP_TICKS : DEFAULT_TRAP_TICKS;
        float mobExtent = Math.max(target.getBbWidth(), target.getBbHeight());
        this.targetScale = Mth.clamp(mobExtent * 1.38F + 0.35F, 1.25F, 3.4F);
        this.captureStartY = target.getY();

        this.entityData.set(PHASE, PHASE_TRAPPING);
        this.entityData.set(MAX_PHASE_TICKS, trapDuration);
        this.entityData.set(REMAINING_TICKS, trapDuration);

        // Snap bubble onto the mob and lift it slightly off the ground
        setPos(target.getX(), target.getY() + 0.15D, target.getZ());
        setDeltaMovement(getDeltaMovement().scale(0.18D).add(0.0D, FLOAT_RISE_SPEED, 0.0D));
        target.startRiding(this, true);

        level().playSound(null, getX(), getY(), getZ(),
                SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 0.7F, 1.45F);
        level().playSound(null, getX(), getY(), getZ(),
                SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.PLAYERS, 0.9F, 0.85F);
    }

    public void pop() {
        if (this.popped) {
            return;
        }
        this.popped = true;
        ejectPassengers();

        level().playSound(null, getX(), getY() + getBubbleScale() * 0.5D, getZ(),
                SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.PLAYERS, 1.1F, 1.15F + this.random.nextFloat() * 0.2F);
        level().playSound(null, getX(), getY() + getBubbleScale() * 0.5D, getZ(),
                SoundEvents.PUFFER_FISH_BLOW_OUT, SoundSource.PLAYERS, 0.55F, 1.65F);

        if (level() instanceof ServerLevel serverLevel) {
            float radius = getBubbleScale() * 0.52F;
            double centerY = getY() + radius;
            int count = Mth.clamp((int) (14 * getBubbleScale()), 12, 32);
            for (int i = 0; i < count; i++) {
                double theta = this.random.nextDouble() * Math.PI * 2.0D;
                double phi = Math.acos(2.0D * this.random.nextDouble() - 1.0D);
                double nx = Math.sin(phi) * Math.cos(theta);
                double ny = Math.cos(phi);
                double nz = Math.sin(phi) * Math.sin(theta);
                serverLevel.sendParticles(ModParticles.SOAP_BUBBLE_POP.get(),
                        getX() + nx * radius,
                        centerY + ny * radius,
                        getZ() + nz * radius,
                        1,
                        nx * 0.14D,
                        ny * 0.14D + 0.03D,
                        nz * 0.14D,
                        0.06D);
            }
        }

        discard();
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) {
            this.ownerUuid = tag.getUUID("Owner");
        }
        this.entityData.set(PHASE, tag.getInt("Phase"));
        float scale = tag.contains("BubbleScale") ? tag.getFloat("BubbleScale") : 1.0F;
        this.entityData.set(BUBBLE_SCALE, scale);
        this.targetScale = tag.contains("TargetScale") ? tag.getFloat("TargetScale") : scale;
        this.entityData.set(REMAINING_TICKS, tag.contains("RemainingTicks") ? tag.getInt("RemainingTicks") : MAX_FLY_TICKS);
        this.entityData.set(MAX_PHASE_TICKS, tag.contains("MaxPhaseTicks") ? tag.getInt("MaxPhaseTicks") : MAX_FLY_TICKS);
        this.captureStartY = tag.getDouble("CaptureStartY");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (this.ownerUuid != null) {
            tag.putUUID("Owner", this.ownerUuid);
        }
        tag.putInt("Phase", getPhase());
        tag.putFloat("BubbleScale", getBubbleScale());
        tag.putFloat("TargetScale", this.targetScale);
        tag.putInt("RemainingTicks", getRemainingTicks());
        tag.putInt("MaxPhaseTicks", getMaxPhaseTicks());
        tag.putDouble("CaptureStartY", this.captureStartY);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
