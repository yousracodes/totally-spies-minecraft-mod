package com.totallyspies.submarine.client;

import com.totallyspies.submarine.SubmarineModule;
import com.totallyspies.submarine.SubmarineRegistry;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = SubmarineModule.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SubmarineClient {
    private SubmarineClient() {}

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(SubmarineRegistry.SUBMARINE.get(), SubmarineRenderer::new);
        event.registerEntityRenderer(SubmarineRegistry.JET.get(), JetRenderer::new);
    }

    @SubscribeEvent
    public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(SubmarineKeys.DESCEND);
        event.register(SubmarineKeys.HEADLIGHTS);
    }

    @SubscribeEvent
    public static void onRegisterReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(SubmarineRenderer.RELOADER);
        event.registerReloadListener(JetRenderer.RELOADER);
    }
}
