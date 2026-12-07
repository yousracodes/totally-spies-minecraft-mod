package com.totallyspies.effect;

import com.totallyspies.TotallySpies;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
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

    public static void petrify(Mob mob) {
        CompoundTag persistent = mob.getPersistentData();
        if (!persistent.contains(DATA_ROOT, CompoundTag.TAG_COMPOUND)) {
            CompoundTag state = new CompoundTag();
            state.putBoolean(ORIGINAL_NO_AI, mob.isNoAi());
            state.putDouble(LOCK_X, mob.getX());
            state.putDouble(LOCK_Y, mob.getY());
            state.putDouble(LOCK_Z, mob.getZ());
            persistent.put(DATA_ROOT, state);
        }
        mob.setNoAi(true);
        holdStill(mob);
    }

    static void holdStill(Mob mob) {
        CompoundTag state = mob.getPersistentData().getCompound(DATA_ROOT);
        if (state.isEmpty()) {
            // Covers effects restored from unusual serializers or applied by commands.
            petrify(mob);
            return;
        }

        mob.getNavigation().stop();
        mob.setDeltaMovement(Vec3.ZERO);
        mob.setPos(state.getDouble(LOCK_X), state.getDouble(LOCK_Y), state.getDouble(LOCK_Z));
        mob.fallDistance = 0.0F;
        mob.hasImpulse = false;
        mob.setNoAi(true);
    }

    private static void restore(Mob mob) {
        CompoundTag persistent = mob.getPersistentData();
        if (!persistent.contains(DATA_ROOT, CompoundTag.TAG_COMPOUND)) {
            return;
        }

        CompoundTag state = persistent.getCompound(DATA_ROOT);
        mob.setNoAi(state.getBoolean(ORIGINAL_NO_AI));
        mob.setDeltaMovement(Vec3.ZERO);
        persistent.remove(DATA_ROOT);
    }

    @SubscribeEvent
    public static void onEffectExpired(MobEffectEvent.Expired event) {
        if (event.getEffectInstance().getEffect() == ModEffects.GOLDEN_PETRIFICATION.get()
                && event.getEntity() instanceof Mob mob) {
            restore(mob);
        }
    }

    @SubscribeEvent
    public static void onEffectRemoved(MobEffectEvent.Remove event) {
        if (event.getEffect() == ModEffects.GOLDEN_PETRIFICATION.get()
                && event.getEntity() instanceof Mob mob) {
            restore(mob);
        }
    }

    @SubscribeEvent
    public static void preventPetrifiedAttacks(LivingAttackEvent event) {
        DamageSource source = event.getSource();
        Entity attacker = source.getEntity();
        if (attacker instanceof Mob mob && mob.hasEffect(ModEffects.GOLDEN_PETRIFICATION.get())) {
            event.setCanceled(true);
        }
    }
}
