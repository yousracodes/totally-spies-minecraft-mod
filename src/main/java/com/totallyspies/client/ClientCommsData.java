package com.totallyspies.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Stores recent WOOHP Compowder direct messages and per-agent unread counts on the client.
 */
public final class ClientCommsData {
    public static final int MAX_MESSAGES = 40;
    private static final List<CommsEntry> MESSAGES = new ArrayList<>();
    private static final Map<UUID, Integer> UNREAD_BY_SENDER = new HashMap<>();

    private ClientCommsData() {
    }

    public static void addMessage(UUID senderId, String senderName, UUID targetId, String targetName, String message, boolean incoming) {
        MESSAGES.add(new CommsEntry(senderId, senderName, targetId, targetName, message, incoming));
        while (MESSAGES.size() > MAX_MESSAGES) {
            MESSAGES.remove(0);
        }
        if (incoming && senderId != null) {
            UNREAD_BY_SENDER.merge(senderId, 1, Integer::sum);
        }
    }

    public static List<CommsEntry> getMessagesFor(UUID peerId) {
        if (peerId == null) {
            return Collections.unmodifiableList(MESSAGES);
        }
        List<CommsEntry> filtered = new ArrayList<>();
        for (CommsEntry entry : MESSAGES) {
            if (peerId.equals(entry.senderId) || peerId.equals(entry.targetId)) {
                filtered.add(entry);
            }
        }
        return filtered;
    }

    public static int getUnreadCount() {
        int total = 0;
        for (int count : UNREAD_BY_SENDER.values()) {
            total += count;
        }
        return total;
    }

    public static int getUnreadCountFrom(UUID senderId) {
        if (senderId == null) {
            return 0;
        }
        return UNREAD_BY_SENDER.getOrDefault(senderId, 0);
    }

    public static void markReadFor(UUID peerId) {
        if (peerId != null) {
            UNREAD_BY_SENDER.remove(peerId);
        }
    }

    public static void markAllRead() {
        UNREAD_BY_SENDER.clear();
    }

    public static void clear() {
        MESSAGES.clear();
        UNREAD_BY_SENDER.clear();
    }

    public record CommsEntry(
            UUID senderId,
            String senderName,
            UUID targetId,
            String targetName,
            String message,
            boolean incoming
    ) {
    }
}
