package com.totallyspies.gadget;

import com.totallyspies.TotallySpies;
import com.totallyspies.config.TotallySpiesConfig;
import com.totallyspies.entity.GrapplingHookEntity;
import com.totallyspies.item.AllWeatherUmbrellaItem;
import com.totallyspies.network.ModNetworking;
import com.totallyspies.network.UmbrellaImpactPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityStruckByLightningEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.Iterator;
import java.util.List;

/**
 * Server-side (and shared glide) elemental barrier logic for the All-Weather Umbrella.
 * Protects the holder and nearby allies inside the 3.2-block pink spherical dome from
 * rain, snow, freezing, lightning, fire, lava, drowning, fall damage, explosions,
 * hostile mobs, and incoming projectiles.
 */
@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID)
public final class AllWeatherUmbrellaEvents {
    private static final double BARRIER_RADIUS = AllWeatherUmbrellaItem.BARRIER_RADIUS;
    private static final double BARRIER_RADIUS_SQ = BARRIER_RADIUS * BARRIER_RADIUS;
    private static final double MAX_GLIDE_FALL_SPEED = -0.26D;
    private static final double MIN_DEFLECT_SPEED = 1.15D;
    private static final int WEATHER_DRAIN_INTERVAL_TICKS = 80;
    private static final DustParticleOptions PINK_ENERGY_DUST =
            new DustParticleOptions(new Vector3f(1.0F, 0.42F, 0.78F), 1.15F);
    private static final DustParticleOptions WHITE_PINK_DUST =
            new DustParticleOptions(new Vector3f(1.0F, 0.85F, 0.95F), 1.35F);

    private AllWeatherUmbrellaEvents() {
    }

    public static boolean isProtectedAlly(LivingEntity holder, LivingEntity candidate) {
        if (candidate == holder) {
            return true;
        }
        if (candidate instanceof Enemy) {
            return false;
        }
        if (candidate instanceof Player || candidate instanceof AbstractVillager || candidate instanceof AbstractGolem) {
            return true;
        }
        if (candidate instanceof TamableAnimal tamable && tamable.isTame()) {
            return true;
        }
        return !candidate.isAlliedTo(holder) ? !(candidate instanceof Mob) : true;
    }

    @Nullable
    public static LivingEntity findProtectingHolder(LivingEntity target) {
        if (target == null || !target.isAlive()) {
            return null;
        }
        if (AllWeatherUmbrellaItem.isBarrierActive(target)) {
            return target;
        }
        Level level = target.level();
        Vec3 targetCenter = target.getBoundingBox().getCenter();
        AABB search = target.getBoundingBox().inflate(BARRIER_RADIUS + 1.5D);
        List<LivingEntity> candidates = level.getEntitiesOfClass(
                LivingEntity.class,
                search,
                entity -> entity != target && AllWeatherUmbrellaItem.isBarrierActive(entity)
        );
        for (LivingEntity holder : candidates) {
            if (!isProtectedAlly(holder, target)) {
                continue;
            }
            if (AllWeatherUmbrellaItem.getBarrierCenter(holder).distanceToSqr(targetCenter) <= BARRIER_RADIUS_SQ) {
                return holder;
            }
        }
        return null;
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity holder = event.getEntity();
        if (!AllWeatherUmbrellaItem.isBarrierActive(holder)) {
            return;
        }

        // Smooth umbrella slow-fall glide (runs on both sides for responsive player feel)
        applyUmbrellaGlide(holder);

        Level level = holder.level();
        if (level.isClientSide) {
            return;
        }

        InteractionHand hand = AllWeatherUmbrellaItem.getActiveHand(holder);
        if (hand == null) {
            return;
        }
        ItemStack stack = holder.getItemInHand(hand);
        Vec3 center = AllWeatherUmbrellaItem.getBarrierCenter(holder);
        AABB domeBox = new AABB(
                center.x - BARRIER_RADIUS, center.y - BARRIER_RADIUS, center.z - BARRIER_RADIUS,
                center.x + BARRIER_RADIUS, center.y + BARRIER_RADIUS, center.z + BARRIER_RADIUS
        );

        // Protect the holder first, then handle allies, hostiles, and projectiles in one sweep
        protectAllyInsideDome(holder);

        AABB searchBox = domeBox.inflate(0.65D);
        boolean repelHostiles = TotallySpiesConfig.umbrellaRepelHostiles();
        boolean deflectProjectiles = TotallySpiesConfig.umbrellaDeflectProjectiles();
        List<Entity> nearby = level.getEntities(holder, searchBox);
        for (Entity entity : nearby) {
            if (!entity.isAlive()) {
                continue;
            }
            if (entity instanceof LivingEntity living) {
                if (living.getBoundingBox().getCenter().distanceToSqr(center) > BARRIER_RADIUS_SQ) {
                    continue;
                }
                if (isProtectedAlly(holder, living)) {
                    protectAllyInsideDome(living);
                } else if (repelHostiles && living instanceof Enemy) {
                    repelHostileMob(holder, stack, hand, center, living);
                }
            } else if (deflectProjectiles && entity instanceof Projectile projectile) {
                interceptProjectile(holder, stack, hand, center, projectile);
            }
        }

        // Spawn dome sparkles and slowly chew durability in bad weather/hazards
        boolean harshElement = level.isRainingAt(BlockPos.containing(center.x, center.y + 1.5D, center.z))
                || holder.isInWater()
                || holder.isInLava()
                || holder.isInPowderSnow;

        if (harshElement && level instanceof ServerLevel serverLevel) {
            if (holder.tickCount % 6 == 0) {
                double angle = level.random.nextDouble() * Math.PI * 2.0D;
                double phi = level.random.nextDouble() * Math.PI * 0.45D;
                double px = center.x + Math.sin(phi) * Math.cos(angle) * BARRIER_RADIUS;
                double py = center.y + Math.cos(phi) * BARRIER_RADIUS;
                double pz = center.z + Math.sin(phi) * Math.sin(angle) * BARRIER_RADIUS;
                serverLevel.sendParticles(
                        holder.isInLava() ? ParticleTypes.SMOKE : PINK_ENERGY_DUST,
                        px, py, pz, 1, 0.05D, 0.05D, 0.05D, 0.01D
                );
            }
            if (holder.tickCount % WEATHER_DRAIN_INTERVAL_TICKS == 0) {
                consumeDurability(holder, stack, hand, 1);
            }
        }
    }

