package com.totallyspies.mission;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class MissionRegistry {
    // --- Classic WOOHP Contracts (IDs preserved for save & test compatibility) ---
    public static final Mission HOLODECK_WARMUP = new Mission(
            "holodeck_warmup",
            "Holodeck Combat Drill",
            "Use the Training Console on Floor 0 to spawn and defeat 3 Holo-Bots.",
            new Objective(ObjectiveType.TRAINING_DRILL, "woohp_training_sim", 3, "Defeat 3 Training Holo-Bots"),
            new Reward(90, 30)
    );

    public static final Mission ELIMINATE_10_ZOMBIES = new Mission(
            "eliminate_10_zombies",
            "Street Sweep: Zombies",
            "WOOHP has detected a zombie outbreak near civilian routes.",
            new Objective(ObjectiveType.KILL_ENTITY, "minecraft:zombie", 10, "Eliminate 10 Zombies"),
            new Reward(100, 35)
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

    // --- Gadget Operations ---
    public static final Mission OPERATION_DEEP_FREEZE = new Mission(
            "operation_deep_freeze",
            "Operation: Deep Freeze",
            "Field-test the Freeze Spray by deploying it 5 times on active targets.",
            new Objective(ObjectiveType.USE_GADGET, "totallyspies:freeze_spray", 5, "Deploy Freeze Spray 5 times"),
            new Reward(130, 50)
    );

    public static final Mission GLAM_KNOCKOUT = new Mission(
            "glam_knockout",
            "Op: Glam Knockout",
            "Jerry wants live field data on the Immobilizing Stun Tan Lotion.",
            new Objective(ObjectiveType.USE_GADGET, "totallyspies:immobilizing_stun_tan_lotion", 3, "Use Stun Tan Lotion 3 times"),
            new Reward(135, 50)
    );

    public static final Mission BOOMERANG_BOUNCE = new Mission(
            "boomerang_bounce",
            "Op: Banana Clip Blitz",
            "Practice precision throws with the Banana Clip Boomerang in the field.",
            new Objective(ObjectiveType.USE_GADGET, "totallyspies:banana_clip_boomerang", 6, "Throw Banana Clip Boomerang 6 times"),
            new Reward(125, 45)
    );

    public static final Mission LASER_BREACH = new Mission(
            "laser_breach",
            "Op: Crimson Laser Breach",
            "Run live fire calibrations with your Laser Lipstick.",
            new Objective(ObjectiveType.USE_GADGET, "totallyspies:laser_lipstick", 6, "Fire Laser Lipstick 6 times"),
            new Reward(130, 45)
    );

    public static final Mission DECOY_PROTOCOL = new Mission(
            "decoy_protocol",
            "Protocol: Mirror Mirage",
            "Confuse hostile forces by projecting decoys with the Hologram Mood Ring.",
            new Objective(ObjectiveType.USE_GADGET, "totallyspies:hologram_projecting_mood_ring", 4, "Project 4 Hologram Decoys"),
            new Reward(150, 55)
    );

    public static final Mission SKYHOOK_ASSAULT = new Mission(
            "skyhook_assault",
            "Op: Rooftop Grapple",
            "Zip across terrain using the WOOHP Grappling Hook.",
            new Objective(ObjectiveType.USE_GADGET, "totallyspies:grappling_hook", 6, "Launch Grappling Hook 6 times"),
            new Reward(120, 40)
    );

    public static final Mission SMOKE_AND_MIRRORS = new Mission(
            "smoke_and_mirrors",
            "Op: Smoke & Mirrors",
            "Deploy Mega Fog Spray or Titanium Spider Web to control the battlefield.",
            new Objective(ObjectiveType.USE_GADGET, "tactical_gadget", 4, "Use Fog Spray or Titanium Web 4 times"),
            new Reward(145, 55)
    );

    public static final Mission GADGET_FIELD_TEST = new Mission(
            "gadget_field_test",
            "WOOHP R&D Field Test",
            "Gladis needs telemetry! Activate any WOOHP gadgets in the field 8 times.",
            new Objective(ObjectiveType.USE_GADGET, "any_gadget", 8, "Use any WOOHP gadgets 8 times"),
            new Reward(115, 40)
    );

    // --- Recon & Surveillance ---
    public static final Mission BUG_THE_SECTOR = new Mission(
            "bug_the_sector",
            "Op: Silent Bugging",
            "Plant Tracking Devices or run Binoculars/X-Ray recon sweeps in the field.",
            new Objective(ObjectiveType.SURVEILLANCE, "any_recon", 3, "Complete 3 Recon Scans / Tracker Plants"),
            new Reward(165, 65)
    );

    // --- Mobility & Vehicles ---
    public static final Mission HOVERBOARD_PURSUIT = new Mission(
            "hoverboard_pursuit",
            "Op: Beverly Hills Drift",
            "Test the WOOHP Hoverboard on a high-speed 200-block pursuit run.",
            new Objective(ObjectiveType.TRAVEL_VEHICLE, "hoverboard", 200, "Ride Hoverboard 200 blocks"),
            new Reward(160, 60)
    );

    public static final Mission ABYSSAL_RECON = new Mission(
            "abyssal_recon",
            "Op: Abyssal Recon",
            "Pilot the WOOHP Submarine for 150 blocks to sweep underwater sectors.",
            new Objective(ObjectiveType.TRAVEL_VEHICLE, "submarine", 150, "Pilot Submarine 150 blocks"),
            new Reward(190, 75)
    );

    public static final Mission AERIAL_PATROL = new Mission(
            "aerial_patrol",
            "Op: Skyward Patrol",
            "Take to the skies using a WOOHP Jetpack for 120 blocks of aerial recon.",
            new Objective(ObjectiveType.TRAVEL_VEHICLE, "jetpack", 120, "Fly 120 blocks with Jetpack"),
            new Reward(170, 65)
    );

    // --- Undercover & Specialized Combat ---
    public static final Mission UNDERCOVER_TAKEDOWN = new Mission(
            "undercover_takedown",
            "Op: Undercover Takedown",
            "Suit up in any WOOHP Spy Suit and neutralize 6 hostile threats in style.",
            new Objective(ObjectiveType.UNDERCOVER_KILL, "any_hostile", 6, "Defeat 6 Hostiles while wearing a Spy Suit"),
            new Reward(175, 65)
    );

    public static final Mission SNIPER_SWEEP = new Mission(
            "sniper_sweep",
            "Op: Bone-Chilling Snipers",
            "Skeleton archers have locked down a sector. Take out 8 of them.",
            new Objective(ObjectiveType.KILL_ENTITY, "minecraft:skeleton", 8, "Eliminate 8 Skeletons"),
            new Reward(140, 50)
    );

    public static final Mission ARACHNID_PURGE = new Mission(
            "arachnid_purge",
            "Op: Web of Deceit",
            "Clear out 6 Spiders swarming near a suspected villain hideout.",
            new Objective(ObjectiveType.KILL_ENTITY, "minecraft:spider", 6, "Eliminate 6 Spiders"),
            new Reward(130, 45)
    );

    public static final Mission TELEPORT_INTERCEPT = new Mission(
            "teleport_intercept",
            "Op: Void Interceptor",
            "Intercept 3 Endermen suspected of smuggling dimensional tech.",
            new Objective(ObjectiveType.KILL_ENTITY, "minecraft:enderman", 3, "Eliminate 3 Endermen"),
            new Reward(240, 90)
    );

    // --- Contraband & Evidence Retrieval ---
    public static final Mission RECOVER_REDSTONE_INTEL = new Mission(
            "recover_redstone_intel",
            "Evidence: Villain Circuitry",
            "Collect 16 Redstone Dust for WOOHP R&D to reverse-engineer villain tech.",
            new Objective(ObjectiveType.COLLECT_ITEM, "minecraft:redstone", 16, "Collect 16 Redstone Dust"),
            new Reward(120, 45)
    );

    public static final Mission RECOVER_ENDER_TECH = new Mission(
            "recover_ender_tech",
            "Evidence: Warp Contraband",
            "Secure 3 Ender Pearls from the field for WOOHP Teleportation Labs.",
            new Objective(ObjectiveType.COLLECT_ITEM, "minecraft:ender_pearl", 3, "Collect 3 Ender Pearls"),
            new Reward(210, 80)
    );

    public static final Mission RECOVER_EMERALD_FUNDS = new Mission(
            "recover_emerald_funds",
            "Evidence: Black-Market Gems",
            "Confiscate 6 Emeralds linked to an illicit villain syndicate.",
            new Objective(ObjectiveType.COLLECT_ITEM, "minecraft:emerald", 6, "Collect 6 Emeralds"),
            new Reward(185, 70)
    );

    private static final Map<String, Mission> MISSIONS = new LinkedHashMap<>();

    static {
        register(HOLODECK_WARMUP);
        register(ELIMINATE_10_ZOMBIES);
        register(NIGHT_SWEEP);
        register(CREEPER_DEFUSAL);
        register(INFILTRATE_SECRET_BASE);
        register(OPERATION_DEEP_FREEZE);
        register(GLAM_KNOCKOUT);
        register(BOOMERANG_BOUNCE);
        register(LASER_BREACH);
        register(DECOY_PROTOCOL);
        register(SKYHOOK_ASSAULT);
        register(SMOKE_AND_MIRRORS);
        register(GADGET_FIELD_TEST);
        register(BUG_THE_SECTOR);
        register(HOVERBOARD_PURSUIT);
        register(ABYSSAL_RECON);
        register(AERIAL_PATROL);
        register(UNDERCOVER_TAKEDOWN);
        register(SNIPER_SWEEP);
        register(ARACHNID_PURGE);
        register(TELEPORT_INTERCEPT);
        register(RECOVER_REDSTONE_INTEL);
        register(RECOVER_ENDER_TECH);
        register(RECOVER_EMERALD_FUNDS);
    }

    private MissionRegistry() {
    }

    public static Optional<Mission> get(String id) {
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }
        Mission staticMission = MISSIONS.get(id);
        if (staticMission != null) {
            return Optional.of(staticMission);
        }
        return DynamicMissionGenerator.parse(id);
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
