package com.totallyspies.entity;

import com.totallyspies.registry.ModEntities;
import com.totallyspies.registry.ModItems;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class TitaniumWebProjectileEntity extends ThrowableItemProjectile {
    private static final int MAX_LIFETIME_TICKS = 60;

    public TitaniumWebProjectileEntity(EntityType<? extends TitaniumWebProjectileEntity> entityType, Level level) {
        super(entityType, level);
    }

    public TitaniumWebProjectileEntity(Level level, LivingEntity owner) {
        super(ModEntities.TITANIUM_WEB_PROJECTILE.get(), owner, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.METALLIC_COBWEB.get();
    }

    @Override
    public void tick() {
        super.tick();
        if (tickCount > MAX_LIFETIME_TICKS) {
            discard();
        }
    }

    @Override
    protected void onHit(HitResult hitResult) {
        super.onHit(hitResult);
        if (!level().isClientSide) {
            Vec3 deploymentPosition = hitResult.getLocation();
            if (hitResult instanceof BlockHitResult blockHit) {
                deploymentPosition = deploymentPosition.add(Vec3.atLowerCornerOf(blockHit.getDirection().getNormal()).scale(0.12D));
            }
            TitaniumWebFieldEntity field = new TitaniumWebFieldEntity(level(), deploymentPosition);
            level().addFreshEntity(field);
            discard();
        }
    }
}
