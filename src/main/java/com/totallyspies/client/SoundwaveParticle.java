package com.totallyspies.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** One animated quad represents an entire soundwave ring. */
public final class SoundwaveParticle extends TextureSheetParticle {
    private static final int FULL_BRIGHT = 0xF000F0;
    private final Vec3 ringRight;
    private final Vec3 ringUp;

    private SoundwaveParticle(ClientLevel level, double x, double y, double z,
                              double xSpeed, double ySpeed, double zSpeed, SpriteSet sprites) {
        super(level, x, y, z, xSpeed, ySpeed, zSpeed);

        Vec3 forward = new Vec3(xSpeed, ySpeed, zSpeed);
        double speed = forward.length();
        forward = speed < 1.0E-5D ? new Vec3(0.0D, 0.0D, 1.0D) : forward.scale(1.0D / speed);
        Vec3 right = forward.cross(new Vec3(0.0D, 1.0D, 0.0D));
        if (right.lengthSqr() < 1.0E-5D) {
            right = new Vec3(1.0D, 0.0D, 0.0D);
        } else {
            right = right.normalize();
        }

        this.ringRight = right;
        this.ringUp = right.cross(forward).normalize();
        // The vanilla particle constructor adds random drift; soundwaves must remain axial.
        this.setParticleSpeed(xSpeed, ySpeed, zSpeed);
        this.hasPhysics = false;
        this.gravity = 0.0F;
        this.friction = 1.0F;
        this.lifetime = 11;
        this.quadSize = 1.0F;
        this.pickSprite(sprites);

        int variant = Mth.floor(speed * 100.0D) & 1;
        if (variant == 0) {
            this.setColor(1.0F, 0.22F, 0.78F);
        } else {
            this.setColor(0.20F, 0.82F, 1.0F);
        }
        this.setAlpha(0.78F);
    }

    @Override
    public void tick() {
        super.tick();
        float progress = (float) this.age / (float) this.lifetime;
        this.setAlpha(0.78F * (1.0F - progress) * (1.0F - progress * 0.30F));
    }

    @Override
    public float getQuadSize(float partialTick) {
        float progress = Mth.clamp((this.age + partialTick) / (float) this.lifetime, 0.0F, 1.0F);
        return Mth.lerp(progress, 0.42F, 2.05F);
    }

    @Override
    public void render(VertexConsumer consumer, Camera camera, float partialTick) {
        Vec3 cameraPosition = camera.getPosition();
        float centerX = (float) (Mth.lerp(partialTick, this.xo, this.x) - cameraPosition.x);
        float centerY = (float) (Mth.lerp(partialTick, this.yo, this.y) - cameraPosition.y);
        float centerZ = (float) (Mth.lerp(partialTick, this.zo, this.z) - cameraPosition.z);
        float radius = getQuadSize(partialTick);

        Vector3f right = new Vector3f((float) this.ringRight.x, (float) this.ringRight.y, (float) this.ringRight.z)
                .mul(radius);
        Vector3f up = new Vector3f((float) this.ringUp.x, (float) this.ringUp.y, (float) this.ringUp.z)
                .mul(radius);
        Vector3f[] corners = {
                new Vector3f(centerX, centerY, centerZ).sub(right).sub(up),
                new Vector3f(centerX, centerY, centerZ).sub(right).add(up),
                new Vector3f(centerX, centerY, centerZ).add(right).add(up),
                new Vector3f(centerX, centerY, centerZ).add(right).sub(up)
        };

        float u0 = getU0();
        float u1 = getU1();
        float v0 = getV0();
        float v1 = getV1();
        addVertex(consumer, corners[0], u1, v1);
        addVertex(consumer, corners[1], u1, v0);
        addVertex(consumer, corners[2], u0, v0);
        addVertex(consumer, corners[3], u0, v1);

        // Particle sheets may cull back faces depending on the active render state.
        // Submit the reverse face so the ring is visible to both the shooter and observers.
        addVertex(consumer, corners[3], u0, v1);
        addVertex(consumer, corners[2], u0, v0);
        addVertex(consumer, corners[1], u1, v0);
        addVertex(consumer, corners[0], u1, v1);
    }

    private void addVertex(VertexConsumer consumer, Vector3f position, float u, float v) {
        consumer.vertex(position.x, position.y, position.z)
                .uv(u, v)
                .color(this.rCol, this.gCol, this.bCol, this.alpha)
                .uv2(FULL_BRIGHT)
                .endVertex();
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    public boolean shouldCull() {
        // The ring grows far outside the particle's tiny default bounding box.
        return false;
    }

    public static final class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public SoundwaveParticle createParticle(SimpleParticleType type, ClientLevel level,
                                                double x, double y, double z,
                                                double xSpeed, double ySpeed, double zSpeed) {
            return new SoundwaveParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, this.sprites);
        }
    }
}
