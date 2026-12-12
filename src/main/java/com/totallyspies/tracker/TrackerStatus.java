package com.totallyspies.tracker;

public enum TrackerStatus {
    ONLINE("ONLINE"),
    LAST_KNOWN("LAST KNOWN"),
    LOST("SIGNAL LOST");

    private final String label;

    TrackerStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
