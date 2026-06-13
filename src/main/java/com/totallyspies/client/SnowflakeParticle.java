package com.totallyspies.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

public class SnowflakeParticle extends TextureSheetParticle {
    private final SpriteSet sprites;
    private final float baseAlpha;

    protected SnowflakeParticle(ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, SpriteSet sprites) {
        super(level, x, y, z, xSpeed, ySpeed, zSpeed);
        this.sprites = sprites;
        double speedSqr = xSpeed * xSpeed + ySpeed * ySpeed + zSpeed * zSpeed;
        if (speedSqr < 0.00014D) {
            this.friction = 0.76F + this.random.nextFloat() * 0.05F;
            this.lifetime = 45 + this.random.nextInt(16);
            this.quadSize = 0.78F + this.random.nextFloat() * 0.24F;
            this.baseAlpha = 0.42F + this.random.nextFloat() * 0.16F;
        } else if (speedSqr < 0.0009D) {
            this.friction = 0.73F + this.random.nextFloat() * 0.06F;
            this.lifetime = 34 + this.random.nextInt(19);
            this.quadSize = 0.56F + this.random.nextFloat() * 0.26F;
            this.baseAlpha = 0.55F + this.random.nextFloat() * 0.2F;
        } else {
            this.friction = 0.70F + this.random.nextFloat() * 0.06F;
            this.lifetime = 25 + this.random.nextInt(15);
            this.quadSize = 0.40F + this.random.nextFloat() * 0.22F;
            this.baseAlpha = 0.68F + this.random.nextFloat() * 0.2F;
        }
        this.gravity = 0.001F;
        this.hasPhysics = false;
        this.setColor(0.82F + this.random.nextFloat() * 0.12F, 0.93F + this.random.nextFloat() * 0.07F, 1.0F);
        this.setAlpha(0.0F);
        this.pickSprite(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        this.xd += (this.random.nextDouble() - 0.5D) * 0.0018D;
        this.yd += (this.random.nextDouble() - 0.42D) * 0.0012D;
        this.zd += (this.random.nextDouble() - 0.5D) * 0.0018D;
        if (this.age > this.lifetime / 2) {
            this.yd -= 0.00045D;
        }
        float fadeIn = Math.min(1.0F, (float) this.age / 5.0F);
        float fadeOut = 1.0F - (float) this.age / (float) this.lifetime;
        float alpha = this.baseAlpha * fadeIn * fadeOut * fadeOut;
        this.setAlpha(Math.max(0.0F, Math.min(1.0F, alpha)));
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
        public SnowflakeParticle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
            return new SnowflakeParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, this.sprites);
        }
    }
}
