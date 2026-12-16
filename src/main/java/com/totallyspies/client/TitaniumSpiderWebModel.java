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
 * Cached 3D wrist-bracelet model for the Titanium Spider Web gadget.
 * Positioned firmly at the wrist (y = 6.20..7.80) so it stays completely clear of any worn
 * single-finger rings lower on the hand (y = 8.95..9.77) without overlapping or mixing.
 */
@OnlyIn(Dist.CLIENT)
public final class TitaniumSpiderWebModel extends HumanoidModel<LivingEntity> {
    public static final ModelLayerLocation WIDE_LAYER = new ModelLayerLocation(
            new ResourceLocation(TotallySpies.MOD_ID, "titanium_spider_web"), "wide");
    public static final ModelLayerLocation SLIM_LAYER = new ModelLayerLocation(
            new ResourceLocation(TotallySpies.MOD_ID, "titanium_spider_web"), "slim");

    private static final ResourceLocation TEXTURE = new ResourceLocation(
            TotallySpies.MOD_ID, "textures/entity/titanium_spider_web.png");

    private static final float WEB_FACE_SCALE_XY = 0.14F;
    private static final float WEB_FACE_SCALE_Z = 0.18F;
    private static final float TRIGGER_SCALE_XY = 0.12F;
    private static final float TRIGGER_SCALE_Z = 0.20F;

    private static TitaniumSpiderWebModel wideModel;
    private static TitaniumSpiderWebModel slimModel;

    private final ArmBraceletParts rightParts;
    private final ArmBraceletParts leftParts;

    private TitaniumSpiderWebModel(ModelPart root) {
        super(root, RenderType::entityCutoutNoCull);
        this.rightParts = new ArmBraceletParts(this.rightArm);
        this.leftParts = new ArmBraceletParts(this.leftArm);
    }

    public static TitaniumSpiderWebModel get(boolean slim) {
        if (slim) {
            if (slimModel == null) {
                slimModel = new TitaniumSpiderWebModel(
                        Minecraft.getInstance().getEntityModels().bakeLayer(SLIM_LAYER));
            }
            return slimModel;
        }
        if (wideModel == null) {
            wideModel = new TitaniumSpiderWebModel(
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
        addBraceletParts(rightArmDef, slim ? -2.0F : -3.0F, width, true);

        PartDefinition leftArmDef = root.addOrReplaceChild(
                "left_arm", CubeListBuilder.create(), PartPose.offset(5.0F, pivotY, 0.0F));
        addBraceletParts(leftArmDef, -1.0F, width, false);

        return LayerDefinition.create(mesh, 64, 64);
    }

    private static void addBraceletParts(PartDefinition arm, float minX, float width, boolean isRight) {
        // Sits on the wrist (y = 6.20..7.70), leaving >1.2 pixels of clean gap above worn rings (y = 8.95+)
        float bandY = 6.20F;
        float bandHeight = 1.50F;
        float centerY = bandY + bandHeight / 2.0F;

        float housingX = isRight ? (minX - 0.52F) : (minX + width + 0.16F);
        float webFaceX = isRight ? (minX - 0.55F) : (minX + width + 0.55F);
        float triggerX = isRight ? (minX - 0.56F) : (minX + width + 0.56F);
        float faceYRot = isRight ? (float) (Math.PI / 2.0D) : (float) (-Math.PI / 2.0D);

        arm.addOrReplaceChild("cuff_body", CubeListBuilder.create()
                        // Brushed titanium wrist cuff wrapping the wrist cleanly
                        .texOffs(0, 0)
                        .addBox(minX - 0.30F, bandY, -2.30F,
                                width + 0.60F, bandHeight, 4.60F, CubeDeformation.NONE)
                        // Raised titanium web-launcher housing on the outer back-of-wrist face
                        .texOffs(26, 0)
                        .addBox(housingX, centerY - 0.95F, -1.15F,
                                0.36F, 1.90F, 2.30F, CubeDeformation.NONE),
                PartPose.ZERO);

        // Crisp 12x12 UV silver spider-web reticle mounted on the outer wrist housing
        arm.addOrReplaceChild("web_face", CubeListBuilder.create()
                        .texOffs(0, 18)
                        .addBox(-6.0F, -6.0F, -0.5F, 12.0F, 12.0F, 1.0F, CubeDeformation.NONE),
                PartPose.offsetAndRotation(webFaceX, centerY + 0.08F, 0.0F, 0.0F, faceYRot, 0.0F));

        // Glowing violet-magenta launch button at the upper edge of the wrist emitter
        arm.addOrReplaceChild("trigger_glow", CubeListBuilder.create()
                        .texOffs(20, 18)
                        .addBox(-3.0F, -2.0F, -0.5F, 6.0F, 4.0F, 1.0F, CubeDeformation.NONE),
                PartPose.offsetAndRotation(triggerX, centerY - 0.78F, 0.0F, 0.0F, faceYRot, 0.0F));
    }

    public void renderThirdPerson(HumanoidArm armSide, ModelPart playerArm, ItemStack stack,
                                  PoseStack pose, MultiBufferSource buffer, int light) {
        ArmBraceletParts parts = armSide == HumanoidArm.RIGHT ? rightParts : leftParts;
        parts.arm.copyFrom(playerArm);
        renderArm(parts, stack, pose, buffer, light);
    }

    public void renderFirstPerson(HumanoidArm armSide, ItemStack stack,
                                  PoseStack pose, MultiBufferSource buffer, int light) {
        ArmBraceletParts parts = armSide == HumanoidArm.RIGHT ? rightParts : leftParts;
        parts.arm.resetPose();
        parts.arm.xRot = 0.0F;
        parts.arm.yRot = 0.0F;
        parts.arm.zRot = armSide == HumanoidArm.RIGHT ? 0.1F : -0.1F;
        renderArm(parts, stack, pose, buffer, light);
    }

    private void renderArm(ArmBraceletParts parts, ItemStack stack,
                           PoseStack pose, MultiBufferSource buffer, int light) {
        VertexConsumer baseConsumer = ItemRenderer.getFoilBufferDirect(
                buffer, renderType(TEXTURE), false, stack.hasFoil());

        parts.cuffBody.visible = true;
        parts.webFace.visible = true;
        parts.triggerGlow.visible = false;
        parts.arm.render(pose, baseConsumer, light, OverlayTexture.NO_OVERLAY);

        VertexConsumer glowConsumer = buffer.getBuffer(RenderType.eyes(TEXTURE));
        parts.cuffBody.visible = false;
        parts.webFace.visible = false;
        parts.triggerGlow.visible = true;
        parts.arm.render(pose, glowConsumer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);

        parts.cuffBody.visible = true;
        parts.webFace.visible = true;
        parts.triggerGlow.visible = true;
    }

    private static final class ArmBraceletParts {
        final ModelPart arm;
        final ModelPart cuffBody;
        final ModelPart webFace;
        final ModelPart triggerGlow;

        ArmBraceletParts(ModelPart arm) {
            this.arm = arm;
            this.cuffBody = arm.getChild("cuff_body");
            this.webFace = arm.getChild("web_face");
            this.triggerGlow = arm.getChild("trigger_glow");
            this.webFace.xScale = WEB_FACE_SCALE_XY;
            this.webFace.yScale = WEB_FACE_SCALE_XY;
            this.webFace.zScale = WEB_FACE_SCALE_Z;
            this.triggerGlow.xScale = TRIGGER_SCALE_XY;
            this.triggerGlow.yScale = TRIGGER_SCALE_XY;
            this.triggerGlow.zScale = TRIGGER_SCALE_Z;
        }
    }
}
