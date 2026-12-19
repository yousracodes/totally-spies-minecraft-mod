package com.totallyspies.client;

import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Client-side cache of players currently concealed by the Instant Highly Concentrated Mega Fog Spray.
 */
public final class MegaFogClientState {
    private static final Set<UUID> CONCEALED_PLAYERS = ConcurrentHashMap.newKeySet();

    private MegaFogClientState() {
    }

    public static void setConcealed(UUID playerUuid, boolean concealed) {
        if (playerUuid == null) {
            return;
        }
        if (concealed) {
            CONCEALED_PLAYERS.add(playerUuid);
        } else {
            CONCEALED_PLAYERS.remove(playerUuid);
        }
    }

    public static boolean isConcealed(UUID playerUuid) {
        return playerUuid != null && CONCEALED_PLAYERS.contains(playerUuid);
    }

    public static Set<UUID> getConcealedPlayers() {
        return Collections.unmodifiableSet(CONCEALED_PLAYERS);
    }

    public static void clear() {
        CONCEALED_PLAYERS.clear();
    }
}
