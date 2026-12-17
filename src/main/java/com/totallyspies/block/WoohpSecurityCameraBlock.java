package com.totallyspies.block;

import com.totallyspies.blockentity.WoohpSecurityCameraBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Wall-mounted WOOHP Security Camera that smoothly pans and tracks nearby players client-side.
 * Zero server tick, zero network overhead.
 */
public class WoohpSecurityCameraBlock extends WoohpWallDecorBlock implements EntityBlock {
    public WoohpSecurityCameraBlock(Properties properties) {
        super(properties, 4.0D, 8.0D, 9.0D, 12.0D, 15.0D, 16.0D);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WoohpSecurityCameraBlockEntity(pos, state);
    }
}
