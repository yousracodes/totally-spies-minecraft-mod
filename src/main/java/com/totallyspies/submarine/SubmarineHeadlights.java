package com.totallyspies.submarine;

import com.totallyspies.gadget.FlashlightRingEvents;
import com.totallyspies.submarine.math.SubFrame;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import javax.annotation.Nullable;

/**
 * Real light for the headlights: a few invisible light blocks (the Flashlight Ring's) kept ahead of the bow, so the
 * sea floor and walls in front are actually lit for everyone. Blocks that lose their submarine (crash, chunk unload)
 * remove themselves through the light block's own scheduled check.
 */
public final class SubmarineHeadlights {
    /** Local x, y, z each lamp aims for, for a lamp at START_Y, START_Z (shifted along for hulls with lamps elsewhere). Level 15 light fades over 14 blocks, so the pools overlap to ~40 blocks. */
    private static final double[][] AIM = {{0, 0.8, 9}, {0, 0, 19}, {-6, -1, 29}, {6, -1, 29}};
    private static final double START_Y = 1.125, START_Z = 5.75, STEP = 0.5;
    /** A lamp stays put until its aim has moved this far: every move costs a light update and chunk rebuilds. */
    private static final double MOVE_DIST_SQR = 3.5 * 3.5;

    private static final double MAX_LIT_SPEED = 0.85;

    private final BlockPos[] lamps = new BlockPos[AIM.length];

    /** Updates one lamp per tick, which spreads the relighting work out. */
    void tick(SubmarineEntity sub) {
        ServerLevel level = (ServerLevel) sub.level();
        // Above this speed the pools would be relit several times a second for terrain that is already gone.
        if (!sub.lightsOn() || !SubmarineConfig.headlightsLightWorld() || sub.serverSpeed() > MAX_LIT_SPEED) {
            clear(level);
            return;
        }
        int i = sub.tickCount % AIM.length;
        BlockPos target = aim(level, sub.frame(), AIM[i], sub.shape().lampY - START_Y, sub.shape().lampZ - START_Z);
        BlockPos old = lamps[i];
        if (old != null && target != null && old.distSqr(target) < MOVE_DIST_SQR && FlashlightRingEvents.placeLight(level, old)) return;
        lamps[i] = target != null && FlashlightRingEvents.placeLight(level, target) ? target : null;   // new one first: no flicker
        if (old != null) release(level, old);
    }

    void clear(ServerLevel level) {
        for (int i = 0; i < lamps.length; i++) {
            BlockPos old = lamps[i];
            if (old == null) continue;
            lamps[i] = null;
            release(level, old);
        }
    }

    private boolean holds(BlockPos pos) {
        for (BlockPos p : lamps) if (pos.equals(p)) return true;
        return false;
    }

    /** True if any submarine in the level still uses this light block. */
    public static boolean isTracked(ServerLevel level, BlockPos pos) {
        for (SubmarineEntity sub : SubmarineTracker.all(level)) if (!sub.isRemoved() && sub.headlights().holds(pos)) return true;
        return false;
    }

    private void release(ServerLevel level, BlockPos pos) {
        if (!holds(pos)) FlashlightRingEvents.removeUntrackedLight(level, pos);
    }

    /** Walks from the bow towards the aim point; returns the last cell that can hold a light before solid terrain. */
    @Nullable
    private static BlockPos aim(ServerLevel level, SubFrame f, double[] to, double offY, double offZ) {
        double dx = to[0], dy = to[1] - START_Y, dz = to[2] - START_Z;
        int steps = (int) Math.ceil(Math.sqrt(dx * dx + dy * dy + dz * dz) / STEP);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        BlockPos last = null;
        for (int s = 0; s <= steps; s++) {
            double t = (double) s / steps, lx = dx * t, lz = offZ + START_Z + dz * t;
            p.set(f.worldX(lx, lz), f.worldY(offY + START_Y + dy * t), f.worldZ(lx, lz));
            if (last != null && last.equals(p)) continue;
            if (!level.isLoaded(p) || level.getBlockState(p).isSolidRender(level, p)) break;
            if (FlashlightRingEvents.canHostLight(level, p)) last = p.immutable();
        }
        return last;
    }
}
