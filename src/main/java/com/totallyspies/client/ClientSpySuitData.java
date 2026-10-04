package com.totallyspies.client;

import com.totallyspies.spy.SpySuit;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ClientSpySuitData {
    private static final Map<UUID, SpySuit> ACTIVE_SUITS = new ConcurrentHashMap<>();
    private static SpySuit previewSuit;

    private ClientSpySuitData() {
    }

    public static void set(UUID playerId, SpySuit suit) {
        SpySuit resolvedSuit = suit == null ? SpySuit.NONE : suit;
        if (resolvedSuit == SpySuit.NONE) {
            ACTIVE_SUITS.remove(playerId);
        } else {
            ACTIVE_SUITS.put(playerId, resolvedSuit);
        }
    }

    public static SpySuit get(UUID playerId) {
        return ACTIVE_SUITS.getOrDefault(playerId, SpySuit.NONE);
    }

    public static void setPreviewSuit(SpySuit suit) {
        previewSuit = suit;
    }

    public static void clearPreviewSuit() {
        previewSuit = null;
    }

    public static SpySuit getRenderSuit(UUID playerId, boolean allowPreview) {
        if (allowPreview && previewSuit != null) {
            return previewSuit;
        }
        return get(playerId);
    }
}
