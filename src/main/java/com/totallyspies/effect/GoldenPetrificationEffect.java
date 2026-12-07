package com.totallyspies.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

public final class GoldenPetrificationEffect extends MobEffect {
    private static final int DISPLAY_COLOR = 0xD69B22;

    public GoldenPetrificationEffect() {
        super(MobEffectCategory.NEUTRAL, DISPLAY_COLOR);
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity instanceof Mob mob && !entity.level().isClientSide) {
            GoldenPetrificationEvents.holdStill(mob);
        }
    }
}
