package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.totallyspies.TotallySpies;
import com.totallyspies.entity.HairbrushGrappleEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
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
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Renders the Pink Hairbrush grappling hook head and a bold, always-visible hot-pink spy rope
 * connecting the player's hairbrush hand (raised overhead when hanging) to the hook.
 */
@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID, value = Dist.CLIENT)
public final class HairbrushGrappleRenderer extends EntityRenderer<HairbrushGrappleEntity> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            new ResourceLocation(TotallySpies.MOD_ID, "hairbrush_grapple"), "main");

    private static final ResourceLocation TEXTURE = new ResourceLocation(
            TotallySpies.MOD_ID, "textures/item/hairbrush.png");

    private static final float ROPE_RADIUS = 0.044F;
    private static final int ROPE_SIDES = 6;
    private static final int FLIGHT_SEGMENTS = 8;

    private final ModelPart hookRoot;

    public HairbrushGrappleRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.hookRoot = context.bakeLayer(LAYER_LOCATION);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Hot-pink shaft & silver collar
        root.addOrReplaceChild("shaft", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.0F, -1.0F, -2.5F, 2.0F, 2.0F, 4.2F, CubeDeformation.NONE)
                        .texOffs(32, 0).addBox(-1.35F, -1.35F, -1.1F, 2.7F, 2.7F, 1.2F, CubeDeformation.NONE),
                PartPose.ZERO);

        // Ice-blue crystal tip cap
        root.addOrReplaceChild("tip_core", CubeListBuilder.create()
                        .texOffs(0, 32).addBox(-0.9F, -0.9F, -2.9F, 1.8F, 1.8F, 0.55F, CubeDeformation.NONE),
                PartPose.ZERO);

        // Three splayed silver prongs with pink accents
        for (int i = 0; i < 3; i++) {
            float roll = (float) (i * (Math.PI * 2.0D / 3.0D));
            PartDefinition prong = root.addOrReplaceChild("prong_" + i,
                    CubeListBuilder.create()
                            .texOffs(32, 0).addBox(-0.5F, 0.85F, -1.7F, 1.0F, 2.3F, 1.0F, CubeDeformation.NONE)
                            .texOffs(32, 16).addBox(-0.4F, 2.6F, -0.9F, 0.8F, 1.2F, 2.0F, CubeDeformation.NONE),
                    PartPose.rotation(0.28F, 0.0F, roll));
            prong.addOrReplaceChild("tip_" + i,
                    CubeListBuilder.create()
                            .texOffs(0, 0).addBox(-0.32F, 3.0F, 0.85F, 0.64F, 0.75F, 0.85F, CubeDeformation.NONE),
                    PartPose.ZERO);
        }

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public boolean shouldRender(HairbrushGrappleEntity entity, Frustum camera, double camX, double camY, double camZ) {
        return true;
    }

    @Override
    public void render(HairbrushGrappleEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));

        // Render the 3-prong pink-and-silver grapple head at the hook position
        poseStack.pushPose();
        float yaw = Mth.lerp(partialTick, entity.yRotO, entity.getYRot());
        float pitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
        poseStack.mulPose(Axis.YP.rotationDegrees(yaw - 180.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(-pitch));
        poseStack.scale(0.58F, 0.58F, 0.58F);
        this.hookRoot.render(poseStack, consumer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
    }

    /**
     * Renders every active Hairbrush pink rope directly in the AFTER_ENTITIES world pass so
     * the pink rope is NEVER culled even when the hook is high overhead outside the camera frustum.
     */
    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            return;
        }

        float partialTick = event.getPartialTick();
        Vec3 camPos = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource bufferSource = mc.renderBuffers().bufferSource();
        VertexConsumer consumer = null;

        for (HairbrushGrappleEntity hook : HairbrushGrappleEntity.clientHooks()) {
            if (!hook.isAlive() || hook.level() != level) {
                continue;
            }
            Entity owner = hook.getOwner();
            if (owner == null || !owner.isAlive()) {
                continue;
            }

            if (consumer == null) {
                consumer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
            }

            double hookX = Mth.lerp(partialTick, hook.xo, hook.getX());
            double hookY = Mth.lerp(partialTick, hook.yo, hook.getY());
            double hookZ = Mth.lerp(partialTick, hook.zo, hook.getZ());

            boolean hanging = owner instanceof Player p && hook.isHangingInAir(p);
            Vec3 handPos = resolveHandOrigin(owner, hook.isMainHand(), hanging, partialTick);

            poseStack.pushPose();
            poseStack.translate(hookX - camPos.x, hookY - camPos.y, hookZ - camPos.z);

            float dx = (float) (handPos.x - hookX);
            float dy = (float) (handPos.y - hookY);
            float dz = (float) (handPos.z - hookZ);

            BlockPos midPos = BlockPos.containing(
                    (hookX + handPos.x) * 0.5D,
                    (hookY + handPos.y) * 0.5D,
                    (hookZ + handPos.z) * 0.5D
            );
            int worldLight = LevelRenderer.getLightColor(level, midPos);
            int blockLight = Math.max(8, LightTexture.block(worldLight));
            int skyLight = Math.max(8, LightTexture.sky(worldLight));
            int ropeLight = LightTexture.pack(blockLight, skyLight);

            render3DPinkRope(poseStack, consumer, dx, dy, dz, hook.isTaut(), ropeLight);
            poseStack.popPose();
        }

        if (consumer != null) {
            bufferSource.endBatch(RenderType.entityCutoutNoCull(TEXTURE));
        }
    }

    private static Vec3 resolveHandOrigin(Entity owner, boolean mainHand, boolean hanging, float partialTick) {
        double ox = Mth.lerp(partialTick, owner.xo, owner.getX());
        double oy = Mth.lerp(partialTick, owner.yo, owner.getY());
        double oz = Mth.lerp(partialTick, owner.zo, owner.getZ());

        int armSide = 1;
        if (owner instanceof Player player) {
            boolean rightArm = (player.getMainArm() == HumanoidArm.RIGHT) == mainHand;
            armSide = rightArm ? 1 : -1;
        }

        Minecraft mc = Minecraft.getInstance();
        boolean isFirstPersonSelf = (owner == mc.player && mc.options.getCameraType().isFirstPerson());
        if (isFirstPersonSelf) {
            Vec3 look = owner.getViewVector(partialTick);
            Vec3 right = look.cross(new Vec3(0.0D, 1.0D, 0.0D));
            if (right.lengthSqr() > 1.0E-4D) {
                right = right.normalize();
            } else {
                right = new Vec3(1.0D, 0.0D, 0.0D);
            }
            return new Vec3(
                    ox + look.x * 0.42D + right.x * (0.28D * armSide),
                    oy + owner.getEyeHeight() - 0.18D + look.y * 0.22D,
                    oz + look.z * 0.42D + right.z * (0.28D * armSide)
            );
        }

        float bodyYaw = owner instanceof LivingEntity living
                ? Mth.lerp(partialTick, living.yBodyRotO, living.yBodyRot)
                : Mth.lerp(partialTick, owner.yRotO, owner.getYRot());
        float rad = bodyYaw * Mth.DEG_TO_RAD;
        double sideX = -Mth.cos(rad) * (0.24D * armSide);
        double sideZ = -Mth.sin(rad) * (0.24D * armSide);

        if (hanging) {
            // Connects straight into the raised overhead hand gripping the rope!
            double forwardX = -Mth.sin(rad) * 0.08D;
            double forwardZ = Mth.cos(rad) * 0.08D;
            return new Vec3(ox + forwardX + sideX, oy + owner.getBbHeight() + 0.34D, oz + forwardZ + sideZ);
        }

        double forwardX = -Mth.sin(rad) * 0.34D;
        double forwardZ = Mth.cos(rad) * 0.34D;
        double handY = oy + owner.getBbHeight() * 0.62D;
        return new Vec3(ox + forwardX + sideX, handY, oz + forwardZ + sideZ);
    }

    /**
     * Renders a true 6-sided 3D cylindrical rope textured with the exact hot-pink hairbrush body
     * region (top-left quadrant of hairbrush.png) and subtle cylindrical + braided-strand shading.
     */
    private static void render3DPinkRope(PoseStack poseStack, VertexConsumer consumer,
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

        // Orthonormal basis (uAxis, vAxis) perpendicular to the rope direction
        float ux = dirY * refZ - dirZ * refY;
        float uy = dirZ * refX - dirX * refZ;
        float uz = dirX * refY - dirY * refX;
        float uLen = Mth.sqrt(ux * ux + uy * uy + uz * uz);
        if (uLen < 1.0E-4F) {
            return;
        }
        ux /= uLen;
        uy /= uLen;
        uz /= uLen;

        float vx = dirY * uz - dirZ * uy;
        float vy = dirZ * ux - dirX * uz;
        float vz = dirX * uy - dirY * ux;
        float vLen = Mth.sqrt(vx * vx + vy * vy + vz * vz);
        if (vLen < 1.0E-4F) {
            return;
        }
        vx /= vLen;
        vy /= vLen;
        vz /= vLen;

        // Subdivide along length so braided 3D rope rings tile cleanly without texture stretching
        int segments = taut ? Mth.clamp(Mth.ceil(length * 2.2F), 2, 48) : FLIGHT_SEGMENTS;
        float maxSag = taut ? 0.0F : Math.min(0.36F, length * 0.05F);

        Matrix4f pose = poseStack.last().pose();
        Matrix3f normal = poseStack.last().normal();

        // Sample directly from the hairbrush hot-pink body quadrant (top-left of hairbrush.png)
        float uMin = 0.06F;
        float uMax = 0.44F;
        float vMin = 0.06F;
        float vMax = 0.44F;

        float[] ringCos = new float[ROPE_SIDES + 1];
        float[] ringSin = new float[ROPE_SIDES + 1];
        for (int s = 0; s <= ROPE_SIDES; s++) {
            float angle = (float) (s * (Math.PI * 2.0D / ROPE_SIDES));
            ringCos[s] = Mth.cos(angle);
            ringSin[s] = Mth.sin(angle);
        }

        float prevX = 0.0F;
        float prevY = 0.0F;
        float prevZ = 0.0F;

        for (int i = 1; i <= segments; i++) {
            float t = (float) i / segments;
            float sag = -4.0F * t * (1.0F - t) * maxSag;
            float curX = dx * t;
            float curY = dy * t + sag;
            float curZ = dz * t;

            // Subtle braided rope radius/shade alternation along segments for tactile 3D look
            float strandShade = (i % 2 == 0) ? 1.0F : 0.90F;
            float r0 = (i % 2 == 0) ? ROPE_RADIUS : ROPE_RADIUS * 0.92F;
            float r1 = (i % 2 == 0) ? ROPE_RADIUS * 0.92F : ROPE_RADIUS;

            for (int s = 0; s < ROPE_SIDES; s++) {
                float c0 = ringCos[s];
                float sn0 = ringSin[s];
                float c1 = ringCos[s + 1];
                float sn1 = ringSin[s + 1];

                // Outward normal for this cylindrical facet
                float mc = (c0 + c1) * 0.5F;
                float msn = (sn0 + sn1) * 0.5F;
                float nx = ux * mc + vx * msn;
                float ny = uy * mc + vy * msn;
                float nz = uz * mc + vz * msn;

                // Directional cylindrical shading gives crisp 3D roundness from every angle
                float cylShade = 0.78F + 0.22F * Math.max(0.0F, ny * 0.65F + nx * 0.35F + 0.45F);
                int shade = Mth.clamp((int) (255.0F * cylShade * strandShade), 155, 255);

                float off0x = (ux * c0 + vx * sn0);
                float off0y = (uy * c0 + vy * sn0);
                float off0z = (uz * c0 + vz * sn0);

                float off1x = (ux * c1 + vx * sn1);
                float off1y = (uy * c1 + vy * sn1);
                float off1z = (uz * c1 + vz * sn1);

                float su0 = Mth.lerp((float) s / ROPE_SIDES, uMin, uMax);
                float su1 = Mth.lerp((float) (s + 1) / ROPE_SIDES, uMin, uMax);

                consumer.vertex(pose, prevX + off0x * r0, prevY + off0y * r0, prevZ + off0z * r0)
                        .color(shade, shade, shade, 255).uv(su0, vMin)
                        .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(packedLight)
                        .normal(normal, nx, ny, nz).endVertex();
                consumer.vertex(pose, prevX + off1x * r0, prevY + off1y * r0, prevZ + off1z * r0)
                        .color(shade, shade, shade, 255).uv(su1, vMin)
                        .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(packedLight)
                        .normal(normal, nx, ny, nz).endVertex();
                consumer.vertex(pose, curX + off1x * r1, curY + off1y * r1, curZ + off1z * r1)
                        .color(shade, shade, shade, 255).uv(su1, vMax)
                        .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(packedLight)
                        .normal(normal, nx, ny, nz).endVertex();
                consumer.vertex(pose, curX + off0x * r1, curY + off0y * r1, curZ + off0z * r1)
                        .color(shade, shade, shade, 255).uv(su0, vMax)
                        .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(packedLight)
                        .normal(normal, nx, ny, nz).endVertex();
            }

            prevX = curX;
            prevY = curY;
            prevZ = curZ;
        }
    }

    @Override
    public ResourceLocation getTextureLocation(HairbrushGrappleEntity entity) {
        return TEXTURE;
    }
}
