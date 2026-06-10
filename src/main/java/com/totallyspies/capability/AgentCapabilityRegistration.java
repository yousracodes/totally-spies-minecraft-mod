package com.totallyspies.capability;

import com.totallyspies.TotallySpies;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class AgentCapabilityRegistration {
    private AgentCapabilityRegistration() {
    }

    @SubscribeEvent
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.register(AgentData.class);
    }
}
