package com.totallyspies.config;

import net.minecraftforge.common.ForgeConfigSpec;

// Common and client config (totallyspies-common.toml / totallyspies-client.toml).
public final class TotallySpiesConfig {
    public static final ForgeConfigSpec COMMON_SPEC;
    public static final ForgeConfigSpec CLIENT_SPEC;

    // Common: Gadgets
    private static final ForgeConfigSpec.BooleanValue ALLOW_BLOCK_BREAKING;
    private static final ForgeConfigSpec.BooleanValue UMBRELLA_REPEL_HOSTILES;
    private static final ForgeConfigSpec.BooleanValue UMBRELLA_DEFLECT_PROJECTILES;
    private static final ForgeConfigSpec.BooleanValue HAIRCLIP_DEFLECT_PROJECTILES;
    private static final ForgeConfigSpec.BooleanValue FLASHLIGHT_DYNAMIC_LIGHT;
    private static final ForgeConfigSpec.BooleanValue KEEP_OUTFIT_ON_DEATH;

    // Common: Performance
    private static final ForgeConfigSpec.BooleanValue IDLE_SUBMARINE_OPTIMIZATION;
    private static final ForgeConfigSpec.IntValue SECOND_SKIN_TICK_INTERVAL;

    // Client: Rendering
    private static final ForgeConfigSpec.BooleanValue RENDER_WORN_GADGET_LAYERS;
    private static final ForgeConfigSpec.BooleanValue RENDER_COMPOWDER_HUD;

    static {
        ForgeConfigSpec.Builder common = new ForgeConfigSpec.Builder();

        common.comment("Gadget gameplay and grief-protection settings").push("gadgets");
        ALLOW_BLOCK_BREAKING = common
                .comment("Allow gadgets such as the Butterfly Barrette Bomb and Sonic Disintegrator Boombox to shatter glass/blocks outside WOOHP HQ.")
                .define("allowBlockBreaking", true);
        UMBRELLA_REPEL_HOSTILES = common
                .comment("Allow the All-Weather Umbrella dome to push away hostile mobs.")
                .define("umbrellaRepelHostiles", true);
        UMBRELLA_DEFLECT_PROJECTILES = common
                .comment("Allow the All-Weather Umbrella dome to deflect incoming projectiles.")
                .define("umbrellaDeflectProjectiles", true);
        HAIRCLIP_DEFLECT_PROJECTILES = common
                .comment("Allow the Reverse Polarising Hairclip to reverse incoming projectiles.")
                .define("hairclipDeflectProjectiles", true);
        FLASHLIGHT_DYNAMIC_LIGHT = common
                .comment("Allow the Flashlight Ring and Headband Illuminator to place dynamic invisible light blocks.")
                .define("flashlightDynamicLight", true);
        KEEP_OUTFIT_ON_DEATH = common
                .comment("Keep equipped Spy Outfit when dying (always kept if keepInventory gamerule is enabled).")
                .define("keepOutfitOnDeath", false);
        common.pop();

        common.comment("Server performance tuning").push("performance");
        IDLE_SUBMARINE_OPTIMIZATION = common
                .comment("Skip heavy terrain, occupant, and projectile scans on parked, stationary submarines.")
                .define("idleSubmarineOptimization", true);
        SECOND_SKIN_TICK_INTERVAL = common
                .comment("How often (in ticks) Second Skin checks for and removes active poison/acid effects (new effects are still blocked immediately).")
                .defineInRange("secondSkinTickInterval", 10, 1, 40);
        common.pop();

        COMMON_SPEC = common.build();

        ForgeConfigSpec.Builder client = new ForgeConfigSpec.Builder();
        client.comment("Client rendering and HUD settings").push("rendering");
        RENDER_WORN_GADGET_LAYERS = client
                .comment("Render 3D worn gadget layers (rings, bracelets, hairclips, belts, etc.) on players in third-person. Disable on low-end PCs for extra FPS.")
                .define("renderWornGadgetLayers", true);
        RENDER_COMPOWDER_HUD = client
                .comment("Render the Compowder incoming call and mission tracker HUD overlay.")
                .define("renderCompowderHud", true);
        client.pop();

        CLIENT_SPEC = client.build();
    }

    private TotallySpiesConfig() {
    }

    public static boolean allowBlockBreaking() {
        return safeBool(COMMON_SPEC, ALLOW_BLOCK_BREAKING, true);
    }

    public static boolean umbrellaRepelHostiles() {
        return safeBool(COMMON_SPEC, UMBRELLA_REPEL_HOSTILES, true);
    }

    public static boolean umbrellaDeflectProjectiles() {
        return safeBool(COMMON_SPEC, UMBRELLA_DEFLECT_PROJECTILES, true);
    }

    public static boolean hairclipDeflectProjectiles() {
        return safeBool(COMMON_SPEC, HAIRCLIP_DEFLECT_PROJECTILES, true);
    }

    public static boolean flashlightDynamicLight() {
        return safeBool(COMMON_SPEC, FLASHLIGHT_DYNAMIC_LIGHT, true);
    }

    public static boolean keepOutfitOnDeath() {
        return safeBool(COMMON_SPEC, KEEP_OUTFIT_ON_DEATH, false);
    }

    public static boolean idleSubmarineOptimization() {
        return safeBool(COMMON_SPEC, IDLE_SUBMARINE_OPTIMIZATION, true);
    }

    public static int secondSkinTickInterval() {
        return COMMON_SPEC.isLoaded() ? SECOND_SKIN_TICK_INTERVAL.get() : 10;
    }

    public static boolean renderWornGadgetLayers() {
        return safeBool(CLIENT_SPEC, RENDER_WORN_GADGET_LAYERS, true);
    }

    public static boolean renderCompowderHud() {
        return safeBool(CLIENT_SPEC, RENDER_COMPOWDER_HUD, true);
    }

    private static boolean safeBool(ForgeConfigSpec spec, ForgeConfigSpec.BooleanValue value, boolean fallback) {
        return spec.isLoaded() ? value.get() : fallback;
    }
}
