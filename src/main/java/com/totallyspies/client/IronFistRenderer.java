package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.totallyspies.entity.IronFistEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Renders the Iron Fist as a 3D fist on the tip of an elongating 3D mechanical arm. */
public final class IronFistRenderer extends EntityRenderer<IronFistEntity> {
    private static final float FIST_SCALE = 1.25F;
    private static final float ROD_THICKNESS = 1.05F;
    private final IronFistProjectileModel<IronFistEntity> model;

    public IronFistRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new IronFistProjectileModel<>(context.bakeLayer(IronFistProjectileModel.LAYER_LOCATION));
    }

    @Override
    public boolean shouldRender(IronFistEntity entity, Frustum frustum, double camX, double camY, double camZ) {
        return entity.getOwner() != null || super.shouldRender(entity, frustum, camX, camY, camZ);
    }

    @Override
    public void render(IronFistEntity entity, float yaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        double fistX = Mth.lerp(partialTick, entity.xo, entity.getX());
        double fistY = Mth.lerp(partialTick, entity.yo, entity.getY()) + entity.getBbHeight() * 0.5D;
        double fistZ = Mth.lerp(partialTick, entity.zo, entity.getZ());

        Entity owner = entity.getOwner();
        Vec3 armVector = null;
        if (owner instanceof LivingEntity livingOwner) {
            Vec3 handAnchor = getOwnerHandAnchor(livingOwner, partialTick);
            armVector = new Vec3(fistX, fistY, fistZ).subtract(handAnchor);
        }

        Vec3 facing = armVector != null && armVector.lengthSqr() > 1.0E-4D
                ? armVector
                : entity.getDeltaMovement();

        poseStack.pushPose();
        poseStack.translate(0.0D, entity.getBbHeight() * 0.5D, 0.0D);

        if (facing.lengthSqr() > 1.0E-6D) {
            double horizontal = Math.sqrt(facing.x * facing.x + facing.z * facing.z);
            float yawRad = (float) Mth.atan2(facing.x, facing.z);
            float pitchRad = (float) Mth.atan2(facing.y, horizontal);
            poseStack.mulPose(Axis.YP.rotation(yawRad));
            poseStack.mulPose(Axis.XP.rotation(-pitchRad));
        }

        VertexConsumer consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(entity)));

        if (armVector != null) {
            double armLength = armVector.length();
            if (armLength > 0.05D) {
                poseStack.pushPose();
                poseStack.scale(ROD_THICKNESS, ROD_THICKNESS, (float) armLength);
                model.renderArmRod(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY);
                poseStack.popPose();
            }
        }

        poseStack.pushPose();
        poseStack.mulPose(Axis.ZP.rotationDegrees(-10.0F));
        poseStack.scale(FIST_SCALE, FIST_SCALE, FIST_SCALE);
        model.renderFist(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();

        poseStack.popPose();
        super.render(entity, yaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(IronFistEntity entity) {
        return IronFistProjectileModel.TEXTURE;
    }

    private static Vec3 getOwnerHandAnchor(LivingEntity owner, float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        double sideSign = owner.getMainArm() == HumanoidArm.RIGHT ? 1.0D : -1.0D;

        if (owner == minecraft.player && minecraft.options.getCameraType().isFirstPerson()) {
            Vec3 eye = owner.getEyePosition(partialTick);
            Vec3 forward = owner.getViewVector(partialTick).normalize();
            Vec3 right = forward.cross(new Vec3(0.0D, 1.0D, 0.0D));
            if (right.lengthSqr() < 1.0E-5D) {
                right = new Vec3(1.0D, 0.0D, 0.0D);
            } else {
                right = right.normalize();
            }
            Vec3 up = right.cross(forward).normalize();
            return eye.add(forward.scale(0.42D))
                    .add(right.scale(0.36D * sideSign))
                    .add(up.scale(-0.26D));
        }

        double ownerX = Mth.lerp(partialTick, owner.xo, owner.getX());
        double ownerY = Mth.lerp(partialTick, owner.yo, owner.getY()) + owner.getEyeHeight() * 0.72D;
        double ownerZ = Mth.lerp(partialTick, owner.zo, owner.getZ());
        float bodyYawRad = Mth.lerp(partialTick, owner.yBodyRotO, owner.yBodyRot) * ((float) Math.PI / 180.0F);
        double rightX = -Math.cos(bodyYawRad) * 0.34D * sideSign;
        double rightZ = -Math.sin(bodyYawRad) * 0.34D * sideSign;
        return new Vec3(ownerX + rightX, ownerY, ownerZ + rightZ);
    }
}
