package com.totallyspies.capability;

import net.minecraft.world.entity.player.Player;

import java.util.Optional;

public final class AgentDataHelper {
    private AgentDataHelper() {
    }

    public static Optional<AgentData> get(Player player) {
        return player.getCapability(ModCapabilities.AGENT_DATA).resolve();
    }

    public static AgentData getOrDefault(Player player) {
        return get(player).orElseGet(AgentData::new);
    }
}
