package com.totallyspies.mission;

import com.totallyspies.registry.ModItems;
import com.totallyspies.submarine.SubmarineRegistry;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

// WOOHP Gadget Requisition Shop (spend Spy Credits at Jerry or the Gadget Workbench).
public final class WoohpSupplyShop {
    public record Offer(String id, String displayName, String category, int costCredits, int count, Supplier<Item> itemSupplier) {
        public ItemStack createStack() {
            return new ItemStack(itemSupplier.get(), count);
        }
    }

    private static final List<Offer> OFFERS = List.of(
            // Comms, Recon & Supplies
            new Offer("compowder", "Compowder", "Comm", 25, 1, ModItems.COMPOWDER),
            new Offer("tracking_device", "Tracking Device", "Recon", 30, 1, ModItems.TRACKING_DEVICE),
            new Offer("binoculars", "Spy Binoculars", "Recon", 35, 1, ModItems.BINOCULARS),
            new Offer("flashlight_ring", "Flashlight Ring", "Light", 40, 1, ModItems.FLASHLIGHT_RING),
            new Offer("headband_illuminator", "Headband Light", "Light", 45, 1, ModItems.HEADBAND_ILLUMINATOR),
            new Offer("metallic_cobweb", "Web Refill (8x)", "Supply", 20, 8, ModItems.METALLIC_COBWEB),
            new Offer("x_ray_glasses", "X-Ray Glasses", "Recon", 85, 1, ModItems.X_RAY_GLASSES),

            // Tactical & Utility Gadgets
            new Offer("freeze_spray", "Freeze Spray", "Gadget", 55, 1, ModItems.FREEZE_SPRAY),
            new Offer("laser_lipstick", "Laser Lipstick", "Gadget", 60, 1, ModItems.LASER_LIPSTICK),
            new Offer("hair_dryer", "Tornado Dryer", "Gadget", 60, 1, ModItems.HAIR_DRYER),
            new Offer("stun_tan_lotion", "Stun Tan Lotion", "Gadget", 65, 1, ModItems.IMMOBILIZING_STUN_TAN_LOTION),
            new Offer("mega_fog_spray", "Mega Fog Spray", "Gadget", 70, 1, ModItems.INSTANT_HIGHLY_CONCENTRATED_MEGA_FOG_SPRAY),
            new Offer("titanium_spider_web", "Titanium Web", "Gadget", 75, 1, ModItems.TITANIUM_SPIDER_WEB),
            new Offer("soap_bubble", "Soap Bubble", "Gadget", 80, 1, ModItems.GIANT_SOAP_BUBBLE_BALLOON),
            new Offer("ejectabea_bracelet", "Ejectabea Band", "Gadget", 75, 1, ModItems.EJECTABEA_BRACELET),
            new Offer("hologram_mood_ring", "Hologram Ring", "Gadget", 85, 1, ModItems.HOLOGRAM_PROJECTING_MOOD_RING),
            new Offer("gemstone_cutting_ring", "Gem Cutting Ring", "Tool", 90, 1, ModItems.GEMSTONE_CUTTING_RING),
            new Offer("turbo_shovel", "Turbo Shovel 2.0", "Tool", 95, 1, ModItems.TURBO_SHOVEL),
            new Offer("upwati", "U.P.W.A.T.I.", "Aquatic", 95, 1, ModItems.UPWATI),

            // Combat & Defense Gadgets
            new Offer("banana_clip_boomerang", "Banana Boomerang", "Combat", 65, 1, ModItems.BANANA_CLIP_BOOMERANG),
            new Offer("inflatable_lead_anvil", "Lead Anvil (4x)", "Combat", 70, 4, ModItems.INFLATABLE_LEAD_ANVIL),
            new Offer("cat_fight_glove", "Cat Fight Glove", "Combat", 85, 1, ModItems.CAT_FIGHT_GLOVE),
            new Offer("sonic_boombox", "Sonic Boombox", "Combat", 95, 1, ModItems.SONIC_DISINTEGRATOR_BOOMBOX),
            new Offer("butterfly_barrette_bomb", "Barrette Bomb (4x)", "Combat", 90, 4, ModItems.BUTTERFLY_BARRETTE_BOMB),
            new Offer("diamond_earrings", "Diamond Bomb (4x)", "Combat", 100, 4, ModItems.DYNAMITE_EXPLODING_DIAMOND_EARRINGS),
            new Offer("butterfly_laser_pendant", "Laser Pendant", "Combat", 105, 1, ModItems.BUTTERFLY_LASER_EMITTING_PENDANT),
            new Offer("iron_fist", "Iron Fist", "Combat", 110, 1, ModItems.IRON_FIST),
            new Offer("second_skin", "Second Skin", "Defense", 85, 1, ModItems.SECOND_SKIN),
            new Offer("cashmere_shield", "Cashmere Shield", "Defense", 95, 1, ModItems.CASHMERE_DEFLECTOR_SHIELD),
            new Offer("reverse_polarising_hairclip", "Polarity Hairclip", "Defense", 105, 1, ModItems.REVERSE_POLARISING_HAIRCLIP),
            new Offer("all_weather_umbrella", "Weather Umbrella", "Defense", 120, 1, ModItems.ALL_WEATHER_UMBRELLA),

            // Mobility, Boots & Rings
            new Offer("parachute_purse", "Parachute Purse", "Mobility", 45, 1, ModItems.FAUX_SNAKESKIN_PARACHUTE_PURSE),
            new Offer("grappling_hook", "Grappling Hook", "Mobility", 70, 1, ModItems.GRAPPLING_HOOK),
            new Offer("hairbrush", "Hairbrush Grapple", "Mobility", 75, 1, ModItems.HAIRBRUSH),
            new Offer("suction_boots", "Suction Boots (G)", "Mobility", 80, 1, ModItems.SUCTION_BOOTS),
            new Offer("red_suction_boots", "Suction Boots (R)", "Mobility", 80, 1, ModItems.RED_SUCTION_BOOTS),
            new Offer("yellow_suction_boots", "Suction Boots (Y)", "Mobility", 80, 1, ModItems.YELLOW_SUCTION_BOOTS),
            new Offer("gogo_skates_green", "Gogo Skates (G)", "Mobility", 85, 1, ModItems.GOGO_BOOT_FIGURE_SKATE),
            new Offer("gogo_skates_red", "Gogo Skates (R)", "Mobility", 85, 1, ModItems.RED_GOGO_BOOT_FIGURE_SKATE),
            new Offer("gogo_skates_yellow", "Gogo Skates (Y)", "Mobility", 85, 1, ModItems.YELLOW_GOGO_BOOT_FIGURE_SKATE),
            new Offer("trampoline_boots", "Trampoline Boots", "Mobility", 90, 1, ModItems.TRAMPOLINE_BOOTS),
            new Offer("drill_heel_boots", "Drill Heel Boots", "Mobility", 95, 1, ModItems.DRILL_HEEL_BOOTS),
            new Offer("anti_gravity_ring", "Anti-Grav Ring", "Mobility", 115, 1, ModItems.ANTI_GRAVITY_PROPULSION_RING),

            // Elite Vehicles & Flight
            new Offer("jetpack", "Heart Jetpack", "Elite", 180, 1, ModItems.JETPACK),
            new Offer("hoverboard", "Hoverboard", "Elite", 200, 1, ModItems.HOVERBOARD),
            new Offer("antigravity_motorcycle", "Anti-Grav Bike", "Elite", 260, 1, ModItems.ANTIGRAVITY_MOTORCYCLE),
            new Offer("submarine_hq", "WOOHP Submarine", "Elite", 400, 1, SubmarineRegistry.SUBMARINE_ITEM)
    );

    private WoohpSupplyShop() {
    }

    public static List<Offer> all() {
        return OFFERS;
    }

    public static Optional<Offer> byId(String id) {
        for (Offer offer : OFFERS) {
            if (offer.id().equals(id)) {
                return Optional.of(offer);
            }
        }
        return Optional.empty();
    }
}
