package com.totallyspies.capability;

import java.util.Locale;

public enum AgentRank {
    RECRUIT("Recruit", 0, 1),
    JUNIOR_AGENT("Junior Agent", 500, 2),
    AGENT("Agent", 1_500, 3),
    SENIOR_AGENT("Senior Agent", 3_500, 4),
    ELITE_AGENT("Elite Agent", 7_000, 5),
    LEGENDARY_AGENT("Legendary Agent", 20_000, 6);

    private final String displayName;
    private final int requiredXp;
    private final int level;

    AgentRank(String displayName, int requiredXp, int level) {
        this.displayName = displayName;
        this.requiredXp = requiredXp;
        this.level = level;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getRequiredXp() {
        return requiredXp;
    }

    public int getLevel() {
        return level;
    }

    public AgentRank nextRank() {
        AgentRank[] values = values();
        int nextIndex = ordinal() + 1;
        return nextIndex < values.length ? values[nextIndex] : null;
    }

    public static AgentRank byXp(int xp) {
        AgentRank result = RECRUIT;
        for (AgentRank rank : values()) {
            if (xp >= rank.requiredXp) {
                result = rank;
            }
        }
        return result;
    }

    public static AgentRank bySerializedName(String name) {
        for (AgentRank rank : values()) {
            if (rank.name().equalsIgnoreCase(name)) {
                return rank;
            }
        }
        return RECRUIT;
    }

    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
