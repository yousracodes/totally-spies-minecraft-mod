package com.totallyspies.effect;

import com.totallyspies.TotallySpies;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class GoldenPetrificationEvents {
    private static final String DATA_ROOT = TotallySpies.MOD_ID + ":golden_petrification";
    private static final String ORIGINAL_NO_AI = "OriginalNoAI";
    private static final String LOCK_X = "X";
    private static final String LOCK_Y = "Y";
    private static final String LOCK_Z = "Z";

    private GoldenPetrificationEvents() {
    }

    public static void petrify(LivingEntity entity) {
        CompoundTag persistent = entity.getPersistentData();
        if (!persistent.contains(DATA_ROOT, CompoundTag.TAG_COMPOUND)) {
            CompoundTag state = new CompoundTag();
            if (entity instanceof Mob mob) {
                state.putBoolean(ORIGINAL_NO_AI, mob.isNoAi());
            }
            state.putDouble(LOCK_X, entity.getX());
            state.putDouble(LOCK_Y, entity.getY());
            state.putDouble(LOCK_Z, entity.getZ());
            persistent.put(DATA_ROOT, state);
        }
        holdStill(entity);
    }

    static void holdStill(LivingEntity entity) {
        GoldenPetrificationState syncedState = (GoldenPetrificationState) entity;
        if (!syncedState.totallyspies$isGoldenPetrified()) {
            syncedState.totallyspies$setGoldenPetrified(true);
        }
        CompoundTag state = entity.getPersistentData().getCompound(DATA_ROOT);
        if (state.isEmpty()) {
            // Covers effects restored from unusual serializers or applied by commands.
            petrify(entity);
            return;
        }

        if (entity instanceof Mob mob) {
            mob.getNavigation().stop();
            mob.setNoAi(true);
        }
        entity.setJumping(false);
        entity.xxa = 0.0F;
        entity.yya = 0.0F;
        entity.zza = 0.0F;
        entity.setDeltaMovement(Vec3.ZERO);
        entity.setPos(state.getDouble(LOCK_X), state.getDouble(LOCK_Y), state.getDouble(LOCK_Z));
        entity.fallDistance = 0.0F;
        entity.hasImpulse = false;
    }

    private static void restore(LivingEntity entity) {
        ((GoldenPetrificationState) entity).totallyspies$setGoldenPetrified(false);
        CompoundTag persistent = entity.getPersistentData();
        if (!persistent.contains(DATA_ROOT, CompoundTag.TAG_COMPOUND)) {
            return;
        }

        CompoundTag state = persistent.getCompound(DATA_ROOT);
        if (entity instanceof Mob mob) {
            mob.setNoAi(state.getBoolean(ORIGINAL_NO_AI));
        }
        entity.setDeltaMovement(Vec3.ZERO);
        persistent.remove(DATA_ROOT);
    }

    @SubscribeEvent
    public static void onEffectAdded(MobEffectEvent.Added event) {
        if (event.getEffectInstance().getEffect() == ModEffects.GOLDEN_PETRIFICATION.get()
                && !event.getEntity().level().isClientSide) {
            petrify(event.getEntity());
        }
    }

    @SubscribeEvent
    public static void onEffectExpired(MobEffectEvent.Expired event) {
        if (event.getEffectInstance().getEffect() == ModEffects.GOLDEN_PETRIFICATION.get()
                && !event.getEntity().level().isClientSide) {
            restore(event.getEntity());
        }
    }

    @SubscribeEvent
    public static void onEffectRemoved(MobEffectEvent.Remove event) {
        if (event.getEffect() == ModEffects.GOLDEN_PETRIFICATION.get()
                && !event.getEntity().level().isClientSide) {
            restore(event.getEntity());
        }
    }

    @SubscribeEvent
    public static void preventPetrifiedAttacks(LivingAttackEvent event) {
        DamageSource source = event.getSource();
        Entity attacker = source.getEntity();
        if (attacker instanceof LivingEntity living
                && living.hasEffect(ModEffects.GOLDEN_PETRIFICATION.get())) {
            event.setCanceled(true);
        }
    }
}
