package com.totallyspies.client;

import com.totallyspies.tracker.TrackerEntry;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public final class ClientTrackerData {
    private static String activeFrequency = "";
    private static List<TrackerEntry> trackers = List.of();

    private ClientTrackerData() {
    }

    public static void setTrackers(String frequency, List<TrackerEntry> entries) {
        activeFrequency = frequency == null ? "" : frequency;
        trackers = entries == null ? List.of() : List.copyOf(entries);
    }

    public static String getActiveFrequency() {
        return activeFrequency;
    }

    public static void setActiveFrequencyLocal(String frequency) {
        activeFrequency = frequency == null ? "" : frequency;
    }

    public static List<TrackerEntry> getTrackers() {
        return Collections.unmodifiableList(trackers);
    }

    public static int getCount() {
        return trackers.size();
    }

    public static void removeLocal(UUID trackerId) {
        if (trackerId == null) {
            return;
        }
        List<TrackerEntry> updated = new ArrayList<>(trackers.size());
        for (TrackerEntry entry : trackers) {
            if (!trackerId.equals(entry.trackerId())) {
                updated.add(entry);
            }
        }
        trackers = List.copyOf(updated);
    }

    public static void clear() {
        activeFrequency = "";
        trackers = List.of();
    }
}
