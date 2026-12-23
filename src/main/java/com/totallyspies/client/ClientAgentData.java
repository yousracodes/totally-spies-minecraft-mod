package com.totallyspies.client;

import com.totallyspies.capability.AgentRank;
import com.totallyspies.item.CompowderTheme;
import com.totallyspies.spy.SpyOutfit;
import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class ClientAgentData {
    private static int level = AgentRank.RECRUIT.getLevel();
    private static int xp;
    private static int spyCredits;
    private static AgentRank rank = AgentRank.RECRUIT;
    private static String activeMissionId = "";
    private static int objectiveProgress;
    private static boolean missionComplete;
    private static final Set<String> COMPLETED_MISSIONS = new LinkedHashSet<>();
    private static final Set<String> UNLOCKED_GADGETS = new LinkedHashSet<>();
    private static String offeredMissionId = "";
    private static final List<String> BOARD_MISSION_IDS = new ArrayList<>();
    private static CompowderTheme compowderTheme = CompowderTheme.PINK;
    private static boolean alertsMuted;
    private static boolean pendingJerryCall;
    private static boolean spyAgentEnabled = true;
    private static boolean hasReturnPoint;
    private static int teleportCooldownTicks;
    private static BlockPos woohpHqPos;
    private static boolean missionTracked = true;
    private static final SpyOutfit[] OUTFIT_PRESETS = createDefaultPresets();

    private static SpyOutfit[] createDefaultPresets() {
        SpyOutfit[] presets = new SpyOutfit[SpyOutfit.PRESET_COUNT];
        for (int i = 0; i < presets.length; i++) {
            presets[i] = SpyOutfit.defaultPreset(i);
        }
        return presets;
    }

    private ClientAgentData() {
    }

    public static void applySnapshot(
            int newLevel,
            int newXp,
            int newSpyCredits,
            AgentRank newRank,
            String newActiveMissionId,
            int newObjectiveProgress,
            boolean newMissionComplete,
            Set<String> newCompletedMissions,
            Set<String> newUnlockedGadgets,
            CompowderTheme newTheme,
            boolean newAlertsMuted,
            boolean newPendingJerryCall,
            boolean newSpyAgentEnabled,
            boolean newHasReturnPoint,
            int newTeleportCooldownTicks,
            BlockPos newWoohpHqPos,
            SpyOutfit[] newOutfitPresets,
            String newOfferedMissionId,
            List<String> newBoardMissionIds
    ) {
        level = newLevel;
        xp = newXp;
        spyCredits = newSpyCredits;
        rank = newRank == null ? AgentRank.RECRUIT : newRank;
        activeMissionId = newActiveMissionId == null ? "" : newActiveMissionId;
        objectiveProgress = newObjectiveProgress;
        missionComplete = newMissionComplete;
        COMPLETED_MISSIONS.clear();
        COMPLETED_MISSIONS.addAll(newCompletedMissions);
        UNLOCKED_GADGETS.clear();
        UNLOCKED_GADGETS.addAll(newUnlockedGadgets);
        compowderTheme = newTheme == null ? CompowderTheme.PINK : newTheme;
        alertsMuted = newAlertsMuted;
        pendingJerryCall = newPendingJerryCall;
        spyAgentEnabled = newSpyAgentEnabled;
        hasReturnPoint = newHasReturnPoint;
        teleportCooldownTicks = Math.max(0, newTeleportCooldownTicks);
        woohpHqPos = newWoohpHqPos;
        if (newOutfitPresets != null) {
            for (int i = 0; i < OUTFIT_PRESETS.length; i++) {
                OUTFIT_PRESETS[i] = i < newOutfitPresets.length && newOutfitPresets[i] != null
                        ? newOutfitPresets[i]
                        : SpyOutfit.defaultPreset(i);
            }
        }
        offeredMissionId = newOfferedMissionId == null ? "" : newOfferedMissionId;
        BOARD_MISSION_IDS.clear();
        if (newBoardMissionIds != null) {
            BOARD_MISSION_IDS.addAll(newBoardMissionIds);
        }
    }

    public static void clear() {
        level = AgentRank.RECRUIT.getLevel();
        xp = 0;
        spyCredits = 0;
        rank = AgentRank.RECRUIT;
        activeMissionId = "";
        objectiveProgress = 0;
        missionComplete = false;
        COMPLETED_MISSIONS.clear();
        UNLOCKED_GADGETS.clear();
        offeredMissionId = "";
        BOARD_MISSION_IDS.clear();
        compowderTheme = CompowderTheme.PINK;
        alertsMuted = false;
        pendingJerryCall = false;
        spyAgentEnabled = true;
        hasReturnPoint = false;
        teleportCooldownTicks = 0;
        woohpHqPos = null;
        missionTracked = true;
        for (int i = 0; i < OUTFIT_PRESETS.length; i++) {
            OUTFIT_PRESETS[i] = SpyOutfit.defaultPreset(i);
        }
    }

    public static void tickClient() {
        if (teleportCooldownTicks > 0) {
            teleportCooldownTicks--;
        }
    }

    public static int getLevel() {
        return level;
    }

    public static int getXp() {
        return xp;
    }

    public static int getSpyCredits() {
        return spyCredits;
    }

    public static AgentRank getRank() {
        return rank;
    }

    public static String getActiveMissionId() {
        return activeMissionId;
    }

    public static boolean hasActiveMission() {
        return !activeMissionId.isBlank();
    }

    public static int getObjectiveProgress() {
        return objectiveProgress;
    }

    public static boolean isMissionComplete() {
        return missionComplete;
    }

    public static Set<String> getCompletedMissions() {
        return Collections.unmodifiableSet(COMPLETED_MISSIONS);
    }

    public static String getOfferedMissionId() {
        return offeredMissionId;
    }

    public static List<String> getBoardMissionIds() {
        return Collections.unmodifiableList(BOARD_MISSION_IDS);
    }

    public static Set<String> getUnlockedGadgets() {
        return Collections.unmodifiableSet(UNLOCKED_GADGETS);
    }

    public static CompowderTheme getCompowderTheme() {
        return compowderTheme;
    }

    public static void setCompowderThemeLocal(CompowderTheme theme) {
        compowderTheme = theme == null ? CompowderTheme.PINK : theme;
    }

    public static boolean isAlertsMuted() {
        return alertsMuted;
    }

    public static void setAlertsMutedLocal(boolean muted) {
        alertsMuted = muted;
    }

    public static boolean hasPendingJerryCall() {
        return pendingJerryCall;
    }

    public static void setPendingJerryCallLocal(boolean pending) {
        pendingJerryCall = pending;
    }

    public static boolean isSpyAgentEnabled() {
        return spyAgentEnabled;
    }

    public static void setSpyAgentEnabledLocal(boolean enabled) {
        spyAgentEnabled = enabled;
        if (!enabled) {
            pendingJerryCall = false;
        }
    }

    public static boolean hasReturnPoint() {
        return hasReturnPoint;
    }

    public static int getTeleportCooldownTicks() {
        return teleportCooldownTicks;
    }

    public static BlockPos getWoohpHqPos() {
        return woohpHqPos;
    }

    public static boolean isMissionTracked() {
        return missionTracked;
    }

    public static void toggleMissionTracked() {
        missionTracked = !missionTracked;
    }

    public static SpyOutfit getOutfitPreset(int slot) {
        if (slot < 0 || slot >= OUTFIT_PRESETS.length) {
            return SpyOutfit.EMPTY;
        }
        return OUTFIT_PRESETS[slot];
    }

    public static void setOutfitPresetLocal(int slot, SpyOutfit outfit) {
        if (slot >= 0 && slot < OUTFIT_PRESETS.length) {
            OUTFIT_PRESETS[slot] = outfit == null ? SpyOutfit.EMPTY : outfit;
        }
    }
}
