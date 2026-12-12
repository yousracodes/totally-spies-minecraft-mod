package com.totallyspies.spy;

public enum OutfitColor {
    DEFAULT("default", "Auto", 0xFFFFFF, 0xFF66C4),
    CLOVER_RED("red", "Clover Red", 0xFF4764, 0xFF4764),
    SAM_GREEN("green", "Sam Green", 0x3CE074, 0x3CE074),
    ALEX_GOLD("gold", "Alex Gold", 0xFFD645, 0xFFD645),
    WOOHP_PINK("pink", "WOOHP Pink", 0xFF70CF, 0xFF70CF),
    CYBER_CYAN("cyan", "Cyber Cyan", 0x4CEBFF, 0x4CEBFF),
    ROYAL_VIOLET("violet", "Violet", 0xA86BFF, 0xA86BFF),
    MIDNIGHT("midnight", "Midnight", 0x3D4766, 0x6280FF),
    PEARL("pearl", "Pearl", 0xEEF4FF, 0xB8E6FF);

    private final String id;
    private final String displayName;
    private final int tintRgb;
    private final int beamRgb;

    OutfitColor(String id, String displayName, int tintRgb, int beamRgb) {
        this.id = id;
        this.displayName = displayName;
        this.tintRgb = tintRgb;
        this.beamRgb = beamRgb;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getTintRgb() {
        return tintRgb;
    }

    public int getBeamRgb() {
        return beamRgb;
    }

    public float red() {
        return ((tintRgb >> 16) & 0xFF) / 255.0F;
    }

    public float green() {
        return ((tintRgb >> 8) & 0xFF) / 255.0F;
    }

    public float blue() {
        return (tintRgb & 0xFF) / 255.0F;
    }

    public OutfitColor next() {
        OutfitColor[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    public OutfitColor previous() {
        OutfitColor[] values = values();
        return values[(ordinal() - 1 + values.length) % values.length];
    }

    public static OutfitColor byId(String id) {
        if (id == null || id.isEmpty()) {
            return DEFAULT;
        }
        for (OutfitColor value : values()) {
            if (value.id.equals(id)) {
                return value;
            }
        }
        return DEFAULT;
    }
}
