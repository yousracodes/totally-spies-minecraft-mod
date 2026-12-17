package com.totallyspies.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.GlassBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Pneumatic transport tube glass with ultra-sparse client-only upward glowing particles.
 * Zero BlockEntity, zero server cost.
 */
public class WoohpTubeGlassBlock extends GlassBlock {
    public WoohpTubeGlassBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(28) == 0) {
            level.addParticle(ParticleTypes.END_ROD,
                    pos.getX() + 0.5D + (random.nextDouble() - 0.5D) * 0.45D,
                    pos.getY() + 0.15D,
                    pos.getZ() + 0.5D + (random.nextDouble() - 0.5D) * 0.45D,
                    0.0D, 0.09D, 0.0D);
        }
    }
}
