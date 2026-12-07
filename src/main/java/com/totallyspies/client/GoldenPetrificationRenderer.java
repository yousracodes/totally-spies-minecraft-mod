package com.totallyspies.client;

import com.google.common.collect.ImmutableList;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.totallyspies.TotallySpies;
import com.totallyspies.effect.ModEffects;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.util.Mth;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.WalkAnimationState;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.Optional;

/**
 * Re-routes the entity's existing vertices through one cached gold shader pass.
 * No extra model, texture copy, framebuffer, or per-tick image work is performed.
 */
public final class GoldenPetrificationRenderer {
    private static final ThreadLocal<Boolean> RENDERING_GOLD = ThreadLocal.withInitial(() -> false);
    private static final Map<LivingEntity, FrozenPose> FROZEN_POSES = new WeakHashMap<>();
    private static final Map<RenderType, RenderType> GOLD_TYPES =
            Collections.synchronizedMap(new WeakHashMap<>());

    private static final Field COMPOSITE_STATES =
            ObfuscationReflectionHelper.findField(RenderType.CompositeState.class, "f_110592_");
    private static final Field SORT_ON_UPLOAD =
            ObfuscationReflectionHelper.findField(RenderType.class, "f_110393_");
    private static final Field WALK_SPEED_OLD =
            ObfuscationReflectionHelper.findField(WalkAnimationState.class, "f_267406_");
    private static final Field WALK_SPEED =
            ObfuscationReflectionHelper.findField(WalkAnimationState.class, "f_267371_");
    private static final Field WALK_POSITION =
            ObfuscationReflectionHelper.findField(WalkAnimationState.class, "f_267358_");

    private static ShaderInstance goldenShader;
    private static final RenderStateShard.ShaderStateShard GOLD_SHADER_STATE =
            new RenderStateShard.ShaderStateShard(() -> goldenShader);

    static {
        COMPOSITE_STATES.setAccessible(true);
        SORT_ON_UPLOAD.setAccessible(true);
        WALK_SPEED_OLD.setAccessible(true);
        WALK_SPEED.setAccessible(true);
        WALK_POSITION.setAccessible(true);
    }

    private GoldenPetrificationRenderer() {
    }

    public static void setShader(ShaderInstance shader) {
        goldenShader = shader;
        GOLD_TYPES.clear();
    }

    static void clearRenderTypeCache() {
        GOLD_TYPES.clear();
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void render(RenderLivingEvent.Pre<?, ?> event) {
        LivingEntity entity = event.getEntity();
        if (!entity.hasEffect(ModEffects.GOLDEN_PETRIFICATION.get())) {
            FROZEN_POSES.remove(entity);
            return;
        }
        if (RENDERING_GOLD.get() || goldenShader == null) {
            return;
        }

        event.setCanceled(true);
        FrozenPose frozen = FROZEN_POSES.computeIfAbsent(entity, FrozenPose::capture);
        FrozenPose live = FrozenPose.capture(entity);
        frozen.apply(entity);
        RENDERING_GOLD.set(true);
        try {
            LivingEntityRenderer renderer = event.getRenderer();
            float yaw = Mth.rotLerp(event.getPartialTick(), entity.yRotO, entity.getYRot());
            renderer.render(
                    entity,
                    yaw,
                    event.getPartialTick(),
                    event.getPoseStack(),
                    new GoldenBufferSource(event.getMultiBufferSource()),
                    event.getPackedLight()
            );
        } finally {
            RENDERING_GOLD.set(false);
            live.apply(entity);
        }
    }

    private static RenderType goldType(RenderType original) {
        if (goldenShader == null || original.format() != DefaultVertexFormat.NEW_ENTITY || original.isOutline()) {
            return original;
        }
        return GOLD_TYPES.computeIfAbsent(original, GoldenPetrificationRenderer::createGoldType);
    }

    private static RenderType createGoldType(RenderType original) {
        try {
            RenderType.CompositeState state = findCompositeState(original);
            if (state == null) {
                return original;
            }

            ImmutableList<?> states = (ImmutableList<?>) COMPOSITE_STATES.get(state);
            if (states.size() != 13) {
                return original;
            }

            RenderStateShard.EmptyTextureStateShard originalTexture =
                    (RenderStateShard.EmptyTextureStateShard) states.get(0);
            Optional<ResourceLocation> sourceTexture = findTexture(originalTexture);
            Optional<RenderStateShard.TextureStateShard> cachedGold =
                    sourceTexture.flatMap(GoldenTextureCache::getTextureState);

            RenderType.CompositeState goldState = RenderType.CompositeState.builder()
                    .setTextureState(cachedGold.<RenderStateShard.EmptyTextureStateShard>map(texture -> texture)
                            .orElse(originalTexture))
                    .setShaderState(cachedGold.isPresent()
                            ? (RenderStateShard.ShaderStateShard) states.get(1)
                            : GOLD_SHADER_STATE)
                    .setTransparencyState((RenderStateShard.TransparencyStateShard) states.get(2))
                    .setDepthTestState((RenderStateShard.DepthTestStateShard) states.get(3))
                    .setCullState((RenderStateShard.CullStateShard) states.get(4))
                    .setLightmapState((RenderStateShard.LightmapStateShard) states.get(5))
                    .setOverlayState((RenderStateShard.OverlayStateShard) states.get(6))
                    .setLayeringState((RenderStateShard.LayeringStateShard) states.get(7))
                    .setOutputState((RenderStateShard.OutputStateShard) states.get(8))
                    .setTexturingState((RenderStateShard.TexturingStateShard) states.get(9))
                    .setWriteMaskState((RenderStateShard.WriteMaskStateShard) states.get(10))
                    .createCompositeState(original.outline().isPresent());

            RenderType golden = RenderType.create(
                    TotallySpies.MOD_ID + "_gold_" + Integer.toHexString(System.identityHashCode(original)),
                    original.format(),
                    original.mode(),
                    original.bufferSize(),
                    original.affectsCrumbling(),
                    SORT_ON_UPLOAD.getBoolean(original),
                    goldState
            );
            TotallySpies.LOGGER.debug("Golden render type active for {} (cached texture: {})", original, cachedGold.isPresent());
            return golden;
        } catch (ReflectiveOperationException | ClassCastException exception) {
            TotallySpies.LOGGER.warn("Could not create golden render type for {}", original, exception);
            return original;
        }
    }

    @SuppressWarnings("unchecked")
    private static Optional<ResourceLocation> findTexture(RenderStateShard.EmptyTextureStateShard textureState) {
        for (Class<?> type = textureState.getClass(); type != null; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                if (field.getType() == Optional.class) {
                    try {
                        field.setAccessible(true);
                        Object value = field.get(textureState);
                        if (value instanceof Optional<?> optional
                                && (optional.isEmpty() || optional.get() instanceof ResourceLocation)) {
                            return (Optional<ResourceLocation>) optional;
                        }
                    } catch (IllegalAccessException ignored) {
                        // Continue to the shader fallback.
                    }
                }
            }
        }
        return Optional.empty();
    }

