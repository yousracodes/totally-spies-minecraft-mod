package com.totallyspies.effect;

import com.totallyspies.TotallySpies;
import net.minecraft.world.effect.MobEffect;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, TotallySpies.MOD_ID);

    public static final RegistryObject<MobEffect> GOLDEN_PETRIFICATION = EFFECTS.register(
            "golden_petrification",
            GoldenPetrificationEffect::new
    );

    public static final RegistryObject<MobEffect> SLIPPED = EFFECTS.register(
            "slipped",
            SlippedEffect::new
    );

    public static final RegistryObject<MobEffect> MEGA_FOG_CONCEALMENT = EFFECTS.register(
            "mega_fog_concealment",
            MegaFogConcealmentEffect::new
    );

    private ModEffects() {
    }

    public static void register(IEventBus eventBus) {
        EFFECTS.register(eventBus);
    }
}
