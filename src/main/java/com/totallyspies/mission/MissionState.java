package com.totallyspies.mission;

import net.minecraft.nbt.CompoundTag;

public class MissionState {
    private String activeMissionId = "";
    private int objectiveProgress;
    private boolean complete;

    public String getActiveMissionId() {
        return activeMissionId;
    }

    public boolean hasActiveMission() {
        return !activeMissionId.isBlank();
    }

    public int getObjectiveProgress() {
        return objectiveProgress;
    }

    public boolean isComplete() {
        return complete;
    }

    public void start(String missionId) {
        activeMissionId = missionId == null ? "" : missionId;
        objectiveProgress = 0;
        complete = false;
    }

    public void addObjectiveProgress(int amount, int requiredAmount) {
        if (!hasActiveMission() || complete || amount <= 0) {
            return;
        }
        objectiveProgress = Math.min(requiredAmount, objectiveProgress + amount);
        complete = objectiveProgress >= requiredAmount;
    }

    public void clear() {
        activeMissionId = "";
        objectiveProgress = 0;
        complete = false;
    }

    public void copyFrom(MissionState other) {
        activeMissionId = other.activeMissionId;
        objectiveProgress = other.objectiveProgress;
        complete = other.complete;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("ActiveMissionId", activeMissionId);
        tag.putInt("ObjectiveProgress", objectiveProgress);
        tag.putBoolean("Complete", complete);
        return tag;
    }

    public void load(CompoundTag tag) {
        activeMissionId = tag.getString("ActiveMissionId");
        objectiveProgress = tag.getInt("ObjectiveProgress");
        complete = tag.getBoolean("Complete");
    }
}
