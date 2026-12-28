package com.totallyspies.submarine;

import com.totallyspies.submarine.math.SubPhysics;
import net.minecraftforge.common.ForgeConfigSpec;

public final class SubmarineConfig {
    public static final ForgeConfigSpec COMMON_SPEC, CLIENT_SPEC;
    private static final ForgeConfigSpec.DoubleValue MAX_SPEED, REVERSE_SPEED, ACCEL, TURN_RATE, VERTICAL_SPEED, HEALTH,
            JET_SPEED, JET_BOOST, JET_VERTICAL_SPEED, JET_TURN_RATE, JET_HEALTH;
    private static final ForgeConfigSpec.BooleanValue LIGHT_BOOST, HEADLIGHTS_LIGHT_WORLD;
    public static final ForgeConfigSpec.IntValue INTERIOR_FOG, HEADLIGHT_FOG;
    public static final ForgeConfigSpec.BooleanValue BUBBLES;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("submarine");
        MAX_SPEED = b.comment("Top forward speed, blocks per second").defineInRange("maxSpeed", 8.0, 1.0, 16.0);
        REVERSE_SPEED = b.comment("Top reverse speed, blocks per second").defineInRange("reverseSpeed", 3.6, 0.5, 8.0);
        ACCEL = b.comment("Forward acceleration, blocks per second squared").defineInRange("acceleration", 4.0, 0.5, 20.0);
        TURN_RATE = b.comment("Max turn rate, degrees per second").defineInRange("turnRate", 50.0, 5.0, 180.0);
        VERTICAL_SPEED = b.comment("Ascend/descend speed, blocks per second").defineInRange("verticalSpeed", 2.8, 0.5, 8.0);
        HEALTH = b.comment("Hull health (player hits, explosions at half damage)").defineInRange("hullHealth", 20.0, 1.0, 10000.0);
        LIGHT_BOOST = b.comment("Interior lighting: give occupants a hidden Night Vision while submerged (off in 'dim' light mode)")
                .define("interiorLightBoost", true);
        HEADLIGHTS_LIGHT_WORLD = b.comment("Headlights really light the blocks ahead (moving invisible light blocks). Turn off if relighting costs too much")
                .define("headlightsLightWorld", true);
        b.pop();
        b.push("heartwing_jet");
        JET_SPEED = b.comment("Cruise speed, blocks per second").defineInRange("maxSpeed", 22.0, 2.0, 40.0);
        JET_BOOST = b.comment("Speed multiplier while boosting (burns fuel twice as fast)").defineInRange("boost", 1.6, 1.0, 2.0);
        JET_VERTICAL_SPEED = b.comment("Climb/descend speed, blocks per second").defineInRange("verticalSpeed", 8.0, 1.0, 20.0);
        JET_TURN_RATE = b.comment("Max turn rate, degrees per second").defineInRange("turnRate", 70.0, 5.0, 180.0);
        JET_HEALTH = b.comment("Hull health (player hits, explosions at half damage)").defineInRange("hullHealth", 20.0, 1.0, 10000.0);
        b.pop();
        COMMON_SPEC = b.build();

        ForgeConfigSpec.Builder c = new ForgeConfigSpec.Builder();
        c.push("submarine");
        INTERIOR_FOG = c.comment("Fog distance while inside the sealed cabin under water (vanilla water fog is ~15-96)")
                .defineInRange("interiorFogDistance", 48, 8, 256);
        HEADLIGHT_FOG = c.comment("Fog distance under water when looking where the headlights shine")
                .defineInRange("headlightFogDistance", 112, 8, 256);
        BUBBLES = c.comment("Thruster bubble particles").define("bubbles", true);
        c.pop();
        CLIENT_SPEC = c.build();
    }

    private SubmarineConfig() {}

    private static SubPhysics.Tuning cached; private static double cachedKey = Double.NaN;

    public static SubPhysics.Tuning tuning() {
        double key = MAX_SPEED.get() * 31 + REVERSE_SPEED.get() * 17 + ACCEL.get() * 7 + TURN_RATE.get() * 3 + VERTICAL_SPEED.get();
        if (cached == null || key != cachedKey) {
            SubPhysics.Tuning t = new SubPhysics.Tuning();
            t.maxForward = MAX_SPEED.get() / 20.0;
            t.maxReverse = REVERSE_SPEED.get() / 20.0;
            t.accel = ACCEL.get() / 400.0;
            t.maxYawRate = TURN_RATE.get() / 20.0;
            t.maxVertical = VERTICAL_SPEED.get() / 20.0;
            cached = t; cachedKey = key;
        }
        return cached;
    }

    public static double jetSpeed() { return JET_SPEED.get() / 20.0; }
    public static double jetBoost() { return JET_BOOST.get(); }
    public static double jetVerticalSpeed() { return JET_VERTICAL_SPEED.get() / 20.0; }
    public static double jetTurnRate() { return JET_TURN_RATE.get() / 20.0; }
    public static double jetHealth() { return JET_HEALTH.get(); }
    public static double hullHealth() { return HEALTH.get(); }
    public static boolean headlightsLightWorld() { return HEADLIGHTS_LIGHT_WORLD.get(); }
    public static boolean interiorLightBoost() { return LIGHT_BOOST.get(); }
}
