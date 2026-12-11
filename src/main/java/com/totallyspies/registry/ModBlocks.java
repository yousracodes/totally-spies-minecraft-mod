package com.totallyspies.registry;

import com.totallyspies.TotallySpies;
import com.totallyspies.block.FlashlightLightBlock;
import com.totallyspies.block.FreezeSprayBlock;
import com.totallyspies.block.JetpackBackpackBlock;
import com.totallyspies.block.LaserLipstickBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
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

    private ModBlocks() {
    }

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
    }
}
