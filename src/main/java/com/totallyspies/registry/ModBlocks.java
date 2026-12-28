package com.totallyspies.registry;

import com.totallyspies.TotallySpies;
import com.totallyspies.block.ButterflyBarretteBombBlock;
import com.totallyspies.block.CompowderBlock;
import com.totallyspies.block.FlashlightLightBlock;
import com.totallyspies.block.FreezeSprayBlock;
import com.totallyspies.block.GadgetDisplayBlock;
import com.totallyspies.block.GadgetWorkbenchBlock;
import com.totallyspies.block.GladisTerminalBlock;
import com.totallyspies.block.HackingTerminalBlock;
import com.totallyspies.block.JetpackBackpackBlock;
import com.totallyspies.block.LaserLipstickBlock;
import com.totallyspies.block.MegaFogSprayBlock;
import com.totallyspies.block.MissionTerminalBlock;
import com.totallyspies.block.TrainingConsoleBlock;
import com.totallyspies.block.TrackingDeviceBlock;
import com.totallyspies.block.WoohpBeverageBarBlock;
import com.totallyspies.block.WoohpCraftingTableBlock;
import com.totallyspies.block.WoohpDirectionalDecorBlock;
import com.totallyspies.block.WoohpDisplayCaseBlock;
import com.totallyspies.block.WoohpDropChuteBlock;
import com.totallyspies.block.WoohpForceFieldBlock;
import com.totallyspies.block.WoohpHoloGlobeBlock;
import com.totallyspies.block.WoohpHoloTargetBlock;
import com.totallyspies.block.WoohpLaserEmitterBlock;
import com.totallyspies.block.WoohpLoungeChairBlock;
import com.totallyspies.block.WoohpPropBlock;
import com.totallyspies.block.WoohpSecurityCameraBlock;
import com.totallyspies.block.WoohpSlidingDoorBlock;
import com.totallyspies.block.WoohpSmartGlassBlock;
import com.totallyspies.block.WoohpSofaBlock;
import com.totallyspies.block.WoohpTubeGlassBlock;
import com.totallyspies.block.WoohpTubePadBlock;
import com.totallyspies.block.WoohpTubePipeBlock;
import com.totallyspies.block.WoohpWallDecorBlock;
import com.totallyspies.block.WoohpWallSignBlock;
import com.totallyspies.block.glam.GlamVanityWallBlock;
import com.totallyspies.block.glam.WoohpDressingPodBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.GlassBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, TotallySpies.MOD_ID);

    public static final RegistryObject<Block> WOOHP_PANEL = BLOCKS.register(
            "woohp_panel",
            () -> new Block(Block.Properties.copy(Blocks.QUARTZ_BLOCK).strength(3.0F, 12.0F).sound(SoundType.METAL))
    );

    public static final RegistryObject<Block> WOOHP_TRIM = BLOCKS.register(
            "woohp_trim",
            () -> new Block(Block.Properties.copy(Blocks.IRON_BLOCK).strength(3.5F, 14.0F).sound(SoundType.METAL))
    );

    public static final RegistryObject<Block> WOOHP_FLOOR_TILE = BLOCKS.register(
            "woohp_floor_tile",
            () -> new Block(Block.Properties.copy(Blocks.SMOOTH_QUARTZ).strength(2.5F, 10.0F).sound(SoundType.STONE))
    );

    public static final RegistryObject<Block> WOOHP_GLASS = BLOCKS.register(
            "woohp_glass",
            () -> new GlassBlock(Block.Properties.copy(Blocks.GLASS).strength(2.0F, 12.0F).noOcclusion())
    );

    public static final RegistryObject<Block> WOOHP_LIGHT_STRIP = BLOCKS.register(
            "woohp_light_strip",
            () -> new Block(Block.Properties.copy(Blocks.SEA_LANTERN).lightLevel(state -> 15).strength(2.0F, 10.0F))
    );

    public static final RegistryObject<Block> WOOHP_LOGO_BLOCK = BLOCKS.register(
            "woohp_logo_block",
            () -> new Block(Block.Properties.copy(Blocks.QUARTZ_BLOCK).lightLevel(state -> 6).strength(3.0F, 12.0F).sound(SoundType.METAL))
    );

    public static final RegistryObject<Block> WOOHP_BLAST_DOOR = BLOCKS.register(
            "woohp_blast_door",
            () -> new DoorBlock(Block.Properties.copy(Blocks.IRON_DOOR).strength(4.0F, 16.0F).noOcclusion(), BlockSetType.OAK)
    );

    public static final RegistryObject<Block> WOOHP_TUBE_GLASS = BLOCKS.register(
            "woohp_tube_glass",
            () -> new WoohpTubeGlassBlock(Block.Properties.copy(Blocks.GLASS).lightLevel(state -> 7).strength(2.0F, 12.0F).noOcclusion())
    );

    public static final RegistryObject<Block> WOOHP_TUBE_PAD = BLOCKS.register(
            "woohp_tube_pad",
            () -> new WoohpTubePadBlock(Block.Properties.copy(Blocks.IRON_BLOCK)
                    .lightLevel(state -> 10)
                    .strength(3.0F, 12.0F)
                    .sound(SoundType.METAL)
                    .isSuffocating((state, level, pos) -> false)
                    .isViewBlocking((state, level, pos) -> false))
    );

    public static final RegistryObject<Block> MISSION_TERMINAL = BLOCKS.register(
            "mission_terminal",
            () -> new MissionTerminalBlock(Block.Properties.copy(Blocks.IRON_BLOCK).lightLevel(state -> 8).strength(3.0F, 12.0F).sound(SoundType.METAL))
    );

    public static final RegistryObject<Block> GADGET_WORKBENCH = BLOCKS.register(
            "gadget_workbench",
            () -> new GadgetWorkbenchBlock(Block.Properties.copy(Blocks.IRON_BLOCK).lightLevel(state -> 5).strength(3.0F, 12.0F).sound(SoundType.METAL))
    );

    public static final RegistryObject<Block> WOOHP_CRAFTING_TABLE = BLOCKS.register(
            "woohp_crafting_table",
            () -> new WoohpCraftingTableBlock(Block.Properties.copy(Blocks.IRON_BLOCK).lightLevel(state -> 9).strength(3.0F, 12.0F).sound(SoundType.METAL).noOcclusion())
    );

    public static final RegistryObject<Block> TRAINING_CONSOLE = BLOCKS.register(
            "training_console",
            () -> new TrainingConsoleBlock(Block.Properties.copy(Blocks.IRON_BLOCK).lightLevel(state -> 8).strength(3.0F, 12.0F).sound(SoundType.METAL))
    );

    public static final RegistryObject<Block> TROPHY_PEDESTAL = BLOCKS.register(
            "trophy_pedestal",
            () -> new Block(Block.Properties.copy(Blocks.QUARTZ_BLOCK).lightLevel(state -> 4).strength(3.0F, 12.0F).sound(SoundType.METAL))
    );

    public static final RegistryObject<Block> WOOHP_LOUNGE_CHAIR = BLOCKS.register(
            "woohp_lounge_chair",
            () -> new WoohpLoungeChairBlock(
                    Block.Properties.copy(Blocks.QUARTZ_BLOCK).lightLevel(state -> 3).strength(2.5F, 10.0F).sound(SoundType.WOOL).noOcclusion(),
                    Block.box(1.0D, 0.0D, 1.0D, 15.0D, 14.0D, 15.0D)
            )
    );

    public static final RegistryObject<Block> WOOHP_COFFEE_TABLE = BLOCKS.register(
            "woohp_coffee_table",
            () -> new WoohpPropBlock(
                    Block.Properties.copy(Blocks.GLASS).lightLevel(state -> 6).strength(2.0F, 10.0F).sound(SoundType.GLASS).noOcclusion(),
                    Block.box(1.0D, 0.0D, 1.0D, 15.0D, 9.0D, 15.0D)
            )
    );

    public static final RegistryObject<Block> WOOHP_HOLO_DISPLAY = BLOCKS.register(
            "woohp_holo_display",
            () -> new WoohpDirectionalDecorBlock(
                    Block.Properties.copy(Blocks.IRON_BLOCK).lightLevel(state -> 12).strength(2.5F, 12.0F).sound(SoundType.METAL).noOcclusion(),
                    Block.box(2.0D, 0.0D, 2.0D, 14.0D, 16.0D, 14.0D)
            )
    );

    public static final RegistryObject<Block> WOOHP_PLANTER = BLOCKS.register(
            "woohp_planter",
            () -> new WoohpPropBlock(
                    Block.Properties.copy(Blocks.QUARTZ_BLOCK).lightLevel(state -> 5).strength(2.0F, 10.0F).sound(SoundType.STONE).noOcclusion(),
                    Block.box(2.0D, 0.0D, 2.0D, 14.0D, 16.0D, 14.0D)
            )
    );

    public static final RegistryObject<Block> WOOHP_SECURITY_SCANNER = BLOCKS.register(
            "woohp_security_scanner",
            () -> new WoohpDirectionalDecorBlock(
                    Block.Properties.copy(Blocks.IRON_BLOCK).lightLevel(state -> 8).strength(3.0F, 12.0F).sound(SoundType.METAL).noOcclusion(),
                    Block.box(2.0D, 0.0D, 2.0D, 14.0D, 16.0D, 14.0D)
            )
    );

    public static final RegistryObject<Block> WOOHP_CEILING_LAMP = BLOCKS.register(
            "woohp_ceiling_lamp",
            () -> new WoohpPropBlock(
                    Block.Properties.copy(Blocks.SEA_LANTERN).lightLevel(state -> 15).strength(2.0F, 10.0F).sound(SoundType.GLASS).noOcclusion(),
                    Block.box(1.0D, 11.0D, 1.0D, 15.0D, 16.0D, 15.0D)
            )
    );

    public static final RegistryObject<Block> WOOHP_SERVER_RACK = BLOCKS.register(
            "woohp_server_rack",
            () -> new WoohpDirectionalDecorBlock(
                    Block.Properties.copy(Blocks.IRON_BLOCK).lightLevel(state -> 8).strength(3.0F, 12.0F).sound(SoundType.METAL).noOcclusion(),
                    Block.box(1.0D, 0.0D, 1.0D, 15.0D, 16.0D, 15.0D)
            )
    );

    public static final RegistryObject<Block> WOOHP_LAB_TABLE = BLOCKS.register(
            "woohp_lab_table",
            () -> new WoohpPropBlock(
                    Block.Properties.copy(Blocks.QUARTZ_BLOCK).lightLevel(state -> 4).strength(2.5F, 10.0F).sound(SoundType.METAL).noOcclusion(),
                    Block.box(0.0D, 0.0D, 0.0D, 16.0D, 15.0D, 16.0D)
            )
    );

    public static final RegistryObject<Block> WOOHP_DISPLAY_CASE = BLOCKS.register(
            "woohp_display_case",
            () -> new WoohpDisplayCaseBlock(
                    Block.Properties.copy(Blocks.GLASS).lightLevel(state -> 9).strength(2.5F, 12.0F).sound(SoundType.GLASS).noOcclusion()
            )
    );

    public static final RegistryObject<Block> WOOHP_RAILING = BLOCKS.register(
            "woohp_railing",
            () -> new WoohpWallDecorBlock(
                    Block.Properties.copy(Blocks.GLASS).lightLevel(state -> 2).strength(2.0F, 10.0F).sound(SoundType.GLASS).noOcclusion(),
                    0.0D, 0.0D, 13.0D, 16.0D, 16.0D, 16.0D
            )
    );

    public static final RegistryObject<Block> WOOHP_NEON_TRIM = BLOCKS.register(
            "woohp_neon_trim",
            () -> new WoohpWallDecorBlock(
                    Block.Properties.copy(Blocks.SEA_LANTERN).lightLevel(state -> 12).strength(2.0F, 10.0F).sound(SoundType.GLASS).noOcclusion(),
                    0.0D, 6.0D, 13.5D, 16.0D, 10.0D, 16.0D
            )
    );

    public static final RegistryObject<Block> WOOHP_WALL_SIGN = BLOCKS.register(
            "woohp_wall_sign",
            () -> new WoohpWallSignBlock(
                    Block.Properties.copy(Blocks.IRON_BLOCK).lightLevel(state -> 10).strength(2.5F, 10.0F).sound(SoundType.METAL).noOcclusion()
            )
    );

    public static final RegistryObject<Block> WOOHP_HALO_LIGHT = BLOCKS.register(
            "woohp_halo_light",
            () -> new WoohpPropBlock(
                    Block.Properties.copy(Blocks.SEA_LANTERN).lightLevel(state -> 15).strength(2.0F, 10.0F).sound(SoundType.GLASS).noOcclusion(),
                    Block.box(1.0D, 4.5D, 1.0D, 15.0D, 16.0D, 15.0D)
            )
    );

    public static final RegistryObject<Block> WOOHP_WALL_SCREEN = BLOCKS.register(
            "woohp_wall_screen",
            () -> new WoohpWallDecorBlock(
                    Block.Properties.copy(Blocks.IRON_BLOCK).lightLevel(state -> 11).strength(2.5F, 12.0F).sound(SoundType.GLASS).noOcclusion(),
                    0.0D, 0.0D, 14.0D, 16.0D, 16.0D, 16.0D
            )
    );

    public static final RegistryObject<Block> WOOHP_TEA_SERVICE = BLOCKS.register(
            "woohp_tea_service",
            () -> new WoohpDirectionalDecorBlock(
                    Block.Properties.copy(Blocks.IRON_BLOCK).lightLevel(state -> 2).strength(1.5F, 6.0F).sound(SoundType.METAL).noOcclusion(),
                    Block.box(2.0D, 0.0D, 3.0D, 14.0D, 7.5D, 13.0D)
            )
    );

    public static final RegistryObject<Block> WOOHP_DOSSIER_PAD = BLOCKS.register(
            "woohp_dossier_pad",
            () -> new WoohpDirectionalDecorBlock(
                    Block.Properties.copy(Blocks.IRON_BLOCK).lightLevel(state -> 5).strength(1.5F, 6.0F).sound(SoundType.METAL).noOcclusion(),
                    Block.box(3.0D, 0.0D, 4.0D, 13.0D, 2.0D, 12.0D)
            )
    );

    public static final RegistryObject<Block> WOOHP_MESSAGE_CHUTE = BLOCKS.register(
            "woohp_message_chute",
            () -> new WoohpWallDecorBlock(
                    Block.Properties.copy(Blocks.GLASS).lightLevel(state -> 7).strength(2.5F, 10.0F).sound(SoundType.GLASS).noOcclusion(),
                    4.0D, 0.0D, 11.0D, 12.0D, 16.0D, 16.0D
            )
    );

    public static final RegistryObject<Block> WOOHP_SMART_GLASS = BLOCKS.register(
            "woohp_smart_glass",
            () -> new WoohpSmartGlassBlock(
                    Block.Properties.copy(Blocks.GLASS).lightLevel(state -> state.getValue(WoohpSmartGlassBlock.FROSTED) ? 4 : 1)
                            .strength(2.5F, 12.0F).sound(SoundType.GLASS).noOcclusion()
            )
    );

    public static final RegistryObject<Block> WOOHP_SLIDING_DOOR = BLOCKS.register(
            "woohp_sliding_door",
            () -> new WoohpSlidingDoorBlock(
                    Block.Properties.copy(Blocks.IRON_DOOR).lightLevel(state -> 4).strength(3.5F, 14.0F).sound(SoundType.METAL).noOcclusion()
            )
    );

    public static final RegistryObject<Block> WOOHP_DROP_CHUTE = BLOCKS.register(
            "woohp_drop_chute",
            () -> new WoohpDropChuteBlock(
                    Block.Properties.copy(Blocks.IRON_BLOCK).lightLevel(state -> state.getValue(WoohpDropChuteBlock.ACTIVE) ? 14 : 6)
                            .strength(3.0F, 12.0F).sound(SoundType.METAL).noOcclusion()
            )
    );

    public static final RegistryObject<Block> GLADIS_TERMINAL = BLOCKS.register(
            "gladis_terminal",
            () -> new GladisTerminalBlock(
                    Block.Properties.copy(Blocks.IRON_BLOCK).lightLevel(state -> 11).strength(3.0F, 12.0F).sound(SoundType.METAL).noOcclusion()
            )
    );

    public static final RegistryObject<Block> WOOHP_BEVERAGE_BAR = BLOCKS.register(
            "woohp_beverage_bar",
            () -> new WoohpBeverageBarBlock(
                    Block.Properties.copy(Blocks.IRON_BLOCK).lightLevel(state -> 5).strength(2.5F, 10.0F).sound(SoundType.METAL).noOcclusion()
            )
    );

    public static final RegistryObject<Block> WOOHP_HOLO_TARGET = BLOCKS.register(
            "woohp_holo_target",
            () -> new WoohpHoloTargetBlock(
                    Block.Properties.copy(Blocks.IRON_BLOCK).lightLevel(state -> state.getValue(WoohpHoloTargetBlock.POPPED) ? 10 : 2)
                            .strength(2.5F, 10.0F).sound(SoundType.GLASS).noOcclusion()
            )
    );

    public static final RegistryObject<Block> WOOHP_HOLO_GLOBE = BLOCKS.register(
            "woohp_holo_globe",
            () -> new WoohpHoloGlobeBlock(
                    Block.Properties.copy(Blocks.IRON_BLOCK).lightLevel(state -> 12).strength(3.0F, 12.0F).sound(SoundType.METAL).noOcclusion()
            )
    );

    public static final RegistryObject<Block> WOOHP_SECURITY_CAMERA = BLOCKS.register(
            "woohp_security_camera",
            () -> new WoohpSecurityCameraBlock(
                    Block.Properties.copy(Blocks.IRON_BLOCK).lightLevel(state -> 5).strength(2.5F, 10.0F).sound(SoundType.METAL).noOcclusion()
            )
    );

    public static final RegistryObject<Block> WOOHP_LASER_EMITTER = BLOCKS.register(
            "woohp_laser_emitter",
            () -> new WoohpLaserEmitterBlock(
                    Block.Properties.copy(Blocks.IRON_BLOCK).lightLevel(state -> state.getValue(WoohpLaserEmitterBlock.ACTIVE) ? 12 : 2)
                            .strength(3.0F, 12.0F).sound(SoundType.METAL).noOcclusion()
            )
    );

    public static final RegistryObject<Block> LASER_LIPSTICK = BLOCKS.register(
            "laser_lipstick",
            () -> new LaserLipstickBlock(Block.Properties.copy(Blocks.FLOWER_POT).noOcclusion().strength(0.2F))
    );

    public static final RegistryObject<Block> FREEZE_SPRAY = BLOCKS.register(
            "freeze_spray",
            () -> new FreezeSprayBlock(Block.Properties.copy(Blocks.FLOWER_POT).noOcclusion().strength(0.2F))
    );

    public static final RegistryObject<Block> JETPACK_BACKPACK = BLOCKS.register(
            "jetpack_backpack",
            () -> new JetpackBackpackBlock(Block.Properties.copy(Blocks.PINK_WOOL)
                    .noOcclusion()
                    .strength(0.6F)
                    .noLootTable())
    );

    public static final RegistryObject<Block> COMPOWDER = BLOCKS.register(
            "compowder",
            () -> new CompowderBlock(Block.Properties.copy(Blocks.PINK_WOOL)
                    .noOcclusion()
                    .instabreak()
                    .sound(SoundType.METAL)
                    .noLootTable())
    );

    public static final RegistryObject<Block> GADGET_DISPLAY = BLOCKS.register(
            "gadget_display",
            () -> new GadgetDisplayBlock(Block.Properties.copy(Blocks.PINK_WOOL)
                    .noOcclusion()
                    .dynamicShape()
                    .strength(0.2F)
                    .sound(SoundType.METAL)
                    .noLootTable()
                    .pushReaction(PushReaction.DESTROY))
    );

    public static final RegistryObject<Block> FLASHLIGHT_LIGHT = BLOCKS.register(
            "flashlight_light",
            () -> new FlashlightLightBlock(Block.Properties.of()
                    .replaceable()
                    .noCollission()
                    .noLootTable()
                    .air()
                    .lightLevel(state -> 15)
                    .strength(-1.0F, 3600000.0F)
                    .noParticlesOnBreak()
                    .pushReaction(PushReaction.DESTROY))
    );

    public static final RegistryObject<Block> TRACKING_DEVICE = BLOCKS.register(
            "tracking_device",
            () -> new TrackingDeviceBlock(Block.Properties.copy(Blocks.IRON_BLOCK)
                    .noOcclusion()
                    .instabreak()
                    .sound(SoundType.METAL)
                    .lightLevel(state -> 3)
                    .noLootTable()
                    .pushReaction(PushReaction.DESTROY))
    );

    public static final RegistryObject<Block> BUTTERFLY_BARRETTE_BOMB = BLOCKS.register(
            "butterfly_barrette_bomb",
            () -> new ButterflyBarretteBombBlock(Block.Properties.copy(Blocks.PINK_WOOL)
                    .noOcclusion()
                    .instabreak()
                    .sound(SoundType.METAL)
                    .lightLevel(state -> 4)
                    .noLootTable()
                    .pushReaction(PushReaction.DESTROY))
    );

    public static final RegistryObject<Block> INSTANT_HIGHLY_CONCENTRATED_MEGA_FOG_SPRAY = BLOCKS.register(
            "instant_highly_concentrated_mega_fog_spray",
            () -> new MegaFogSprayBlock(Block.Properties.copy(Blocks.IRON_BLOCK)
                    .noOcclusion()
                    .instabreak()
                    .sound(SoundType.METAL)
                    .pushReaction(PushReaction.DESTROY))
    );

    public static final RegistryObject<Block> GLAM_VANITY_WALL = BLOCKS.register(
            "glam_vanity_wall",
            () -> new GlamVanityWallBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PINK)
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.GLASS))
    );

    public static final RegistryObject<Block> WOOHP_DRESSING_POD = BLOCKS.register(
            "woohp_dressing_pod",
            () -> new WoohpDressingPodBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PINK)
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.GLASS))
    );

    public static final RegistryObject<Block> HACKING_TERMINAL = BLOCKS.register(
            "hacking_terminal",
            () -> new HackingTerminalBlock(
                    Block.Properties.copy(Blocks.IRON_BLOCK).lightLevel(state -> 10).strength(2.5F, 12.0F).sound(SoundType.METAL).noOcclusion()
            )
    );

    public static final RegistryObject<Block> WOOHP_SOFA = BLOCKS.register(
            "woohp_sofa",
            () -> new WoohpSofaBlock(
                    Block.Properties.copy(Blocks.QUARTZ_BLOCK).lightLevel(state -> 3).strength(2.5F, 10.0F).sound(SoundType.WOOL).noOcclusion()
            )
    );

    public static final RegistryObject<Block> WOOHP_FORCE_FIELD = BLOCKS.register(
            "woohp_force_field",
            () -> new WoohpForceFieldBlock(
                    Block.Properties.copy(Blocks.GLASS)
                            .lightLevel(state -> state.getValue(WoohpForceFieldBlock.ACTIVE) ? 10 : 2)
                            .strength(3.0F, 16.0F).sound(SoundType.GLASS).noOcclusion()
            )
    );

    public static final RegistryObject<Block> WOOHP_PANEL_STAIRS = BLOCKS.register(
            "woohp_panel_stairs",
            () -> new StairBlock(() -> WOOHP_PANEL.get().defaultBlockState(),
                    Block.Properties.copy(Blocks.QUARTZ_BLOCK).strength(3.0F, 12.0F).sound(SoundType.METAL))
    );

    public static final RegistryObject<Block> WOOHP_PANEL_SLAB = BLOCKS.register(
            "woohp_panel_slab",
            () -> new SlabBlock(Block.Properties.copy(Blocks.QUARTZ_BLOCK).strength(3.0F, 12.0F).sound(SoundType.METAL))
    );

    public static final RegistryObject<Block> WOOHP_TRIM_SLAB = BLOCKS.register(
            "woohp_trim_slab",
            () -> new SlabBlock(Block.Properties.copy(Blocks.IRON_BLOCK).strength(3.5F, 14.0F).sound(SoundType.METAL))
    );

    public static final RegistryObject<Block> WOOHP_TUBE_PIPE = BLOCKS.register(
            "woohp_tube_pipe",
            () -> new WoohpTubePipeBlock(
                    Block.Properties.copy(Blocks.GLASS).lightLevel(state -> 8).strength(2.0F, 12.0F).sound(SoundType.GLASS).noOcclusion()
            )
    );

    public static final RegistryObject<Block> WOOHP_WORLD_MAP = BLOCKS.register(
            "woohp_world_map",
            () -> new WoohpWallDecorBlock(
                    Block.Properties.copy(Blocks.IRON_BLOCK).lightLevel(state -> 13).strength(2.5F, 12.0F).sound(SoundType.GLASS).noOcclusion(),
                    0.0D, 0.0D, 14.0D, 16.0D, 16.0D, 16.0D
            )
    );

    private ModBlocks() {
    }

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
    }
}
