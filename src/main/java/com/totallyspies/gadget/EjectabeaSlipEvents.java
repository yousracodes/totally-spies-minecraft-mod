package com.totallyspies.gadget;

import com.totallyspies.TotallySpies;
import com.totallyspies.effect.ModEffects;
import com.totallyspies.effect.SlipState;
import com.totallyspies.entity.BaseVillainBossEntity;
import com.totallyspies.entity.HologramCloneEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;

/**
 * Handles slipping, tumbling, and distraction behavior for pursuers who step on
 * Ejectabea Bracelet marbles.
 */
@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class EjectabeaSlipEvents {
    public static final int MOB_SLIP_DURATION_TICKS = 50; // 2.5 seconds sprawled & stunned
    public static final int BOSS_SLIP_DURATION_TICKS = 25;
    public static final int PLAYER_SLIP_DURATION_TICKS = 30;
    public static final int SLIP_IMMUNITY_TICKS = 30; // 1.5s grace after standing up
    private static final int INITIAL_TUMBLE_TICKS = 6;
    private static final float SLIP_FALL_DAMAGE = 1.0F;

    private static final String DATA_ROOT = TotallySpies.MOD_ID + ":ejectabea_slip";
    private static final String IMMUNITY_UNTIL = "ImmunityUntil";
    private static final String STARTED_TICK = "StartedTick";

    private EjectabeaSlipEvents() {
    }

    public static boolean canSlip(@Nullable LivingEntity target, @Nullable Entity owner) {
        if (target == null || !target.isAlive() || target.isSpectator()) {
            return false;
        }
        if (target instanceof HologramCloneEntity) {
            return false;
        }
        if (owner != null && target.getUUID().equals(owner.getUUID())) {
            return false;
        }
        if (target instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return false;
        }
        if (target.hasEffect(ModEffects.SLIPPED.get())) {
            return false;
        }
        CompoundTag data = target.getPersistentData().getCompound(DATA_ROOT);
        if (!data.isEmpty() && target.level().getGameTime() < data.getLong(IMMUNITY_UNTIL)) {
            return false;
        }
        return true;
    }

    public static boolean triggerSlip(LivingEntity target, Vec3 marblePos, Vec3 fallbackDir) {
        if (target.level().isClientSide || !target.isAlive()) {
            return false;
        }

        int duration;
        double horizontalImpulse;
        double verticalImpulse;
        if (target instanceof BaseVillainBossEntity) {
            duration = BOSS_SLIP_DURATION_TICKS;
            horizontalImpulse = 0.28D;
            verticalImpulse = 0.20D;
        } else if (target instanceof Player) {
            duration = PLAYER_SLIP_DURATION_TICKS;
            horizontalImpulse = 0.42D;
            verticalImpulse = 0.24D;
        } else {
            duration = MOB_SLIP_DURATION_TICKS;
            horizontalImpulse = 0.50D;
            verticalImpulse = 0.28D;
        }

        boolean applied = target.addEffect(new MobEffectInstance(
                ModEffects.SLIPPED.get(),
                duration,
                0,
                false,
                false,
                true
        ));
        if (!applied && !target.hasEffect(ModEffects.SLIPPED.get())) {
            return false;
        }

        if (target instanceof Player) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, duration, 2, false, false, true));
        }

        // Determine slide direction: preserve pursuing momentum, or kick along facing/away from marble
        Vec3 motion = target.getDeltaMovement();
        Vec3 horizontal = new Vec3(motion.x, 0.0D, motion.z);
        if (horizontal.lengthSqr() < 0.0025D) {
            Vec3 look = target.getLookAngle();
            horizontal = new Vec3(look.x, 0.0D, look.z);
        }
        if (horizontal.lengthSqr() < 0.0025D) {
            horizontal = new Vec3(target.getX() - marblePos.x, 0.0D, target.getZ() - marblePos.z);
        }
        if (horizontal.lengthSqr() < 0.0025D) {
            horizontal = new Vec3(fallbackDir.x, 0.0D, fallbackDir.z);
        }
        Vec3 slideDir = horizontal.lengthSqr() > 1.0E-5D ? horizontal.normalize() : new Vec3(1.0D, 0.0D, 0.0D);

        target.setDeltaMovement(
                slideDir.x * horizontalImpulse,
                Math.max(target.getDeltaMovement().y, verticalImpulse),
                slideDir.z * horizontalImpulse
        );
        target.hurtMarked = true;

        // Break pursuit / distract enemy mob
        if (target instanceof Mob mob) {
            mob.getNavigation().stop();
            mob.setTarget(null);
            mob.setLastHurtByMob(null);
        }

        // Minor fall bump damage (attributed to fall, not player, so neutral mobs aren't provoked)
        target.hurt(target.level().damageSources().fall(), SLIP_FALL_DAMAGE);

        long now = target.level().getGameTime();
        CompoundTag state = new CompoundTag();
        state.putLong(STARTED_TICK, now);
        state.putLong(IMMUNITY_UNTIL, now + duration + SLIP_IMMUNITY_TICKS);
        target.getPersistentData().put(DATA_ROOT, state);

        ((SlipState) target).totallyspies$setSlipTicks(duration);

        // Audio & cartoon dizzy-star particle burst
        target.level().playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.GENERIC_SMALL_FALL, SoundSource.NEUTRAL, 0.95F, 0.85F);
        target.level().playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.NEUTRAL, 0.65F, 1.65F);

        if (target.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.CRIT,
                    target.getX(), target.getY() + target.getBbHeight() * 0.65D, target.getZ(),
                    8, 0.32D, 0.20D, 0.32D, 0.12D);
            serverLevel.sendParticles(ParticleTypes.POOF,
                    target.getX(), target.getY() + 0.12D, target.getZ(),
                    5, 0.28D, 0.05D, 0.28D, 0.03D);
        }

        return true;
    }

    public static void tickSlipped(LivingEntity entity) {
        MobEffectInstance effect = entity.getEffect(ModEffects.SLIPPED.get());
        if (effect == null) {
            ((SlipState) entity).totallyspies$setSlipTicks(0);
            return;
        }

        int remaining = effect.getDuration();
        ((SlipState) entity).totallyspies$setSlipTicks(remaining);

        long elapsed = 0L;
        CompoundTag state = entity.getPersistentData().getCompound(DATA_ROOT);
        if (state.contains(STARTED_TICK)) {
            elapsed = Math.max(0L, entity.level().getGameTime() - state.getLong(STARTED_TICK));
        }

        if (entity instanceof Mob mob) {
            mob.getNavigation().stop();
            mob.setTarget(null);
            mob.setJumping(false);
            mob.xxa = 0.0F;
            mob.yya = 0.0F;
            mob.zza = 0.0F;

            // Let the brief comical slip-slide play out, then keep them sprawled on the floor
            if (elapsed >= INITIAL_TUMBLE_TICKS) {
                Vec3 vel = mob.getDeltaMovement();
                mob.setDeltaMovement(vel.x * 0.25D, Math.min(vel.y, 0.0D), vel.z * 0.25D);
                mob.hurtMarked = true;
            }
        }

        if (entity.level() instanceof ServerLevel serverLevel && remaining % 8 == 0) {
            double angle = (entity.tickCount * 0.55D);
            double radius = 0.38D;
            serverLevel.sendParticles(ParticleTypes.CRIT,
                    entity.getX() + Math.cos(angle) * radius,
                    entity.getY() + 0.45D,
                    entity.getZ() + Math.sin(angle) * radius,
                    1, 0.02D, 0.02D, 0.02D, 0.0D);
        }
    }

    private static void clearSlip(LivingEntity entity) {
        ((SlipState) entity).totallyspies$setSlipTicks(0);
    }

    @SubscribeEvent
    public static void onEffectExpired(MobEffectEvent.Expired event) {
        if (event.getEffectInstance() != null
                && event.getEffectInstance().getEffect() == ModEffects.SLIPPED.get()
                && !event.getEntity().level().isClientSide) {
            clearSlip(event.getEntity());
        }
    }

    @SubscribeEvent
    public static void onEffectRemoved(MobEffectEvent.Remove event) {
        if (event.getEffect() == ModEffects.SLIPPED.get()
                && !event.getEntity().level().isClientSide) {
            clearSlip(event.getEntity());
        }
    }

    @SubscribeEvent
    public static void preventSlippedAttacks(LivingAttackEvent event) {
        Entity attacker = event.getSource().getEntity();
        if (attacker instanceof LivingEntity living && living.hasEffect(ModEffects.SLIPPED.get())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void preventSlippedRetarget(LivingChangeTargetEvent event) {
        if (event.getNewTarget() != null && event.getEntity().hasEffect(ModEffects.SLIPPED.get())) {
            event.setCanceled(true);
        }
    }
}
