package com.totallyspies.registry;

import com.totallyspies.TotallySpies;
import com.totallyspies.submarine.SubmarineRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModCreativeModeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, TotallySpies.MOD_ID);

    public static final RegistryObject<CreativeModeTab> TOTALLY_SPIES_TAB = CREATIVE_MODE_TABS.register(
            "totally_spies",
            () -> CreativeModeTab.builder()
                    .icon(() -> new ItemStack(ModItems.COMPOWDER.get()))
                    .title(Component.translatable("creativetab.totallyspies.totally_spies"))
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.WOOHP_CRAFTING_TABLE.get());
                        output.accept(ModItems.COMPOWDER.get());
                        output.accept(ModItems.CAT_FIGHT_GLOVE.get());
                        output.accept(ModItems.CASHMERE_DEFLECTOR_SHIELD.get());
                        output.accept(ModItems.SECOND_SKIN.get());
                        output.accept(ModItems.LASER_LIPSTICK.get());
                        output.accept(ModItems.GRAPPLING_HOOK.get());
                        output.accept(ModItems.HAIRBRUSH.get());
                        output.accept(ModItems.JETPACK.get());
                        output.accept(ModItems.FAUX_SNAKESKIN_PARACHUTE_PURSE.get());
                        output.accept(ModItems.HOVERBOARD.get());
                        output.accept(ModItems.ANTIGRAVITY_MOTORCYCLE.get());
                        output.accept(ModItems.SUCTION_BOOTS.get());
                        output.accept(ModItems.RED_SUCTION_BOOTS.get());
                        output.accept(ModItems.YELLOW_SUCTION_BOOTS.get());
                        output.accept(ModItems.TRAMPOLINE_BOOTS.get());
                        output.accept(ModItems.DRILL_HEEL_BOOTS.get());
                        output.accept(ModItems.GOGO_BOOT_FIGURE_SKATE.get());
                        output.accept(ModItems.YELLOW_GOGO_BOOT_FIGURE_SKATE.get());
                        output.accept(ModItems.RED_GOGO_BOOT_FIGURE_SKATE.get());
                        output.accept(ModItems.FREEZE_SPRAY.get());
                        output.accept(ModItems.INSTANT_HIGHLY_CONCENTRATED_MEGA_FOG_SPRAY.get());
                        output.accept(ModItems.IMMOBILIZING_STUN_TAN_LOTION.get());
                        output.accept(ModItems.HAIR_DRYER.get());
                        output.accept(ModItems.SONIC_DISINTEGRATOR_BOOMBOX.get());
                        output.accept(ModItems.TRACKING_DEVICE.get());
                        output.accept(ModItems.X_RAY_GLASSES.get());
                        output.accept(ModItems.TITANIUM_SPIDER_WEB.get());
                        output.accept(ModItems.METALLIC_COBWEB.get());
                        output.accept(ModItems.INFLATABLE_LEAD_ANVIL.get());
                        output.accept(ModItems.IRON_FIST.get());
                        output.accept(ModItems.GIANT_SOAP_BUBBLE_BALLOON.get());
                        output.accept(ModItems.FLASHLIGHT_RING.get());
                        output.accept(ModItems.HEADBAND_ILLUMINATOR.get());
                        output.accept(ModItems.HOLOGRAM_PROJECTING_MOOD_RING.get());
                        output.accept(ModItems.ANTI_GRAVITY_PROPULSION_RING.get());
                        output.accept(ModItems.GEMSTONE_CUTTING_RING.get());
                        output.accept(ModItems.EJECTABEA_BRACELET.get());
                        output.accept(ModItems.REVERSE_POLARISING_HAIRCLIP.get());
                        output.accept(ModItems.UPWATI.get());
                        output.accept(ModItems.TURBO_SHOVEL.get());
                        output.accept(ModItems.BINOCULARS.get());
                        output.accept(ModItems.BUTTERFLY_BARRETTE_BOMB.get());
                        output.accept(ModItems.BUTTERFLY_LASER_EMITTING_PENDANT.get());
                        output.accept(ModItems.BANANA_CLIP_BOOMERANG.get());
                        output.accept(ModItems.ALL_WEATHER_UMBRELLA.get());
                        output.accept(ModItems.DYNAMITE_EXPLODING_DIAMOND_EARRINGS.get());
                        output.accept(SubmarineRegistry.SUBMARINE_ITEM.get());
                        output.accept(SubmarineRegistry.JET_ITEM.get());
                    })
                    .build()
    );

    public static final RegistryObject<CreativeModeTab> WOOHP_DECOR_TAB = CREATIVE_MODE_TABS.register(
            "woohp_decor",
            () -> CreativeModeTab.builder()
                    .icon(() -> new ItemStack(ModItems.WOOHP_LOGO_BLOCK.get()))
                    .title(Component.translatable("creativetab.totallyspies.woohp_decor"))
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.WOOHP_PANEL.get());
                        output.accept(ModItems.WOOHP_TRIM.get());
                        output.accept(ModItems.WOOHP_FLOOR_TILE.get());
                        output.accept(ModItems.WOOHP_GLASS.get());
                        output.accept(ModItems.WOOHP_LIGHT_STRIP.get());
                        output.accept(ModItems.WOOHP_LOGO_BLOCK.get());
                        output.accept(ModItems.WOOHP_BLAST_DOOR.get());
                        output.accept(ModItems.WOOHP_TUBE_GLASS.get());
                        output.accept(ModItems.WOOHP_TUBE_PAD.get());
                        output.accept(ModItems.MISSION_TERMINAL.get());
                        output.accept(ModItems.GADGET_WORKBENCH.get());
                        output.accept(ModItems.WOOHP_CRAFTING_TABLE.get());
                        output.accept(ModItems.TRAINING_CONSOLE.get());
                        output.accept(ModItems.TROPHY_PEDESTAL.get());
                        output.accept(ModItems.WOOHP_LOUNGE_CHAIR.get());
                        output.accept(ModItems.WOOHP_COFFEE_TABLE.get());
                        output.accept(ModItems.WOOHP_HOLO_DISPLAY.get());
                        output.accept(ModItems.WOOHP_PLANTER.get());
                        output.accept(ModItems.WOOHP_SECURITY_SCANNER.get());
                        output.accept(ModItems.WOOHP_CEILING_LAMP.get());
                        output.accept(ModItems.WOOHP_SERVER_RACK.get());
                        output.accept(ModItems.WOOHP_LAB_TABLE.get());
                        output.accept(ModItems.WOOHP_DISPLAY_CASE.get());
                        output.accept(ModItems.WOOHP_RAILING.get());
                        output.accept(ModItems.WOOHP_NEON_TRIM.get());
                        output.accept(ModItems.WOOHP_WALL_SIGN.get());
                        output.accept(ModItems.WOOHP_HALO_LIGHT.get());
                        output.accept(ModItems.WOOHP_WALL_SCREEN.get());
                        output.accept(ModItems.WOOHP_TEA_SERVICE.get());
                        output.accept(ModItems.WOOHP_DOSSIER_PAD.get());
                        output.accept(ModItems.WOOHP_MESSAGE_CHUTE.get());
                        output.accept(ModItems.WOOHP_SMART_GLASS.get());
                        output.accept(ModItems.WOOHP_SLIDING_DOOR.get());
                        output.accept(ModItems.WOOHP_DROP_CHUTE.get());
                        output.accept(ModItems.GLADIS_TERMINAL.get());
                        output.accept(ModItems.WOOHP_BEVERAGE_BAR.get());
                        output.accept(ModItems.WOOHP_HOLO_TARGET.get());
                        output.accept(ModItems.WOOHP_HOLO_GLOBE.get());
                        output.accept(ModItems.WOOHP_SECURITY_CAMERA.get());
                        output.accept(ModItems.WOOHP_LASER_EMITTER.get());
                        output.accept(ModItems.HACKING_TERMINAL.get());
                        output.accept(ModItems.WOOHP_SOFA.get());
                        output.accept(ModItems.WOOHP_FORCE_FIELD.get());
                        output.accept(ModItems.WOOHP_PANEL_STAIRS.get());
                        output.accept(ModItems.WOOHP_PANEL_SLAB.get());
                        output.accept(ModItems.WOOHP_TRIM_SLAB.get());
                        output.accept(ModItems.WOOHP_TUBE_PIPE.get());
                        output.accept(ModItems.WOOHP_WORLD_MAP.get());
                        output.accept(ModItems.GLAM_VANITY_WALL.get());
                        output.accept(ModItems.WOOHP_DRESSING_POD.get());
                    })
                    .build()
    );

    private ModCreativeModeTabs() {
    }

    public static void register(IEventBus eventBus) {
        CREATIVE_MODE_TABS.register(eventBus);
    }
}
