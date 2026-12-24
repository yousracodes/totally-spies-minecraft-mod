package com.totallyspies.mission;

import com.totallyspies.capability.AgentData;
import com.totallyspies.capability.AgentRank;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

// Generates procedural WOOHP contracts encoded as self-describing "dyn|..." IDs so
// server, client, and saves reconstruct the exact same Mission without extra packet fields.
public final class DynamicMissionGenerator {
    public static final String PREFIX = "dyn|";

    public enum Tier {
        STANDARD("", 1.0D, 1.0D),
        HIGH_RISK("[HIGH-RISK] ", 1.4D, 1.55D),
        PRIORITY("[PRIORITY] ", 1.75D, 2.0D);

        public final String tag;
        public final double amountScale;
        public final double rewardScale;

        Tier(String tag, double amountScale, double rewardScale) {
            this.tag = tag;
            this.amountScale = amountScale;
            this.rewardScale = rewardScale;
        }
    }

    private record TargetSpec(
            String targetId,
            String displayName,
            int minAmount,
            int maxAmount,
            int baseXp,
            int baseCredits,
            int minRankLevel
    ) {
    }

    private static final String[] CODENAME_PREFIXES = {
            "Op:", "Protocol:", "Code:", "Directive:", "Mission:", "Case:"
    };

    private static final String[] CODENAME_ADJECTIVES = {
            "Crimson", "Neon", "Velvet", "Beverly", "Sapphire", "Phantom",
            "Glamour", "Solar", "Midnight", "Titanium", "Obsidian", "Emerald",
            "Hyper", "Shadow", "Vortex", "Stardust", "Electric", "Diamond",
            "Cobalt", "Cyber", "Prism", "Arctic", "Sonic", "Mirage"
    };

    private static final String[] CODENAME_NOUNS = {
            "Sweep", "Eclipse", "Blitz", "Vector", "Pulse", "Vanguard",
            "Breach", "Gambit", "Cipher", "Nova", "Cascade", "Strike",
            "Drift", "Whisper", "Falcon", "Spark", "Wave", "Beacon",
            "Vault", "Shift", "Horizon", "Interceptor", "Mirage", "Run"
    };

    private static final List<TargetSpec> COMBAT_TARGETS = List.of(
            new TargetSpec("minecraft:zombie", "Zombies", 6, 14, 95, 35, 1),
            new TargetSpec("minecraft:skeleton", "Skeletons", 5, 12, 115, 42, 1),
            new TargetSpec("minecraft:spider", "Spiders", 5, 11, 105, 38, 1),
            new TargetSpec("any_hostile", "Hostile Mobs", 8, 16, 120, 44, 1),
            new TargetSpec("minecraft:creeper", "Creepers", 4, 8, 150, 56, 2),
            new TargetSpec("minecraft:drowned", "Drowned", 5, 10, 125, 46, 2),
            new TargetSpec("minecraft:pillager", "Pillagers", 4, 9, 165, 62, 2),
            new TargetSpec("minecraft:phantom", "Phantoms", 3, 7, 175, 68, 3),
            new TargetSpec("minecraft:witch", "Witches", 2, 5, 185, 72, 3),
            new TargetSpec("minecraft:enderman", "Endermen", 2, 5, 210, 82, 4),
            new TargetSpec("minecraft:blaze", "Blazes", 4, 8, 225, 88, 4),
            new TargetSpec("minecraft:piglin", "Piglins", 5, 10, 195, 76, 4)
    );

