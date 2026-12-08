package com.totallyspies.entity;

import com.totallyspies.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public class LaserBoltEntity extends Projectile {
    private static final int MAX_LIFETIME = 40;
    private static final float DAMAGE = 6.0F;

    public LaserBoltEntity(EntityType<? extends LaserBoltEntity> entityType, Level level) {
        super(entityType, level);
    }

    public LaserBoltEntity(Level level, LivingEntity owner) {
        this(ModEntities.LASER_BOLT.get(), level);
        setOwner(owner);
        setPos(owner.getX(), owner.getEyeY() - 0.1D, owner.getZ());
    }

    @Override
    public void tick() {
        super.tick();

        HitResult hitResult = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (hitResult.getType() != HitResult.Type.MISS
                && !net.minecraftforge.event.ForgeEventFactory.onProjectileImpact(this, hitResult)) {
            onHit(hitResult);
        }

        Vec3 delta = getDeltaMovement();
        setPos(getX() + delta.x, getY() + delta.y, getZ() + delta.z);
        ProjectileUtil.rotateTowardsMovement(this, 0.2F);

        if (tickCount > MAX_LIFETIME || isInWater()) {
            discard();
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult hitResult) {
        super.onHitEntity(hitResult);

        Entity target = hitResult.getEntity();
        Entity owner = getOwner();
        target.hurt(damageSources().indirectMagic(this, owner), DAMAGE);
        discard();
    }

    @Override
    protected void defineSynchedData() {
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
