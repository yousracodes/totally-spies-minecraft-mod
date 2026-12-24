package com.totallyspies.mission;

import com.totallyspies.capability.AgentData;
import com.totallyspies.network.AgentDataSync;
import com.totallyspies.spy.SpySuit;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public final class MissionService {
    /** Minimum server ticks between full agent-data syncs caused by objective progress (e.g. vehicle travel). */
    private static final int PROGRESS_SYNC_INTERVAL_TICKS = 40;
    private static final Map<UUID, Integer> LAST_PROGRESS_SYNC_TICK = new HashMap<>();
    private static final Set<UUID> PENDING_PROGRESS_SYNC = new HashSet<>();

    private MissionService() {
    }

    /**
     * Returns the agent's current randomly offered mission, rolling a fresh one if needed.
     * Avoids recently declined or completed missions and favors uncompleted contracts.
     */
    public static Optional<Mission> nextAvailableMission(AgentData agentData) {
        return getOrRollOfferedMission(agentData);
    }

    public static Optional<Mission> getOrRollOfferedMission(AgentData agentData) {
        if (agentData == null) {
            return Optional.empty();
        }
        String currentOffer = agentData.getOfferedMissionId();
        if (!currentOffer.isBlank()
                && !currentOffer.equals(agentData.getActiveMissionId())
                && MissionRegistry.get(currentOffer).isPresent()) {
            return MissionRegistry.get(currentOffer);
        }
        Optional<Mission> rolled = rollRandomMission(agentData, null);
        rolled.ifPresent(mission -> agentData.setOfferedMissionId(mission.id()));
        return rolled;
    }

    /**
     * Declines the currently offered mission, records it in recent history, and immediately
     * rolls a guaranteed-different mission for Jerry's next briefing.
     */
    public static Optional<Mission> declineOfferedMission(AgentData agentData) {
        if (agentData == null) {
            return Optional.empty();
        }
        String declinedId = agentData.getOfferedMissionId();
        if (!declinedId.isBlank()) {
            agentData.recordRecentMission(declinedId);
        }
        agentData.setOfferedMissionId("");
        agentData.setPendingJerryCall(false);

        Optional<Mission> replacement = rollRandomMission(agentData, declinedId);
        replacement.ifPresent(mission -> agentData.setOfferedMissionId(mission.id()));
        return replacement;
    }

    /**
     * Ensures Jerry's Mission Board has a rotating set of distinct contracts.
     */
    public static List<Mission> getOrRollBoardMissions(AgentData agentData) {
        if (agentData == null) {
            return Collections.emptyList();
        }
        List<Mission> existing = new ArrayList<>();
        for (String id : agentData.getBoardMissionIds()) {
            MissionRegistry.get(id).ifPresent(existing::add);
        }
        if (existing.size() >= Math.min(AgentData.BOARD_MISSION_SLOTS, MissionRegistry.all().size())) {
            return existing;
        }
        return rerollBoardMissions(agentData);
    }

    public static List<Mission> rerollBoardMissions(AgentData agentData) {
        if (agentData == null) {
            return Collections.emptyList();
        }
        List<Mission> all = MissionRegistry.allList();
        if (all.isEmpty()) {
            return Collections.emptyList();
        }

        int targetCount = Math.min(AgentData.BOARD_MISSION_SLOTS, all.size());
        Set<String> previousBoard = new HashSet<>(agentData.getBoardMissionIds());
        Set<String> recent = new HashSet<>(agentData.getRecentMissionIds());
        String activeId = agentData.getActiveMissionId();

        List<Mission> freshPool = new ArrayList<>();
        List<Mission> fallbackPool = new ArrayList<>();
        for (Mission mission : all) {
            if (mission.id().equals(activeId)) {
                continue;
            }
            if (!previousBoard.contains(mission.id()) && !recent.contains(mission.id())) {
                freshPool.add(mission);
            } else {
                fallbackPool.add(mission);
            }
        }

        Random random = ThreadLocalRandom.current();
        Collections.shuffle(freshPool, random);
        Collections.shuffle(fallbackPool, random);

        // Prefer variety of objective types across the 4 rotating board slots
        List<Mission> picked = new ArrayList<>();
        Set<ObjectiveType> usedTypes = new HashSet<>();

        pickWithTypeVariety(freshPool, picked, usedTypes, targetCount);
        pickRemaining(freshPool, picked, targetCount);
        pickWithTypeVariety(fallbackPool, picked, usedTypes, targetCount);
        pickRemaining(fallbackPool, picked, targetCount);

        List<String> ids = new ArrayList<>(picked.size());
        for (Mission mission : picked) {
            ids.add(mission.id());
        }
        agentData.setBoardMissionIds(ids);
        return picked;
    }

    private static void pickWithTypeVariety(List<Mission> pool, List<Mission> picked, Set<ObjectiveType> usedTypes, int limit) {
        for (Mission mission : pool) {
            if (picked.size() >= limit) {
                return;
            }
            if (!picked.contains(mission) && usedTypes.add(mission.objective().type())) {
                picked.add(mission);
            }
        }
    }

    private static void pickRemaining(List<Mission> pool, List<Mission> picked, int limit) {
        for (Mission mission : pool) {
            if (picked.size() >= limit) {
                return;
            }
            if (!picked.contains(mission)) {
                picked.add(mission);
            }
        }
    }

    private static Optional<Mission> rollRandomMission(AgentData agentData, String excludeId) {
        List<Mission> all = MissionRegistry.allList();
        if (all.isEmpty()) {
            return Optional.empty();
        }

        Set<String> recent = new HashSet<>(agentData.getRecentMissionIds());
        String activeId = agentData.getActiveMissionId();

        List<Mission> candidates = new ArrayList<>();
        for (Mission mission : all) {
            String id = mission.id();
            if (id.equals(excludeId) || id.equals(activeId) || recent.contains(id)) {
                continue;
            }
            candidates.add(mission);
        }

        // Fallback if recent history excluded everything
        if (candidates.isEmpty()) {
            for (Mission mission : all) {
                String id = mission.id();
                if (!id.equals(excludeId) && !id.equals(activeId)) {
                    candidates.add(mission);
                }
            }
        }
        if (candidates.isEmpty()) {
            candidates.addAll(all);
        }

        // Weighted random: uncompleted missions have 3x weight so players naturally see new content
        int totalWeight = 0;
        int[] weights = new int[candidates.size()];
        for (int i = 0; i < candidates.size(); i++) {
            int w = agentData.hasCompletedMission(candidates.get(i).id()) ? 1 : 3;
            weights[i] = w;
            totalWeight += w;
        }

        int roll = ThreadLocalRandom.current().nextInt(totalWeight);
        int cursor = 0;
        for (int i = 0; i < candidates.size(); i++) {
            cursor += weights[i];
            if (roll < cursor) {
                return Optional.of(candidates.get(i));
            }
        }
        return Optional.of(candidates.get(candidates.size() - 1));
    }

    public static boolean assignMission(ServerPlayer player, AgentData agentData, Mission mission) {
        if (mission == null) {
            return false;
        }
        if (agentData.hasActiveMission()) {
            return false;
        }
        agentData.startMission(mission.id());
        if (mission.id().equals(agentData.getOfferedMissionId())) {
            agentData.setOfferedMissionId("");
        }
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
        } else if (obj.type() == ObjectiveType.UNDERCOVER_KILL) {
            boolean wearingSuit = agentData.getActiveSpySuit() != SpySuit.NONE;
            matches = wearingSuit && ("any_hostile".equals(obj.targetId()) ? isHostile : obj.targetId().equals(killedEntityId));
        } else if (obj.type() == ObjectiveType.KILL_ENTITY) {
            if ("any_hostile".equals(obj.targetId())) {
                matches = isHostile;
            } else if ("minecraft:zombie".equals(obj.targetId())) {
                matches = "minecraft:zombie".equals(killedEntityId)
                        || "minecraft:husk".equals(killedEntityId)
                        || "minecraft:drowned".equals(killedEntityId)
                        || "minecraft:zombie_villager".equals(killedEntityId);
            } else if ("minecraft:skeleton".equals(obj.targetId())) {
                matches = "minecraft:skeleton".equals(killedEntityId)
                        || "minecraft:stray".equals(killedEntityId)
                        || "minecraft:wither_skeleton".equals(killedEntityId);
            } else if ("minecraft:spider".equals(obj.targetId())) {
                matches = "minecraft:spider".equals(killedEntityId)
                        || "minecraft:cave_spider".equals(killedEntityId);
            } else {
                matches = obj.targetId().equals(killedEntityId);
            }
        }

        if (!matches) {
            return;
        }

        advanceProgress(player, agentData, mission, 1, "Contract Progress");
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
            PENDING_PROGRESS_SYNC.remove(player.getUUID());
            completeMission(player, agentData, mission);
        } else {
            syncProgressThrottled(player, agentData);
        }
    }

    /**
     * Continuous objectives (vehicle travel) advance every half second; sending the whole agent data each time is
     * wasteful, so progress syncs at most every {@link #PROGRESS_SYNC_INTERVAL_TICKS}. The first update after a quiet
     * period still syncs immediately; later ones are flushed by {@link #flushPendingProgressSync}.
     */
    private static void syncProgressThrottled(ServerPlayer player, AgentData agentData) {
        UUID id = player.getUUID();
        int now = player.server.getTickCount();
        Integer last = LAST_PROGRESS_SYNC_TICK.get(id);
        if (last == null || now - last >= PROGRESS_SYNC_INTERVAL_TICKS) {
            LAST_PROGRESS_SYNC_TICK.put(id, now);
            PENDING_PROGRESS_SYNC.remove(id);
            AgentDataSync.sync(player, agentData);
        } else {
            PENDING_PROGRESS_SYNC.add(id);
        }
    }

    /** Sends a throttled progress sync once its interval has passed. Called periodically from the player tick. */
    public static void flushPendingProgressSync(ServerPlayer player, AgentData agentData) {
        UUID id = player.getUUID();
        if (!PENDING_PROGRESS_SYNC.contains(id)) {
            return;
        }
        int now = player.server.getTickCount();
        Integer last = LAST_PROGRESS_SYNC_TICK.get(id);
        if (last == null || now - last >= PROGRESS_SYNC_INTERVAL_TICKS) {
            LAST_PROGRESS_SYNC_TICK.put(id, now);
            PENDING_PROGRESS_SYNC.remove(id);
            AgentDataSync.sync(player, agentData);
        }
    }

    public static void clearProgressSync(UUID playerId) {
        LAST_PROGRESS_SYNC_TICK.remove(playerId);
        PENDING_PROGRESS_SYNC.remove(playerId);
    }

    public static void recordGadgetUse(ServerPlayer player, AgentData agentData, String itemId) {
        if (itemId == null || itemId.isBlank()) {
            return;
        }
        Mission mission = MissionRegistry.get(agentData.getActiveMissionId()).orElse(null);
        if (mission == null || mission.objective().type() != ObjectiveType.USE_GADGET) {
            return;
        }
        MissionState state = agentData.getMissionState();
        if (state.isComplete()) {
            return;
        }

        String target = mission.objective().targetId();
        boolean matches;
        if ("any_gadget".equals(target)) {
            matches = itemId.startsWith("totallyspies:") && !"totallyspies:compowder".equals(itemId);
        } else if ("tactical_gadget".equals(target)) {
            matches = "totallyspies:instant_highly_concentrated_mega_fog_spray".equals(itemId)
                    || "totallyspies:titanium_spider_web".equals(itemId);
        } else {
            matches = target.equals(itemId);
        }

        if (!matches) {
            return;
        }
        advanceProgress(player, agentData, mission, 1, "Gadget Op");
    }

    public static void recordItemCollected(ServerPlayer player, AgentData agentData, String itemId, int count) {
        if (itemId == null || itemId.isBlank() || count <= 0) {
            return;
        }
        Mission mission = MissionRegistry.get(agentData.getActiveMissionId()).orElse(null);
        if (mission == null || mission.objective().type() != ObjectiveType.COLLECT_ITEM) {
            return;
        }
        if (agentData.getMissionState().isComplete()) {
            return;
        }
        if (!mission.objective().targetId().equals(itemId)) {
            return;
        }
        advanceProgress(player, agentData, mission, count, "Evidence Secured");
    }

    public static void recordVehicleTravel(ServerPlayer player, AgentData agentData, String vehicleType, int blocksMoved) {
        if (vehicleType == null || blocksMoved <= 0) {
            return;
        }
        Mission mission = MissionRegistry.get(agentData.getActiveMissionId()).orElse(null);
        if (mission == null || mission.objective().type() != ObjectiveType.TRAVEL_VEHICLE) {
            return;
        }
        if (agentData.getMissionState().isComplete()) {
            return;
        }
        if (!mission.objective().targetId().equals(vehicleType)) {
            return;
        }
        advanceProgress(player, agentData, mission, blocksMoved, "Pursuit Distance");
    }

    public static void recordSurveillance(ServerPlayer player, AgentData agentData, String reconKind) {
        if (reconKind == null || reconKind.isBlank()) {
            return;
        }
        Mission mission = MissionRegistry.get(agentData.getActiveMissionId()).orElse(null);
        if (mission == null || mission.objective().type() != ObjectiveType.SURVEILLANCE) {
            return;
        }
        if (agentData.getMissionState().isComplete()) {
            return;
        }
        String target = mission.objective().targetId();
        if (!"any_recon".equals(target) && !target.equals(reconKind)) {
            return;
        }
        advanceProgress(player, agentData, mission, 1, "Recon Intel");
    }

    private static void advanceProgress(ServerPlayer player, AgentData agentData, Mission mission, int amount, String label) {
        MissionState state = agentData.getMissionState();
        Objective obj = mission.objective();
        state.addObjectiveProgress(amount, obj.requiredAmount());

        player.displayClientMessage(Component.literal(label + ": "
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

    public static boolean completeMission(ServerPlayer player, AgentData agentData, Mission mission) {
        if (!agentData.hasActiveMission() || !agentData.getMissionState().isComplete()) {
            return false;
        }

        Reward reward = mission.reward();
        agentData.completeActiveMission();
        agentData.addXp(reward.xp());
        agentData.addSpyCredits(reward.spyCredits());
        agentData.setPendingJerryCall(false);
        // Pre-roll a fresh next offer & refresh rotating board if completed mission was on it
        getOrRollOfferedMission(agentData);
        if (agentData.getBoardMissionIds().contains(mission.id())) {
            rerollBoardMissions(agentData);
        }

        player.displayClientMessage(Component.literal("Contract Complete: " + mission.title()).withStyle(ChatFormatting.GREEN), false);
        player.displayClientMessage(Component.literal("Reward: +" + reward.xp() + " XP, +" + reward.spyCredits() + " Spy Credits").withStyle(ChatFormatting.GOLD), false);
        player.displayClientMessage(Component.literal("Rank: " + agentData.getRank().getDisplayName() + " | Total Credits: " + agentData.getSpyCredits()).withStyle(ChatFormatting.AQUA), false);
        AgentDataSync.sync(player, agentData);
        return true;
    }
}
