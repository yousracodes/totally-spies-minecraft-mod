package com.totallyspies.gadget;

import com.totallyspies.TotallySpies;
import com.totallyspies.config.TotallySpiesConfig;
import com.totallyspies.item.SecondSkinItem;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Grants wearers of the Second Skin immunity to poison effects and acid/corrosive hazards.
 */
@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID)
public final class SecondSkinEvents {
    private static final DustParticleOptions PINK_SHIELD_PARTICLE =
            new DustParticleOptions(new Vector3f(1.0F, 0.72F, 0.86F), 0.75F);
    private static final Map<MobEffect, Boolean> POISON_OR_ACID_CACHE = new ConcurrentHashMap<>();

    private SecondSkinEvents() {
    }

    @SubscribeEvent
    public static void onMobEffectApplicable(MobEffectEvent.Applicable event) {
        LivingEntity entity = event.getEntity();
        if (!SecondSkinItem.isWearing(entity)) {
            return;
        }
        MobEffectInstance effectInstance = event.getEffectInstance();
        if (effectInstance != null && isPoisonOrAcidEffect(effectInstance.getEffect())) {
            event.setResult(Event.Result.DENY);
        }
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) {
            return;
        }
        int interval = TotallySpiesConfig.secondSkinTickInterval();
        if (interval > 1 && (entity.tickCount % interval) != 0) {
            return;
        }
        if (entity.getActiveEffects().isEmpty() || !SecondSkinItem.isWearing(entity)) {
            return;
        }

        List<MobEffect> toRemove = null;
        for (MobEffectInstance instance : entity.getActiveEffects()) {
            MobEffect effect = instance.getEffect();
            if (isPoisonOrAcidEffect(effect)) {
                if (toRemove == null) {
                    toRemove = new ArrayList<>();
                }
                toRemove.add(effect);
            }
        }
        if (toRemove != null) {
            for (MobEffect effect : toRemove) {
                entity.removeEffect(effect);
            }
        }
    }

    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || !SecondSkinItem.isWearing(entity)) {
            return;
        }
        if (!isPoisonOrAcidDamage(event.getSource())) {
            return;
        }

        event.setCanceled(true);
        if (entity.tickCount % 10 == 0 && entity.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(
                    PINK_SHIELD_PARTICLE,
                    entity.getX(),
                    entity.getY() + entity.getBbHeight() * 0.5D,
                    entity.getZ(),
                    4,
                    0.3D,
                    0.4D,
                    0.3D,
                    0.02D
            );
        }
    }

    public static boolean isPoisonOrAcidEffect(MobEffect effect) {
        if (effect == MobEffects.POISON) {
            return true;
        }
        return POISON_OR_ACID_CACHE.computeIfAbsent(effect, e -> {
            ResourceLocation key = ForgeRegistries.MOB_EFFECTS.getKey(e);
            return key != null && matchesPoisonOrAcidKeyword(key.getPath());
        });
    }

    public static boolean isPoisonOrAcidDamage(DamageSource source) {
        if (source.is(DamageTypes.DRAGON_BREATH)) {
            return true;
        }
        if (matchesPoisonOrAcidKeyword(source.getMsgId())) {
            return true;
        }
        Optional<ResourceKey<DamageType>> key = source.typeHolder().unwrapKey();
        return key.isPresent() && matchesPoisonOrAcidKeyword(key.get().location().getPath());
    }

    private static boolean matchesPoisonOrAcidKeyword(String text) {
        if (text == null || text.isEmpty()) {
            return false;
        }
        String lower = text.toLowerCase(Locale.ROOT);
        return lower.contains("acid")
                || lower.contains("corros")
                || lower.contains("poison")
                || lower.contains("venom");
    }
}
