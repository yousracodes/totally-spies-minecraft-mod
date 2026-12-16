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
 * Cached 3D single-finger ring model for the Flashlight Ring in third-person and first-person views.
 * Renders the lavender ring band, square bezel, full-UV sky-blue lens, and a fullbright glowing LED core
 * on either hand (wide and slim player skins).
 */
@OnlyIn(Dist.CLIENT)
public final class FlashlightRingModel extends HumanoidModel<LivingEntity> {
    public static final ModelLayerLocation WIDE_LAYER = new ModelLayerLocation(
            new ResourceLocation(TotallySpies.MOD_ID, "flashlight_ring"), "wide");
    public static final ModelLayerLocation SLIM_LAYER = new ModelLayerLocation(
            new ResourceLocation(TotallySpies.MOD_ID, "flashlight_ring"), "slim");
    private static final ResourceLocation TEXTURE = new ResourceLocation(
            TotallySpies.MOD_ID, "textures/entity/flashlight_ring.png");

    private static final float LENS_SCALE_XY = 0.088F;
    private static final float LENS_SCALE_Z = 0.16F;
    private static final float LED_SCALE_XY = 0.075F;
    private static final float LED_SCALE_Z = 0.16F;

    private static FlashlightRingModel wideModel;
    private static FlashlightRingModel slimModel;

    private final ArmRingParts rightParts;
    private final ArmRingParts leftParts;

    private FlashlightRingModel(ModelPart root) {
        super(root, RenderType::entityCutoutNoCull);
        this.rightParts = new ArmRingParts(this.rightArm);
        this.leftParts = new ArmRingParts(this.leftArm);
    }

    public static FlashlightRingModel get(boolean slim) {
        if (slim) {
            if (slimModel == null) {
                slimModel = new FlashlightRingModel(Minecraft.getInstance().getEntityModels().bakeLayer(SLIM_LAYER));
            }
            return slimModel;
        }
        if (wideModel == null) {
            wideModel = new FlashlightRingModel(Minecraft.getInstance().getEntityModels().bakeLayer(WIDE_LAYER));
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
        float bandHeight = 0.82F;
        float centerY = bandY + bandHeight / 2.0F;
        float fingerZ = 0.35F;
        float fingerWidthZ = 1.22F;

        float bezelX = isRight ? (minX - 0.46F) : (minX + width + 0.12F);
        float lensX = isRight ? (minX - 0.50F) : (minX + width + 0.50F);
        float ledX = isRight ? (minX - 0.56F) : (minX + width + 0.56F);
        float faceYRot = isRight ? (float) (Math.PI / 2.0D) : (float) (-Math.PI / 2.0D);

        arm.addOrReplaceChild("ring_body", CubeListBuilder.create()
                        // Narrow single-finger lavender band hugging only the ring finger
                        .texOffs(0, 0)
                        .addBox(minX - 0.16F, bandY, fingerZ - fingerWidthZ / 2.0F,
                                width + 0.32F, bandHeight, fingerWidthZ, CubeDeformation.NONE)
                        // Compact square lavender bezel facing outward on the back of the hand
                        .texOffs(0, 12)
                        .addBox(bezelX, centerY - 0.54F, fingerZ - 0.58F,
                                0.34F, 1.08F, 1.16F, CubeDeformation.NONE),
                PartPose.ZERO);

        // Full 10x10 UV sky-blue octagonal lens scaled cleanly onto the bezel face
        arm.addOrReplaceChild("lens_plate", CubeListBuilder.create()
                        .texOffs(18, 2)
                        .addBox(-5.0F, -5.0F, -0.5F, 10.0F, 10.0F, 1.0F, CubeDeformation.NONE),
                PartPose.offsetAndRotation(lensX, centerY, fingerZ, 0.0F, faceYRot, 0.0F));

        // Full 6x6 UV glowing pink-red LED core rendered at full brightness
        arm.addOrReplaceChild("led_core", CubeListBuilder.create()
                        .texOffs(16, 16)
                        .addBox(-3.0F, -3.0F, -0.5F, 6.0F, 6.0F, 1.0F, CubeDeformation.NONE),
                PartPose.offsetAndRotation(ledX, centerY, fingerZ, 0.0F, faceYRot, 0.0F));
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
        parts.lensPlate.visible = true;
        parts.ledCore.visible = false;
        parts.arm.render(pose, baseConsumer, light, OverlayTexture.NO_OVERLAY);

        VertexConsumer glowConsumer = buffer.getBuffer(RenderType.eyes(TEXTURE));
        parts.ringBody.visible = false;
        parts.lensPlate.visible = false;
        parts.ledCore.visible = true;
        parts.arm.render(pose, glowConsumer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);

        parts.ringBody.visible = true;
        parts.lensPlate.visible = true;
        parts.ledCore.visible = true;
    }

    private static final class ArmRingParts {
        final ModelPart arm;
        final ModelPart ringBody;
        final ModelPart lensPlate;
        final ModelPart ledCore;

        ArmRingParts(ModelPart arm) {
            this.arm = arm;
            this.ringBody = arm.getChild("ring_body");
            this.lensPlate = arm.getChild("lens_plate");
            this.ledCore = arm.getChild("led_core");
            this.lensPlate.xScale = LENS_SCALE_XY;
            this.lensPlate.yScale = LENS_SCALE_XY;
            this.lensPlate.zScale = LENS_SCALE_Z;
            this.ledCore.xScale = LED_SCALE_XY;
            this.ledCore.yScale = LED_SCALE_XY;
            this.ledCore.zScale = LED_SCALE_Z;
        }
    }
}
