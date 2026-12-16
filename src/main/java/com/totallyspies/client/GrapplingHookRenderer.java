package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.totallyspies.TotallySpies;
import com.totallyspies.entity.GrapplingHookEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Ultra-lightweight renderer for the Totally Spies Grappling Hook Belt:
 * - Renders the baked chrome-and-indigo-heart 3-prong grapple head and metallic bungee cord
 *   for active GrapplingHookEntity projectiles.
 * - Also renders a zero-overhead client-side aim preview (hook + taut chrome line from waist
 *   to the targeted landing point) while the player holds C before releasing to launch.
 */
@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID, value = Dist.CLIENT)
public final class GrapplingHookRenderer extends EntityRenderer<GrapplingHookEntity> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            new ResourceLocation(TotallySpies.MOD_ID, "grappling_hook_projectile"), "main");

    private static final ResourceLocation BELT_TEXTURE = new ResourceLocation(
            TotallySpies.MOD_ID, "textures/entity/grappling_hook_belt.png");

    private static final float CORD_HALF_WIDTH = 0.026F;
    private static final int FLIGHT_SEGMENTS = 6;
    private static final double AIM_PREVIEW_RANGE = 42.0D;

    private static ModelPart cachedHookRoot;
    private final ModelPart hookRoot;

    public GrapplingHookRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.hookRoot = context.bakeLayer(LAYER_LOCATION);
        cachedHookRoot = this.hookRoot;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Compact chrome grapple shaft & collar (uses belt chrome band UV at 0,0)
        root.addOrReplaceChild("shaft", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.1F, -1.1F, -2.6F, 2.2F, 2.2F, 4.4F, CubeDeformation.NONE)
                        .texOffs(0, 16).addBox(-1.45F, -1.45F, -1.2F, 2.9F, 2.9F, 1.3F, CubeDeformation.NONE),
                PartPose.ZERO);

        // Indigo-periwinkle heart emblem core on the grapple head (uses belt heart gem UV at 16,32 & 32,32)
        root.addOrReplaceChild("heart_core", CubeListBuilder.create()
                        .texOffs(16, 32).addBox(-1.2F, -1.2F, -2.95F, 2.4F, 2.4F, 0.55F, CubeDeformation.NONE)
                        .texOffs(32, 32).addBox(0.15F, -0.55F, -3.05F, 0.55F, 0.65F, 0.15F, CubeDeformation.NONE),
                PartPose.ZERO);

        // Three splayed metallic chrome grappling prongs (120 degrees apart)
        for (int i = 0; i < 3; i++) {
            float roll = (float) (i * (Math.PI * 2.0D / 3.0D));
            PartDefinition prong = root.addOrReplaceChild("prong_" + i,
                    CubeListBuilder.create()
                            .texOffs(0, 16).addBox(-0.55F, 0.9F, -1.8F, 1.1F, 2.4F, 1.1F, CubeDeformation.NONE)
                            .texOffs(0, 0).addBox(-0.45F, 2.7F, -0.95F, 0.9F, 1.25F, 2.1F, CubeDeformation.NONE),
                    PartPose.rotation(0.28F, 0.0F, roll));
            prong.addOrReplaceChild("tip_" + i,
                    CubeListBuilder.create()
                            .texOffs(32, 32).addBox(-0.35F, 3.1F, 0.85F, 0.7F, 0.8F, 0.9F, CubeDeformation.NONE),
                    PartPose.ZERO);
        }

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public boolean shouldRender(GrapplingHookEntity entity, Frustum camera, double camX, double camY, double camZ) {
        return true;
    }

    @Override
    public void render(GrapplingHookEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(BELT_TEXTURE));

        // 1. Render the chrome & indigo-heart grapple hook head at the entity's position
        poseStack.pushPose();
        float yaw = Mth.lerp(partialTick, entity.yRotO, entity.getYRot());
        float pitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
        poseStack.mulPose(Axis.YP.rotationDegrees(yaw - 180.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(-pitch));
        poseStack.scale(0.55F, 0.55F, 0.55F);
        this.hookRoot.render(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();

        // 2. Render the metallic chrome bungee cord from the owner's waist belt to the hook
        Entity owner = entity.getOwner();
        if (owner == null || !owner.isAlive()) {
            return;
        }

        double hookX = Mth.lerp(partialTick, entity.xo, entity.getX());
        double hookY = Mth.lerp(partialTick, entity.yo, entity.getY());
        double hookZ = Mth.lerp(partialTick, entity.zo, entity.getZ());

        Vec3 beltPos = resolveBeltOrigin(owner, partialTick);
        float dx = (float) (beltPos.x - hookX);
        float dy = (float) (beltPos.y - hookY);
        float dz = (float) (beltPos.z - hookZ);

        renderBungeeCord(poseStack, consumer, dx, dy, dz, entity.isLatched(), packedLight);
    }

    /**
     * Client-side hold-C aim preview: shows the chrome hook anchored on the targeted spot
     * with a taut silver bungee cord from the player's waist before releasing C to launch.
     */
    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            return;
        }
        if (!GadgetWheelClientEvents.isHoldingGrappleAim()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        Level level = mc.level;
        if (player == null || level == null || !player.isAlive() || player.isSpectator()) {
            return;
        }

        ModelPart root = cachedHookRoot;
        if (root == null) {
            root = mc.getEntityModels().bakeLayer(LAYER_LOCATION);
            cachedHookRoot = root;
        }

        float partialTick = event.getPartialTick();
        Vec3 eyePos = player.getEyePosition(partialTick);
        Vec3 look = player.getViewVector(partialTick);
        Vec3 endPos = eyePos.add(look.scale(AIM_PREVIEW_RANGE));

        BlockHitResult blockHit = level.clip(new ClipContext(
                eyePos, endPos, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        double maxDistSqr = blockHit.getType() != HitResult.Type.MISS
                ? blockHit.getLocation().distanceToSqr(eyePos)
                : AIM_PREVIEW_RANGE * AIM_PREVIEW_RANGE;

        AABB searchBox = player.getBoundingBox().expandTowards(look.scale(AIM_PREVIEW_RANGE)).inflate(1.0D);
        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
                level, player, eyePos, endPos, searchBox,
                e -> !e.isSpectator() && e.isPickable(), 0.2F);

        Vec3 targetPos;
        if (entityHit != null && entityHit.getLocation().distanceToSqr(eyePos) < maxDistSqr) {
            targetPos = entityHit.getLocation();
        } else if (blockHit.getType() != HitResult.Type.MISS) {
            targetPos = blockHit.getLocation();
        } else {
            return;
        }

        Vec3 camPos = event.getCamera().getPosition();
        Vec3 beltPos = resolveBeltOrigin(player, partialTick);
        int packedLight = LevelRenderer.getLightColor(level, BlockPos.containing(targetPos));

        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource bufferSource = mc.renderBuffers().bufferSource();
        VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(BELT_TEXTURE));

        poseStack.pushPose();
        poseStack.translate(targetPos.x - camPos.x, targetPos.y - camPos.y, targetPos.z - camPos.z);

        // Render the chrome & indigo-heart grapple head oriented along the aim line
        float yaw = Mth.lerp(partialTick, player.yRotO, player.getYRot());
        float pitch = Mth.lerp(partialTick, player.xRotO, player.getXRot());
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(pitch));
        poseStack.scale(0.55F, 0.55F, 0.55F);
        root.render(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();

        // Render the taut metallic chrome bungee cord from the waist belt to the target
        float dx = (float) (beltPos.x - targetPos.x);
        float dy = (float) (beltPos.y - targetPos.y);
        float dz = (float) (beltPos.z - targetPos.z);
        renderBungeeCord(poseStack, consumer, dx, dy, dz, true, packedLight);

        poseStack.popPose();
        bufferSource.endBatch(RenderType.entityCutoutNoCull(BELT_TEXTURE));
    }

    private static void renderBungeeCord(PoseStack poseStack, VertexConsumer consumer,
                                         float dx, float dy, float dz,
                                         boolean taut, int packedLight) {
        float length = Mth.sqrt(dx * dx + dy * dy + dz * dz);
        if (length < 0.05F) {
            return;
        }

        float dirX = dx / length;
        float dirY = dy / length;
        float dirZ = dz / length;

        float refX = Math.abs(dirY) > 0.92F ? 1.0F : 0.0F;
        float refY = Math.abs(dirY) > 0.92F ? 0.0F : 1.0F;
        float refZ = 0.0F;

        float ax = dirY * refZ - dirZ * refY;
        float ay = dirZ * refX - dirX * refZ;
        float az = dirX * refY - dirY * refX;
        float aLen = Mth.sqrt(ax * ax + ay * ay + az * az);
        if (aLen < 1.0E-4F) {
            return;
        }
        ax = (ax / aLen) * CORD_HALF_WIDTH;
        ay = (ay / aLen) * CORD_HALF_WIDTH;
        az = (az / aLen) * CORD_HALF_WIDTH;

        float bx = dirY * az - dirZ * ay;
        float by = dirZ * ax - dirX * az;
        float bz = dirX * ay - dirY * ax;
        float bLen = Mth.sqrt(bx * bx + by * by + bz * bz);
        if (bLen < 1.0E-4F) {
            return;
        }
        bx = (bx / bLen) * CORD_HALF_WIDTH;
        by = (by / bLen) * CORD_HALF_WIDTH;
        bz = (bz / bLen) * CORD_HALF_WIDTH;

        int segments = taut ? 1 : FLIGHT_SEGMENTS;
        float maxSag = taut ? 0.0F : Math.min(0.42F, length * 0.055F);

        Matrix4f pose = poseStack.last().pose();
        Matrix3f normal = poseStack.last().normal();

        float u0 = 0.02F;
        float u1 = 0.46F;
        float v0 = 0.04F;
        float v1 = 0.20F;

        float prevX = 0.0F;
        float prevY = 0.0F;
        float prevZ = 0.0F;

        for (int i = 1; i <= segments; i++) {
            float t = (float) i / segments;
            float sag = -4.0F * t * (1.0F - t) * maxSag;
            float curX = dx * t;
            float curY = dy * t + sag;
            float curZ = dz * t;

            emitCordQuad(consumer, pose, normal,
                    prevX, prevY, prevZ, curX, curY, curZ,
                    ax, ay, az, u0, u1, v0, v1, packedLight);
            emitCordQuad(consumer, pose, normal,
                    prevX, prevY, prevZ, curX, curY, curZ,
                    bx, by, bz, u0, u1, v0, v1, packedLight);

            prevX = curX;
            prevY = curY;
            prevZ = curZ;
        }
    }

    private static Vec3 resolveBeltOrigin(Entity owner, float partialTick) {
        double ox = Mth.lerp(partialTick, owner.xo, owner.getX());
        double oy = Mth.lerp(partialTick, owner.yo, owner.getY());
        double oz = Mth.lerp(partialTick, owner.zo, owner.getZ());

        Minecraft mc = Minecraft.getInstance();
        boolean isFirstPersonSelf = (owner == mc.player && mc.options.getCameraType().isFirstPerson());
        if (isFirstPersonSelf) {
            Vec3 look = owner.getViewVector(partialTick);
            return new Vec3(
                    ox + look.x * 0.28D,
                    oy + owner.getEyeHeight() - 0.36D + look.y * 0.14D,
                    oz + look.z * 0.28D
            );
        }

        float bodyYaw = owner instanceof LivingEntity living
                ? Mth.lerp(partialTick, living.yBodyRotO, living.yBodyRot)
                : Mth.lerp(partialTick, owner.yRotO, owner.getYRot());
        float rad = bodyYaw * Mth.DEG_TO_RAD;
        double forwardX = -Mth.sin(rad) * 0.22D;
        double forwardZ = Mth.cos(rad) * 0.22D;
        double waistY = oy + owner.getBbHeight() * 0.56D;
        return new Vec3(ox + forwardX, waistY, oz + forwardZ);
    }

    private static void emitCordQuad(VertexConsumer consumer, Matrix4f pose, Matrix3f normal,
                                     float x0, float y0, float z0,
                                     float x1, float y1, float z1,
                                     float ox, float oy, float oz,
                                     float u0, float u1, float v0, float v1,
                                     int light) {
        consumer.vertex(pose, x0 - ox, y0 - oy, z0 - oz)
                .color(255, 255, 255, 255).uv(u0, v0)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                .normal(normal, 0.0F, 1.0F, 0.0F).endVertex();
        consumer.vertex(pose, x0 + ox, y0 + oy, z0 + oz)
                .color(255, 255, 255, 255).uv(u0, v1)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                .normal(normal, 0.0F, 1.0F, 0.0F).endVertex();
        consumer.vertex(pose, x1 + ox, y1 + oy, z1 + oz)
                .color(255, 255, 255, 255).uv(u1, v1)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                .normal(normal, 0.0F, 1.0F, 0.0F).endVertex();
        consumer.vertex(pose, x1 - ox, y1 - oy, z1 - oz)
                .color(255, 255, 255, 255).uv(u1, v0)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                .normal(normal, 0.0F, 1.0F, 0.0F).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(GrapplingHookEntity entity) {
        return BELT_TEXTURE;
    }
}
