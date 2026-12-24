package com.totallyspies.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public final class SecretBaseBuilder {
    private SecretBaseBuilder() {
    }

    public static void create(ServerLevel level, BlockPos origin) {
        BlockPos base = origin.offset(-6, 0, -6);
        for (int x = 0; x < 13; x++) {
            for (int z = 0; z < 13; z++) {
                BlockPos floor = base.offset(x, 0, z);
                level.setBlock(floor, Blocks.DEEPSLATE_TILES.defaultBlockState(), Block.UPDATE_CLIENTS);
                level.setBlock(floor.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                level.setBlock(floor.above(2), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                boolean edge = x == 0 || z == 0 || x == 12 || z == 12;
                if (edge) {
                    level.setBlock(floor.above(), Blocks.IRON_BARS.defaultBlockState(), Block.UPDATE_CLIENTS);
                    level.setBlock(floor.above(2), Blocks.IRON_BARS.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }

        level.setBlock(base.offset(2, 1, 2), Blocks.OBSERVER.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(base.offset(10, 1, 2), Blocks.OBSERVER.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(base.offset(6, 1, 10), Blocks.OBSERVER.defaultBlockState(), Block.UPDATE_CLIENTS);
    }
}