    private static final List<TargetSpec> GADGET_TARGETS = List.of(
            new TargetSpec("any_gadget", "any WOOHP Gadgets", 6, 12, 105, 38, 1),
            new TargetSpec("totallyspies:laser_lipstick", "Laser Lipstick", 4, 9, 115, 42, 1),
            new TargetSpec("totallyspies:freeze_spray", "Freeze Spray", 4, 8, 120, 45, 1),
            new TargetSpec("totallyspies:banana_clip_boomerang", "Banana Clip Boomerang", 4, 9, 115, 42, 1),
            new TargetSpec("totallyspies:grappling_hook", "Grappling Hook", 5, 10, 115, 42, 1),
            new TargetSpec("totallyspies:hairbrush", "Hairbrush Grapple", 4, 8, 120, 45, 1),
            new TargetSpec("totallyspies:hair_dryer", "Tornado Hair Dryer", 4, 8, 115, 44, 1),
            new TargetSpec("totallyspies:immobilizing_stun_tan_lotion", "Stun Tan Lotion", 3, 6, 125, 46, 1),
            new TargetSpec("totallyspies:hologram_projecting_mood_ring", "Hologram Mood Ring", 3, 6, 135, 52, 2),
            new TargetSpec("totallyspies:instant_highly_concentrated_mega_fog_spray", "Mega Fog Spray", 3, 6, 130, 50, 2),
            new TargetSpec("totallyspies:titanium_spider_web", "Titanium Spider Web", 3, 6, 130, 50, 2),
            new TargetSpec("totallyspies:iron_fist", "Iron Fist", 4, 8, 140, 54, 2),
            new TargetSpec("totallyspies:inflatable_lead_anvil", "Inflatable Lead Anvil", 3, 6, 145, 56, 2),
            new TargetSpec("totallyspies:giant_soap_bubble_balloon", "Giant Soap Bubble", 3, 6, 140, 54, 2),
            new TargetSpec("totallyspies:ejectabea_bracelet", "Ejectabea Bracelet", 4, 8, 130, 50, 2),
            new TargetSpec("totallyspies:sonic_disintegrator_boombox", "Sonic Boombox", 3, 6, 145, 56, 3),
            new TargetSpec("totallyspies:butterfly_barrette_bomb", "Butterfly Barrette Bomb", 2, 5, 160, 62, 3),
            new TargetSpec("totallyspies:butterfly_laser_emitting_pendant", "Butterfly Laser Pendant", 4, 8, 150, 58, 3),
            new TargetSpec("totallyspies:dynamite_exploding_diamond_earrings", "Diamond Earrings", 3, 6, 165, 64, 3),
            new TargetSpec("totallyspies:all_weather_umbrella", "All-Weather Umbrella", 3, 6, 135, 52, 2)
    );

    private static final List<TargetSpec> VEHICLE_TARGETS = List.of(
            new TargetSpec("hoverboard", "Hoverboard", 120, 280, 145, 55, 1),
            new TargetSpec("motorcycle", "Anti-Gravity Motorcycle", 140, 320, 155, 60, 1),
            new TargetSpec("skates", "Gogo Boot Skates", 100, 240, 135, 50, 1),
            new TargetSpec("jetpack", "Jetpack", 90, 220, 155, 60, 2),
            new TargetSpec("submarine", "WOOHP Submarine", 100, 240, 175, 70, 2)
    );

    private static final List<TargetSpec> COLLECT_TARGETS = List.of(
            new TargetSpec("minecraft:redstone", "Redstone Dust", 12, 28, 110, 42, 1),
            new TargetSpec("minecraft:lapis_lazuli", "Lapis Lazuli", 10, 24, 120, 46, 1),
            new TargetSpec("minecraft:amethyst_shard", "Amethyst Shards", 8, 18, 135, 52, 1),
            new TargetSpec("minecraft:gold_ingot", "Gold Ingots", 6, 14, 145, 56, 1),
            new TargetSpec("minecraft:slime_ball", "Slimeballs", 6, 14, 140, 54, 2),
            new TargetSpec("minecraft:glowstone_dust", "Glowstone Dust", 10, 22, 150, 58, 2),
            new TargetSpec("minecraft:quartz", "Nether Quartz", 12, 26, 155, 60, 2),
            new TargetSpec("minecraft:emerald", "Emeralds", 4, 10, 170, 66, 2),
            new TargetSpec("minecraft:prismarine_shard", "Prismarine Shards", 6, 14, 175, 68, 3),
            new TargetSpec("minecraft:ender_pearl", "Ender Pearls", 2, 5, 195, 78, 3),
            new TargetSpec("minecraft:blaze_rod", "Blaze Rods", 3, 6, 210, 84, 4)
    );

