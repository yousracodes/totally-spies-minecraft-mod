package com.totallyspies.mission;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public final class MissionRegistry {
    public static final Mission ELIMINATE_10_ZOMBIES = new Mission(
            "eliminate_10_zombies",
            "Eliminate 10 Zombies",
            "WOOHP has detected a zombie outbreak near civilian routes.",
            new Objective(ObjectiveType.KILL_ENTITY, "minecraft:zombie", 10, "Eliminate 10 Zombies"),
            new Reward(100, 25)
    );

    public static final Mission INFILTRATE_SECRET_BASE = new Mission(
            "infiltrate_secret_base",
            "Infiltrate the Secret Base",
            "Break into a villain base and hack three security terminals.",
            new Objective(ObjectiveType.HACK_TERMINAL, "totallyspies:hacking_terminal", 3, "Hack 3 security terminals"),
            new Reward(200, 50)
    );

    private static final Map<String, Mission> MISSIONS = new LinkedHashMap<>();

    static {
        register(ELIMINATE_10_ZOMBIES);
        register(INFILTRATE_SECRET_BASE);
    }

    private MissionRegistry() {
    }

    public static Optional<Mission> get(String id) {
        return Optional.ofNullable(MISSIONS.get(id));
    }

    public static Collection<Mission> all() {
        return MISSIONS.values();
    }

    private static void register(Mission mission) {
        MISSIONS.put(mission.id(), mission);
    }
}
