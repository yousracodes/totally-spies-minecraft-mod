package com.totallyspies.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Plush futuristic WOOHP Briefing Sofa (sittable via WoohpSeatEntity).
 * Replaces vanilla quartz stairs in Jerry's Briefing Area and executive lounges.
 */
public class WoohpSofaBlock extends WoohpLoungeChairBlock {
    private static final VoxelShape SHAPE = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 14.0D, 16.0D);

    public WoohpSofaBlock(Properties properties) {
        super(properties, SHAPE);
    }
}
