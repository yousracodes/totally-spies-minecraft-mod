package com.totallyspies;

import com.mojang.logging.LogUtils;
import com.totallyspies.config.TotallySpiesConfig;
import com.totallyspies.registry.ModBlockEntities;
import com.totallyspies.registry.ModBlocks;
import com.totallyspies.registry.ModCreativeModeTabs;
import com.totallyspies.registry.ModEntities;
import com.totallyspies.registry.ModItems;
import com.totallyspies.registry.ModMenus;
import com.totallyspies.registry.ModParticles;
import com.totallyspies.registry.ModRecipeSerializers;
import com.totallyspies.registry.ModRecipeTypes;
import com.totallyspies.registry.ModSounds;
import com.totallyspies.effect.ModEffects;
import com.totallyspies.network.ModNetworking;
import com.totallyspies.submarine.SubmarineModule;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(TotallySpies.MOD_ID)
public class TotallySpies {
    public static final String MOD_ID = "totallyspies";
    public static final Logger LOGGER = LogUtils.getLogger();

    public TotallySpies() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        ModCreativeModeTabs.register(modEventBus);
        ModItems.register(modEventBus);
        ModMenus.register(modEventBus);
        ModBlocks.register(modEventBus);
        ModBlockEntities.register(modEventBus);
        ModEntities.register(modEventBus);
        ModParticles.register(modEventBus);
        ModRecipeTypes.register(modEventBus);
        ModRecipeSerializers.register(modEventBus);
        ModSounds.register(modEventBus);
        ModEffects.register(modEventBus);
        SubmarineModule.init(modEventBus);

        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, TotallySpiesConfig.COMMON_SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, TotallySpiesConfig.CLIENT_SPEC);

        modEventBus.addListener(this::commonSetup);
        MinecraftForge.EVENT_BUS.register(this);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(ModNetworking::register);
        LOGGER.info("Totally Spies mod initialized.");
    }
}
