package com.totallyspies.blockentity;

import com.totallyspies.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Ultra-lightweight marker BlockEntity for the panning WOOHP Security Camera.
 * Zero server tick, zero NBT, zero network sync.
 */
public class WoohpSecurityCameraBlockEntity extends BlockEntity {
    public WoohpSecurityCameraBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WOOHP_SECURITY_CAMERA.get(), pos, state);
    }
}
