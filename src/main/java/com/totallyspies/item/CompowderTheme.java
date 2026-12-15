package com.totallyspies.item;

import com.totallyspies.spy.SpySuit;

public enum CompowderTheme {
    PINK("pink", "Classic Pink", 0xF57CE8),
    GREEN("green", "Sam Green", 0x5EE680),
    YELLOW("yellow", "Alex Yellow", 0xFFE052),
    SILVER("silver", "WOOHP Silver", 0xC6D8EC),
    AUTO_SUIT("auto_suit", "Match Suit", 0xF57CE8);

    private final String id;
    private final String displayName;
    private final int rgb;

    CompowderTheme(String id, String displayName, int rgb) {
        this.id = id;
        this.displayName = displayName;
        this.rgb = rgb;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int resolveRgb(SpySuit activeSuit) {
        if (this != AUTO_SUIT) {
            return rgb;
        }
        if (activeSuit == null) {
            return PINK.rgb;
        }
        return switch (activeSuit) {
            case RED -> 0xFF5E73;
            case SAM -> GREEN.rgb;
            case ALEX -> YELLOW.rgb;
            case STEALTH -> 0x4CEBFF;
            case ARCTIC -> 0xB8E6FF;
            case CUSTOM, NONE -> PINK.rgb;
            default -> activeSuit.getHologramRgb();
        };
    }

    public CompowderTheme next() {
        CompowderTheme[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    public static CompowderTheme byId(String id) {
        for (CompowderTheme theme : values()) {
            if (theme.id.equals(id)) {
                return theme;
            }
        }
        return PINK;
    }
}
