package com.totallyspies.registry;

import com.totallyspies.TotallySpies;
import com.totallyspies.block.ButterflyBarretteBombBlock;
import com.totallyspies.block.CompowderBlock;
import com.totallyspies.block.FlashlightLightBlock;
import com.totallyspies.block.FreezeSprayBlock;
import com.totallyspies.block.GadgetWorkbenchBlock;
import com.totallyspies.block.JetpackBackpackBlock;
import com.totallyspies.block.LaserLipstickBlock;
import com.totallyspies.block.MissionTerminalBlock;
import com.totallyspies.block.SuitWardrobeBlock;
import com.totallyspies.block.TrainingConsoleBlock;
import com.totallyspies.block.TrackingDeviceBlock;
import com.totallyspies.block.WoohpTubePadBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.GlassBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, TotallySpies.MOD_ID);

    public static final RegistryObject<Block> MISSION_ROOM_BLOCK = BLOCKS.register(
            "mission_room_block",
            () -> new Block(Block.Properties.copy(Blocks.QUARTZ_BLOCK))
    );

    public static final RegistryObject<Block> LABORATORY_BLOCK = BLOCKS.register(
            "laboratory_block",
            () -> new Block(Block.Properties.copy(Blocks.IRON_BLOCK))
    );

    public static final RegistryObject<Block> TRAINING_ROOM_BLOCK = BLOCKS.register(
            "training_room_block",
            () -> new Block(Block.Properties.copy(Blocks.SMOOTH_STONE))
    );

    public static final RegistryObject<Block> JERRY_OFFICE_BLOCK = BLOCKS.register(
            "jerry_office_block",
            () -> new Block(Block.Properties.copy(Blocks.PURPUR_BLOCK))
    );

    public static final RegistryObject<Block> SECRET_BASE_BLOCK = BLOCKS.register(
            "secret_base_block",
            () -> new Block(Block.Properties.copy(Blocks.DEEPSLATE_TILES))
    );

    public static final RegistryObject<Block> HACKING_TERMINAL = BLOCKS.register(
            "hacking_terminal",
            () -> new Block(Block.Properties.copy(Blocks.OBSERVER))
    );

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
            () -> new GlassBlock(Block.Properties.copy(Blocks.GLASS).lightLevel(state -> 7).strength(2.0F, 12.0F).noOcclusion())
    );

    public static final RegistryObject<Block> WOOHP_TUBE_PAD = BLOCKS.register(
            "woohp_tube_pad",
            () -> new WoohpTubePadBlock(Block.Properties.copy(Blocks.IRON_BLOCK).lightLevel(state -> 10).strength(3.0F, 12.0F).sound(SoundType.METAL))
    );

    public static final RegistryObject<Block> MISSION_TERMINAL = BLOCKS.register(
            "mission_terminal",
            () -> new MissionTerminalBlock(Block.Properties.copy(Blocks.IRON_BLOCK).lightLevel(state -> 8).strength(3.0F, 12.0F).sound(SoundType.METAL))
    );

    public static final RegistryObject<Block> GADGET_WORKBENCH = BLOCKS.register(
            "gadget_workbench",
            () -> new GadgetWorkbenchBlock(Block.Properties.copy(Blocks.IRON_BLOCK).lightLevel(state -> 5).strength(3.0F, 12.0F).sound(SoundType.METAL))
    );

    public static final RegistryObject<Block> SUIT_WARDROBE = BLOCKS.register(
            "suit_wardrobe",
            () -> new SuitWardrobeBlock(Block.Properties.copy(Blocks.QUARTZ_BLOCK).lightLevel(state -> 5).strength(3.0F, 12.0F).sound(SoundType.METAL))
    );

    public static final RegistryObject<Block> TRAINING_CONSOLE = BLOCKS.register(
            "training_console",
            () -> new TrainingConsoleBlock(Block.Properties.copy(Blocks.IRON_BLOCK).lightLevel(state -> 8).strength(3.0F, 12.0F).sound(SoundType.METAL))
    );

    public static final RegistryObject<Block> TROPHY_PEDESTAL = BLOCKS.register(
            "trophy_pedestal",
            () -> new Block(Block.Properties.copy(Blocks.QUARTZ_BLOCK).lightLevel(state -> 4).strength(3.0F, 12.0F).sound(SoundType.METAL))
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

    private ModBlocks() {
    }

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
    }
}
