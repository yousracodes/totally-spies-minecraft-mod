package com.totallyspies.capability;

import com.totallyspies.item.CompowderTheme;
import com.totallyspies.mission.MissionState;
import com.totallyspies.spy.SpySuit;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public class AgentData {
    private int level = AgentRank.RECRUIT.getLevel();
    private int xp;
    private int spyCredits;
    private String activeHackCode = "";
    private SpySuit activeSpySuit = SpySuit.NONE;
    private AgentRank rank = AgentRank.RECRUIT;
    private final MissionState missionState = new MissionState();
    private final Set<String> unlockedGadgets = new LinkedHashSet<>();
    private final Set<String> completedMissionIds = new LinkedHashSet<>();
    private final Map<String, Integer> gadgetUpgrades = new HashMap<>();
    private CompowderTheme compowderTheme = CompowderTheme.PINK;
    private boolean alertsMuted;
    private boolean pendingJerryCall;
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

    public String getActiveHackCode() {
        return activeHackCode;
    }

    public boolean hasActiveHack() {
        return !activeHackCode.isBlank();
    }

    public SpySuit getActiveSpySuit() {
        return activeSpySuit;
    }

    public void setActiveSpySuit(SpySuit activeSpySuit) {
        this.activeSpySuit = activeSpySuit == null ? SpySuit.NONE : activeSpySuit;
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
            completedMissionIds.add(missionState.getActiveMissionId());
            missionState.clear();
        }
    }

    public void abandonActiveMission() {
        if (hasActiveMission()) {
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
        activeSpySuit = other.activeSpySuit;
        rank = other.rank;
        missionState.copyFrom(other.missionState);
        unlockedGadgets.clear();
        unlockedGadgets.addAll(other.unlockedGadgets);
        completedMissionIds.clear();
        completedMissionIds.addAll(other.completedMissionIds);
        gadgetUpgrades.clear();
        gadgetUpgrades.putAll(other.gadgetUpgrades);
        compowderTheme = other.compowderTheme;
        alertsMuted = other.alertsMuted;
        pendingJerryCall = other.pendingJerryCall;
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
        tag.putString("ActiveSpySuit", activeSpySuit.getId());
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

        CompoundTag upgrades = new CompoundTag();
        for (Map.Entry<String, Integer> entry : gadgetUpgrades.entrySet()) {
            upgrades.putInt(entry.getKey(), entry.getValue());
        }
        tag.put("GadgetUpgrades", upgrades);
        tag.putString("CompowderTheme", compowderTheme.getId());
        tag.putBoolean("AlertsMuted", alertsMuted);
        tag.putBoolean("PendingJerryCall", pendingJerryCall);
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
        activeSpySuit = SpySuit.byId(tag.getString("ActiveSpySuit"));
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

        gadgetUpgrades.clear();
        CompoundTag upgrades = tag.getCompound("GadgetUpgrades");
        for (String key : upgrades.getAllKeys()) {
            gadgetUpgrades.put(key, upgrades.getInt(key));
        }
        compowderTheme = CompowderTheme.byId(tag.getString("CompowderTheme"));
        alertsMuted = tag.getBoolean("AlertsMuted");
        pendingJerryCall = tag.getBoolean("PendingJerryCall");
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
