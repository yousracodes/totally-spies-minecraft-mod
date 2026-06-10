package com.totallyspies.entity;

import com.totallyspies.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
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
    private static final int MAX_LIFETIME = 60;

    public GrapplingHookEntity(EntityType<? extends GrapplingHookEntity> entityType, Level level) {
        super(entityType, level);
    }

    public GrapplingHookEntity(Level level, LivingEntity owner) {
        this(ModEntities.GRAPPLING_HOOK.get(), level);
        setOwner(owner);
        setPos(owner.getX(), owner.getEyeY() - 0.1D, owner.getZ());
    }

    @Override
    public void tick() {
        super.tick();

        HitResult hitResult = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (hitResult.getType() != HitResult.Type.MISS) {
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
    protected void onHitBlock(BlockHitResult hitResult) {
        super.onHitBlock(hitResult);
        pullOwner(hitResult.getLocation());
        discard();
    }

    @Override
    protected void onHitEntity(EntityHitResult hitResult) {
        super.onHitEntity(hitResult);
        pullOwner(hitResult.getLocation());
        discard();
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
