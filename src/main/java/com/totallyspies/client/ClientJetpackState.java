package com.totallyspies.client;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Client-side cache of each player's synced jetpack visual state (wings deployed & firing thrusters).
 */
public final class ClientJetpackState {
    private static final Map<Integer, State> STATES = new ConcurrentHashMap<>();

    private ClientJetpackState() {
    }

    public static void update(int entityId, boolean flightMode, boolean thrusting) {
        if (!flightMode && !thrusting) {
            STATES.remove(entityId);
        } else {
            STATES.put(entityId, new State(flightMode, thrusting));
        }
    }

    public static boolean isFlightMode(int entityId) {
        State state = STATES.get(entityId);
        return state != null && state.flightMode;
    }

    public static boolean isThrusting(int entityId) {
        State state = STATES.get(entityId);
        return state != null && state.thrusting;
    }

    public static void clear() {
        STATES.clear();
    }

    private record State(boolean flightMode, boolean thrusting) {
    }
}
