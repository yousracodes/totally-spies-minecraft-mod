package com.totallyspies.gadget;

import com.totallyspies.TotallySpies;
import com.totallyspies.config.TotallySpiesConfig;
import com.totallyspies.entity.GrapplingHookEntity;
import com.totallyspies.item.ReversePolarisingHairclipItem;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import java.util.List;

/**
 * Reverses the direction of incoming projectiles around any entity wearing the Reverse Polarising Hairclip.
 */
@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID)
public final class ReversePolarisingHairclipEvents {
    public static final double POLARITY_FIELD_RADIUS = 2.75D;
    private static final double MIN_REVERSE_SPEED = 1.25D;
    private static final double MIN_APPROACH_ALIGNMENT = 0.35D;
    private static final DustParticleOptions POLARITY_DUST =
            new DustParticleOptions(new Vector3f(0.84F, 0.32F, 0.88F), 1.15F);

    private ReversePolarisingHairclipEvents() {
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity wearer = event.getEntity();
        if (wearer.level().isClientSide
                || !TotallySpiesConfig.hairclipDeflectProjectiles()
                || !ReversePolarisingHairclipItem.isWearing(wearer)) {
            return;
        }
        if (wearer instanceof Player player && player.isSpectator()) {
            return;
        }

        AABB field = wearer.getBoundingBox().inflate(POLARITY_FIELD_RADIUS);
        List<Projectile> nearby = wearer.level().getEntitiesOfClass(Projectile.class, field);
        if (nearby.isEmpty()) {
            return;
        }

        Vec3 wearerCenter = wearer.getBoundingBox().getCenter();
        for (Projectile projectile : nearby) {
            if (shouldIgnoreProjectile(projectile, wearer)) {
                continue;
            }
            Vec3 velocity = projectile.getDeltaMovement();
            if (velocity.lengthSqr() < 1.0E-4D) {
                continue;
            }
            Vec3 toWearer = wearerCenter.subtract(projectile.position());
            if (toWearer.lengthSqr() < 1.0E-6D) {
                continue;
            }
            double alignment = velocity.normalize().dot(toWearer.normalize());
            if (alignment >= MIN_APPROACH_ALIGNMENT) {
                reverseProjectile(projectile, wearer, projectile.position());
                if (!ReversePolarisingHairclipItem.isWearing(wearer)) {
                    break;
                }
            }
        }
    }

    @SubscribeEvent
    public static void onProjectileImpact(ProjectileImpactEvent event) {
        if (!TotallySpiesConfig.hairclipDeflectProjectiles()) {
            return;
        }
        if (!(event.getRayTraceResult() instanceof EntityHitResult entityHit)) {
            return;
        }
        if (!(entityHit.getEntity() instanceof LivingEntity wearer)
                || !ReversePolarisingHairclipItem.isWearing(wearer)) {
            return;
        }

        Projectile projectile = event.getProjectile();
        if (shouldIgnoreProjectile(projectile, wearer)) {
            return;
        }

        event.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
        if (!projectile.level().isClientSide) {
            reverseProjectile(projectile, wearer, entityHit.getLocation());
        }
    }

    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        LivingEntity wearer = event.getEntity();
        if (wearer.level().isClientSide || !ReversePolarisingHairclipItem.isWearing(wearer)) {
            return;
        }
        if (!(event.getSource().getDirectEntity() instanceof Projectile projectile)) {
            return;
        }
        if (shouldIgnoreProjectile(projectile, wearer)) {
            return;
        }

        event.setCanceled(true);
        reverseProjectile(projectile, wearer, projectile.position());
    }

    private static boolean shouldIgnoreProjectile(Projectile projectile, LivingEntity wearer) {
        if (projectile == null || !projectile.isAlive()) {
            return true;
        }
        if (projectile instanceof FishingHook || projectile instanceof GrapplingHookEntity) {
            return true;
        }
        if (projectile instanceof AbstractArrow arrow && arrow.onGround()) {
            return true;
        }
        if (wearer instanceof Player player && player.isSpectator()) {
            return true;
        }
        return projectile.getOwner() == wearer;
    }

    private static void reverseProjectile(Projectile projectile, LivingEntity wearer, Vec3 origin) {
        Vec3 incoming = projectile.getDeltaMovement();
        Vec3 direction = computeReversedDirection(projectile, wearer, origin, incoming);
        double speed = Math.max(incoming.length(), MIN_REVERSE_SPEED);

        Vec3 safePos = origin;
        if (wearer.getBoundingBox().inflate(0.2D).contains(safePos)) {
            double clearance = wearer.getBbWidth() * 0.65D + projectile.getBbWidth() * 0.5D + 0.45D;
            safePos = new Vec3(wearer.getX(), origin.y, wearer.getZ()).add(direction.scale(clearance));
            projectile.setPos(safePos.x, safePos.y, safePos.z);
        }

        projectile.setDeltaMovement(direction.scale(speed));

        double horizontal = Math.sqrt(direction.x * direction.x + direction.z * direction.z);
        float yRot = (float) (Mth.atan2(direction.x, direction.z) * (180.0D / Math.PI));
        float xRot = (float) (Mth.atan2(direction.y, horizontal) * (180.0D / Math.PI));
        projectile.setYRot(yRot);
        projectile.yRotO = yRot;
        projectile.setXRot(xRot);
        projectile.xRotO = xRot;

        if (projectile instanceof AbstractHurtingProjectile hurting) {
            double powerMag = Math.sqrt(
                    hurting.xPower * hurting.xPower
                            + hurting.yPower * hurting.yPower
                            + hurting.zPower * hurting.zPower);
            double scale = Math.max(powerMag, 0.1D);
            hurting.xPower = direction.x * scale;
            hurting.yPower = direction.y * scale;
            hurting.zPower = direction.z * scale;
        }

        projectile.setOwner(wearer);
        projectile.hasImpulse = true;

        ItemStack worn = ReversePolarisingHairclipItem.getWornStack(wearer);
        if (!worn.isEmpty() && worn.isDamageableItem()) {
            worn.hurtAndBreak(1, wearer, entity -> entity.broadcastBreakEvent(EquipmentSlot.HEAD));
        }

        wearer.level().playSound(null, wearer.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS, 0.9F, 1.35F);
        if (wearer.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(POLARITY_DUST,
                    safePos.x, safePos.y, safePos.z,
                    10, 0.25D, 0.25D, 0.25D, 0.05D);
            serverLevel.sendParticles(ParticleTypes.REVERSE_PORTAL,
                    safePos.x, safePos.y, safePos.z,
                    6, 0.2D, 0.2D, 0.2D, 0.04D);
        }
    }

    private static Vec3 computeReversedDirection(Projectile projectile, LivingEntity wearer,
                                                 Vec3 origin, Vec3 incoming) {
        if (incoming.lengthSqr() > 1.0E-6D) {
            return incoming.normalize().scale(-1.0D);
        }
        if (projectile instanceof AbstractHurtingProjectile hurting) {
            Vec3 power = new Vec3(hurting.xPower, hurting.yPower, hurting.zPower);
            if (power.lengthSqr() > 1.0E-6D) {
                return power.normalize().scale(-1.0D);
            }
        }
        Vec3 away = origin.subtract(wearer.getBoundingBox().getCenter());
        if (away.lengthSqr() > 1.0E-6D) {
            return away.normalize();
        }
        return wearer.getLookAngle().normalize();
    }
}
