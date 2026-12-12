package com.totallyspies.mission;

import com.totallyspies.registry.ModItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Repeatable WOOHP Gadget Requisition Shop (spend Spy Credits at Jerry or the Gadget Workbench).
 */
public final class WoohpSupplyShop {
    public record Offer(String id, String displayName, String category, int costCredits, int count, Supplier<Item> itemSupplier) {
        public ItemStack createStack() {
            return new ItemStack(itemSupplier.get(), count);
        }
    }

    private static final List<Offer> OFFERS = List.of(
            new Offer("compowder", "Compowder", "Comm", 25, 1, ModItems.COMPOWDER),
            new Offer("coal_fuel", "Fuel Pack (16x Coal)", "Supply", 15, 16, () -> Items.COAL),
            new Offer("metallic_cobweb", "Web Refill (8x)", "Supply", 20, 8, ModItems.METALLIC_COBWEB),
            new Offer("freeze_spray", "Freeze Spray", "Gadget", 55, 1, ModItems.FREEZE_SPRAY),
            new Offer("laser_lipstick", "Laser Lipstick", "Gadget", 60, 1, ModItems.LASER_LIPSTICK),
            new Offer("spy_scanner", "Spy Scanner", "Recon", 65, 1, ModItems.SPY_SCANNER),
            new Offer("grappling_hook", "Grappling Hook", "Mobility", 70, 1, ModItems.GRAPPLING_HOOK),
            new Offer("hacking_device", "Hacking Device", "Recon", 75, 1, ModItems.HACKING_DEVICE),
            new Offer("suction_boots", "Suction Boots", "Mobility", 80, 1, ModItems.SUCTION_BOOTS),
            new Offer("soap_bubble", "Soap Bubble Balloon", "Gadget", 80, 1, ModItems.GIANT_SOAP_BUBBLE_BALLOON),
            new Offer("x_ray_glasses", "X-Ray Glasses", "Recon", 85, 1, ModItems.X_RAY_GLASSES),
            new Offer("trampoline_boots", "Trampoline Boots", "Mobility", 90, 1, ModItems.TRAMPOLINE_BOOTS),
            new Offer("turbo_shovel", "Turbo Shovel 2.0", "Tool", 95, 1, ModItems.TURBO_SHOVEL),
            new Offer("iron_fist", "Iron Fist", "Combat", 110, 1, ModItems.IRON_FIST),
            new Offer("jetpack", "Heart Jetpack", "Elite", 180, 1, ModItems.JETPACK),
            new Offer("hoverboard", "Hoverboard", "Elite", 200, 1, ModItems.HOVERBOARD)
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
