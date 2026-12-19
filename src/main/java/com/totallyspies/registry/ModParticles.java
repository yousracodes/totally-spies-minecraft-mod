package com.totallyspies.registry;

import com.totallyspies.TotallySpies;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, TotallySpies.MOD_ID);

    public static final RegistryObject<SimpleParticleType> SNOWFLAKE = PARTICLE_TYPES.register(
            "snowflake",
            () -> new SimpleParticleType(false)
    );

    public static final RegistryObject<SimpleParticleType> AIRFLOW = PARTICLE_TYPES.register(
            "airflow",
            () -> new SimpleParticleType(false)
    );

    public static final RegistryObject<SimpleParticleType> SOUNDWAVE = PARTICLE_TYPES.register(
            "soundwave",
            () -> new SimpleParticleType(false)
    );

    public static final RegistryObject<SimpleParticleType> SOAP_BUBBLE_POP = PARTICLE_TYPES.register(
            "soap_bubble_pop",
            () -> new SimpleParticleType(false)
    );

    public static final RegistryObject<SimpleParticleType> MEGA_FOG = PARTICLE_TYPES.register(
            "mega_fog",
            () -> new SimpleParticleType(true)
    );

    private ModParticles() {
    }

    public static void register(IEventBus eventBus) {
        PARTICLE_TYPES.register(eventBus);
    }
}
