package com.totallyspies.network;

import com.totallyspies.capability.AgentData;
import com.totallyspies.capability.AgentDataHelper;
import com.totallyspies.mission.MissionService;
import com.totallyspies.world.ModDimensions;
import com.totallyspies.world.WoohpWorldData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.PacketDistributor;

import java.util.ArrayList;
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
        if (player == null || player.connection == null || data == null) {
            return;
        }
        ServerLevel overworld = player.getServer() != null ? player.getServer().getLevel(Level.OVERWORLD) : null;
        long now = overworld != null ? overworld.getGameTime() : player.level().getGameTime();
        boolean inWoohp = player.level().dimension().equals(ModDimensions.WOOHP_LEVEL);
        int cooldownRemaining = inWoohp ? 0 : (int) Math.max(0L, data.getWoohpTeleportCooldownUntil() - now);

        BlockPos hqPos = null;
        boolean hasSavedWorldReturn = false;
        if (overworld != null) {
            WoohpWorldData worldData = WoohpWorldData.get(overworld);
            if (worldData.isGenerated()) {
                hqPos = worldData.getHeadquartersPos();
            }
            hasSavedWorldReturn = worldData.getReturnPoint(player.getUUID()).isPresent();
        }

        // Ensure offered mission and rotating board contracts are always populated before syncing
        if (!data.hasActiveMission()) {
            MissionService.getOrRollOfferedMission(data);
        }
        MissionService.getOrRollBoardMissions(data);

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
                data.isSpyAgentEnabled(),
                data.hasReturnPoint() || hasSavedWorldReturn,
                cooldownRemaining,
                hqPos != null,
                hqPos,
                data.getOutfitPresets(),
                data.getOfferedMissionId(),
                new ArrayList<>(data.getBoardMissionIds())
        );
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }
}
