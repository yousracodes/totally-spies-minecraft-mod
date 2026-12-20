package com.totallyspies.mixin.client;

import com.totallyspies.submarine.SubmarineCollision;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.levelgen.Heightmap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Raises the rain/snow occlusion heightmap over any Spy Submarine HQ hull so rain streaks,
 * snow, and splash particles stop at the submarine's roof instead of falling through the cabin.
 */
@Mixin(LevelRenderer.class)
public abstract class SubmarineRainMixin {
    @Redirect(
            method = "renderSnowAndRain",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;getHeight(Lnet/minecraft/world/level/levelgen/Heightmap$Types;II)I"
            )
    )
    private int totallyspies$blockRainInSubmarine(Level level, Heightmap.Types type, int x, int z) {
        int h = level.getHeight(type, x, z);
        return SubmarineCollision.rainBlockHeight(level, x, z, h);
    }

    @Redirect(
            method = "tickRain",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/LevelReader;getHeightmapPos(Lnet/minecraft/world/level/levelgen/Heightmap$Types;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/core/BlockPos;"
            )
    )
    private BlockPos totallyspies$blockRainSplashesInSubmarine(LevelReader reader, Heightmap.Types type, BlockPos origin) {
        BlockPos pos = reader.getHeightmapPos(type, origin);
        if (reader instanceof Level level) {
            int h = SubmarineCollision.rainBlockHeight(level, pos.getX(), pos.getZ(), pos.getY());
            if (h > pos.getY()) return new BlockPos(pos.getX(), h, pos.getZ());
        }
        return pos;
    }
}