    private static final List<TargetSpec> UNDERCOVER_TARGETS = List.of(
            new TargetSpec("any_hostile", "Hostiles", 5, 10, 150, 58, 1),
            new TargetSpec("minecraft:zombie", "Zombies", 5, 10, 140, 54, 1),
            new TargetSpec("minecraft:skeleton", "Skeletons", 4, 9, 155, 60, 1),
            new TargetSpec("minecraft:spider", "Spiders", 4, 8, 145, 56, 1),
            new TargetSpec("minecraft:creeper", "Creepers", 3, 6, 175, 68, 2),
            new TargetSpec("minecraft:pillager", "Pillagers", 3, 7, 185, 72, 2)
    );

    private DynamicMissionGenerator() {
    }

    public static List<Mission> rollBoard(AgentData agentData, int slotCount, Set<String> avoidTargets) {
        int rankLevel = agentData != null && agentData.getRank() != null
                ? agentData.getRank().getLevel()
                : AgentRank.RECRUIT.getLevel();
        Random rng = ThreadLocalRandom.current();

        // Build 6 distinct category slots so every reroll feels varied and balanced
        List<ObjectiveType> categories = new ArrayList<>();
        categories.add(ObjectiveType.KILL_ENTITY);
        categories.add(ObjectiveType.USE_GADGET);
        categories.add(ObjectiveType.TRAVEL_VEHICLE);
        categories.add(ObjectiveType.COLLECT_ITEM);
        categories.add(pickReconOrLabType(rng));
        categories.add(ObjectiveType.UNDERCOVER_KILL);

        Collections.shuffle(categories, rng);

        List<Mission> board = new ArrayList<>(slotCount);
        for (int i = 0; i < slotCount; i++) {
            ObjectiveType cat = categories.get(i % categories.size());
            // Guarantee at least one High-Risk or Priority contract on every board
            Tier tier = (i == 0) ? (rng.nextBoolean() ? Tier.PRIORITY : Tier.HIGH_RISK) : rollTier(rng, rankLevel);
            Mission rolled = generateForType(cat, tier, rankLevel, avoidTargets, rng);
            board.add(rolled);
        }
        // Shuffle final display order so the priority/high-risk contract isn't always slot 0
        Collections.shuffle(board, rng);
        return board;
    }

    public static Mission rollSingle(AgentData agentData, Set<String> avoidTargets) {
        int rankLevel = agentData != null && agentData.getRank() != null
                ? agentData.getRank().getLevel()
                : AgentRank.RECRUIT.getLevel();
        Random rng = ThreadLocalRandom.current();
        ObjectiveType[] pool = {
                ObjectiveType.KILL_ENTITY,
                ObjectiveType.USE_GADGET,
                ObjectiveType.TRAVEL_VEHICLE,
                ObjectiveType.COLLECT_ITEM,
                ObjectiveType.SURVEILLANCE,
                ObjectiveType.HACK_TERMINAL,
                ObjectiveType.TRAINING_DRILL,
                ObjectiveType.UNDERCOVER_KILL
        };
        ObjectiveType type = pool[rng.nextInt(pool.length)];
        return generateForType(type, rollTier(rng, rankLevel), rankLevel, avoidTargets, rng);
    }

    private static ObjectiveType pickReconOrLabType(Random rng) {
        int pick = rng.nextInt(3);
        if (pick == 0) {
            return ObjectiveType.SURVEILLANCE;
        }
        return pick == 1 ? ObjectiveType.HACK_TERMINAL : ObjectiveType.TRAINING_DRILL;
    }

    private static Tier rollTier(Random rng, int rankLevel) {
        int roll = rng.nextInt(100);
        int priorityChance = Math.min(28, 10 + rankLevel * 3);
        int highRiskChance = Math.min(35, 22 + rankLevel * 2);
        if (roll < priorityChance) {
            return Tier.PRIORITY;
        }
        if (roll < priorityChance + highRiskChance) {
            return Tier.HIGH_RISK;
        }
        return Tier.STANDARD;
    }

