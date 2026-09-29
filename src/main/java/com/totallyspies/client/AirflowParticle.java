package com.totallyspies.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.phys.Vec3;

public class AirflowParticle extends TextureSheetParticle {
    private final SpriteSet sprites;
    private final Vec3 swirlRight;
    private final Vec3 swirlUp;
    private final float baseAlpha;
    private final float spinPhase;
    private final float spinSpeed;
    private final double turbulence;

    protected AirflowParticle(ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, SpriteSet sprites) {
        super(level, x, y, z, xSpeed, ySpeed, zSpeed);
        this.sprites = sprites;

        Vec3 forward = new Vec3(xSpeed, ySpeed, zSpeed);
        if (forward.lengthSqr() < 1.0E-5D) {
            forward = new Vec3(0.0D, 0.0D, 1.0D);
        } else {
            forward = forward.normalize();
        }

        Vec3 right = forward.cross(new Vec3(0.0D, 1.0D, 0.0D));
        if (right.lengthSqr() < 1.0E-5D) {
            right = new Vec3(1.0D, 0.0D, 0.0D);
        } else {
            right = right.normalize();
        }

        this.swirlRight = right;
        this.swirlUp = right.cross(forward).normalize();
        this.spinPhase = this.random.nextFloat() * (float) (Math.PI * 2.0D);
        this.spinSpeed = 0.18F + this.random.nextFloat() * 0.22F;
        this.turbulence = 0.0009D + this.random.nextDouble() * 0.0018D;
        this.friction = 0.93F + this.random.nextFloat() * 0.025F;
        this.gravity = 0.0F;
        this.hasPhysics = false;
        this.lifetime = 16 + this.random.nextInt(13);
        this.quadSize = 0.12F + this.random.nextFloat() * 0.14F;
        this.baseAlpha = 0.12F + this.random.nextFloat() * 0.10F;
        this.roll = this.random.nextFloat() * (float) (Math.PI * 2.0D);
        this.oRoll = this.roll;
        this.setColor(0.86F + this.random.nextFloat() * 0.10F, 0.94F + this.random.nextFloat() * 0.05F, 1.0F);
        this.setAlpha(0.0F);
        this.pickSprite(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        double phase = this.spinPhase + this.age * this.spinSpeed;
        double swirlStrength = (1.0D - (double) this.age / (double) this.lifetime) * 0.0038D;
        this.xd += (this.swirlRight.x * Math.cos(phase) + this.swirlUp.x * Math.sin(phase)) * swirlStrength;
        this.yd += (this.swirlRight.y * Math.cos(phase) + this.swirlUp.y * Math.sin(phase)) * swirlStrength;
        this.zd += (this.swirlRight.z * Math.cos(phase) + this.swirlUp.z * Math.sin(phase)) * swirlStrength;
        this.xd += (this.random.nextDouble() - 0.5D) * this.turbulence;
        this.yd += (this.random.nextDouble() - 0.5D) * this.turbulence * 0.65D;
        this.zd += (this.random.nextDouble() - 0.5D) * this.turbulence;
        this.oRoll = this.roll;
        this.roll += 0.018F + this.random.nextFloat() * 0.012F;

        float ageFactor = (float) this.age / (float) this.lifetime;
        float fadeIn = Math.min(1.0F, (float) this.age / 4.0F);
        float fadeOut = 1.0F - ageFactor;
        this.setAlpha(Math.max(0.0F, this.baseAlpha * fadeIn * fadeOut * fadeOut));
        this.setSpriteFromAge(this.sprites);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public AirflowParticle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
            return new AirflowParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, this.sprites);
        }
    }
}
