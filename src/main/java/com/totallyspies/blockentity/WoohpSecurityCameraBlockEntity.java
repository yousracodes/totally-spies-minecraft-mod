package com.totallyspies.blockentity;

import com.totallyspies.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

// Just a marker BE so the BER can render the panning camera head (no ticking needed).
public class WoohpSecurityCameraBlockEntity extends BlockEntity {
    public WoohpSecurityCameraBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WOOHP_SECURITY_CAMERA.get(), pos, state);
    }
}
