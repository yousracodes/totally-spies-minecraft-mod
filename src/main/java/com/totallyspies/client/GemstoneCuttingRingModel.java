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
 * Cached 3D finger-ring model for the Gemstone Cutting Ring (third and first person).
 * A slim lavender-purple band on the index-finger column (so it can share a hand with the other
 * WOOHP rings on the ring-finger column), a silver prong setting and a faceted violet diamond
 * with a small glowing sparkle on its table. Wide and slim skins, 32x32 texture.
 */
@OnlyIn(Dist.CLIENT)
public final class GemstoneCuttingRingModel extends HumanoidModel<LivingEntity> {
    public static final ModelLayerLocation WIDE_LAYER = new ModelLayerLocation(
            new ResourceLocation(TotallySpies.MOD_ID, "gemstone_cutting_ring"), "wide");
    public static final ModelLayerLocation SLIM_LAYER = new ModelLayerLocation(
            new ResourceLocation(TotallySpies.MOD_ID, "gemstone_cutting_ring"), "slim");
    private static final ResourceLocation TEXTURE = new ResourceLocation(
            TotallySpies.MOD_ID, "textures/entity/gemstone_cutting_ring.png");

    private static GemstoneCuttingRingModel wideModel;
    private static GemstoneCuttingRingModel slimModel;

    private final ArmRingParts rightParts;
    private final ArmRingParts leftParts;

    private GemstoneCuttingRingModel(ModelPart root) {
        super(root, RenderType::entityCutoutNoCull);
        this.rightParts = new ArmRingParts(this.rightArm);
        this.leftParts = new ArmRingParts(this.leftArm);
    }

    public static GemstoneCuttingRingModel get(boolean slim) {
        if (slim) {
            if (slimModel == null) {
                slimModel = new GemstoneCuttingRingModel(
                        Minecraft.getInstance().getEntityModels().bakeLayer(SLIM_LAYER));
            }
            return slimModel;
        }
        if (wideModel == null) {
            wideModel = new GemstoneCuttingRingModel(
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
        float bandY = 8.95F;
        float bandHeight = 0.80F;
        float centerY = bandY + bandHeight / 2.0F;
        // Index-finger column (front of the hand); the other rings sit on z = 0.35
        float fingerZ = -1.05F;
        float fingerWidthZ = 1.10F;
        float outerFace = isRight ? (minX - 0.16F) : (minX + width + 0.16F);

        arm.addOrReplaceChild("ring_body", CubeListBuilder.create()
                        // Lavender-purple band hugging one finger
                        .texOffs(0, 0)
                        .addBox(minX - 0.16F, bandY, fingerZ - fingerWidthZ / 2.0F,
                                width + 0.32F, bandHeight, fingerWidthZ, CubeDeformation.NONE)
                        // Silver prong setting on the back of the finger
                        .texOffs(0, 10)
                        .addBox(outX(outerFace, 0.0F, 0.20F, isRight), centerY - 0.50F, fingerZ - 0.50F,
                                0.20F, 1.00F, 1.00F, CubeDeformation.NONE)
                        // Violet diamond: pavilion, girdle, crown (stepped so it reads as a faceted gem)
                        .texOffs(16, 10)
                        .addBox(outX(outerFace, 0.20F, 0.16F, isRight), centerY - 0.42F, fingerZ - 0.42F,
                                0.16F, 0.84F, 0.84F, CubeDeformation.NONE)
                        .texOffs(16, 14)
                        .addBox(outX(outerFace, 0.36F, 0.18F, isRight), centerY - 0.58F, fingerZ - 0.58F,
                                0.18F, 1.16F, 1.16F, CubeDeformation.NONE)
                        .texOffs(16, 18)
                        .addBox(outX(outerFace, 0.54F, 0.16F, isRight), centerY - 0.40F, fingerZ - 0.40F,
                                0.16F, 0.80F, 0.80F, CubeDeformation.NONE),
                PartPose.ZERO);

        // Glowing sparkle on the gem's table
        arm.addOrReplaceChild("gem_sparkle", CubeListBuilder.create()
                        .texOffs(16, 24)
                        .addBox(outX(outerFace, 0.70F, 0.06F, isRight), centerY - 0.20F, fingerZ - 0.20F,
                                0.06F, 0.40F, 0.40F, CubeDeformation.NONE),
                PartPose.ZERO);
    }

    /** X origin of a box of {@code thickness} starting {@code offset} away from the outer face of the hand. */
    private static float outX(float outerFace, float offset, float thickness, boolean isRight) {
        return isRight ? outerFace - offset - thickness : outerFace + offset;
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
        parts.gemSparkle.visible = false;
        parts.arm.render(pose, baseConsumer, light, OverlayTexture.NO_OVERLAY);

        VertexConsumer glowConsumer = buffer.getBuffer(RenderType.eyes(TEXTURE));
        parts.ringBody.visible = false;
        parts.gemSparkle.visible = true;
        parts.arm.render(pose, glowConsumer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);

        parts.ringBody.visible = true;
        parts.gemSparkle.visible = true;
    }

    private static final class ArmRingParts {
        final ModelPart arm;
        final ModelPart ringBody;
        final ModelPart gemSparkle;

        ArmRingParts(ModelPart arm) {
            this.arm = arm;
            this.ringBody = arm.getChild("ring_body");
            this.gemSparkle = arm.getChild("gem_sparkle");
        }
    }
}