    private static RenderType.CompositeState findCompositeState(RenderType renderType) throws IllegalAccessException {
        for (Field field : renderType.getClass().getDeclaredFields()) {
            if (field.getType() == RenderType.CompositeState.class) {
                field.setAccessible(true);
                return (RenderType.CompositeState) field.get(renderType);
            }
        }
        return null;
    }

    private record GoldenBufferSource(MultiBufferSource delegate) implements MultiBufferSource {
        @Override
        public VertexConsumer getBuffer(RenderType renderType) {
            RenderType golden = goldType(renderType);
            VertexConsumer consumer = delegate.getBuffer(golden);
            return golden == renderType ? consumer : new GoldenVertexConsumer(consumer);
        }
    }

    private record GoldenVertexConsumer(VertexConsumer delegate) implements VertexConsumer {
        @Override
        public VertexConsumer vertex(double x, double y, double z) {
            delegate.vertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer color(int red, int green, int blue, int alpha) {
            int luminance = (red * 54 + green * 183 + blue * 19) >> 8;
            delegate.color(luminance, luminance, luminance, alpha);
            return this;
        }

        @Override
        public VertexConsumer uv(float u, float v) {
            delegate.uv(u, v);
            return this;
        }

        @Override
        public VertexConsumer overlayCoords(int u, int v) {
            delegate.overlayCoords(u, v);
            return this;
        }

        @Override
        public VertexConsumer uv2(int u, int v) {
            delegate.uv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer normal(float x, float y, float z) {
            delegate.normal(x, y, z);
            return this;
        }

        @Override
        public void endVertex() {
            delegate.endVertex();
        }

        @Override
        public void defaultColor(int red, int green, int blue, int alpha) {
            int luminance = (red * 54 + green * 183 + blue * 19) >> 8;
            delegate.defaultColor(luminance, luminance, luminance, alpha);
        }

        @Override
        public void unsetDefaultColor() {
            delegate.unsetDefaultColor();
        }
    }

    private record FrozenPose(
            int tickCount,
            float yRot,
            float yRotOld,
            float xRot,
            float xRotOld,
            float bodyRot,
            float bodyRotOld,
            float headRot,
            float headRotOld,
            float attack,
            float attackOld,
            float walkSpeedOld,
            float walkSpeed,
            float walkPosition
    ) {
        private static FrozenPose capture(LivingEntity entity) {
            try {
                return new FrozenPose(
                        entity.tickCount,
                        entity.getYRot(), entity.yRotO,
                        entity.getXRot(), entity.xRotO,
                        entity.yBodyRot, entity.yBodyRotO,
                        entity.yHeadRot, entity.yHeadRotO,
                        entity.attackAnim, entity.oAttackAnim,
                        WALK_SPEED_OLD.getFloat(entity.walkAnimation),
                        WALK_SPEED.getFloat(entity.walkAnimation),
                        WALK_POSITION.getFloat(entity.walkAnimation)
                );
            } catch (IllegalAccessException exception) {
                throw new IllegalStateException("Unable to capture petrified pose", exception);
            }
        }

        private void apply(LivingEntity entity) {
            try {
                entity.tickCount = tickCount;
                entity.setYRot(yRot);
                entity.yRotO = yRotOld;
                entity.setXRot(xRot);
                entity.xRotO = xRotOld;
                entity.yBodyRot = bodyRot;
                entity.yBodyRotO = bodyRotOld;
                entity.yHeadRot = headRot;
                entity.yHeadRotO = headRotOld;
                entity.attackAnim = attack;
                entity.oAttackAnim = attackOld;
                WALK_SPEED_OLD.setFloat(entity.walkAnimation, walkSpeedOld);
                WALK_SPEED.setFloat(entity.walkAnimation, walkSpeed);
                WALK_POSITION.setFloat(entity.walkAnimation, walkPosition);
            } catch (IllegalAccessException exception) {
                throw new IllegalStateException("Unable to apply petrified pose", exception);
            }
        }
    }
}
