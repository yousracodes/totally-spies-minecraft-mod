package com.totallyspies.effect;

import com.totallyspies.gadget.EjectabeaSlipEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

public final class SlippedEffect extends MobEffect {
    public SlippedEffect() {
        super(MobEffectCategory.HARMFUL, 0xD62828);
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (!entity.level().isClientSide) {
            EjectabeaSlipEvents.tickSlipped(entity);
        }
    }
}
