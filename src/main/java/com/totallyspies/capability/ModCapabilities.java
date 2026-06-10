package com.totallyspies.capability;

import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;

public final class ModCapabilities {
    public static final Capability<AgentData> AGENT_DATA = CapabilityManager.get(new CapabilityToken<>() {
    });

    private ModCapabilities() {
    }
}
