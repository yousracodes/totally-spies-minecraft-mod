package com.totallyspies.mission;

public record Objective(ObjectiveType type, String targetId, int requiredAmount, String description) {
}
