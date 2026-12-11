package com.totallyspies.network;

import com.totallyspies.capability.AgentData;
import com.totallyspies.capability.AgentDataHelper;
import com.totallyspies.world.WoohpWorldData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.PacketDistributor;

import java.util.LinkedHashSet;

public final class AgentDataSync {
    private AgentDataSync() {
    }

    public static void sync(ServerPlayer player) {
        if (player == null) {
            return;
        }
        AgentDataHelper.get(player).ifPresent(data -> sync(player, data));
    }

    public static void sync(ServerPlayer player, AgentData data) {
        if (player == null || data == null) {
            return;
        }
        long now = player.level().getGameTime();
        int cooldownRemaining = (int) Math.max(0L, data.getWoohpTeleportCooldownUntil() - now);

        BlockPos hqPos = null;
        if (player.getServer() != null) {
            ServerLevel overworld = player.getServer().getLevel(Level.OVERWORLD);
            if (overworld != null) {
                WoohpWorldData worldData = WoohpWorldData.get(overworld);
                if (worldData.isGenerated()) {
                    hqPos = worldData.getHeadquartersPos();
                }
            }
        }

        SyncAgentDataPacket packet = new SyncAgentDataPacket(
                data.getLevel(),
                data.getXp(),
                data.getSpyCredits(),
                data.getRank().getSerializedName(),
                data.getActiveMissionId(),
                data.getMissionState().getObjectiveProgress(),
                data.getMissionState().isComplete(),
                new LinkedHashSet<>(data.getCompletedMissionIds()),
                new LinkedHashSet<>(data.getUnlockedGadgets()),
                data.getCompowderTheme().getId(),
                data.isAlertsMuted(),
                data.hasPendingJerryCall(),
                data.hasReturnPoint(),
                cooldownRemaining,
                hqPos != null,
                hqPos
        );
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }
}
