package com.totallyspies.capability;

import com.totallyspies.item.CompowderTheme;
import com.totallyspies.mission.MissionState;
import com.totallyspies.spy.CustomOutfitPng;
import com.totallyspies.spy.SpyOutfit;
import com.totallyspies.spy.SpySuit;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class AgentData {
    private int level = AgentRank.RECRUIT.getLevel();
    private int xp;
    private int spyCredits;
    private String activeHackCode = "";
    private SpyOutfit activeOutfit = SpyOutfit.EMPTY;
    /** Picture of the imported outfit being worn, saved with the player so others still see it after a rejoin. */
    private byte[] customOutfitPng = new byte[0];
    private String customOutfitPngId = "";
    private final SpyOutfit[] outfitPresets = createDefaultPresets();

    private static SpyOutfit[] createDefaultPresets() {
        SpyOutfit[] presets = new SpyOutfit[SpyOutfit.PRESET_COUNT];
        for (int i = 0; i < presets.length; i++) {
            presets[i] = SpyOutfit.defaultPreset(i);
        }
        return presets;
    }
    private AgentRank rank = AgentRank.RECRUIT;
    private final MissionState missionState = new MissionState();
    public static final int MAX_RECENT_MISSIONS = 6;
    public static final int BOARD_MISSION_SLOTS = 6;

    private final Set<String> unlockedGadgets = new LinkedHashSet<>();
    private final Set<String> completedMissionIds = new LinkedHashSet<>();
    private final List<String> recentMissionIds = new ArrayList<>();
    private final List<String> boardMissionIds = new ArrayList<>();
    private String offeredMissionId = "";
    private final Map<String, Integer> gadgetUpgrades = new HashMap<>();
    private CompowderTheme compowderTheme = CompowderTheme.PINK;
    private boolean alertsMuted;
    private boolean pendingJerryCall;
    private boolean spyAgentEnabled = true;
    private boolean firstWoohpCompleted;
    private long lastSurpriseWoohpTick;
    private String returnDimension = "";
    private BlockPos returnPos;
    private long woohpTeleportCooldownUntil;

    public int getLevel() {
        return level;
    }

    public int getXp() {
        return xp;
    }

    public AgentRank getRank() {
        return rank;
    }

    public int getSpyCredits() {
        return spyCredits;
    }

    public Set<String> getUnlockedGadgets() {
        return Collections.unmodifiableSet(unlockedGadgets);
    }

    public MissionState getMissionState() {
        return missionState;
    }

    public String getActiveMissionId() {
        return missionState.getActiveMissionId();
    }

    public boolean hasActiveMission() {
        return missionState.hasActiveMission();
    }

    public Set<String> getCompletedMissionIds() {
        return Collections.unmodifiableSet(completedMissionIds);
    }

    public String getOfferedMissionId() {
        return offeredMissionId;
    }

    public void setOfferedMissionId(String missionId) {
        this.offeredMissionId = missionId == null ? "" : missionId;
    }

    public List<String> getRecentMissionIds() {
        return Collections.unmodifiableList(recentMissionIds);
    }

    public void recordRecentMission(String missionId) {
        if (missionId == null || missionId.isBlank()) {
            return;
        }
        recentMissionIds.remove(missionId);
        recentMissionIds.add(missionId);
        while (recentMissionIds.size() > MAX_RECENT_MISSIONS) {
            recentMissionIds.remove(0);
        }
    }

    public List<String> getBoardMissionIds() {
        return Collections.unmodifiableList(boardMissionIds);
    }

    public void setBoardMissionIds(List<String> missionIds) {
        boardMissionIds.clear();
        if (missionIds != null) {
            for (String id : missionIds) {
                if (id != null && !id.isBlank() && !boardMissionIds.contains(id)) {
                    boardMissionIds.add(id);
                }
            }
        }
    }

    public String getActiveHackCode() {
        return activeHackCode;
    }

    public boolean hasActiveHack() {
        return !activeHackCode.isBlank();
    }

    public SpySuit getActiveSpySuit() {
        return activeOutfit.baseSuit();
    }

    public void setActiveSpySuit(SpySuit activeSpySuit) {
        this.activeOutfit = this.activeOutfit.withBaseSuit(activeSpySuit == null ? SpySuit.NONE : activeSpySuit);
    }

    public SpyOutfit getActiveOutfit() {
        return activeOutfit;
    }

    public void setActiveOutfit(SpyOutfit outfit) {
        this.activeOutfit = outfit == null ? SpyOutfit.EMPTY : outfit;
    }

    /** Wears an outfit together with its imported picture. An invalid or missing picture keeps the last matching one. */
    public void setActiveOutfit(SpyOutfit outfit, byte[] customPng) {
        setActiveOutfit(outfit);
        if (!activeOutfit.hasCustomLayer()) {
            customOutfitPng = new byte[0];
            customOutfitPngId = "";
        } else if (CustomOutfitPng.isValid64x64(customPng)) {
            customOutfitPng = customPng.clone();
            customOutfitPngId = activeOutfit.customTextureId();
        }
    }

    /** The picture for the outfit being worn, or an empty array if there is none. */
    public byte[] getActiveCustomPng() {
        return activeOutfit.hasCustomLayer() && activeOutfit.customTextureId().equals(customOutfitPngId)
                ? customOutfitPng
                : new byte[0];
    }

    public SpyOutfit getOutfitPreset(int slot) {
        if (slot < 0 || slot >= outfitPresets.length) {
            return SpyOutfit.EMPTY;
        }
        return outfitPresets[slot];
    }

    public void setOutfitPreset(int slot, SpyOutfit outfit) {
        if (slot >= 0 && slot < outfitPresets.length) {
            outfitPresets[slot] = outfit == null ? SpyOutfit.EMPTY : outfit;
        }
    }

    public SpyOutfit[] getOutfitPresets() {
        return outfitPresets.clone();
    }

    public void startHack(String code) {
        activeHackCode = code == null ? "" : code;
    }

    public void clearHack() {
        activeHackCode = "";
    }

    public int getGadgetUpgradeLevel(String gadgetId) {
        return gadgetUpgrades.getOrDefault(gadgetId, 0);
    }

    public Map<String, Integer> getGadgetUpgrades() {
        return Collections.unmodifiableMap(gadgetUpgrades);
    }

    public void addXp(int amount) {
        if (amount <= 0) {
            return;
        }
        setXp(xp + amount);
    }

    public void setXp(int xp) {
        this.xp = Math.max(0, xp);
        updateRankFromXp();
    }

    public void addSpyCredits(int amount) {
        if (amount > 0) {
            spyCredits += amount;
        }
    }

    public boolean spendSpyCredits(int amount) {
        if (amount <= 0 || spyCredits < amount) {
            return false;
        }
        spyCredits -= amount;
        return true;
    }

    public void unlockGadget(String gadgetId) {
        if (gadgetId != null && !gadgetId.isBlank()) {
            unlockedGadgets.add(gadgetId);
        }
    }

    public boolean isGadgetUnlocked(String gadgetId) {
        return unlockedGadgets.contains(gadgetId);
    }

    public int upgradeGadget(String gadgetId) {
        int nextLevel = getGadgetUpgradeLevel(gadgetId) + 1;
        gadgetUpgrades.put(gadgetId, nextLevel);
        unlockGadget(gadgetId);
        return nextLevel;
    }

    public void startMission(String missionId) {
        if (missionId != null && !missionId.isBlank()) {
            missionState.start(missionId);
        }
    }

    public void completeActiveMission() {
        if (hasActiveMission()) {
            String finishedId = missionState.getActiveMissionId();
            completedMissionIds.add(finishedId);
            recordRecentMission(finishedId);
            if (finishedId.equals(offeredMissionId)) {
                offeredMissionId = "";
            }
            missionState.clear();
        }
    }

    public void abandonActiveMission() {
        if (hasActiveMission()) {
            recordRecentMission(missionState.getActiveMissionId());
            missionState.clear();
        }
    }

    public CompowderTheme getCompowderTheme() {
        return compowderTheme;
    }

    public void setCompowderTheme(CompowderTheme theme) {
        this.compowderTheme = theme == null ? CompowderTheme.PINK : theme;
    }

    public boolean isAlertsMuted() {
        return alertsMuted;
    }

    public void setAlertsMuted(boolean alertsMuted) {
        this.alertsMuted = alertsMuted;
    }

    public boolean hasPendingJerryCall() {
        return pendingJerryCall;
    }

    public void setPendingJerryCall(boolean pendingJerryCall) {
        this.pendingJerryCall = pendingJerryCall;
    }

    public boolean isSpyAgentEnabled() {
        return spyAgentEnabled;
    }

    public void setSpyAgentEnabled(boolean spyAgentEnabled) {
        this.spyAgentEnabled = spyAgentEnabled;
    }

    public boolean isFirstWoohpCompleted() {
        return firstWoohpCompleted;
    }

    public void setFirstWoohpCompleted(boolean firstWoohpCompleted) {
        this.firstWoohpCompleted = firstWoohpCompleted;
    }

    public long getLastSurpriseWoohpTick() {
        return lastSurpriseWoohpTick;
    }

    public void setLastSurpriseWoohpTick(long gameTick) {
        this.lastSurpriseWoohpTick = Math.max(0L, gameTick);
    }

    public boolean hasReturnPoint() {
        return returnPos != null && !returnDimension.isBlank();
    }

    public ResourceLocation getReturnDimension() {
        return returnDimension.isBlank() ? null : ResourceLocation.tryParse(returnDimension);
    }

    public BlockPos getReturnPos() {
        return returnPos;
    }

    public void setReturnPoint(ResourceLocation dimension, BlockPos pos) {
        if (dimension == null || pos == null) {
            clearReturnPoint();
            return;
        }
        this.returnDimension = dimension.toString();
        this.returnPos = pos.immutable();
    }

    public void clearReturnPoint() {
        this.returnDimension = "";
        this.returnPos = null;
    }

    public long getWoohpTeleportCooldownUntil() {
        return woohpTeleportCooldownUntil;
    }

    public void setWoohpTeleportCooldownUntil(long gameTick) {
        this.woohpTeleportCooldownUntil = Math.max(0L, gameTick);
    }

    public boolean hasCompletedMission(String missionId) {
        return completedMissionIds.contains(missionId);
    }

    public void copyFrom(AgentData other) {
        level = other.level;
        xp = other.xp;
        spyCredits = other.spyCredits;
        activeHackCode = other.activeHackCode;
        activeOutfit = other.activeOutfit;
        customOutfitPng = other.customOutfitPng;
        customOutfitPngId = other.customOutfitPngId;
        for (int i = 0; i < outfitPresets.length; i++) {
            outfitPresets[i] = other.outfitPresets[i];
        }
        rank = other.rank;
        missionState.copyFrom(other.missionState);
        unlockedGadgets.clear();
        unlockedGadgets.addAll(other.unlockedGadgets);
        completedMissionIds.clear();
        completedMissionIds.addAll(other.completedMissionIds);
        recentMissionIds.clear();
        recentMissionIds.addAll(other.recentMissionIds);
        boardMissionIds.clear();
        boardMissionIds.addAll(other.boardMissionIds);
        offeredMissionId = other.offeredMissionId;
        gadgetUpgrades.clear();
        gadgetUpgrades.putAll(other.gadgetUpgrades);
        compowderTheme = other.compowderTheme;
        alertsMuted = other.alertsMuted;
        pendingJerryCall = other.pendingJerryCall;
        spyAgentEnabled = other.spyAgentEnabled;
        firstWoohpCompleted = other.firstWoohpCompleted;
        lastSurpriseWoohpTick = other.lastSurpriseWoohpTick;
        returnDimension = other.returnDimension;
        returnPos = other.returnPos == null ? null : other.returnPos.immutable();
        woohpTeleportCooldownUntil = other.woohpTeleportCooldownUntil;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Level", level);
        tag.putInt("Xp", xp);
        tag.putInt("SpyCredits", spyCredits);
        tag.putString("ActiveHackCode", activeHackCode);
        tag.putString("ActiveSpySuit", activeOutfit.baseSuit().getId());
        tag.put("ActiveOutfit", activeOutfit.save());
        byte[] customPng = getActiveCustomPng();
        if (customPng.length > 0) {
            tag.putByteArray("ActiveCustomPng", customPng);
        }
        ListTag presetsTag = new ListTag();
        for (SpyOutfit preset : outfitPresets) {
            presetsTag.add(preset.save());
        }
        tag.put("OutfitPresets", presetsTag);
        tag.putString("Rank", rank.getSerializedName());
        tag.put("MissionState", missionState.save());

        ListTag gadgets = new ListTag();
        for (String gadgetId : unlockedGadgets) {
            gadgets.add(StringTag.valueOf(gadgetId));
        }
        tag.put("UnlockedGadgets", gadgets);

        ListTag missions = new ListTag();
        for (String missionId : completedMissionIds) {
            missions.add(StringTag.valueOf(missionId));
        }
        tag.put("CompletedMissions", missions);

        ListTag recentMissions = new ListTag();
        for (String missionId : recentMissionIds) {
            recentMissions.add(StringTag.valueOf(missionId));
        }
        tag.put("RecentMissions", recentMissions);

        ListTag boardMissions = new ListTag();
        for (String missionId : boardMissionIds) {
            boardMissions.add(StringTag.valueOf(missionId));
        }
        tag.put("BoardMissions", boardMissions);
        tag.putString("OfferedMissionId", offeredMissionId);

        CompoundTag upgrades = new CompoundTag();
        for (Map.Entry<String, Integer> entry : gadgetUpgrades.entrySet()) {
            upgrades.putInt(entry.getKey(), entry.getValue());
        }
        tag.put("GadgetUpgrades", upgrades);
        tag.putString("CompowderTheme", compowderTheme.getId());
        tag.putBoolean("AlertsMuted", alertsMuted);
        tag.putBoolean("PendingJerryCall", pendingJerryCall);
        tag.putBoolean("SpyAgentEnabled", spyAgentEnabled);
        tag.putBoolean("FirstWoohpCompleted", firstWoohpCompleted);
        tag.putLong("LastSurpriseWoohpTick", lastSurpriseWoohpTick);
        tag.putLong("WoohpTeleportCooldownUntil", woohpTeleportCooldownUntil);
        if (hasReturnPoint()) {
            tag.putString("ReturnDimension", returnDimension);
            tag.putInt("ReturnPosX", returnPos.getX());
            tag.putInt("ReturnPosY", returnPos.getY());
            tag.putInt("ReturnPosZ", returnPos.getZ());
        }

        return tag;
    }

    public void load(CompoundTag tag) {
        xp = tag.getInt("Xp");
        spyCredits = tag.getInt("SpyCredits");
        activeHackCode = tag.getString("ActiveHackCode");
        if (tag.contains("ActiveOutfit", Tag.TAG_COMPOUND)) {
            activeOutfit = SpyOutfit.load(tag.getCompound("ActiveOutfit"));
        } else {
            activeOutfit = SpyOutfit.ofSuit(SpySuit.byId(tag.getString("ActiveSpySuit")));
        }
        customOutfitPng = new byte[0];
        customOutfitPngId = "";
        setActiveOutfit(activeOutfit, tag.getByteArray("ActiveCustomPng"));
        if (tag.contains("OutfitPresets", Tag.TAG_LIST)) {
            ListTag presetsTag = tag.getList("OutfitPresets", Tag.TAG_COMPOUND);
            for (int i = 0; i < outfitPresets.length; i++) {
                if (i < presetsTag.size()) {
                    outfitPresets[i] = SpyOutfit.load(presetsTag.getCompound(i));
                } else {
                    outfitPresets[i] = SpyOutfit.defaultPreset(i);
                }
            }
        } else {
            for (int i = 0; i < outfitPresets.length; i++) {
                outfitPresets[i] = SpyOutfit.defaultPreset(i);
            }
        }
        rank = AgentRank.bySerializedName(tag.getString("Rank"));
        level = tag.contains("Level") ? tag.getInt("Level") : rank.getLevel();
        if (tag.contains("MissionState", Tag.TAG_COMPOUND)) {
            missionState.load(tag.getCompound("MissionState"));
        } else {
            missionState.start(tag.getString("ActiveMissionId"));
        }

        unlockedGadgets.clear();
        ListTag gadgets = tag.getList("UnlockedGadgets", Tag.TAG_STRING);
        for (int index = 0; index < gadgets.size(); index++) {
            unlockedGadgets.add(gadgets.getString(index));
        }

        completedMissionIds.clear();
        ListTag missions = tag.getList("CompletedMissions", Tag.TAG_STRING);
        for (int index = 0; index < missions.size(); index++) {
            completedMissionIds.add(missions.getString(index));
        }

        recentMissionIds.clear();
        ListTag recentMissions = tag.getList("RecentMissions", Tag.TAG_STRING);
        for (int index = 0; index < recentMissions.size(); index++) {
            recordRecentMission(recentMissions.getString(index));
        }

        boardMissionIds.clear();
        ListTag boardMissions = tag.getList("BoardMissions", Tag.TAG_STRING);
        for (int index = 0; index < boardMissions.size(); index++) {
            String id = boardMissions.getString(index);
            if (!id.isBlank() && !boardMissionIds.contains(id)) {
                boardMissionIds.add(id);
            }
        }
        offeredMissionId = tag.getString("OfferedMissionId");

        gadgetUpgrades.clear();
        CompoundTag upgrades = tag.getCompound("GadgetUpgrades");
        for (String key : upgrades.getAllKeys()) {
            gadgetUpgrades.put(key, upgrades.getInt(key));
        }
        compowderTheme = CompowderTheme.byId(tag.getString("CompowderTheme"));
        alertsMuted = tag.getBoolean("AlertsMuted");
        pendingJerryCall = tag.getBoolean("PendingJerryCall");
        spyAgentEnabled = !tag.contains("SpyAgentEnabled") || tag.getBoolean("SpyAgentEnabled");
        firstWoohpCompleted = tag.getBoolean("FirstWoohpCompleted");
        lastSurpriseWoohpTick = tag.getLong("LastSurpriseWoohpTick");
        woohpTeleportCooldownUntil = tag.getLong("WoohpTeleportCooldownUntil");
        if (tag.contains("ReturnDimension", Tag.TAG_STRING) && tag.contains("ReturnPosX", Tag.TAG_INT)) {
            returnDimension = tag.getString("ReturnDimension");
            returnPos = new BlockPos(tag.getInt("ReturnPosX"), tag.getInt("ReturnPosY"), tag.getInt("ReturnPosZ"));
        } else {
            clearReturnPoint();
        }

        updateRankFromXp();
    }

    private void updateRankFromXp() {
        rank = AgentRank.byXp(xp);
        level = rank.getLevel();
    }
}
