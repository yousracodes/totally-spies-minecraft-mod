package com.totallyspies.spy;

public enum CustomOutfitSlot {
    NONE("none", "Off"),
    BASE("base", "Base Suit"),
    OUTER("outer", "Outerwear (3D)"),
    HEAD("head", "Headwear");

    private final String id;
    private final String displayName;

    CustomOutfitSlot(String id, String displayName) {
        this.id = id;
        this.displayName = displayName;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public CustomOutfitSlot next() {
        CustomOutfitSlot[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    public CustomOutfitSlot previous() {
        CustomOutfitSlot[] values = values();
        return values[(ordinal() - 1 + values.length) % values.length];
    }

    public static CustomOutfitSlot byId(String id) {
        if (id == null || id.isEmpty()) {
            return NONE;
        }
        for (CustomOutfitSlot slot : values()) {
            if (slot.id.equals(id)) {
                return slot;
            }
        }
        return NONE;
    }
}
