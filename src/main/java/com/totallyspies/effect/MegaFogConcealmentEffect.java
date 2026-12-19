package com.totallyspies.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * Conceals the player inside billowing mega fog: hostile mobs lose track of them,
 * and other players in multiplayer see dense smoke fog around them without seeing the player.
 */
public final class MegaFogConcealmentEffect extends MobEffect {
    public MegaFogConcealmentEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x6AA8FF);
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return false;
    }
}
