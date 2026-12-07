package com.totallyspies.client;

import com.totallyspies.TotallySpies;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class GoldenPetrificationRenderEvents {
    private GoldenPetrificationRenderEvents() {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void beforeLivingRender(RenderLivingEvent.Pre<?, ?> event) {
        GoldenPetrificationRenderer.render(event);
    }
}
