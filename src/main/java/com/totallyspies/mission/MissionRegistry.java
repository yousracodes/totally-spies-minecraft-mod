package com.totallyspies.mission;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class MissionRegistry {
    public static final Mission ELIMINATE_10_ZOMBIES = new Mission(
            "eliminate_10_zombies",
            "Street Sweep: Zombies",
            "WOOHP has detected a zombie outbreak near civilian routes.",
            new Objective(ObjectiveType.KILL_ENTITY, "minecraft:zombie", 10, "Eliminate 10 Zombies"),
            new Reward(100, 35)
    );

    public static final Mission HOLODECK_WARMUP = new Mission(
            "holodeck_warmup",
            "Holodeck Combat Drill",
            "Use the Training Console on Floor 0 to spawn and defeat 3 Holo-Bots.",
            new Objective(ObjectiveType.TRAINING_DRILL, "woohp_training_sim", 3, "Defeat 3 Training Holo-Bots"),
            new Reward(90, 30)
    );

    public static final Mission NIGHT_SWEEP = new Mission(
            "night_sweep",
            "Night Patrol Sweep",
            "Clear hostile threats across the Overworld using any WOOHP gadgets.",
            new Objective(ObjectiveType.KILL_ENTITY, "any_hostile", 12, "Eliminate 12 Hostile Mobs"),
            new Reward(140, 45)
    );

    public static final Mission CREEPER_DEFUSAL = new Mission(
            "creeper_defusal",
            "Explosive Threat Defusal",
            "Stop 5 Creepers before they sabotage local infrastructure.",
            new Objective(ObjectiveType.KILL_ENTITY, "minecraft:creeper", 5, "Eliminate 5 Creepers"),
            new Reward(180, 60)
    );

    public static final Mission INFILTRATE_SECRET_BASE = new Mission(
            "infiltrate_secret_base",
            "Infiltrate the Secret Base",
            "Break into a secret base (or practice in the Lab) and hack 3 security terminals.",
            new Objective(ObjectiveType.HACK_TERMINAL, "minecraft:observer", 3, "Hack 3 security terminals"),
            new Reward(220, 75)
    );

    private static final Map<String, Mission> MISSIONS = new LinkedHashMap<>();

    static {
        register(HOLODECK_WARMUP);
        register(ELIMINATE_10_ZOMBIES);
        register(NIGHT_SWEEP);
        register(CREEPER_DEFUSAL);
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

    public static List<Mission> allList() {
        return new ArrayList<>(MISSIONS.values());
    }

    private static void register(Mission mission) {
        MISSIONS.put(mission.id(), mission);
    }
}
