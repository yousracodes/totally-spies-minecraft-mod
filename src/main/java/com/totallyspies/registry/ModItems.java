package com.totallyspies.registry;

import com.totallyspies.TotallySpies;
import com.totallyspies.item.AllWeatherUmbrellaItem;
import com.totallyspies.item.AntiGravityPropulsionRingItem;
import com.totallyspies.item.BananaClipBoomerangItem;
import com.totallyspies.item.BinocularsItem;
import com.totallyspies.item.ButterflyBarretteBombItem;
import com.totallyspies.item.CompowderItem;
import com.totallyspies.item.CashmereDeflectorShieldItem;
import com.totallyspies.item.CatFightGloveItem;
import com.totallyspies.item.DrillHeelBootsItem;
import com.totallyspies.item.EjectabeaBraceletItem;
import com.totallyspies.item.EmpDeviceItem;
import com.totallyspies.item.FlashlightRingItem;
import com.totallyspies.item.FreezeSprayItem;
import com.totallyspies.item.GiantSoapBubbleBalloonItem;
import com.totallyspies.item.GogoBootFigureSkateItem;
import com.totallyspies.item.GrapplingHookItem;
import com.totallyspies.item.HairDryerItem;
import com.totallyspies.item.HackingDeviceItem;
import com.totallyspies.item.HologramProjectingMoodRingItem;
import com.totallyspies.item.HoverboardItem;
import com.totallyspies.item.InflatableLeadAnvilItem;
import com.totallyspies.item.ImmobilizingStunTanLotionItem;
import com.totallyspies.item.IronFistItem;
import com.totallyspies.item.JetpackItem;
import com.totallyspies.item.lasergadget.LaserLipstickItem;
import com.totallyspies.item.MiniDroneItem;
import com.totallyspies.item.ReversePolarisingHairclipItem;
import com.totallyspies.item.SecondSkinItem;
import com.totallyspies.item.SpyWatchItem;
import com.totallyspies.item.SpyScannerItem;
import com.totallyspies.item.SonicDisintegratorBoomboxItem;
import com.totallyspies.item.SuctionBootsItem;
import com.totallyspies.item.TrackingDeviceItem;
import com.totallyspies.item.TrampolineBootsItem;
import com.totallyspies.item.TitaniumSpiderWebItem;
import com.totallyspies.item.TurboShovelItem;
import com.totallyspies.item.UpwatiItem;
import com.totallyspies.item.WoohpLetterItem;
import com.totallyspies.item.XRayGlassesItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Tiers;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, TotallySpies.MOD_ID);

    public static final RegistryObject<Item> SPY_WATCH = ITEMS.register(
            "spy_watch",
            () -> new SpyWatchItem(new Item.Properties().stacksTo(1))
    );

    public static final RegistryObject<Item> COMPOWDER = ITEMS.register(
            "compowder",
            () -> new CompowderItem(new Item.Properties().stacksTo(1))
    );

    public static final RegistryObject<Item> CAT_FIGHT_GLOVE = ITEMS.register(
            "cat_fight_glove",
            () -> new CatFightGloveItem(new Item.Properties().stacksTo(1).durability(480))
    );

    public static final RegistryObject<Item> CASHMERE_DEFLECTOR_SHIELD = ITEMS.register(
            "cashmere_deflector_shield",
            () -> new CashmereDeflectorShieldItem(new Item.Properties().durability(320))
    );

    public static final RegistryObject<Item> SECOND_SKIN = ITEMS.register(
            "second_skin",
            () -> new SecondSkinItem(new Item.Properties().durability(320))
    );

    public static final RegistryObject<Item> WOOHP_LETTER = ITEMS.register(
            "woohp_letter",
            () -> new WoohpLetterItem(new Item.Properties().stacksTo(1))
    );

    public static final RegistryObject<Item> LASER_LIPSTICK = ITEMS.register(
            "laser_lipstick",
            () -> new LaserLipstickItem(new Item.Properties().stacksTo(1).durability(1500))
    );

    public static final RegistryObject<Item> GRAPPLING_HOOK = ITEMS.register(
            "grappling_hook",
            () -> new GrapplingHookItem(new Item.Properties().stacksTo(1))
    );

    public static final RegistryObject<Item> JETPACK = ITEMS.register(
            "jetpack",
            () -> new JetpackItem(new Item.Properties().stacksTo(1))
    );

    public static final RegistryObject<Item> HOVERBOARD = ITEMS.register(
            "hoverboard",
            () -> new HoverboardItem(new Item.Properties().stacksTo(1))
    );

    public static final RegistryObject<Item> SUCTION_BOOTS = ITEMS.register(
            "suction_boots",
            () -> new SuctionBootsItem(new Item.Properties())
    );

    public static final RegistryObject<Item> RED_SUCTION_BOOTS = ITEMS.register(
            "red_suction_boots",
            () -> new SuctionBootsItem(new Item.Properties(), "red")
    );

    public static final RegistryObject<Item> YELLOW_SUCTION_BOOTS = ITEMS.register(
            "yellow_suction_boots",
            () -> new SuctionBootsItem(new Item.Properties(), "yellow")
    );

    public static final RegistryObject<Item> TRAMPOLINE_BOOTS = ITEMS.register(
            "trampoline_boots",
            () -> new TrampolineBootsItem(new Item.Properties())
    );

    public static final RegistryObject<Item> DRILL_HEEL_BOOTS = ITEMS.register(
            "drill_heel_boots",
            () -> new DrillHeelBootsItem(new Item.Properties().durability(Tiers.IRON.getUses()))
    );

    public static final RegistryObject<Item> GOGO_BOOT_FIGURE_SKATE = ITEMS.register(
            "gogo_boot_figure_skate",
            () -> new GogoBootFigureSkateItem(new Item.Properties(), "green")
    );

    public static final RegistryObject<Item> YELLOW_GOGO_BOOT_FIGURE_SKATE = ITEMS.register(
            "yellow_gogo_boot_figure_skate",
            () -> new GogoBootFigureSkateItem(new Item.Properties(), "yellow")
    );

    public static final RegistryObject<Item> RED_GOGO_BOOT_FIGURE_SKATE = ITEMS.register(
            "red_gogo_boot_figure_skate",
            () -> new GogoBootFigureSkateItem(new Item.Properties(), "red")
    );

    public static final RegistryObject<Item> FREEZE_SPRAY = ITEMS.register(
            "freeze_spray",
            () -> new FreezeSprayItem(new Item.Properties().stacksTo(1).durability(10))
    );

    public static final RegistryObject<Item> IMMOBILIZING_STUN_TAN_LOTION = ITEMS.register(
            "immobilizing_stun_tan_lotion",
            () -> new ImmobilizingStunTanLotionItem(new Item.Properties().stacksTo(1).durability(4))
    );

    public static final RegistryObject<Item> HAIR_DRYER = ITEMS.register(
            "hair_dryer",
            () -> new HairDryerItem(new Item.Properties().stacksTo(1).durability(96))
    );

    public static final RegistryObject<Item> SONIC_DISINTEGRATOR_BOOMBOX = ITEMS.register(
            "sonic_disintegrator_boombox",
            () -> new SonicDisintegratorBoomboxItem(new Item.Properties().stacksTo(1).durability(128))
    );

    public static final RegistryObject<Item> EMP_DEVICE = ITEMS.register(
            "emp_device",
            () -> new EmpDeviceItem(new Item.Properties().stacksTo(1))
    );

    public static final RegistryObject<Item> TRACKING_DEVICE = ITEMS.register(
            "tracking_device",
            () -> new TrackingDeviceItem(new Item.Properties().stacksTo(1))
    );

    public static final RegistryObject<Item> SPY_SCANNER = ITEMS.register(
            "spy_scanner",
            () -> new SpyScannerItem(new Item.Properties().stacksTo(1))
    );

    public static final RegistryObject<Item> X_RAY_GLASSES = ITEMS.register(
            "x_ray_glasses",
            () -> new XRayGlassesItem(new Item.Properties().stacksTo(1))
    );

    public static final RegistryObject<Item> HACKING_DEVICE = ITEMS.register(
            "hacking_device",
            () -> new HackingDeviceItem(new Item.Properties().stacksTo(1))
    );

    public static final RegistryObject<Item> MINI_DRONE = ITEMS.register(
            "mini_drone",
            () -> new MiniDroneItem(new Item.Properties().stacksTo(1))
    );

    public static final RegistryObject<Item> TITANIUM_SPIDER_WEB = ITEMS.register(
            "titanium_spider_web",
            () -> new TitaniumSpiderWebItem(new Item.Properties().stacksTo(1).durability(4))
    );

    public static final RegistryObject<Item> INFLATABLE_LEAD_ANVIL = ITEMS.register(
            "inflatable_lead_anvil",
            () -> new InflatableLeadAnvilItem(new Item.Properties().stacksTo(16))
    );

    public static final RegistryObject<Item> IRON_FIST = ITEMS.register(
            "iron_fist",
            () -> new IronFistItem(new Item.Properties().stacksTo(1).durability(128))
    );

    public static final RegistryObject<Item> GIANT_SOAP_BUBBLE_BALLOON = ITEMS.register(
            "giant_soap_bubble_balloon",
            () -> new GiantSoapBubbleBalloonItem(new Item.Properties().stacksTo(1).durability(48))
    );

    public static final RegistryObject<Item> FLASHLIGHT_RING = ITEMS.register(
            "flashlight_ring",
            () -> new FlashlightRingItem(new Item.Properties().stacksTo(1))
    );

    public static final RegistryObject<Item> HOLOGRAM_PROJECTING_MOOD_RING = ITEMS.register(
            "hologram_projecting_mood_ring",
            () -> new HologramProjectingMoodRingItem(new Item.Properties().stacksTo(1).durability(64))
    );

    public static final RegistryObject<Item> ANTI_GRAVITY_PROPULSION_RING = ITEMS.register(
            "anti_gravity_propulsion_ring",
            () -> new AntiGravityPropulsionRingItem(new Item.Properties().stacksTo(1))
    );

    public static final RegistryObject<Item> EJECTABEA_BRACELET = ITEMS.register(
            "ejectabea_bracelet",
            () -> new EjectabeaBraceletItem(new Item.Properties().stacksTo(1).durability(EjectabeaBraceletItem.MAX_DURABILITY))
    );

    public static final RegistryObject<Item> REVERSE_POLARISING_HAIRCLIP = ITEMS.register(
            "reverse_polarising_hairclip",
            () -> new ReversePolarisingHairclipItem(new Item.Properties().stacksTo(1).durability(256))
    );

    public static final RegistryObject<Item> UPWATI = ITEMS.register(
            "upwati",
            () -> new UpwatiItem(new Item.Properties().stacksTo(1).durability(360))
    );

    public static final RegistryObject<Item> TURBO_SHOVEL = ITEMS.register(
            "turbo_shovel",
            () -> new TurboShovelItem(Tiers.DIAMOND, 1.5F, -3.0F, new Item.Properties().stacksTo(1).durability(750))
    );

    public static final RegistryObject<Item> BINOCULARS = ITEMS.register(
            "binoculars",
            () -> new BinocularsItem(new Item.Properties().stacksTo(1))
    );

    public static final RegistryObject<Item> BUTTERFLY_BARRETTE_BOMB = ITEMS.register(
            "butterfly_barrette_bomb",
            () -> new ButterflyBarretteBombItem(new Item.Properties().stacksTo(16))
    );

    public static final RegistryObject<Item> BANANA_CLIP_BOOMERANG = ITEMS.register(
            "banana_clip_boomerang",
            () -> new BananaClipBoomerangItem(new Item.Properties().stacksTo(1).durability(BananaClipBoomerangItem.MAX_DURABILITY))
    );

    public static final RegistryObject<Item> ALL_WEATHER_UMBRELLA = ITEMS.register(
            "all_weather_umbrella",
            () -> new AllWeatherUmbrellaItem(new Item.Properties().stacksTo(1).durability(AllWeatherUmbrellaItem.MAX_DURABILITY))
    );

    public static final RegistryObject<Item> METALLIC_COBWEB = ITEMS.register(
            "metallic_cobweb",
            () -> new Item(new Item.Properties())
    );

    public static final RegistryObject<Item> VELVET_CIRCUIT = ITEMS.register(
            "velvet_circuit",
            () -> new Item(new Item.Properties())
    );

    public static final RegistryObject<Item> REFLECTIVE_LENS = ITEMS.register(
            "reflective_lens",
            () -> new Item(new Item.Properties())
    );

    public static final RegistryObject<Item> CHROME_PLATING = ITEMS.register(
            "chrome_plating",
            () -> new Item(new Item.Properties())
    );

    public static final RegistryObject<Item> MISSION_ROOM_BLOCK = ITEMS.register(
            "mission_room_block",
            () -> new BlockItem(ModBlocks.MISSION_ROOM_BLOCK.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> LABORATORY_BLOCK = ITEMS.register(
            "laboratory_block",
            () -> new BlockItem(ModBlocks.LABORATORY_BLOCK.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> TRAINING_ROOM_BLOCK = ITEMS.register(
            "training_room_block",
            () -> new BlockItem(ModBlocks.TRAINING_ROOM_BLOCK.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> JERRY_OFFICE_BLOCK = ITEMS.register(
            "jerry_office_block",
            () -> new BlockItem(ModBlocks.JERRY_OFFICE_BLOCK.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> SECRET_BASE_BLOCK = ITEMS.register(
            "secret_base_block",
            () -> new BlockItem(ModBlocks.SECRET_BASE_BLOCK.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> HACKING_TERMINAL = ITEMS.register(
            "hacking_terminal",
            () -> new BlockItem(ModBlocks.HACKING_TERMINAL.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> WOOHP_PANEL = ITEMS.register(
            "woohp_panel",
            () -> new BlockItem(ModBlocks.WOOHP_PANEL.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> WOOHP_TRIM = ITEMS.register(
            "woohp_trim",
            () -> new BlockItem(ModBlocks.WOOHP_TRIM.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> WOOHP_FLOOR_TILE = ITEMS.register(
            "woohp_floor_tile",
            () -> new BlockItem(ModBlocks.WOOHP_FLOOR_TILE.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> WOOHP_GLASS = ITEMS.register(
            "woohp_glass",
            () -> new BlockItem(ModBlocks.WOOHP_GLASS.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> WOOHP_LIGHT_STRIP = ITEMS.register(
            "woohp_light_strip",
            () -> new BlockItem(ModBlocks.WOOHP_LIGHT_STRIP.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> WOOHP_LOGO_BLOCK = ITEMS.register(
            "woohp_logo_block",
            () -> new BlockItem(ModBlocks.WOOHP_LOGO_BLOCK.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> WOOHP_BLAST_DOOR = ITEMS.register(
            "woohp_blast_door",
            () -> new BlockItem(ModBlocks.WOOHP_BLAST_DOOR.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> WOOHP_TUBE_GLASS = ITEMS.register(
            "woohp_tube_glass",
            () -> new BlockItem(ModBlocks.WOOHP_TUBE_GLASS.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> WOOHP_TUBE_PAD = ITEMS.register(
            "woohp_tube_pad",
            () -> new BlockItem(ModBlocks.WOOHP_TUBE_PAD.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> MISSION_TERMINAL = ITEMS.register(
            "mission_terminal",
            () -> new BlockItem(ModBlocks.MISSION_TERMINAL.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> GADGET_WORKBENCH = ITEMS.register(
            "gadget_workbench",
            () -> new BlockItem(ModBlocks.GADGET_WORKBENCH.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> SUIT_WARDROBE = ITEMS.register(
            "suit_wardrobe",
            () -> new BlockItem(ModBlocks.SUIT_WARDROBE.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> TRAINING_CONSOLE = ITEMS.register(
            "training_console",
            () -> new BlockItem(ModBlocks.TRAINING_CONSOLE.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> TROPHY_PEDESTAL = ITEMS.register(
            "trophy_pedestal",
            () -> new BlockItem(ModBlocks.TROPHY_PEDESTAL.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> WOOHP_LOUNGE_CHAIR = ITEMS.register(
            "woohp_lounge_chair",
            () -> new BlockItem(ModBlocks.WOOHP_LOUNGE_CHAIR.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> WOOHP_COFFEE_TABLE = ITEMS.register(
            "woohp_coffee_table",
            () -> new BlockItem(ModBlocks.WOOHP_COFFEE_TABLE.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> WOOHP_HOLO_DISPLAY = ITEMS.register(
            "woohp_holo_display",
            () -> new BlockItem(ModBlocks.WOOHP_HOLO_DISPLAY.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> WOOHP_PLANTER = ITEMS.register(
            "woohp_planter",
            () -> new BlockItem(ModBlocks.WOOHP_PLANTER.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> WOOHP_SECURITY_SCANNER = ITEMS.register(
            "woohp_security_scanner",
            () -> new BlockItem(ModBlocks.WOOHP_SECURITY_SCANNER.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> WOOHP_CEILING_LAMP = ITEMS.register(
            "woohp_ceiling_lamp",
            () -> new BlockItem(ModBlocks.WOOHP_CEILING_LAMP.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> WOOHP_SERVER_RACK = ITEMS.register(
            "woohp_server_rack",
            () -> new BlockItem(ModBlocks.WOOHP_SERVER_RACK.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> WOOHP_LAB_TABLE = ITEMS.register(
            "woohp_lab_table",
            () -> new BlockItem(ModBlocks.WOOHP_LAB_TABLE.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> WOOHP_DISPLAY_CASE = ITEMS.register(
            "woohp_display_case",
            () -> new BlockItem(ModBlocks.WOOHP_DISPLAY_CASE.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> WOOHP_RAILING = ITEMS.register(
            "woohp_railing",
            () -> new BlockItem(ModBlocks.WOOHP_RAILING.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> WOOHP_NEON_TRIM = ITEMS.register(
            "woohp_neon_trim",
            () -> new BlockItem(ModBlocks.WOOHP_NEON_TRIM.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> WOOHP_WALL_SIGN = ITEMS.register(
            "woohp_wall_sign",
            () -> new BlockItem(ModBlocks.WOOHP_WALL_SIGN.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> WOOHP_HALO_LIGHT = ITEMS.register(
            "woohp_halo_light",
            () -> new BlockItem(ModBlocks.WOOHP_HALO_LIGHT.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> WOOHP_WALL_SCREEN = ITEMS.register(
            "woohp_wall_screen",
            () -> new BlockItem(ModBlocks.WOOHP_WALL_SCREEN.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> WOOHP_TEA_SERVICE = ITEMS.register(
            "woohp_tea_service",
            () -> new BlockItem(ModBlocks.WOOHP_TEA_SERVICE.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> WOOHP_DOSSIER_PAD = ITEMS.register(
            "woohp_dossier_pad",
            () -> new BlockItem(ModBlocks.WOOHP_DOSSIER_PAD.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> WOOHP_MESSAGE_CHUTE = ITEMS.register(
            "woohp_message_chute",
            () -> new BlockItem(ModBlocks.WOOHP_MESSAGE_CHUTE.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> WOOHP_SMART_GLASS = ITEMS.register(
            "woohp_smart_glass",
            () -> new BlockItem(ModBlocks.WOOHP_SMART_GLASS.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> WOOHP_SLIDING_DOOR = ITEMS.register(
            "woohp_sliding_door",
            () -> new BlockItem(ModBlocks.WOOHP_SLIDING_DOOR.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> WOOHP_DROP_CHUTE = ITEMS.register(
            "woohp_drop_chute",
            () -> new BlockItem(ModBlocks.WOOHP_DROP_CHUTE.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> GLADIS_TERMINAL = ITEMS.register(
            "gladis_terminal",
            () -> new BlockItem(ModBlocks.GLADIS_TERMINAL.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> WOOHP_BEVERAGE_BAR = ITEMS.register(
            "woohp_beverage_bar",
            () -> new BlockItem(ModBlocks.WOOHP_BEVERAGE_BAR.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> WOOHP_HOLO_TARGET = ITEMS.register(
            "woohp_holo_target",
            () -> new BlockItem(ModBlocks.WOOHP_HOLO_TARGET.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> WOOHP_HOLO_GLOBE = ITEMS.register(
            "woohp_holo_globe",
            () -> new BlockItem(ModBlocks.WOOHP_HOLO_GLOBE.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> WOOHP_SECURITY_CAMERA = ITEMS.register(
            "woohp_security_camera",
            () -> new BlockItem(ModBlocks.WOOHP_SECURITY_CAMERA.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> WOOHP_LASER_EMITTER = ITEMS.register(
            "woohp_laser_emitter",
            () -> new BlockItem(ModBlocks.WOOHP_LASER_EMITTER.get(), new Item.Properties())
    );

    public static final RegistryObject<Item> JERRY_SPAWN_EGG = ITEMS.register(
            "jerry_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.JERRY, 0x6B4A3A, 0xD9D9D9, new Item.Properties())
    );

    public static final RegistryObject<Item> WOOHP_STAFF_SPAWN_EGG = ITEMS.register(
            "woohp_staff_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.WOOHP_STAFF, 0x1C263A, 0x37D7F5, new Item.Properties())
    );

    public static final RegistryObject<Item> VILLAIN_MINION_SPAWN_EGG = ITEMS.register(
            "villain_minion_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.VILLAIN_MINION, 0x2D2D2D, 0xB044B8, new Item.Properties())
    );

    public static final RegistryObject<Item> VELVET_VORTEX_SPAWN_EGG = ITEMS.register(
            "velvet_vortex_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.VELVET_VORTEX, 0x5A174F, 0xE06BB7, new Item.Properties())
    );

    public static final RegistryObject<Item> DR_GLOSS_SPAWN_EGG = ITEMS.register(
            "dr_gloss_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.DR_GLOSS, 0xF04F8B, 0xFFF0F8, new Item.Properties())
    );

    public static final RegistryObject<Item> CHROME_DUCHESS_SPAWN_EGG = ITEMS.register(
            "chrome_duchess_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.CHROME_DUCHESS, 0xC5CED8, 0x4D5B6C, new Item.Properties())
    );

    private ModItems() {
    }

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
