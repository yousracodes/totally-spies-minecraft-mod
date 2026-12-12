package com.totallyspies.mission;

import com.totallyspies.capability.AgentData;
import com.totallyspies.network.AgentDataSync;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;

public final class MissionService {
    private MissionService() {
    }

    public static Optional<Mission> nextAvailableMission(AgentData agentData) {
        if (agentData == null) {
            return Optional.empty();
        }
        for (Mission mission : MissionRegistry.all()) {
            if (!agentData.hasCompletedMission(mission.id())) {
                return Optional.of(mission);
            }
        }
        // Sandbox mode: all contracts are repeatable even after completing them all!
        return Optional.of(MissionRegistry.NIGHT_SWEEP);
    }

    public static boolean assignMission(ServerPlayer player, AgentData agentData, Mission mission) {
        if (mission == null) {
            return false;
        }
        if (agentData.hasActiveMission()) {
            return false;
        }
        agentData.startMission(mission.id());
        agentData.setPendingJerryCall(false);
        player.displayClientMessage(Component.literal("Contract Accepted: " + mission.title()).withStyle(ChatFormatting.AQUA), false);
        player.displayClientMessage(Component.literal("Objective: " + mission.objective().description()).withStyle(ChatFormatting.WHITE), false);
        AgentDataSync.sync(player, agentData);
        return true;
    }

    public static void recordKill(ServerPlayer player, AgentData agentData, String killedEntityId) {
        recordKill(player, agentData, killedEntityId, false, false);
    }

    public static void recordKill(ServerPlayer player, AgentData agentData, String killedEntityId, boolean isHostile, boolean isTrainingBot) {
        Mission mission = MissionRegistry.get(agentData.getActiveMissionId()).orElse(null);
        if (mission == null) {
            return;
        }
        MissionState state = agentData.getMissionState();
        if (state.isComplete()) {
            return;
        }

        Objective obj = mission.objective();
        boolean matches = false;
        if (obj.type() == ObjectiveType.TRAINING_DRILL && isTrainingBot) {
            matches = true;
        } else if (obj.type() == ObjectiveType.KILL_ENTITY) {
            if ("any_hostile".equals(obj.targetId())) {
                matches = isHostile;
            } else if ("minecraft:zombie".equals(obj.targetId())) {
                matches = "minecraft:zombie".equals(killedEntityId)
                        || "minecraft:husk".equals(killedEntityId)
                        || "minecraft:drowned".equals(killedEntityId)
                        || "minecraft:zombie_villager".equals(killedEntityId);
            } else {
                matches = obj.targetId().equals(killedEntityId);
            }
        }

        if (!matches) {
            return;
        }

        state.addObjectiveProgress(1, obj.requiredAmount());

        player.displayClientMessage(Component.literal("Contract Progress: "
                + state.getObjectiveProgress()
                + "/"
                + obj.requiredAmount()
                + " — " + mission.title()).withStyle(ChatFormatting.YELLOW), true);

        if (state.isComplete()) {
            completeMission(player, agentData, mission);
        } else {
            AgentDataSync.sync(player, agentData);
        }
    }

    public static void recordHack(ServerPlayer player, AgentData agentData) {
        Mission mission = MissionRegistry.get(agentData.getActiveMissionId()).orElse(null);
        if (mission == null || mission.objective().type() != ObjectiveType.HACK_TERMINAL) {
            return;
        }

        MissionState state = agentData.getMissionState();
        if (state.isComplete()) {
            return;
        }
        state.addObjectiveProgress(1, mission.objective().requiredAmount());
        player.displayClientMessage(Component.literal("Infiltration Progress: "
                + state.getObjectiveProgress()
                + "/"
                + mission.objective().requiredAmount()
                + " terminals hacked").withStyle(ChatFormatting.YELLOW), false);

        if (state.isComplete()) {
            completeMission(player, agentData, mission);
        } else {
            AgentDataSync.sync(player, agentData);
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
        agentData.setPendingJerryCall(false);

        player.displayClientMessage(Component.literal("Contract Complete: " + mission.title()).withStyle(ChatFormatting.GREEN), false);
        player.displayClientMessage(Component.literal("Reward: +" + reward.xp() + " XP, +" + reward.spyCredits() + " Spy Credits").withStyle(ChatFormatting.GOLD), false);
        player.displayClientMessage(Component.literal("Rank: " + agentData.getRank().getDisplayName() + " | Total Credits: " + agentData.getSpyCredits()).withStyle(ChatFormatting.AQUA), false);
        AgentDataSync.sync(player, agentData);
        return true;
    }
}