    private static void applyUmbrellaGlide(LivingEntity holder) {
        if (holder.onGround() || holder.isInWater() || holder.isInLava() || holder.isFallFlying()) {
            return;
        }
        if (holder instanceof Player player && player.getAbilities().flying) {
            return;
        }
        Vec3 motion = holder.getDeltaMovement();
        if (motion.y < MAX_GLIDE_FALL_SPEED) {
            holder.setDeltaMovement(motion.x, MAX_GLIDE_FALL_SPEED, motion.z);
            holder.fallDistance = 0.0F;
        }
    }

    private static void repelHostileMob(LivingEntity holder, ItemStack stack, InteractionHand hand,
                                        Vec3 center, LivingEntity hostile) {
        Vec3 offset = hostile.getBoundingBox().getCenter().subtract(center);
        Vec3 horizontal = new Vec3(offset.x, 0.0D, offset.z);
        Vec3 pushDir = horizontal.lengthSqr() > 1.0E-4D
                ? horizontal.normalize()
                : new Vec3(1.0D, 0.0D, 0.0D);

        Vec3 rimTarget = center.add(pushDir.scale(BARRIER_RADIUS + 0.35D));
        hostile.setDeltaMovement(pushDir.x * 0.42D, Math.max(hostile.getDeltaMovement().y, 0.16D), pushDir.z * 0.42D);
        hostile.hurtMarked = true;

        if (hostile.distanceToSqr(center) < (BARRIER_RADIUS - 0.6D) * (BARRIER_RADIUS - 0.6D)) {
            hostile.setPos(rimTarget.x, hostile.getY(), rimTarget.z);
        }

        if ((holder.tickCount + hostile.getId()) % 10 == 0) {
            Vec3 normal = offset.lengthSqr() > 1.0E-4D ? offset.normalize() : pushDir;
            sendImpactRipple(holder, normal, UmbrellaImpactPacket.KIND_MOB);
            holder.level().playSound(null, hostile.getX(), hostile.getY(), hostile.getZ(),
                    SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.55F, 1.4F);
            consumeDurability(holder, stack, hand, 1);
        }
    }

