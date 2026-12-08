package com.totallyspies.client;

import com.google.common.collect.ImmutableList;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.totallyspies.TotallySpies;
import com.totallyspies.effect.GoldenPetrificationState;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.WalkAnimationState;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

import java.lang.reflect.Field;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

/** Replaces a living renderer's existing buffers; it never draws a second model. */
public final class GoldenPetrificationRenderer {
    private static final boolean INTEGRATION_TEST =
            Boolean.getBoolean("totallyspies.goldenPetrificationTest");
    private static final Set<Integer> TEST_RENDERED_ENTITIES = ConcurrentHashMap.newKeySet();
    private static volatile boolean testMixinEntered;
    private static volatile boolean testWrapEntered;
    private static volatile boolean testShaderReady;
    private static volatile boolean testRenderTypeAttempted;
    private static final ResourceLocation GOLD_MATERIAL =
            new ResourceLocation("minecraft", "textures/block/gold_block.png");
    private static final Map<LivingEntity, FrozenPose> FROZEN_POSES = new WeakHashMap<>();
    private static final Map<RenderType, RenderType> GOLD_TYPES =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final ThreadLocal<Deque<LivePose>> LIVE_POSES =
            ThreadLocal.withInitial(ArrayDeque::new);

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
    private static final RenderStateShard.LightmapStateShard GOLD_LIGHTMAP =
            new RenderStateShard.LightmapStateShard(true);
    private static final RenderStateShard.OverlayStateShard GOLD_OVERLAY =
            new RenderStateShard.OverlayStateShard(true);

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
        clearRenderTypeCache();
    }

    public static void clearRenderTypeCache() {
        GOLD_TYPES.clear();
    }

    public static void beginRender(LivingEntity entity) {
        if (!isPetrified(entity)) {
            FROZEN_POSES.remove(entity);
            return;
        }
        if (INTEGRATION_TEST) {
            testMixinEntered = true;
        }
        FrozenPose frozen = FROZEN_POSES.computeIfAbsent(entity, FrozenPose::capture);
        LIVE_POSES.get().push(new LivePose(entity, FrozenPose.capture(entity)));
        frozen.apply(entity);
    }

    public static MultiBufferSource wrap(LivingEntity entity, MultiBufferSource original) {
        if (INTEGRATION_TEST && isPetrified(entity)) {
            testWrapEntered = true;
            testShaderReady = goldenShader != null;
        }
        if (!isPetrified(entity) || goldenShader == null) {
            return original;
        }
        return renderType -> {
            RenderType golden = goldType(renderType);
            VertexConsumer consumer = original.getBuffer(golden);
            if (INTEGRATION_TEST && golden != renderType) {
                TEST_RENDERED_ENTITIES.add(entity.getId());
            }
            return golden == renderType ? consumer : new GoldenVertexConsumer(consumer);
        };
    }

    static boolean wasRenderedWithGold(int entityId) {
        return TEST_RENDERED_ENTITIES.contains(entityId);
    }

    static String integrationStatus() {
        return "mixin=" + testMixinEntered + ", wrap=" + testWrapEntered
                + ", shader=" + testShaderReady + ", renderType=" + testRenderTypeAttempted;
    }

    public static void endRender(LivingEntity entity) {
        Deque<LivePose> stack = LIVE_POSES.get();
        if (!stack.isEmpty() && stack.peek().entity() == entity) {
            stack.pop().pose().apply(entity);
        }
        if (stack.isEmpty()) {
            LIVE_POSES.remove();
        }
    }

    private static boolean isPetrified(LivingEntity entity) {
        return ((GoldenPetrificationState) entity).totallyspies$isGoldenPetrified();
    }

    private static RenderType goldType(RenderType original) {
        if (goldenShader == null || original.format() != DefaultVertexFormat.NEW_ENTITY || original.isOutline()) {
            return original;
        }
        return GOLD_TYPES.computeIfAbsent(original, GoldenPetrificationRenderer::createGoldType);
    }

    private static RenderType createGoldType(RenderType original) {
        if (INTEGRATION_TEST) {
            testRenderTypeAttempted = true;
        }
        try {
            RenderType.CompositeState state = findCompositeState(original);
            if (state == null) {
                return original;
            }
            ImmutableList<?> states = (ImmutableList<?>) COMPOSITE_STATES.get(state);
            if (states.size() != 13 || !(states.get(0) instanceof RenderStateShard.EmptyTextureStateShard textureState)) {
                return original;
            }
            Optional<ResourceLocation> sourceTexture = findTexture(textureState);
            if (sourceTexture.isEmpty()) {
                return original;
            }

            RenderStateShard.MultiTextureStateShard textures = RenderStateShard.MultiTextureStateShard.builder()
                    // Slot 0 is deliberately gold so even a vanilla-shader fallback
                    // cannot turn the entity white or reveal its original colors.
                    .add(GOLD_MATERIAL, false, false)
                    // Slots 1 and 2 are replaced by the overlay and lightmap states.
                    .add(sourceTexture.get(), false, false)
                    .add(sourceTexture.get(), false, false)
                    // The custom shader reads only transparency from slot 3.
                    .add(sourceTexture.get(), false, false)
                    .build();
            RenderType.CompositeState goldState = RenderType.CompositeState.builder()
                    .setTextureState(textures)
                    .setShaderState(GOLD_SHADER_STATE)
                    .setTransparencyState((RenderStateShard.TransparencyStateShard) states.get(2))
                    .setDepthTestState((RenderStateShard.DepthTestStateShard) states.get(3))
                    .setCullState((RenderStateShard.CullStateShard) states.get(4))
                    .setLightmapState(GOLD_LIGHTMAP)
                    .setOverlayState(GOLD_OVERLAY)
                    .setLayeringState((RenderStateShard.LayeringStateShard) states.get(7))
                    .setOutputState((RenderStateShard.OutputStateShard) states.get(8))
                    .setTexturingState((RenderStateShard.TexturingStateShard) states.get(9))
                    .setWriteMaskState((RenderStateShard.WriteMaskStateShard) states.get(10))
                    .createCompositeState(original.outline().isPresent());

            return RenderType.create(
                    TotallySpies.MOD_ID + "_gold_" + Integer.toHexString(System.identityHashCode(original)),
                    original.format(), original.mode(), original.bufferSize(),
                    original.affectsCrumbling(), SORT_ON_UPLOAD.getBoolean(original), goldState
            );
        } catch (ReflectiveOperationException | ClassCastException exception) {
            // Unknown modded RenderTypes retain their normal material instead of crashing.
            TotallySpies.LOGGER.debug("Skipping unsupported living render type {}", original, exception);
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
                        if (value instanceof Optional<?> optional && optional.isPresent()
                                && optional.get() instanceof ResourceLocation) {
                            return (Optional<ResourceLocation>) optional;
                        }
                    } catch (IllegalAccessException ignored) {
                        // Try the next field, then retain the original render type.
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

    private record GoldenVertexConsumer(VertexConsumer delegate) implements VertexConsumer {
        @Override public VertexConsumer vertex(double x, double y, double z) { delegate.vertex(x, y, z); return this; }
        @Override public VertexConsumer color(int r, int g, int b, int a) {
            int light = (r * 54 + g * 183 + b * 19) >> 8;
            delegate.color(light, light, light, a); return this;
        }
        @Override public VertexConsumer uv(float u, float v) { delegate.uv(u, v); return this; }
        @Override public VertexConsumer overlayCoords(int u, int v) { delegate.overlayCoords(u, v); return this; }
        @Override public VertexConsumer uv2(int u, int v) { delegate.uv2(u, v); return this; }
        @Override public VertexConsumer normal(float x, float y, float z) { delegate.normal(x, y, z); return this; }
        @Override public void endVertex() { delegate.endVertex(); }
        @Override public void defaultColor(int r, int g, int b, int a) {
            int light = (r * 54 + g * 183 + b * 19) >> 8;
            delegate.defaultColor(light, light, light, a);
        }
        @Override public void unsetDefaultColor() { delegate.unsetDefaultColor(); }
    }

    private record LivePose(LivingEntity entity, FrozenPose pose) {
    }

    private record FrozenPose(int tickCount, float yRot, float yRotOld, float xRot, float xRotOld,
                              float bodyRot, float bodyRotOld, float headRot, float headRotOld,
                              float attack, float attackOld, float walkSpeedOld, float walkSpeed,
                              float walkPosition) {
        private static FrozenPose capture(LivingEntity entity) {
            try {
                return new FrozenPose(entity.tickCount, entity.getYRot(), entity.yRotO,
                        entity.getXRot(), entity.xRotO, entity.yBodyRot, entity.yBodyRotO,
                        entity.yHeadRot, entity.yHeadRotO, entity.attackAnim, entity.oAttackAnim,
                        WALK_SPEED_OLD.getFloat(entity.walkAnimation),
                        WALK_SPEED.getFloat(entity.walkAnimation),
                        WALK_POSITION.getFloat(entity.walkAnimation));
            } catch (IllegalAccessException exception) {
                throw new IllegalStateException("Unable to capture petrified pose", exception);
            }
        }

        private void apply(LivingEntity entity) {
            try {
                entity.tickCount = tickCount;
                entity.setYRot(yRot); entity.yRotO = yRotOld;
                entity.setXRot(xRot); entity.xRotO = xRotOld;
                entity.yBodyRot = bodyRot; entity.yBodyRotO = bodyRotOld;
                entity.yHeadRot = headRot; entity.yHeadRotO = headRotOld;
                entity.attackAnim = attack; entity.oAttackAnim = attackOld;
                WALK_SPEED_OLD.setFloat(entity.walkAnimation, walkSpeedOld);
                WALK_SPEED.setFloat(entity.walkAnimation, walkSpeed);
                WALK_POSITION.setFloat(entity.walkAnimation, walkPosition);
            } catch (IllegalAccessException exception) {
                throw new IllegalStateException("Unable to apply petrified pose", exception);
            }
        }
    }
}
