package com.totallyspies.network;

import com.totallyspies.capability.AgentDataHelper;
import com.totallyspies.spy.SpySuit;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

public final class SpySuitSync {
    private SpySuitSync() {
    }

    public static void syncToTracking(ServerPlayer player, SpySuit suit) {
        ModNetworking.CHANNEL.send(
                PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new SyncSpySuitPacket(player.getUUID(), suit.getId())
        );
    }

    public static void syncTo(ServerPlayer target, ServerPlayer playerToSync) {
        AgentDataHelper.get(playerToSync).ifPresent(agentData -> ModNetworking.CHANNEL.send(
                PacketDistributor.PLAYER.with(() -> target),
                new SyncSpySuitPacket(playerToSync.getUUID(), agentData.getActiveSpySuit().getId())
        ));
    }
}
