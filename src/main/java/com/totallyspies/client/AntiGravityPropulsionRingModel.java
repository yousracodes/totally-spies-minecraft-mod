package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.totallyspies.TotallySpies;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Cached 3D knuckle-ring model for the Anti-Gravity Propulsion Ring in third-person and first-person views.
 * Positioned low on the hand with a slim pastel-pink ring band, compact golden-amber emitter disc,
 * and a small glowing magenta propulsion crystal (wide and slim player skins, 32x32 pixel-art texture).
 */
@OnlyIn(Dist.CLIENT)
public final class AntiGravityPropulsionRingModel extends HumanoidModel<LivingEntity> {
    public static final ModelLayerLocation WIDE_LAYER = new ModelLayerLocation(
            new ResourceLocation(TotallySpies.MOD_ID, "anti_gravity_propulsion_ring"), "wide");
    public static final ModelLayerLocation SLIM_LAYER = new ModelLayerLocation(
            new ResourceLocation(TotallySpies.MOD_ID, "anti_gravity_propulsion_ring"), "slim");
    private static final ResourceLocation TEXTURE = new ResourceLocation(
            TotallySpies.MOD_ID, "textures/entity/anti_gravity_propulsion_ring.png");

    private static AntiGravityPropulsionRingModel wideModel;
    private static AntiGravityPropulsionRingModel slimModel;

    private final ArmRingParts rightParts;
    private final ArmRingParts leftParts;

    private AntiGravityPropulsionRingModel(ModelPart root) {
        super(root, RenderType::entityCutoutNoCull);
        this.rightParts = new ArmRingParts(this.rightArm);
        this.leftParts = new ArmRingParts(this.leftArm);
    }

    public static AntiGravityPropulsionRingModel get(boolean slim) {
        if (slim) {
            if (slimModel == null) {
                slimModel = new AntiGravityPropulsionRingModel(
                        Minecraft.getInstance().getEntityModels().bakeLayer(SLIM_LAYER));
            }
            return slimModel;
        }
        if (wideModel == null) {
            wideModel = new AntiGravityPropulsionRingModel(
                    Minecraft.getInstance().getEntityModels().bakeLayer(WIDE_LAYER));
        }
        return wideModel;
    }

    public static LayerDefinition createLayer(boolean slim) {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();
        float width = slim ? 3.0F : 4.0F;
        float pivotY = slim ? 2.5F : 2.0F;

        PartDefinition rightArmDef = root.addOrReplaceChild(
                "right_arm", CubeListBuilder.create(), PartPose.offset(-5.0F, pivotY, 0.0F));
        addRingParts(rightArmDef, slim ? -2.0F : -3.0F, width, true);

        PartDefinition leftArmDef = root.addOrReplaceChild(
                "left_arm", CubeListBuilder.create(), PartPose.offset(5.0F, pivotY, 0.0F));
        addRingParts(leftArmDef, -1.0F, width, false);

        return LayerDefinition.create(mesh, 32, 32);
    }

    private static void addRingParts(PartDefinition arm, float minX, float width, boolean isRight) {
        // Single-finger ring positioned on the ring-finger column (leaves neighboring fingers bare skin)
        float bandY = 8.95F;
        float bandHeight = 0.80F;
        float centerY = bandY + bandHeight / 2.0F;
        float fingerZ = 0.35F;
        float fingerWidthZ = 1.20F;

        // Outer (back-of-hand) X face: -X on right arm, +X on left arm
        float emitterBaseX = isRight ? (minX - 0.44F) : (minX + width + 0.14F);
        float emitterCapX = isRight ? (minX - 0.54F) : (minX + width + 0.36F);
        float crystalX = isRight ? (minX - 0.52F) : (minX + width + 0.26F);

        arm.addOrReplaceChild("ring_body", CubeListBuilder.create()
                        // Narrow single-finger magenta band hugging only the ring finger
                        .texOffs(0, 0)
                        .addBox(minX - 0.16F, bandY, fingerZ - fingerWidthZ / 2.0F,
                                width + 0.32F, bandHeight, fingerWidthZ, CubeDeformation.NONE)
                        // Compact crimson-red anti-gravity emitter plate on top of the finger knuckle
                        .texOffs(0, 10)
                        .addBox(emitterBaseX, centerY - 0.42F, fingerZ - 0.54F,
                                0.30F, 0.84F, 1.08F, CubeDeformation.NONE)
                        .texOffs(0, 10)
                        .addBox(emitterCapX, centerY - 0.32F, fingerZ - 0.40F,
                                0.18F, 0.64F, 0.80F, CubeDeformation.NONE),
                PartPose.ZERO);

        // Small glowing magenta propulsion crystal beside the emitter plate
        arm.addOrReplaceChild("thruster_glow", CubeListBuilder.create()
                        .texOffs(16, 10)
                        .addBox(crystalX, centerY - 0.22F, fingerZ - 0.80F,
                                0.26F, 0.44F, 0.34F, CubeDeformation.NONE),
                PartPose.ZERO);
    }

    public void renderThirdPerson(HumanoidArm armSide, ModelPart playerArm, ItemStack stack,
                                  PoseStack pose, MultiBufferSource buffer, int light) {
        ArmRingParts parts = armSide == HumanoidArm.RIGHT ? rightParts : leftParts;
        parts.arm.copyFrom(playerArm);
        renderArm(parts, stack, pose, buffer, light);
    }

    public void renderFirstPerson(HumanoidArm armSide, ItemStack stack,
                                  PoseStack pose, MultiBufferSource buffer, int light) {
        ArmRingParts parts = armSide == HumanoidArm.RIGHT ? rightParts : leftParts;
        parts.arm.resetPose();
        parts.arm.xRot = 0.0F;
        parts.arm.yRot = 0.0F;
        parts.arm.zRot = armSide == HumanoidArm.RIGHT ? 0.1F : -0.1F;
        renderArm(parts, stack, pose, buffer, light);
    }

    private void renderArm(ArmRingParts parts, ItemStack stack, PoseStack pose, MultiBufferSource buffer, int light) {
        VertexConsumer baseConsumer = ItemRenderer.getFoilBufferDirect(
                buffer, renderType(TEXTURE), false, stack.hasFoil());

        parts.ringBody.visible = true;
        parts.thrusterGlow.visible = false;
        parts.arm.render(pose, baseConsumer, light, OverlayTexture.NO_OVERLAY);

        VertexConsumer glowConsumer = buffer.getBuffer(RenderType.eyes(TEXTURE));
        parts.ringBody.visible = false;
        parts.thrusterGlow.visible = true;
        parts.arm.render(pose, glowConsumer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);

        parts.ringBody.visible = true;
        parts.thrusterGlow.visible = true;
    }

    private static final class ArmRingParts {
        final ModelPart arm;
        final ModelPart ringBody;
        final ModelPart thrusterGlow;

        ArmRingParts(ModelPart arm) {
            this.arm = arm;
            this.ringBody = arm.getChild("ring_body");
            this.thrusterGlow = arm.getChild("thruster_glow");
        }
    }
}
