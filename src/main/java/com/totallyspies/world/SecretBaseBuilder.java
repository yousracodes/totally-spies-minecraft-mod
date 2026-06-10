package com.totallyspies.world;

import com.totallyspies.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

public final class SecretBaseBuilder {
    private SecretBaseBuilder() {
    }

    public static void create(ServerLevel level, BlockPos origin) {
        BlockPos base = origin.offset(-6, 0, -6);
        for (int x = 0; x < 13; x++) {
            for (int z = 0; z < 13; z++) {
                BlockPos floor = base.offset(x, 0, z);
                level.setBlockAndUpdate(floor, ModBlocks.SECRET_BASE_BLOCK.get().defaultBlockState());
                level.setBlockAndUpdate(floor.above(), Blocks.AIR.defaultBlockState());
                level.setBlockAndUpdate(floor.above(2), Blocks.AIR.defaultBlockState());
                boolean edge = x == 0 || z == 0 || x == 12 || z == 12;
                if (edge) {
                    level.setBlockAndUpdate(floor.above(), Blocks.IRON_BARS.defaultBlockState());
                    level.setBlockAndUpdate(floor.above(2), Blocks.IRON_BARS.defaultBlockState());
                }
            }
        }

        level.setBlockAndUpdate(base.offset(2, 1, 2), ModBlocks.HACKING_TERMINAL.get().defaultBlockState());
        level.setBlockAndUpdate(base.offset(10, 1, 2), ModBlocks.HACKING_TERMINAL.get().defaultBlockState());
        level.setBlockAndUpdate(base.offset(6, 1, 10), ModBlocks.HACKING_TERMINAL.get().defaultBlockState());
    }
}
