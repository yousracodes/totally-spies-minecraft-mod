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
 * Cached 3D wrist-bracelet model for the Ejectabea Bracelet (gold cuff studded with glossy red beads),
 * supporting both wide and slim player arms in third-person and first-person views.
 */
@OnlyIn(Dist.CLIENT)
public final class EjectabeaBraceletModel extends HumanoidModel<LivingEntity> {
    public static final ModelLayerLocation WIDE_LAYER = new ModelLayerLocation(
            new ResourceLocation(TotallySpies.MOD_ID, "ejectabea_bracelet"), "wide");
    public static final ModelLayerLocation SLIM_LAYER = new ModelLayerLocation(
            new ResourceLocation(TotallySpies.MOD_ID, "ejectabea_bracelet"), "slim");

    private static final ResourceLocation TEXTURE = new ResourceLocation(
            TotallySpies.MOD_ID, "textures/entity/ejectabea_bracelet.png");

    private static EjectabeaBraceletModel wideModel;
    private static EjectabeaBraceletModel slimModel;

    private EjectabeaBraceletModel(ModelPart root) {
        super(root, RenderType::entityCutoutNoCull);
    }

    public static EjectabeaBraceletModel get(boolean slim) {
        if (slim) {
            if (slimModel == null) {
                slimModel = new EjectabeaBraceletModel(Minecraft.getInstance().getEntityModels().bakeLayer(SLIM_LAYER));
            }
            return slimModel;
        }
        if (wideModel == null) {
            wideModel = new EjectabeaBraceletModel(Minecraft.getInstance().getEntityModels().bakeLayer(WIDE_LAYER));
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
        addBraceletParts(rightArmDef, slim ? -2.0F : -3.0F, width, slim);

        PartDefinition leftArmDef = root.addOrReplaceChild(
                "left_arm", CubeListBuilder.create(), PartPose.offset(5.0F, pivotY, 0.0F));
        addBraceletParts(leftArmDef, -1.0F, width, slim);

        return LayerDefinition.create(mesh, 64, 64);
    }

    private static void addBraceletParts(PartDefinition arm, float minX, float width, boolean slim) {
        float centerX = minX + width / 2.0F;
        float bandY = 6.35F;
        float bandHeight = 1.35F;
        float beadSize = 0.88F;
        float beadY = bandY + (bandHeight - beadSize) / 2.0F;
        float beadDepth = 0.56F;

        // Polished gold wrist cuff + upper/lower beveled gold rim trims
        arm.addOrReplaceChild("gold_band", CubeListBuilder.create()
                        .texOffs(0, 0)
                        .addBox(minX - 0.34F, bandY, -2.34F,
                                width + 0.68F, bandHeight, 4.68F, CubeDeformation.NONE)
                        .texOffs(0, 16)
                        .addBox(minX - 0.40F, bandY - 0.08F, -2.40F,
                                width + 0.80F, 0.24F, 4.80F, CubeDeformation.NONE)
                        .texOffs(0, 16)
                        .addBox(minX - 0.40F, bandY + bandHeight - 0.16F, -2.40F,
                                width + 0.80F, 0.24F, 4.80F, CubeDeformation.NONE),
                PartPose.ZERO);

        // Glossy ruby-red marble beads seated evenly around all four sides of the wrist band
        CubeListBuilder beads = CubeListBuilder.create();
        float[] xOffsets = slim
                ? new float[]{-0.82F, 0.82F}
                : new float[]{-1.34F, 0.0F, 1.34F};
        for (float dx : xOffsets) {
            float bx = centerX + dx - beadSize / 2.0F;
            // Front (-Z) and Back (+Z) beads
            beads.texOffs(0, 32).addBox(bx, beadY, -2.34F - beadDepth + 0.14F,
                    beadSize, beadSize, beadDepth, CubeDeformation.NONE);
            beads.texOffs(8, 32).addBox(bx, beadY, 2.34F - 0.14F,
                    beadSize, beadSize, beadDepth, CubeDeformation.NONE);
        }

        float[] zOffsets = new float[]{-0.98F, 0.98F};
        for (float dz : zOffsets) {
            float bz = dz - beadSize / 2.0F;
            // Left (-X) and Right (+X) side beads
            beads.texOffs(16, 32).addBox(minX - 0.34F - beadDepth + 0.14F, beadY, bz,
                    beadDepth, beadSize, beadSize, CubeDeformation.NONE);
            beads.texOffs(24, 32).addBox(minX + width + 0.34F - 0.14F, beadY, bz,
                    beadDepth, beadSize, beadSize, CubeDeformation.NONE);
        }

        arm.addOrReplaceChild("red_beads", beads, PartPose.ZERO);
    }

    public void renderThirdPerson(HumanoidArm armSide, ModelPart playerArm, ItemStack stack,
                                  PoseStack pose, MultiBufferSource buffer, int light) {
        ModelPart arm = armSide == HumanoidArm.RIGHT ? rightArm : leftArm;
        arm.copyFrom(playerArm);
        renderArm(arm, stack, pose, buffer, light);
    }

    public void renderFirstPerson(HumanoidArm armSide, ItemStack stack,
                                  PoseStack pose, MultiBufferSource buffer, int light) {
        ModelPart arm = armSide == HumanoidArm.RIGHT ? rightArm : leftArm;
        arm.resetPose();
        arm.xRot = 0.0F;
        arm.yRot = 0.0F;
        arm.zRot = armSide == HumanoidArm.RIGHT ? 0.1F : -0.1F;
        renderArm(arm, stack, pose, buffer, light);
    }

    private void renderArm(ModelPart arm, ItemStack stack,
                           PoseStack pose, MultiBufferSource buffer, int light) {
        VertexConsumer consumer = ItemRenderer.getFoilBufferDirect(
                buffer, renderType(TEXTURE), false, stack.hasFoil());
        arm.render(pose, consumer, light, OverlayTexture.NO_OVERLAY);
    }
}
