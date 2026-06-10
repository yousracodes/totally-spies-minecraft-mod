package com.totallyspies.client;

import com.totallyspies.TotallySpies;
import com.totallyspies.registry.ModEntities;
import net.minecraft.client.renderer.entity.VillagerRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ModClientEvents {
    private ModClientEvents() {
    }

    @SubscribeEvent
    public static void registerEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.LASER_BOLT.get(), EmptyEntityRenderer::new);
        event.registerEntityRenderer(ModEntities.GRAPPLING_HOOK.get(), EmptyEntityRenderer::new);
        event.registerEntityRenderer(ModEntities.JERRY.get(), VillagerRenderer::new);
        event.registerEntityRenderer(ModEntities.VILLAIN_MINION.get(), VillainZombieRenderer::new);
        event.registerEntityRenderer(ModEntities.VELVET_VORTEX.get(), VillainZombieRenderer::new);
        event.registerEntityRenderer(ModEntities.DR_GLOSS.get(), VillainZombieRenderer::new);
        event.registerEntityRenderer(ModEntities.CHROME_DUCHESS.get(), VillainZombieRenderer::new);
        event.registerEntityRenderer(ModEntities.MINI_DRONE.get(), EmptyEntityRenderer::new);
    }
}
