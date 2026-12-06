package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.totallyspies.TotallySpies;
import com.totallyspies.entity.TitaniumWebFieldEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public final class TitaniumWebFieldRenderer extends EntityRenderer<TitaniumWebFieldEntity> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(
            TotallySpies.MOD_ID, "textures/entity/metallic_cobweb.png");
    private static final RenderType RENDER_TYPE = RenderType.entityCutoutNoCull(TEXTURE);
    private static final float WIDTH_PADDING = 1.2F;
    private static final float HEIGHT_PADDING = 1.05F;
    private static final float MIN_WIDTH = 0.5F;
    private static final float EXPANSION_TICKS = 5.0F;
    private static final double FIELD_RADIUS = 3.5D;

    public TitaniumWebFieldRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.0F;
    }

    @Override
    public void render(TitaniumWebFieldEntity field, float yaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        ListTag captures = field.getCapturedMobsForRendering();
        if (captures.isEmpty()) {
            return;
        }

        VertexConsumer consumer = buffer.getBuffer(RENDER_TYPE);
        for (int index = 0; index < captures.size(); index++) {
            CompoundTag capture = captures.getCompound(index);
            Entity captured = field.level().getEntity(capture.getInt("EntityId"));
            if (captured == null || !captured.isAlive()) {
                continue;
            }

            float age = field.tickCount + partialTick - capture.getInt("CaptureTick");
            float expansion = Mth.clamp(age / EXPANSION_TICKS, 0.0F, 1.0F);
            float width = Math.max(MIN_WIDTH, captured.getBbWidth()) * WIDTH_PADDING * expansion;
            float height = captured.getBbHeight() * HEIGHT_PADDING * expansion;
            if (width <= 0.0F || height <= 0.0F) {
                continue;
            }

            double x = Mth.lerp(partialTick, captured.xOld, captured.getX()) - field.getX();
            double y = Mth.lerp(partialTick, captured.yOld, captured.getY()) - field.getY();
            double z = Mth.lerp(partialTick, captured.zOld, captured.getZ()) - field.getZ();

            poseStack.pushPose();
            poseStack.translate(x, y + (captured.getBbHeight() - height) * 0.5F, z);
            renderCrossedPlanes(poseStack.last(), consumer, width * 0.5F, height, packedLight);
            poseStack.popPose();
        }

        super.render(field, yaw, partialTick, poseStack, buffer, packedLight);
    }

    private static void renderCrossedPlanes(PoseStack.Pose pose, VertexConsumer consumer,
                                             float halfWidth, float height, int light) {
        addPlane(pose, consumer, -halfWidth, -halfWidth, halfWidth, halfWidth, height, light);
        addPlane(pose, consumer, -halfWidth, halfWidth, halfWidth, -halfWidth, height, light);
    }

    private static void addPlane(PoseStack.Pose pose, VertexConsumer consumer,
                                 float x1, float z1, float x2, float z2, float height, int light) {
        addVertex(pose, consumer, x1, 0.0F, z1, 0.0F, 1.0F, light);
        addVertex(pose, consumer, x2, 0.0F, z2, 1.0F, 1.0F, light);
        addVertex(pose, consumer, x2, height, z2, 1.0F, 0.0F, light);
        addVertex(pose, consumer, x1, height, z1, 0.0F, 0.0F, light);
    }

    private static void addVertex(PoseStack.Pose pose, VertexConsumer consumer, float x, float y, float z,
                                  float u, float v, int light) {
        Matrix4f poseMatrix = pose.pose();
        Matrix3f normalMatrix = pose.normal();
        consumer.vertex(poseMatrix, x, y, z)
                .color(255, 255, 255, 255)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(light)
                .normal(normalMatrix, 0.0F, 1.0F, 0.0F)
                .endVertex();
    }

    @Override
    public boolean shouldRender(TitaniumWebFieldEntity field, Frustum frustum,
                                double cameraX, double cameraY, double cameraZ) {
        if (!field.shouldRenderAtSqrDistance(field.distanceToSqr(cameraX, cameraY, cameraZ))) {
            return false;
        }
        AABB captureArea = field.getBoundingBox().inflate(FIELD_RADIUS, 2.5D, FIELD_RADIUS);
        return frustum.isVisible(captureArea);
    }

    @Override
    public ResourceLocation getTextureLocation(TitaniumWebFieldEntity field) {
        return TEXTURE;
    }
}
