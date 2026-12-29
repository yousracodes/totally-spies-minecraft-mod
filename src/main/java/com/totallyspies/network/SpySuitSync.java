package com.totallyspies.network;

import com.totallyspies.capability.AgentData;
import com.totallyspies.capability.AgentDataHelper;
import com.totallyspies.spy.SpyOutfit;
import com.totallyspies.spy.SpySuit;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

public final class SpySuitSync {
    private SpySuitSync() {
    }

    public static void syncToTracking(ServerPlayer player, SpyOutfit outfit, boolean animate) {
        SpyOutfit resolved = outfit == null ? SpyOutfit.EMPTY : outfit;
        byte[] pngBytes = resolved.hasCustomLayer()
                ? AgentDataHelper.get(player).map(AgentData::getActiveCustomPng).orElse(new byte[0])
                : new byte[0];
        ModNetworking.CHANNEL.send(
                PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new SyncSpySuitPacket(player.getUUID(), resolved, animate, pngBytes)
        );
    }

    public static void syncToTracking(ServerPlayer player, SpySuit suit) {
        AgentDataHelper.get(player).ifPresentOrElse(
                data -> syncToTracking(player, data.getActiveOutfit(), true),
                () -> syncToTracking(player, SpyOutfit.ofSuit(suit), true)
        );
    }

    public static void syncTo(ServerPlayer target, ServerPlayer playerToSync) {
        AgentDataHelper.get(playerToSync).ifPresent(agentData -> {
            SpyOutfit outfit = agentData.getActiveOutfit();
            byte[] pngBytes = agentData.getActiveCustomPng();
            ModNetworking.CHANNEL.send(
                    PacketDistributor.PLAYER.with(() -> target),
                    new SyncSpySuitPacket(playerToSync.getUUID(), outfit, false, pngBytes)
            );
        });
    }
}
