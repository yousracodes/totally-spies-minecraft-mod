package com.totallyspies.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

/**
 * Large, dense, billowy volumetric smoke-fog particle for the Instant Highly Concentrated Mega Fog Spray.
 */
public final class MegaFogParticle extends TextureSheetParticle {
    private final float baseAlpha;
    private final float baseQuadSize;
    private final float spinSpeed;

    protected MegaFogParticle(
            ClientLevel level,
            double x,
            double y,
            double z,
            double xSpeed,
            double ySpeed,
            double zSpeed,
            SpriteSet sprites
    ) {
        super(level, x, y, z, xSpeed, ySpeed, zSpeed);
        this.friction = 0.90F;
        this.gravity = -0.002F;
        this.hasPhysics = false;
        this.lifetime = 48 + this.random.nextInt(32);
        this.baseQuadSize = 1.05F + this.random.nextFloat() * 0.75F;
        this.quadSize = this.baseQuadSize * 0.45F;
        this.baseAlpha = 0.72F + this.random.nextFloat() * 0.22F;
        this.roll = this.random.nextFloat() * (float) (Math.PI * 2.0D);
        this.oRoll = this.roll;
        this.spinSpeed = (this.random.nextFloat() - 0.5F) * 0.035F;

        float tint = 0.84F + this.random.nextFloat() * 0.14F;
        this.setColor(tint * 0.95F, tint * 0.97F, Math.min(1.0F, tint * 1.04F));
        this.setAlpha(0.0F);
        this.pickSprite(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        this.oRoll = this.roll;
        this.roll += this.spinSpeed;

        this.xd += (this.random.nextDouble() - 0.5D) * 0.0022D;
        this.yd += (this.random.nextDouble() - 0.42D) * 0.0014D;
        this.zd += (this.random.nextDouble() - 0.5D) * 0.0022D;

        float progress = (float) this.age / (float) this.lifetime;
        // Billow outward rapidly then expand gently
        float sizeScale = progress < 0.18F
                ? 0.45F + (progress / 0.18F) * 0.65F
                : 1.10F + (progress - 0.18F) * 0.45F;
        this.quadSize = this.baseQuadSize * sizeScale;

        float fadeIn = Math.min(1.0F, (float) this.age / 5.0F);
        float fadeOut = Math.max(0.0F, 1.0F - progress);
        float alpha = this.baseAlpha * fadeIn * (float) Math.pow(fadeOut, 1.25D);
        this.setAlpha(Math.max(0.0F, Math.min(1.0F, alpha)));
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static final class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public MegaFogParticle createParticle(
                SimpleParticleType type,
                ClientLevel level,
                double x,
                double y,
                double z,
                double xSpeed,
                double ySpeed,
                double zSpeed
        ) {
            return new MegaFogParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, this.sprites);
        }
    }
}
