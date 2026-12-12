package com.totallyspies.tracker;

public enum TrackerKind {
    MOB("MOB"),
    PLAYER("PLY"),
    BLOCK("BLK");

    private final String shortTag;

    TrackerKind(String shortTag) {
        this.shortTag = shortTag;
    }

    public String getShortTag() {
        return shortTag;
    }
}