    private static void protectAllyInsideDome(LivingEntity living) {
        if (living.isOnFire()) {
            living.clearFire();
        }
        if (living.getTicksFrozen() > 0) {
            living.setTicksFrozen(0);
        }
        if (living.getAirSupply() < living.getMaxAirSupply()) {
            living.setAirSupply(living.getMaxAirSupply());
        }
        living.fallDistance = 0.0F;
    }

    private static void interceptProjectile(LivingEntity holder, ItemStack stack, InteractionHand hand,
                                            Vec3 center, Projectile projectile) {
        if (shouldIgnoreProjectile(projectile, holder)) {
            return;
        }
        Vec3 projPos = projectile.position();
        Vec3 fromCenter = projPos.subtract(center);
        double distSq = fromCenter.lengthSqr();
        if (distSq > BARRIER_RADIUS_SQ) {
            return;
        }

        Vec3 velocity = projectile.getDeltaMovement();
        Vec3 normal = distSq > 1.0E-4D
                ? fromCenter.normalize()
                : (velocity.lengthSqr() > 1.0E-4D ? velocity.normalize().scale(-1.0D) : new Vec3(0.0D, 1.0D, 0.0D));

        // Only deflect projectiles moving inward (or stuck inside)
        if (velocity.dot(normal) > 0.15D) {
            return;
        }

        double speed = Math.max(velocity.length(), MIN_DEFLECT_SPEED);
        Vec3 reflected = velocity.lengthSqr() > 1.0E-4D
                ? velocity.subtract(normal.scale(2.0D * velocity.dot(normal))).normalize()
                : normal;
        if (reflected.dot(normal) < 0.25D) {
            reflected = normal;
        }

        Vec3 rimPos = center.add(normal.scale(BARRIER_RADIUS + 0.28D));
        projectile.setPos(rimPos.x, rimPos.y, rimPos.z);
        projectile.setDeltaMovement(reflected.scale(speed));
        projectile.setOwner(holder);
        projectile.hasImpulse = true;

        if (projectile instanceof AbstractHurtingProjectile hurting) {
            hurting.xPower = reflected.x * 0.1D;
            hurting.yPower = reflected.y * 0.1D;
            hurting.zPower = reflected.z * 0.1D;
        }

        sendImpactRipple(holder, normal, UmbrellaImpactPacket.KIND_PROJECTILE);
        spawnImpactParticles(holder.level(), rimPos, UmbrellaImpactPacket.KIND_PROJECTILE);
        holder.level().playSound(null, rimPos.x, rimPos.y, rimPos.z,
                SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 0.7F, 1.55F);
        consumeDurability(holder, stack, hand, 1);
    }

