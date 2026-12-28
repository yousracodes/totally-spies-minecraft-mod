package com.totallyspies.submarine;

import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

/**
 * One call wires the submarine into the mod:  {@code SubmarineModule.init(FMLJavaModLoadingContext.get().getModEventBus());}
 * from your @Mod constructor. Client registration is in client.SubmarineClient (subscribed automatically on the client).
 */
public final class SubmarineModule {
    public static final String MODID = "totallyspies";

    private SubmarineModule() {}

    public static void init(IEventBus modBus) {
        SubmarineRegistry.ENTITIES.register(modBus);
        SubmarineRegistry.ITEMS.register(modBus);
        modBus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(SubmarineNetwork::register));
        modBus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
                e.accept(SubmarineRegistry.SUBMARINE_ITEM);
                e.accept(SubmarineRegistry.JET_ITEM);
            }
        });
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, SubmarineConfig.COMMON_SPEC, "totallyspies-submarine-common.toml");
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, SubmarineConfig.CLIENT_SPEC, "totallyspies-submarine-client.toml");
        MinecraftForge.EVENT_BUS.register(new SubmarineServerEvents());
    }
}
