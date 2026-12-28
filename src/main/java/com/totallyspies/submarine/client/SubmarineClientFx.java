package com.totallyspies.submarine.client;

import com.totallyspies.submarine.SubmarineConfig;
import com.totallyspies.submarine.SubmarineEntity;
import com.totallyspies.submarine.math.SubFrame;
import net.minecraft.core.particles.ParticleTypes;

/** Cheap client effects: at most 2 bubble particles every other tick while the thrusters push. */
public final class SubmarineClientFx {
    private SubmarineClientFx() {}

    public static void tick(SubmarineEntity sub) {
        SubFrame f = sub.frame();
        if (sub.hasFuelVisual() && sub.tickCount % 5 == 0) {
            // embers at the mouth of the heart furnace
            double lx = -2.44, ly = 1.45, lz = -0.25 + (sub.level().getRandom().nextDouble() - 0.5) * 0.6;
            sub.level().addParticle(ParticleTypes.SMALL_FLAME, f.worldX(lx, lz), f.worldY(ly), f.worldZ(lx, lz), 0, 0, 0);
        }
        if (!SubmarineConfig.BUBBLES.get() || sub.tickCount % 2 != 0) return;
        float throttle = sub.throttle();
        if (Math.abs(throttle) < 0.05F || !sub.syncedInWater() || sub.thrusterDeploy < 0.9F) return;
        double back = throttle > 0 ? -1 : 1;
        double[] dir = f.dirToWorld(0, back * 0.15 * Math.abs(throttle));
        for (int side = -1; side <= 1; side += 2) {
            double lx = side * (4.5 + sub.thrusterDeploy), lz = -6.0 - 0.25 * sub.thrusterDeploy;
            sub.level().addParticle(ParticleTypes.BUBBLE, f.worldX(lx, lz) + (sub.level().getRandom().nextDouble() - 0.5) * 0.6,
                    f.worldY(2.375) + (sub.level().getRandom().nextDouble() - 0.5) * 0.6, f.worldZ(lx, lz), dir[0], 0.02, dir[1]);
        }
    }
}