    private static boolean shouldIgnoreProjectile(Projectile projectile, LivingEntity holder) {
        if (projectile instanceof FishingHook || projectile instanceof GrapplingHookEntity) {
            return true;
        }
        return projectile.getOwner() == holder;
    }

    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide) {
            return;
        }
        LivingEntity holder = findProtectingHolder(target);
        if (holder == null) {
            return;
        }

        DamageSource source = event.getSource();
        if (!isBlockedDamageSource(source, holder)) {
            return;
        }

        event.setCanceled(true);

        InteractionHand hand = AllWeatherUmbrellaItem.getActiveHand(holder);
        ItemStack stack = hand != null ? holder.getItemInHand(hand) : ItemStack.EMPTY;
        Vec3 center = AllWeatherUmbrellaItem.getBarrierCenter(holder);

        byte kind = classifyDamageKind(source);
        Vec3 normal = computeDamageNormal(source, center);
        Vec3 hitPoint = center.add(normal.scale(BARRIER_RADIUS));

        sendImpactRipple(holder, normal, kind);
        spawnImpactParticles(holder.level(), hitPoint, kind);

        float pitch = kind == UmbrellaImpactPacket.KIND_LIGHTNING ? 1.8F
                : (kind == UmbrellaImpactPacket.KIND_EXPLOSION ? 0.9F : 1.45F);
        holder.level().playSound(null, hitPoint.x, hitPoint.y, hitPoint.z,
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.85F, pitch);

        int cost = (kind == UmbrellaImpactPacket.KIND_LIGHTNING || kind == UmbrellaImpactPacket.KIND_EXPLOSION) ? 3 : 1;
        if (hand != null && !stack.isEmpty()) {
            consumeDurability(holder, stack, hand, cost);
        }
    }

    @SubscribeEvent
    public static void onEntityStruckByLightning(EntityStruckByLightningEvent event) {
        if (!(event.getEntity() instanceof LivingEntity target) || target.level().isClientSide) {
            return;
        }
        LivingEntity holder = findProtectingHolder(target);
        if (holder == null) {
            return;
        }

        event.setCanceled(true);
        InteractionHand hand = AllWeatherUmbrellaItem.getActiveHand(holder);
        ItemStack stack = hand != null ? holder.getItemInHand(hand) : ItemStack.EMPTY;
        Vec3 center = AllWeatherUmbrellaItem.getBarrierCenter(holder);
        Vec3 topPoint = center.add(0.0D, BARRIER_RADIUS, 0.0D);

        sendImpactRipple(holder, new Vec3(0.0D, 1.0D, 0.0D), UmbrellaImpactPacket.KIND_LIGHTNING);
        spawnImpactParticles(holder.level(), topPoint, UmbrellaImpactPacket.KIND_LIGHTNING);
        holder.level().playSound(null, topPoint.x, topPoint.y, topPoint.z,
                SoundEvents.TRIDENT_THUNDER, SoundSource.PLAYERS, 0.55F, 1.7F);

        if (hand != null && !stack.isEmpty()) {
            consumeDurability(holder, stack, hand, 3);
        }
    }

    @SubscribeEvent
    public static void onExplosionDetonate(ExplosionEvent.Detonate event) {
        if (event.getLevel().isClientSide) {
            return;
        }
        Vec3 explosionPos = event.getExplosion().getPosition();
        Iterator<Entity> iterator = event.getAffectedEntities().iterator();
        while (iterator.hasNext()) {
            Entity affected = iterator.next();
            if (!(affected instanceof LivingEntity living)) {
                continue;
            }
            LivingEntity holder = findProtectingHolder(living);
            if (holder == null) {
                continue;
            }
            iterator.remove();
            if (living == holder) {
                Vec3 center = AllWeatherUmbrellaItem.getBarrierCenter(holder);
                Vec3 dir = explosionPos.subtract(center);
                Vec3 normal = dir.lengthSqr() > 1.0E-4D ? dir.normalize() : new Vec3(0.0D, 1.0D, 0.0D);
                sendImpactRipple(holder, normal, UmbrellaImpactPacket.KIND_EXPLOSION);
                spawnImpactParticles(holder.level(), center.add(normal.scale(BARRIER_RADIUS)),
                        UmbrellaImpactPacket.KIND_EXPLOSION);
                InteractionHand hand = AllWeatherUmbrellaItem.getActiveHand(holder);
                if (hand != null) {
                    consumeDurability(holder, holder.getItemInHand(hand), hand, 3);
                }
            }
        }
    }

    /**
     * Sneak + Right-click while deployed: releases a pink shockwave pulse that repels
     * nearby hostile mobs and deflects projectiles in a 5.2-block radius.
     */
    public static void triggerEnergyPulse(Player player, ItemStack stack, InteractionHand hand) {
        Level level = player.level();
        Vec3 center = AllWeatherUmbrellaItem.getBarrierCenter(player);
        double radius = AllWeatherUmbrellaItem.PULSE_RADIUS;
        AABB area = new AABB(
                center.x - radius, center.y - radius, center.z - radius,
                center.x + radius, center.y + radius, center.z + radius
        );

        for (LivingEntity hostile : level.getEntitiesOfClass(LivingEntity.class, area, e -> e instanceof Enemy && e.isAlive())) {
            Vec3 away = hostile.getBoundingBox().getCenter().subtract(center);
            if (away.lengthSqr() > radius * radius) {
                continue;
            }
            Vec3 dir = away.lengthSqr() > 1.0E-4D ? away.normalize() : player.getLookAngle().normalize();
            hostile.setDeltaMovement(dir.x * 1.15D, 0.45D, dir.z * 1.15D);
            hostile.hurtMarked = true;
            hostile.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1));
        }

        for (Projectile projectile : level.getEntitiesOfClass(Projectile.class, area)) {
            if (shouldIgnoreProjectile(projectile, player)) {
                continue;
            }
            Vec3 away = projectile.position().subtract(center);
            Vec3 dir = away.lengthSqr() > 1.0E-4D ? away.normalize() : player.getLookAngle().normalize();
            projectile.setDeltaMovement(dir.scale(1.6D));
            projectile.setOwner(player);
            projectile.hasImpulse = true;
        }

        sendImpactRipple(player, new Vec3(0.0D, 1.0D, 0.0D), UmbrellaImpactPacket.KIND_PULSE);
        if (level instanceof ServerLevel serverLevel) {
            for (int i = 0; i < 28; i++) {
                double angle = (i / 28.0D) * Math.PI * 2.0D;
                double px = center.x + Math.cos(angle) * BARRIER_RADIUS;
                double pz = center.z + Math.sin(angle) * BARRIER_RADIUS;
                serverLevel.sendParticles(WHITE_PINK_DUST, px, center.y, pz, 2, 0.1D, 0.2D, 0.1D, 0.06D);
            }
        }
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.9F, 1.5F);
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 0.8F, 1.25F);

        consumeDurability(player, stack, hand, 4);
    }

    private static boolean isBlockedDamageSource(DamageSource source, LivingEntity holder) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        if (source.is(DamageTypeTags.IS_FIRE)
                || source.is(DamageTypeTags.IS_LIGHTNING)
                || source.is(DamageTypeTags.IS_FREEZING)
                || source.is(DamageTypeTags.IS_DROWNING)
                || source.is(DamageTypeTags.IS_EXPLOSION)
                || source.is(DamageTypeTags.IS_FALL)
                || source.is(DamageTypeTags.DAMAGES_HELMET)) {
            return true;
        }
        if (source.getDirectEntity() instanceof AreaEffectCloud) {
            return true;
        }
        if (source.is(DamageTypeTags.IS_PROJECTILE) || source.getDirectEntity() instanceof Projectile) {
            return !(source.getDirectEntity() instanceof Projectile p && p.getOwner() == holder);
        }
        return false;
    }

    private static byte classifyDamageKind(DamageSource source) {
        if (source.is(DamageTypeTags.IS_LIGHTNING)) {
            return UmbrellaImpactPacket.KIND_LIGHTNING;
        }
        if (source.is(DamageTypeTags.IS_EXPLOSION)) {
            return UmbrellaImpactPacket.KIND_EXPLOSION;
        }
        if (source.is(DamageTypeTags.IS_FIRE)) {
            return UmbrellaImpactPacket.KIND_FIRE;
        }
        return UmbrellaImpactPacket.KIND_PROJECTILE;
    }

    private static Vec3 computeDamageNormal(DamageSource source, Vec3 center) {
        if (source.is(DamageTypeTags.IS_LIGHTNING)) {
            return new Vec3(0.0D, 1.0D, 0.0D);
        }
        if (source.is(DamageTypeTags.IS_FALL)) {
            return new Vec3(0.0D, -1.0D, 0.0D);
        }
        Vec3 sourcePos = source.getSourcePosition();
        if (sourcePos != null) {
            Vec3 delta = sourcePos.subtract(center);
            if (delta.lengthSqr() > 1.0E-4D) {
                return delta.normalize();
            }
        }
        return new Vec3(0.0D, 0.85D, 0.52D).normalize();
    }

    private static void sendImpactRipple(LivingEntity holder, Vec3 normal, byte kind) {
        if (holder.level().isClientSide) {
            return;
        }
        ModNetworking.CHANNEL.send(
                PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> holder),
                new UmbrellaImpactPacket(holder.getId(), (float) normal.x, (float) normal.y, (float) normal.z, kind)
        );
    }

    private static void spawnImpactParticles(Level level, Vec3 pos, byte kind) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        serverLevel.sendParticles(WHITE_PINK_DUST, pos.x, pos.y, pos.z, 8, 0.18D, 0.18D, 0.18D, 0.04D);
        if (kind == UmbrellaImpactPacket.KIND_FIRE || kind == UmbrellaImpactPacket.KIND_EXPLOSION) {
            serverLevel.sendParticles(ParticleTypes.FLAME, pos.x, pos.y, pos.z, 6, 0.2D, 0.2D, 0.2D, 0.05D);
        } else {
            serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y, pos.z, 6, 0.18D, 0.18D, 0.18D, 0.06D);
        }
    }

    private static void consumeDurability(LivingEntity holder, ItemStack stack, InteractionHand hand, int amount) {
        if (holder instanceof Player player && player.getAbilities().instabuild) {
            return;
        }
        if (stack.isEmpty() || !stack.isDamageableItem()) {
            return;
        }
        stack.hurtAndBreak(amount, holder, entity -> entity.broadcastBreakEvent(hand));
    }
}
