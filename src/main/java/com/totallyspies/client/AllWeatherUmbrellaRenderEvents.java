package com.totallyspies.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import com.totallyspies.TotallySpies;
import com.totallyspies.item.AllWeatherUmbrellaItem;
import com.totallyspies.network.UmbrellaImpactPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Multi-stage visual animation renderer for the All-Weather Umbrella:
 * 1. Canopy Burst (flat glowing pink energy disc fanning from the emitter tip)
 * 2. Wavy Curtain Cascade (scalloped translucent dome sweeping down to the ground)
 * 3. Full Spherical Barrier (Fresnel-lit rosy-pink sphere + bright glowing base ring)
 * 4. Impact Ripple Rings & Energy Pulse Shockwave (white-hot rings flush on the sphere)
 * 5. Smooth first-person overhead raise pose when deployed
 */
@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class AllWeatherUmbrellaRenderEvents {
    private static final int LAT_RINGS = 22;
    private static final int LON_SEGMENTS = 36;
    private static final float CANOPY_PHASE_END = 0.38F;
    private static final float DEPLOY_STEP = 1.0F / AllWeatherUmbrellaItem.DEPLOY_TICKS;
    private static final float RETRACT_STEP = 1.0F / 7.0F;

    private static final Map<Integer, UmbrellaVisualState> VISUAL_STATES = new HashMap<>();

    private AllWeatherUmbrellaRenderEvents() {
    }

    public static void recordImpact(int holderEntityId, float dirX, float dirY, float dirZ, byte kind) {
        UmbrellaVisualState state = VISUAL_STATES.computeIfAbsent(holderEntityId, id -> new UmbrellaVisualState());
        Vec3 dir = new Vec3(dirX, dirY, dirZ);
        Vec3 normal = dir.lengthSqr() > 1.0E-5D ? dir.normalize() : new Vec3(0.0D, 1.0D, 0.0D);
        float duration = (kind == UmbrellaImpactPacket.KIND_PULSE
                || kind == UmbrellaImpactPacket.KIND_EXPLOSION
                || kind == UmbrellaImpactPacket.KIND_LIGHTNING) ? 0.80F : 0.58F;
        state.ripples.add(new ImpactRipple(normal, System.currentTimeMillis(), kind, duration));
        if (state.ripples.size() > 10) {
            state.ripples.remove(0);
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null) {
            VISUAL_STATES.clear();
            return;
        }

        // Ensure every active player has a tracked visual state
        for (Player player : level.players()) {
            if (AllWeatherUmbrellaItem.isBarrierActive(player)) {
                VISUAL_STATES.computeIfAbsent(player.getId(), id -> new UmbrellaVisualState());
            }
        }

        long now = System.currentTimeMillis();
        Iterator<Map.Entry<Integer, UmbrellaVisualState>> iterator = VISUAL_STATES.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Integer, UmbrellaVisualState> entry = iterator.next();
            UmbrellaVisualState state = entry.getValue();
            Entity entity = level.getEntity(entry.getKey());
            boolean active = entity instanceof LivingEntity living && AllWeatherUmbrellaItem.isBarrierActive(living);

            state.prevDeploy = state.deploy;
            if (active) {
                state.deploy = Math.min(1.0F, state.deploy + DEPLOY_STEP);
            } else {
                state.deploy = Math.max(0.0F, state.deploy - RETRACT_STEP);
            }

            state.ripples.removeIf(r -> (now - r.startMillis) / 1000.0F >= r.durationSec);

            if (!active && state.deploy <= 0.001F && state.prevDeploy <= 0.001F && state.ripples.isEmpty()) {
                iterator.remove();
            }
        }
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof AllWeatherUmbrellaItem)) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null) {
            return;
        }
        UmbrellaVisualState state = VISUAL_STATES.get(player.getId());
        if (state == null) {
            return;
        }

        float deploy = Mth.lerp(event.getPartialTick(), state.prevDeploy, state.deploy);
        if (deploy <= 0.001F) {
            return;
        }

        float eased = smoothstep(deploy);
        float time = (player.tickCount + event.getPartialTick()) / 20.0F;
        InteractionHand hand = event.getHand();
        HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        float sideSign = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;

        // Smoothly raise the pink rod aloft with a subtle energetic hum
        float hum = Mth.sin(time * 9.0F) * 0.008F * eased;
        PoseStack poseStack = event.getPoseStack();
        poseStack.translate(-sideSign * 0.08F * eased, 0.22F * eased + hum, -0.05F * eased);
        poseStack.mulPose(Axis.XP.rotationDegrees(-14.0F * eased));
        poseStack.mulPose(Axis.ZP.rotationDegrees(sideSign * 10.0F * eased));
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        if (VISUAL_STATES.isEmpty()) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null) {
            return;
        }

        float partialTick = event.getPartialTick();
        Vec3 cameraPos = minecraft.gameRenderer.getMainCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        long nowMillis = System.currentTimeMillis();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        for (Map.Entry<Integer, UmbrellaVisualState> entry : VISUAL_STATES.entrySet()) {
            Entity entity = level.getEntity(entry.getKey());
            if (!(entity instanceof LivingEntity holder) || !holder.isAlive()) {
                continue;
            }
            UmbrellaVisualState state = entry.getValue();
            float deploy = Mth.lerp(partialTick, state.prevDeploy, state.deploy);
            if (deploy <= 0.001F && state.ripples.isEmpty()) {
                continue;
            }

            Vec3 center = AllWeatherUmbrellaItem.getBarrierCenter(holder, partialTick);
            Vec3 relToCam = cameraPos.subtract(center);
            float timeSeconds = (holder.tickCount + partialTick) / 20.0F;
            boolean isFirstPersonSelf = holder == minecraft.player && minecraft.options.getCameraType().isFirstPerson();

            // Low-durability warning flicker
            float flicker = 1.0F;
            ItemStack activeStack = AllWeatherUmbrellaItem.getActiveStack(holder);
            if (!activeStack.isEmpty() && activeStack.isDamageableItem()) {
                float remainingRatio = 1.0F - (activeStack.getDamageValue() / (float) activeStack.getMaxDamage());
                if (remainingRatio < 0.15F) {
                    flicker = 0.65F + 0.35F * Mth.sin(timeSeconds * 28.0F);
                }
            }

            poseStack.pushPose();
            poseStack.translate(center.x - cameraPos.x, center.y - cameraPos.y, center.z - cameraPos.z);
            Matrix4f matrix = poseStack.last().pose();

            float baseRadius = (float) AllWeatherUmbrellaItem.BARRIER_RADIUS;
            float breathing = 1.0F + Mth.sin(timeSeconds * 2.4F) * 0.012F;
            float radius = baseRadius * breathing;

            if (deploy > 0.001F) {
                if (deploy < CANOPY_PHASE_END) {
                    // STAGE 1: Canopy Burst (glowing pink umbrella disc shooting out from the rod tip)
                    float canopyT = smoothstep(deploy / CANOPY_PHASE_END);
                    renderCanopyBurst(matrix, canopyT, radius, timeSeconds, isFirstPersonSelf, flicker);
                } else {
                    // STAGE 2 & 3: Wavy Curtain Cascade -> Full Spherical Barrier
                    float curtainT = smoothstep((deploy - CANOPY_PHASE_END) / (1.0F - CANOPY_PHASE_END));
                    renderSphericalBarrier(matrix, radius, curtainT, timeSeconds, relToCam, isFirstPersonSelf, flicker);

                    if (curtainT > 0.72F) {
                        float ringAlpha = smoothstep((curtainT - 0.72F) / 0.28F) * flicker;
                        float feetOffsetY = -(holder.getBbHeight() * 0.50F);
                        renderGroundGlowRing(matrix, radius, feetOffsetY, timeSeconds, ringAlpha, isFirstPersonSelf);
                    }
                }
            }

            // STAGE 4: Impact Ripple Rings & Energy Pulse Shockwave
            for (ImpactRipple ripple : state.ripples) {
                float age = (nowMillis - ripple.startMillis) / 1000.0F;
                float t = Mth.clamp(age / ripple.durationSec, 0.0F, 1.0F);
                if (ripple.kind == UmbrellaImpactPacket.KIND_PULSE) {
                    renderPulseShockwave(matrix, baseRadius, t);
                } else {
                    renderImpactRipple(matrix, radius + 0.03F, ripple.normal, t, ripple.kind);
                }
            }

            poseStack.popPose();
        }

        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    /**
     * Stage 1: Wide, slightly arched glowing pink energy umbrella canopy bursting outward from the emitter tip.
     */
    private static void renderCanopyBurst(Matrix4f matrix, float t, float maxRadius,
                                          float time, boolean isFirstPerson, float flicker) {
        float discRadius = Mth.lerp(t, 0.25F, maxRadius * 0.96F);
        float apexY = Mth.lerp(t, 1.35F, maxRadius * 0.92F);
        float droop = Mth.lerp(t, 0.15F, 0.72F);
        float alphaScale = (isFirstPerson ? 0.65F : 1.0F) * flicker;

        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        buffer.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);

        int rings = 5;
        for (int r = 0; r < rings; r++) {
            float r0 = (r / (float) rings) * discRadius;
            float r1 = ((r + 1) / (float) rings) * discRadius;
            float f0 = r / (float) rings;
            float f1 = (r + 1) / (float) rings;

            float y0 = apexY - f0 * f0 * droop;
            float y1 = apexY - f1 * f1 * droop;

            float a0 = Mth.lerp(f0, 0.62F, 0.28F) * alphaScale;
            float a1 = Mth.lerp(f1, 0.62F, 0.55F) * alphaScale;

            float red0 = 1.0F, grn0 = Mth.lerp(f0, 0.82F, 0.45F), blu0 = Mth.lerp(f0, 0.94F, 0.78F);
            float red1 = 1.0F, grn1 = Mth.lerp(f1, 0.82F, 0.70F), blu1 = Mth.lerp(f1, 0.94F, 0.90F);

            for (int s = 0; s < LON_SEGMENTS; s++) {
                float phi0 = (s / (float) LON_SEGMENTS) * Mth.TWO_PI + time * 2.2F;
                float phi1 = ((s + 1) / (float) LON_SEGMENTS) * Mth.TWO_PI + time * 2.2F;

                float x00 = Mth.cos(phi0) * r0, z00 = Mth.sin(phi0) * r0;
                float x01 = Mth.cos(phi1) * r0, z01 = Mth.sin(phi1) * r0;
                float x10 = Mth.cos(phi0) * r1, z10 = Mth.sin(phi0) * r1;
                float x11 = Mth.cos(phi1) * r1, z11 = Mth.sin(phi1) * r1;

                addQuadAsTriangles(buffer, matrix,
                        x00, y0, z00, red0, grn0, blu0, a0,
                        x01, y0, z01, red0, grn0, blu0, a0,
                        x11, y1, z11, red1, grn1, blu1, a1,
                        x10, y1, z10, red1, grn1, blu1, a1);
            }
        }
        tesselator.end();
    }

    /**
     * Stage 2 & 3: Translucent rosy-pink spherical dome with Fresnel-like rim glow,
     * animated energy shimmer, and a scalloped wavy descending hem during Stage 2.
     */
    private static void renderSphericalBarrier(Matrix4f matrix, float radius, float curtainT,
                                               float time, Vec3 relToCam, boolean isFirstPerson, float flicker) {
        float maxTheta = Mth.lerp(curtainT, 0.30F * Mth.PI, Mth.PI);
        float waveAmp = (1.0F - curtainT) * 0.16F;
        Vec3 camDir = relToCam.lengthSqr() > 1.0E-5D ? relToCam.normalize() : new Vec3(0.0D, 0.0D, 1.0D);

        // Keep center very clear in first-person while keeping edges lush rosy-pink
        float baseAlpha = isFirstPerson ? 0.11F : 0.22F;
        float rimBoost = isFirstPerson ? 0.24F : 0.34F;

        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        buffer.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);

        float[] c00 = new float[4];
        float[] c01 = new float[4];
        float[] c10 = new float[4];
        float[] c11 = new float[4];

        for (int lat = 0; lat < LAT_RINGS; lat++) {
            float v0 = lat / (float) LAT_RINGS;
            float v1 = (lat + 1) / (float) LAT_RINGS;
            float theta0Base = v0 * maxTheta;
            float theta1Base = v1 * maxTheta;

            boolean isBottomRim = (lat == LAT_RINGS - 1) && curtainT < 0.99F;

            for (int lon = 0; lon < LON_SEGMENTS; lon++) {
                float phi0 = (lon / (float) LON_SEGMENTS) * Mth.TWO_PI;
                float phi1 = ((lon + 1) / (float) LON_SEGMENTS) * Mth.TWO_PI;

                float t00 = theta0Base + (lat > LAT_RINGS - 3 ? scallopedWave(phi0, time) * waveAmp * v0 : 0.0F);
                float t01 = theta0Base + (lat > LAT_RINGS - 3 ? scallopedWave(phi1, time) * waveAmp * v0 : 0.0F);
                float t10 = theta1Base + (lat >= LAT_RINGS - 3 ? scallopedWave(phi0, time) * waveAmp * v1 : 0.0F);
                float t11 = theta1Base + (lat >= LAT_RINGS - 3 ? scallopedWave(phi1, time) * waveAmp * v1 : 0.0F);

                t00 = Mth.clamp(t00, 0.0F, Mth.PI);
                t01 = Mth.clamp(t01, 0.0F, Mth.PI);
                t10 = Mth.clamp(t10, 0.0F, Mth.PI);
                t11 = Mth.clamp(t11, 0.0F, Mth.PI);

                float nx00 = Mth.sin(t00) * Mth.cos(phi0), ny00 = Mth.cos(t00), nz00 = Mth.sin(t00) * Mth.sin(phi0);
                float nx01 = Mth.sin(t01) * Mth.cos(phi1), ny01 = Mth.cos(t01), nz01 = Mth.sin(t01) * Mth.sin(phi1);
                float nx10 = Mth.sin(t10) * Mth.cos(phi0), ny10 = Mth.cos(t10), nz10 = Mth.sin(t10) * Mth.sin(phi0);
                float nx11 = Mth.sin(t11) * Mth.cos(phi1), ny11 = Mth.cos(t11), nz11 = Mth.sin(t11) * Mth.sin(phi1);

                shadeShellVertex(nx00, ny00, nz00, t00, camDir, time, baseAlpha, rimBoost, false, flicker, c00);
                shadeShellVertex(nx01, ny01, nz01, t01, camDir, time, baseAlpha, rimBoost, false, flicker, c01);
                shadeShellVertex(nx10, ny10, nz10, t10, camDir, time, baseAlpha, rimBoost, isBottomRim, flicker, c10);
                shadeShellVertex(nx11, ny11, nz11, t11, camDir, time, baseAlpha, rimBoost, isBottomRim, flicker, c11);

                addQuadAsTriangles(buffer, matrix,
                        nx00 * radius, ny00 * radius, nz00 * radius, c00[0], c00[1], c00[2], c00[3],
                        nx01 * radius, ny01 * radius, nz01 * radius, c01[0], c01[1], c01[2], c01[3],
                        nx11 * radius, ny11 * radius, nz11 * radius, c11[0], c11[1], c11[2], c11[3],
                        nx10 * radius, ny10 * radius, nz10 * radius, c10[0], c10[1], c10[2], c10[3]);
            }
        }
        tesselator.end();
    }

    private static void shadeShellVertex(float nx, float ny, float nz, float theta, Vec3 camDir,
                                         float time, float baseAlpha, float rimBoost,
                                         boolean brightEdge, float flicker, float[] out) {
        float ndotv = Math.abs((float) (nx * camDir.x + ny * camDir.y + nz * camDir.z));
        float fresnel = (1.0F - ndotv) * (1.0F - ndotv);
        float shimmer = 0.5F + 0.5F * Mth.sin(theta * 5.0F - time * 3.4F);

        float r = 1.0F;
        float g = Mth.lerp(fresnel, 0.42F, 0.78F) + shimmer * 0.06F;
        float b = Mth.lerp(fresnel, 0.76F, 0.94F) + shimmer * 0.04F;
        float a = (baseAlpha + fresnel * rimBoost + shimmer * 0.035F) * flicker;

        if (brightEdge) {
            g = 0.86F;
            b = 0.96F;
            a = Math.min(0.75F, a + 0.32F);
        }
        out[0] = r;
        out[1] = Mth.clamp(g, 0.0F, 1.0F);
        out[2] = Mth.clamp(b, 0.0F, 1.0F);
        out[3] = Mth.clamp(a, 0.0F, 0.85F);
    }

    private static float scallopedWave(float phi, float time) {
        return Mth.sin(phi * 7.0F + time * 13.0F) * 0.65F + Mth.cos(phi * 3.0F - time * 8.0F) * 0.35F;
    }

    /**
     * Bright rosy-pink glowing halo ring around the bottom perimeter of the barrier dome.
     */
    private static void renderGroundGlowRing(Matrix4f matrix, float sphereRadius, float yOffset,
                                             float time, float alphaScale, boolean isFirstPerson) {
        float ringRadius = Mth.sqrt(Math.max(0.25F, sphereRadius * sphereRadius - yOffset * yOffset));
        float innerR = Math.max(0.2F, ringRadius - 0.32F);
        float outerR = ringRadius + 0.14F;
        float pulse = 0.85F + 0.15F * Mth.sin(time * 4.2F);
        float midAlpha = (isFirstPerson ? 0.35F : 0.52F) * alphaScale * pulse;

        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        buffer.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);

        for (int s = 0; s < LON_SEGMENTS; s++) {
            float phi0 = (s / (float) LON_SEGMENTS) * Mth.TWO_PI;
            float phi1 = ((s + 1) / (float) LON_SEGMENTS) * Mth.TWO_PI;
            float c0 = Mth.cos(phi0), s0 = Mth.sin(phi0);
            float c1 = Mth.cos(phi1), s1 = Mth.sin(phi1);

            // Inner fade -> bright core ring
            addQuadAsTriangles(buffer, matrix,
                    c0 * innerR, yOffset, s0 * innerR, 1.0F, 0.58F, 0.86F, 0.0F,
                    c1 * innerR, yOffset, s1 * innerR, 1.0F, 0.58F, 0.86F, 0.0F,
                    c1 * ringRadius, yOffset, s1 * ringRadius, 1.0F, 0.84F, 0.96F, midAlpha,
                    c0 * ringRadius, yOffset, s0 * ringRadius, 1.0F, 0.84F, 0.96F, midAlpha);

            // Bright core ring -> outer soft glow
            addQuadAsTriangles(buffer, matrix,
                    c0 * ringRadius, yOffset, s0 * ringRadius, 1.0F, 0.84F, 0.96F, midAlpha,
                    c1 * ringRadius, yOffset, s1 * ringRadius, 1.0F, 0.84F, 0.96F, midAlpha,
                    c1 * outerR, yOffset, s1 * outerR, 1.0F, 0.55F, 0.84F, 0.0F,
                    c0 * outerR, yOffset, s0 * outerR, 1.0F, 0.55F, 0.84F, 0.0F);
        }
        tesselator.end();
    }

    /**
     * Renders an expanding white-hot & pink impact ripple ring curved flush along the sphere surface
     * right at the 3D hit normal (matching the iconic blast ripple in the show).
     */
    private static void renderImpactRipple(Matrix4f matrix, float radius, Vec3 normal, float t, byte kind) {
        Vec3 upRef = Math.abs(normal.y) < 0.92D ? new Vec3(0.0D, 1.0D, 0.0D) : new Vec3(1.0D, 0.0D, 0.0D);
        Vec3 tangent = normal.cross(upRef).normalize();
        Vec3 bitangent = normal.cross(tangent).normalize();

        float maxAngle = (kind == UmbrellaImpactPacket.KIND_EXPLOSION || kind == UmbrellaImpactPacket.KIND_LIGHTNING)
                ? 0.62F : 0.42F;
        float alpha = (1.0F - t) * (1.0F - t) * 0.92F;

        float rCol = 1.0F;
        float gCol = kind == UmbrellaImpactPacket.KIND_FIRE ? 0.78F : 0.88F;
        float bCol = kind == UmbrellaImpactPacket.KIND_FIRE ? 0.62F : 0.98F;

        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        buffer.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);

        // Primary bright expanding ring
        float angleCenter = Mth.lerp(smoothstep(t), 0.06F, maxAngle);
        float halfBand = Mth.lerp(t, 0.055F, 0.025F);
        emitSphericalRing(buffer, matrix, radius, normal, tangent, bitangent,
                Math.max(0.01F, angleCenter - halfBand), angleCenter + halfBand,
                rCol, gCol, bCol, alpha);

        // Secondary trailing pink ripple
        if (t > 0.14F) {
            float t2 = (t - 0.14F) / 0.86F;
            float angle2 = Mth.lerp(smoothstep(t2), 0.04F, maxAngle * 0.78F);
            emitSphericalRing(buffer, matrix, radius, normal, tangent, bitangent,
                    Math.max(0.01F, angle2 - 0.03F), angle2 + 0.03F,
                    1.0F, 0.48F, 0.82F, alpha * 0.65F);
        }

        tesselator.end();
    }

    private static void emitSphericalRing(BufferBuilder buffer, Matrix4f matrix, float radius,
                                          Vec3 normal, Vec3 tangent, Vec3 bitangent,
                                          float innerAngle, float outerAngle,
                                          float r, float g, float b, float alpha) {
        int segs = 28;
        float sinIn = Mth.sin(innerAngle), cosIn = Mth.cos(innerAngle);
        float sinOut = Mth.sin(outerAngle), cosOut = Mth.cos(outerAngle);

        for (int i = 0; i < segs; i++) {
            float a0 = (i / (float) segs) * Mth.TWO_PI;
            float a1 = ((i + 1) / (float) segs) * Mth.TWO_PI;

            Vec3 d0 = tangent.scale(Mth.cos(a0)).add(bitangent.scale(Mth.sin(a0)));
            Vec3 d1 = tangent.scale(Mth.cos(a1)).add(bitangent.scale(Mth.sin(a1)));

            Vec3 p00 = normal.scale(cosIn).add(d0.scale(sinIn)).scale(radius);
            Vec3 p01 = normal.scale(cosIn).add(d1.scale(sinIn)).scale(radius);
            Vec3 p10 = normal.scale(cosOut).add(d0.scale(sinOut)).scale(radius);
            Vec3 p11 = normal.scale(cosOut).add(d1.scale(sinOut)).scale(radius);

            addQuadAsTriangles(buffer, matrix,
                    (float) p00.x, (float) p00.y, (float) p00.z, r, g, b, alpha,
                    (float) p01.x, (float) p01.y, (float) p01.z, r, g, b, alpha,
                    (float) p11.x, (float) p11.y, (float) p11.z, r, g, b, alpha * 0.35F,
                    (float) p10.x, (float) p10.y, (float) p10.z, r, g, b, alpha * 0.35F);
        }
    }

    /**
     * Sneak + Right-click Energy Pulse shockwave expanding outward from the barrier.
     */
    private static void renderPulseShockwave(Matrix4f matrix, float baseRadius, float t) {
        float r = Mth.lerp(smoothstep(t), baseRadius, (float) AllWeatherUmbrellaItem.PULSE_RADIUS + 0.4F);
        float alpha = (1.0F - t) * (1.0F - t) * 0.65F;
        float innerR = Math.max(0.2F, r - 0.45F);

        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        buffer.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);

        for (int s = 0; s < LON_SEGMENTS; s++) {
            float phi0 = (s / (float) LON_SEGMENTS) * Mth.TWO_PI;
            float phi1 = ((s + 1) / (float) LON_SEGMENTS) * Mth.TWO_PI;
            float c0 = Mth.cos(phi0), s0 = Mth.sin(phi0);
            float c1 = Mth.cos(phi1), s1 = Mth.sin(phi1);

            addQuadAsTriangles(buffer, matrix,
                    c0 * innerR, 0.0F, s0 * innerR, 1.0F, 0.45F, 0.82F, 0.0F,
                    c1 * innerR, 0.0F, s1 * innerR, 1.0F, 0.45F, 0.82F, 0.0F,
                    c1 * r, 0.0F, s1 * r, 1.0F, 0.90F, 0.98F, alpha,
                    c0 * r, 0.0F, s0 * r, 1.0F, 0.90F, 0.98F, alpha);
        }
        tesselator.end();
    }

    private static void addQuadAsTriangles(BufferBuilder buffer, Matrix4f matrix,
                                           float x0, float y0, float z0, float r0, float g0, float b0, float a0,
                                           float x1, float y1, float z1, float r1, float g1, float b1, float a1,
                                           float x2, float y2, float z2, float r2, float g2, float b2, float a2,
                                           float x3, float y3, float z3, float r3, float g3, float b3, float a3) {
        buffer.vertex(matrix, x0, y0, z0).color(r0, g0, b0, a0).endVertex();
        buffer.vertex(matrix, x1, y1, z1).color(r1, g1, b1, a1).endVertex();
        buffer.vertex(matrix, x2, y2, z2).color(r2, g2, b2, a2).endVertex();

        buffer.vertex(matrix, x0, y0, z0).color(r0, g0, b0, a0).endVertex();
        buffer.vertex(matrix, x2, y2, z2).color(r2, g2, b2, a2).endVertex();
        buffer.vertex(matrix, x3, y3, z3).color(r3, g3, b3, a3).endVertex();
    }

    private static float smoothstep(float x) {
        float c = Mth.clamp(x, 0.0F, 1.0F);
        return c * c * (3.0F - 2.0F * c);
    }

    private static final class UmbrellaVisualState {
        float prevDeploy = 0.0F;
        float deploy = 0.0F;
        final List<ImpactRipple> ripples = new ArrayList<>();
    }

    private static final class ImpactRipple {
        final Vec3 normal;
        final long startMillis;
        final byte kind;
        final float durationSec;

        ImpactRipple(Vec3 normal, long startMillis, byte kind, float durationSec) {
            this.normal = normal;
            this.startMillis = startMillis;
            this.kind = kind;
            this.durationSec = durationSec;
        }
    }
}
