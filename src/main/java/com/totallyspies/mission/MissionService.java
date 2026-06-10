package com.totallyspies.mission;

import com.totallyspies.capability.AgentData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class MissionService {
    private MissionService() {
    }

    public static boolean assignMission(ServerPlayer player, AgentData agentData, Mission mission) {
        if (agentData.hasActiveMission()) {
            return false;
        }
        agentData.startMission(mission.id());
        player.displayClientMessage(Component.literal("Mission Assigned: " + mission.title()).withStyle(ChatFormatting.AQUA), false);
        player.displayClientMessage(Component.literal("Objective: " + mission.objective().description()).withStyle(ChatFormatting.WHITE), false);
        return true;
    }

    public static void recordKill(ServerPlayer player, AgentData agentData, String killedEntityId) {
        Mission mission = MissionRegistry.get(agentData.getActiveMissionId()).orElse(null);
        if (mission == null || mission.objective().type() != ObjectiveType.KILL_ENTITY) {
            return;
        }
        if (!mission.objective().targetId().equals(killedEntityId)) {
            return;
        }

        MissionState state = agentData.getMissionState();
        state.addObjectiveProgress(1, mission.objective().requiredAmount());

        player.displayClientMessage(Component.literal("Mission Progress: "
                + state.getObjectiveProgress()
                + "/"
                + mission.objective().requiredAmount()
                + " zombies eliminated").withStyle(ChatFormatting.YELLOW), true);

        if (state.isComplete()) {
            completeMission(player, agentData, mission);
        }
    }

    public static void recordHack(ServerPlayer player, AgentData agentData) {
        Mission mission = MissionRegistry.get(agentData.getActiveMissionId()).orElse(null);
        if (mission == null || mission.objective().type() != ObjectiveType.HACK_TERMINAL) {
            return;
        }

        MissionState state = agentData.getMissionState();
        state.addObjectiveProgress(1, mission.objective().requiredAmount());
        player.displayClientMessage(Component.literal("Infiltration Progress: "
                + state.getObjectiveProgress()
                + "/"
                + mission.objective().requiredAmount()
                + " terminals hacked").withStyle(ChatFormatting.YELLOW), false);

        if (state.isComplete()) {
            completeMission(player, agentData, mission);
        }
    }

    public static boolean completeMission(ServerPlayer player, AgentData agentData, Mission mission) {
        if (!agentData.hasActiveMission() || !agentData.getMissionState().isComplete()) {
            return false;
        }

        Reward reward = mission.reward();
        agentData.completeActiveMission();
        agentData.addXp(reward.xp());
        agentData.addSpyCredits(reward.spyCredits());

        player.displayClientMessage(Component.literal("Mission Complete: " + mission.title()).withStyle(ChatFormatting.GREEN), false);
        player.displayClientMessage(Component.literal("Reward: " + reward.xp() + " XP, " + reward.spyCredits() + " Spy Credits").withStyle(ChatFormatting.GOLD), false);
        player.displayClientMessage(Component.literal("Rank: " + agentData.getRank().getDisplayName()).withStyle(ChatFormatting.AQUA), false);
        return true;
    }
}
