package com.totallyspies.entity;

import com.totallyspies.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public class TitaniumWebFieldEntity extends Entity {
    private static final EntityDataAccessor<CompoundTag> CAPTURED_MOBS =
            SynchedEntityData.defineId(TitaniumWebFieldEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final double RADIUS = 3.5D;
    private static final int FIELD_DURATION_TICKS = 160;
    private static final int MAX_CAPTURED_MOBS = 5;
    private static final int ROOT_DURATION_TICKS = 40;
    private static final int SLOW_DURATION_TICKS = 140;
    private static final int CAPTURE_SCAN_INTERVAL_TICKS = 4;
    private final Map<UUID, Integer> capturedMobs = new LinkedHashMap<>();

    public TitaniumWebFieldEntity(EntityType<? extends TitaniumWebFieldEntity> entityType, Level level) {
        super(entityType, level);
        noPhysics = true;
    }

    public TitaniumWebFieldEntity(Level level, Vec3 position) {
        this(ModEntities.TITANIUM_WEB_FIELD.get(), level);
        setPos(position.x, position.y + 0.05D, position.z);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            return;
        }

        if (tickCount == 1) {
            level().playSound(null, blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 0.9F, 1.4F);
        }

        if (tickCount == 1 || tickCount % CAPTURE_SCAN_INTERVAL_TICKS == 0) {
            captureNearbyMobs();
        }
        holdRootedMobs();

        if (tickCount >= FIELD_DURATION_TICKS) {
            discard();
        }
    }

    private void captureNearbyMobs() {
        if (capturedMobs.size() >= MAX_CAPTURED_MOBS) {
            return;
        }

        boolean captureStateChanged = false;
        AABB area = getBoundingBox().inflate(RADIUS, 2.0D, RADIUS);
        for (Mob mob : level().getEntitiesOfClass(Mob.class, area, this::canCapture)) {
            if (capturedMobs.size() >= MAX_CAPTURED_MOBS) {
                break;
            }

            if (mob instanceof BaseVillainBossEntity) {
                mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
            } else {
                mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SLOW_DURATION_TICKS, 4));
            }
            capturedMobs.put(mob.getUUID(), tickCount);
            captureStateChanged = true;
        }
        if (captureStateChanged) {
            syncCapturedMobs();
        }
    }

    private void syncCapturedMobs() {
        ListTag captures = new ListTag();
        for (Map.Entry<UUID, Integer> entry : capturedMobs.entrySet()) {
            Entity entity = ((ServerLevel) level()).getEntity(entry.getKey());
            if (entity == null) {
                continue;
            }

            CompoundTag capture = new CompoundTag();
            capture.putInt("EntityId", entity.getId());
            capture.putInt("CaptureTick", entry.getValue());
            captures.add(capture);
        }

        CompoundTag data = new CompoundTag();
        data.put("Captures", captures);
        entityData.set(CAPTURED_MOBS, data);
    }

    public ListTag getCapturedMobsForRendering() {
        return entityData.get(CAPTURED_MOBS).getList("Captures", CompoundTag.TAG_COMPOUND);
    }

    private boolean canCapture(Mob mob) {
        if (!mob.isAlive() || capturedMobs.containsKey(mob.getUUID())) {
            return false;
        }
        double horizontalDistance = new Vec3(mob.getX() - getX(), 0.0D, mob.getZ() - getZ()).lengthSqr();
        if (horizontalDistance > RADIUS * RADIUS) {
            return false;
        }
        Vec3 target = mob.getBoundingBox().getCenter();
        return level().clip(new ClipContext(position(), target, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    private void holdRootedMobs() {
        for (Map.Entry<UUID, Integer> entry : capturedMobs.entrySet()) {
            Entity entity = ((ServerLevel) level()).getEntity(entry.getKey());
            if (!(entity instanceof Mob mob) || !mob.isAlive() || mob instanceof BaseVillainBossEntity) {
                continue;
            }
            if (tickCount - entry.getValue() >= ROOT_DURATION_TICKS) {
                continue;
            }

            Vec3 movement = mob.getDeltaMovement();
            mob.setDeltaMovement(0.0D, Math.min(0.0D, movement.y), 0.0D);
            mob.getNavigation().stop();
            mob.hurtMarked = true;
        }
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(CAPTURED_MOBS, new CompoundTag());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
