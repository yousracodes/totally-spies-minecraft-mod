package com.totallyspies.world;

import com.totallyspies.entity.JerryEntity;
import com.totallyspies.registry.ModBlocks;
import com.totallyspies.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public final class WoohpHeadquartersBuilder {
    private static final int ROOM_SIZE = 9;

    private WoohpHeadquartersBuilder() {
    }

    public static void create(ServerLevel level, BlockPos origin) {
        BlockPos base = origin.offset(-4, 0, -4);

        createRoom(level, base, ModBlocks.MISSION_ROOM_BLOCK.get());
        createRoom(level, base.offset(12, 0, 0), ModBlocks.LABORATORY_BLOCK.get());
        createRoom(level, base.offset(0, 0, 12), ModBlocks.TRAINING_ROOM_BLOCK.get());
        createRoom(level, base.offset(12, 0, 12), ModBlocks.JERRY_OFFICE_BLOCK.get());

        spawnJerry(level, base.offset(16, 1, 16));
    }

    private static void createRoom(ServerLevel level, BlockPos corner, Block floorBlock) {
        for (int x = 0; x < ROOM_SIZE; x++) {
            for (int z = 0; z < ROOM_SIZE; z++) {
                BlockPos floorPos = corner.offset(x, 0, z);
                level.setBlockAndUpdate(floorPos, floorBlock.defaultBlockState());
                level.setBlockAndUpdate(floorPos.above(), Blocks.AIR.defaultBlockState());
                level.setBlockAndUpdate(floorPos.above(2), Blocks.AIR.defaultBlockState());

                boolean edge = x == 0 || z == 0 || x == ROOM_SIZE - 1 || z == ROOM_SIZE - 1;
                if (edge) {
                    level.setBlockAndUpdate(floorPos.above(3), Blocks.SMOOTH_QUARTZ.defaultBlockState());
                }
            }
        }
    }

    private static void spawnJerry(ServerLevel level, BlockPos pos) {
        JerryEntity jerry = ModEntities.JERRY.get().spawn(level, pos, MobSpawnType.COMMAND);
        if (jerry != null) {
            jerry.setCustomNameVisible(true);
            jerry.setCustomName(net.minecraft.network.chat.Component.literal("Jerry"));
        }
    }
}