    private static Mission generateForType(ObjectiveType type, Tier tier, int rankLevel, Set<String> avoidTargets, Random rng) {
        int seed = rng.nextInt(0xFFFF) + 1;
        TargetSpec spec = switch (type) {
            case KILL_ENTITY -> pickSpec(COMBAT_TARGETS, rankLevel, avoidTargets, rng);
            case USE_GADGET -> pickSpec(GADGET_TARGETS, rankLevel, avoidTargets, rng);
            case TRAVEL_VEHICLE -> pickSpec(VEHICLE_TARGETS, rankLevel, avoidTargets, rng);
            case COLLECT_ITEM -> pickSpec(COLLECT_TARGETS, rankLevel, avoidTargets, rng);
            case UNDERCOVER_KILL -> pickSpec(UNDERCOVER_TARGETS, rankLevel, avoidTargets, rng);
            case SURVEILLANCE -> new TargetSpec("any_recon", "Recon Scans / Trackers", 2, 5, 145, 55, 1);
            case HACK_TERMINAL -> new TargetSpec("minecraft:observer", "Security Terminals", 2, 4, 185, 70, 1);
            case TRAINING_DRILL -> new TargetSpec("woohp_training_sim", "Training Holo-Bots", 3, 6, 105, 40, 1);
        };

        int rawAmount = spec.minAmount + rng.nextInt(Math.max(1, spec.maxAmount - spec.minAmount + 1));
        int amount = Math.max(1, (int) Math.round(rawAmount * tier.amountScale));
        if (type == ObjectiveType.TRAVEL_VEHICLE) {
            // Round vehicle distances to clean multiples of 10 blocks
            amount = Math.max(50, ((amount + 5) / 10) * 10);
        }

        double amountRatio = (double) amount / Math.max(1.0D, (spec.minAmount + spec.maxAmount) * 0.5D);
        int xp = Math.max(60, roundToFive(spec.baseXp * tier.rewardScale * (0.75D + 0.25D * amountRatio)));
        int credits = Math.max(25, roundToFive(spec.baseCredits * tier.rewardScale * (0.75D + 0.25D * amountRatio)));

        String id = encodeId(seed, type, tier, spec.targetId, amount, xp, credits);
        return buildMission(id, seed, type, tier, spec.targetId, amount, xp, credits);
    }

    private static TargetSpec pickSpec(List<TargetSpec> specs, int rankLevel, Set<String> avoidTargets, Random rng) {
        List<TargetSpec> eligible = new ArrayList<>();
        List<TargetSpec> fresh = new ArrayList<>();
        for (TargetSpec spec : specs) {
            if (spec.minRankLevel <= rankLevel + 1) {
                eligible.add(spec);
                if (avoidTargets == null || !avoidTargets.contains(spec.targetId)) {
                    fresh.add(spec);
                }
            }
        }
        List<TargetSpec> source = !fresh.isEmpty() ? fresh : (!eligible.isEmpty() ? eligible : specs);
        return source.get(rng.nextInt(source.size()));
    }

    private static int roundToFive(double value) {
        return ((int) Math.round(value / 5.0D)) * 5;
    }

    private static String encodeId(int seed, ObjectiveType type, Tier tier, String targetId, int amount, int xp, int credits) {
        return PREFIX
                + Integer.toHexString(seed) + "|"
                + type.ordinal() + "|"
                + tier.ordinal() + "|"
                + targetId + "|"
                + amount + "|"
                + xp + "|"
                + credits;
    }

