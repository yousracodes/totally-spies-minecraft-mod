package com.totallyspies.submarine.client;

import com.totallyspies.submarine.JetEntity;
import com.totallyspies.submarine.math.SubFrame;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** Engine sound and a light sparkle trail: two particles a tick at most, and only near the player. */
public final class JetClientFx {
    private static final DustParticleOptions[] SPARKLES = {
            dust(1.0F, 0.35F, 0.68F), dust(0.78F, 0.60F, 1.0F), dust(0.45F, 0.80F, 1.0F),
            dust(1.0F, 0.35F, 0.42F), dust(0.36F, 0.90F, 0.50F), dust(1.0F, 0.84F, 0.30F)};
    private static final double RANGE_SQR = 96 * 96, WING_X = 9.4, WING_Y = 2.6, WING_Z = -9.0;

    private JetClientFx() {}

    private static DustParticleOptions dust(float r, float g, float b) { return new DustParticleOptions(new Vector3f(r, g, b), 1.8F); }

    public static void tick(JetEntity jet) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.distanceToSqr(jet) > RANGE_SQR) return;
        if (jet.isAirborne() && !jet.engineSoundPlaying) {
            jet.engineSoundPlaying = true;
            mc.getSoundManager().play(new EngineSound(jet));
        }
        if (!jet.isAirborne() || jet.throttle() < 0.4F) return;
        SubFrame f = jet.frame();
        for (int side = -1; side <= 1; side += 2)
            jet.level().addParticle(SPARKLES[jet.skin()], f.worldX(side * WING_X, WING_Z), f.worldY(WING_Y), f.worldZ(side * WING_X, WING_Z), 0, 0, 0);
    }

    /** One loop per jet that rises with the throttle and stops on landing. */
    private static final class EngineSound extends AbstractTickableSoundInstance {
        private final JetEntity jet;

        EngineSound(JetEntity jet) {
            super(SoundEvents.ELYTRA_FLYING, SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
            this.jet = jet;
            looping = true;
            delay = 0;
            volume = 0.05F;
            follow();
        }

        private void follow() { x = jet.getX(); y = jet.getY(); z = jet.getZ(); }

        @Override public boolean canStartSilent() { return true; }

        @Override
        public void tick() {
            Minecraft mc = Minecraft.getInstance();
            if (jet.isRemoved() || !jet.isAirborne() || mc.player == null || mc.player.distanceToSqr(jet) > RANGE_SQR) {
                jet.engineSoundPlaying = false;
                stop();
                return;
            }
            follow();
            float thrust = Mth.abs(jet.throttle());
            volume = 0.08F + thrust * 0.35F;
            pitch = 0.7F + thrust * 0.5F;
        }
    }
}
