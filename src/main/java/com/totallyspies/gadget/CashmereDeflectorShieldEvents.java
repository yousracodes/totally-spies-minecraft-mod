package com.totallyspies.gadget;

import com.totallyspies.TotallySpies;
import com.totallyspies.entity.GrapplingHookEntity;
import com.totallyspies.item.CashmereDeflectorShieldItem;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Intercepts incoming projectiles hitting a wearer of the Cashmere Deflector Shield
 * and reflects them back toward their attackers.
 */
@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID)
public final class CashmereDeflectorShieldEvents {
    private static final double MIN_REFLECT_SPEED = 1.25D;
    private static final double MAX_ARC_SLOPE = 0.35D;

    private CashmereDeflectorShieldEvents() {
    }

    public static boolean isWearingShield(LivingEntity entity) {
        return entity.isAlive()
                && entity.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof CashmereDeflectorShieldItem;
    }

    @SubscribeEvent
    public static void onProjectileImpact(ProjectileImpactEvent event) {
        if (!(event.getRayTraceResult() instanceof EntityHitResult entityHit)) {
            return;
        }
        if (!(entityHit.getEntity() instanceof LivingEntity wearer) || !isWearingShield(wearer)) {
            return;
        }

        Projectile projectile = event.getProjectile();
        if (shouldIgnoreProjectile(projectile, wearer)) {
            return;
        }

        event.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
        if (!projectile.level().isClientSide) {
            reflectProjectile(projectile, wearer, entityHit.getLocation());
        }
    }

    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        LivingEntity wearer = event.getEntity();
        if (wearer.level().isClientSide || !isWearingShield(wearer)) {
            return;
        }
        if (!(event.getSource().getDirectEntity() instanceof Projectile projectile)) {
            return;
        }
        if (shouldIgnoreProjectile(projectile, wearer)) {
            return;
        }

        // Fallback protection for custom projectiles that deal damage without firing ProjectileImpactEvent.
        event.setCanceled(true);
        reflectProjectile(projectile, wearer, projectile.position());
    }

    private static boolean shouldIgnoreProjectile(Projectile projectile, LivingEntity wearer) {
        if (projectile instanceof FishingHook || projectile instanceof GrapplingHookEntity) {
            return true;
        }
        if (wearer instanceof Player player && player.isSpectator()) {
            return true;
        }
        return projectile.getOwner() == wearer;
    }

    private static void reflectProjectile(Projectile projectile, LivingEntity wearer, Vec3 impactPos) {
        Entity attacker = projectile.getOwner();
        double speed = Math.max(projectile.getDeltaMovement().length(), MIN_REFLECT_SPEED);
        Vec3 direction = computeReflectionDirection(projectile, wearer, attacker, impactPos, speed);

        Vec3 safePos = impactPos.add(direction.scale(0.55D));
        if (wearer.getBoundingBox().inflate(0.15D).contains(safePos)) {
            double clearance = wearer.getBbWidth() * 0.65D + projectile.getBbWidth() * 0.5D + 0.45D;
            safePos = new Vec3(wearer.getX(), impactPos.y, wearer.getZ()).add(direction.scale(clearance));
        }
        projectile.setPos(safePos.x, safePos.y, safePos.z);

        Vec3 velocity = direction.scale(speed);
        projectile.setDeltaMovement(velocity);

        double horizontal = Math.sqrt(direction.x * direction.x + direction.z * direction.z);
        float yRot = (float) (Mth.atan2(direction.x, direction.z) * (180.0D / Math.PI));
        float xRot = (float) (Mth.atan2(direction.y, horizontal) * (180.0D / Math.PI));
        projectile.setYRot(yRot);
        projectile.yRotO = yRot;
        projectile.setXRot(xRot);
        projectile.xRotO = xRot;

        if (projectile instanceof AbstractHurtingProjectile hurting) {
            hurting.xPower = direction.x * 0.1D;
            hurting.yPower = direction.y * 0.1D;
            hurting.zPower = direction.z * 0.1D;
        }

        projectile.setOwner(wearer);
        projectile.hasImpulse = true;

        ItemStack chest = wearer.getItemBySlot(EquipmentSlot.CHEST);
        chest.hurtAndBreak(1, wearer, entity -> entity.broadcastBreakEvent(EquipmentSlot.CHEST));

        wearer.level().playSound(null, wearer.blockPosition(), SoundEvents.SHIELD_BLOCK,
                SoundSource.PLAYERS, 0.85F, 1.15F);
        if (wearer.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    impactPos.x, impactPos.y, impactPos.z,
                    8, 0.2D, 0.2D, 0.2D, 0.08D);
        }
    }

    private static Vec3 computeReflectionDirection(Projectile projectile, LivingEntity wearer,
                                                   Entity attacker, Vec3 origin, double speed) {
        if (attacker != null && attacker.isAlive() && attacker != wearer && attacker.level() == projectile.level()) {
            Vec3 targetPoint = attacker.getBoundingBox().getCenter();
            Vec3 toAttacker = targetPoint.subtract(origin);
            double distance = toAttacker.length();
            if (distance > 1.0E-4D) {
                double arcLift = 0.0D;
                if (!projectile.isNoGravity()) {
                    double gravity = projectile instanceof AbstractArrow ? 0.05D
                            : (projectile instanceof ThrowableProjectile ? 0.03D : 0.025D);
                    double flightTicks = distance / speed;
                    arcLift = Math.min(distance * MAX_ARC_SLOPE, 0.5D * gravity * flightTicks * flightTicks);
                }
                return toAttacker.add(0.0D, arcLift, 0.0D).normalize();
            }
        }

        Vec3 incoming = projectile.getDeltaMovement();
        if (incoming.lengthSqr() > 1.0E-6D) {
            return incoming.normalize().scale(-1.0D);
        }
        return wearer.getLookAngle().normalize();
    }
}