    public static Optional<Mission> parse(String id) {
        if (id == null || !id.startsWith(PREFIX)) {
            return Optional.empty();
        }
        String[] parts = id.split("\\|");
        if (parts.length != 8) {
            return Optional.empty();
        }
        try {
            int seed = Integer.parseInt(parts[1], 16);
            int typeOrd = Integer.parseInt(parts[2]);
            int tierOrd = Integer.parseInt(parts[3]);
            String targetId = parts[4];
            int amount = Integer.parseInt(parts[5]);
            int xp = Integer.parseInt(parts[6]);
            int credits = Integer.parseInt(parts[7]);

            ObjectiveType[] types = ObjectiveType.values();
            Tier[] tiers = Tier.values();
            if (typeOrd < 0 || typeOrd >= types.length || tierOrd < 0 || tierOrd >= tiers.length || amount <= 0) {
                return Optional.empty();
            }
            return Optional.of(buildMission(id, seed, types[typeOrd], tiers[tierOrd], targetId, amount, xp, credits));
        } catch (NumberFormatException ignored) {
            return Optional.empty();
        }
    }

    private static Mission buildMission(String id, int seed, ObjectiveType type, Tier tier,
                                        String targetId, int amount, int xp, int credits) {
        String codename = tier.tag + buildCodename(seed);
        String targetLabel = resolveTargetLabel(type, targetId);

        String objectiveDesc = switch (type) {
            case KILL_ENTITY -> "Eliminate " + amount + " " + targetLabel;
            case USE_GADGET -> "Deploy " + targetLabel + " " + amount + " times";
            case TRAVEL_VEHICLE -> "Travel " + amount + " blocks with " + targetLabel;
            case COLLECT_ITEM -> "Collect " + amount + " " + targetLabel;
            case SURVEILLANCE -> "Complete " + amount + " Recon Scans or Tracker Plants";
            case HACK_TERMINAL -> "Hack " + amount + " Security Terminals";
            case TRAINING_DRILL -> "Defeat " + amount + " Training Holo-Bots";
            case UNDERCOVER_KILL -> "Defeat " + amount + " " + targetLabel + " in a Spy Suit";
        };

        String briefing = switch (type) {
            case KILL_ENTITY -> "WOOHP intel flagged hostile " + targetLabel + " activity. Neutralize " + amount + " targets.";
            case USE_GADGET -> "GLADIS needs field telemetry! Deploy your " + targetLabel + " " + amount + " times.";
            case TRAVEL_VEHICLE -> "High-speed mobility test: cover " + amount + " blocks using the " + targetLabel + ".";
            case COLLECT_ITEM -> "Recover " + amount + " " + targetLabel + " linked to a rogue villain syndicate.";
            case SURVEILLANCE -> "Plant Tracking Devices or run Binoculars/X-Ray sweeps (" + amount + " scans).";
            case HACK_TERMINAL -> "Breach enemy security networks and hack " + amount + " terminals.";
            case TRAINING_DRILL -> "Run a Holodeck combat drill on Floor 0 and defeat " + amount + " Holo-Bots.";
            case UNDERCOVER_KILL -> "Suit up in any WOOHP Spy Suit and take down " + amount + " " + targetLabel + " undercover.";
        };

        return new Mission(id, codename, briefing, new Objective(type, targetId, amount, objectiveDesc), new Reward(xp, credits));
    }

    private static String buildCodename(int seed) {
        int s = Math.abs(seed);
        String prefix = CODENAME_PREFIXES[s % CODENAME_PREFIXES.length];
        String adj = CODENAME_ADJECTIVES[(s / 7) % CODENAME_ADJECTIVES.length];
        String noun = CODENAME_NOUNS[(s / 31) % CODENAME_NOUNS.length];
        return prefix + " " + adj + " " + noun;
    }

    private static String resolveTargetLabel(ObjectiveType type, String targetId) {
        List<TargetSpec> list = switch (type) {
            case KILL_ENTITY -> COMBAT_TARGETS;
            case USE_GADGET -> GADGET_TARGETS;
            case TRAVEL_VEHICLE -> VEHICLE_TARGETS;
            case COLLECT_ITEM -> COLLECT_TARGETS;
            case UNDERCOVER_KILL -> UNDERCOVER_TARGETS;
            default -> List.of();
        };
        for (TargetSpec spec : list) {
            if (spec.targetId.equals(targetId)) {
                return spec.displayName;
            }
        }
        int colon = targetId.indexOf(':');
        String raw = colon >= 0 ? targetId.substring(colon + 1) : targetId;
        return raw.replace('_', ' ');
    }
}
