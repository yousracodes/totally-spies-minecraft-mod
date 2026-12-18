package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.totallyspies.TotallySpies;
import com.totallyspies.item.CatFightGloveItem;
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
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Cached arm models used by both player and first-person arm rendering. */
public final class CatFightGloveModel extends HumanoidModel<LivingEntity> {
    public static final ModelLayerLocation WIDE_LAYER = new ModelLayerLocation(
            new ResourceLocation(TotallySpies.MOD_ID, "cat_fight_glove"), "wide");
    public static final ModelLayerLocation SLIM_LAYER = new ModelLayerLocation(
            new ResourceLocation(TotallySpies.MOD_ID, "cat_fight_glove"), "slim");
    private static final ResourceLocation TEXTURE = new ResourceLocation(
            TotallySpies.MOD_ID, "textures/entity/cat_fight_glove.png");

    private static CatFightGloveModel wideModel;
    private static CatFightGloveModel slimModel;
    private final ModelPart claws;
    private final ModelPart clawTips;

    private CatFightGloveModel(ModelPart root) {
        super(root, RenderType::entityCutoutNoCull);
        this.claws = rightArm.getChild("claws");
        this.clawTips = claws.getChild("claw_tips");
    }

    public static CatFightGloveModel get(boolean slim) {
        if (slim) {
            if (slimModel == null) {
                slimModel = new CatFightGloveModel(Minecraft.getInstance().getEntityModels().bakeLayer(SLIM_LAYER));
            }
            return slimModel;
        }
        if (wideModel == null) {
            wideModel = new CatFightGloveModel(Minecraft.getInstance().getEntityModels().bakeLayer(WIDE_LAYER));
        }
        return wideModel;
    }

    public static LayerDefinition createLayer(boolean slim) {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();
        float width = slim ? 3.0F : 4.0F;
        float minX = slim ? -2.0F : -3.0F;
        float pivotY = slim ? 2.5F : 2.0F;

        PartDefinition arm = root.addOrReplaceChild(
                "right_arm", CubeListBuilder.create(), PartPose.offset(-5.0F, pivotY, 0.0F));

        // Glossy cyber-pink glove body wrapping the hand cleanly over the arm
        arm.addOrReplaceChild("glove", CubeListBuilder.create()
                .texOffs(0, 0)
                .addBox(minX - 0.30F, 5.4F, -2.30F,
                        width + 0.60F, 4.9F, 4.60F, CubeDeformation.NONE), PartPose.ZERO);

        // Gunmetal & neon-pink wrist cuff with chrome bevel rims
        arm.addOrReplaceChild("cuff", CubeListBuilder.create()
                .texOffs(0, 16)
                .addBox(minX - 0.46F, 4.35F, -2.46F,
                        width + 0.92F, 1.35F, 4.92F, CubeDeformation.NONE), PartPose.ZERO);
        arm.addOrReplaceChild("cuff_rims", CubeListBuilder.create()
                .texOffs(0, 28)
                .addBox(minX - 0.52F, 4.22F, -2.52F,
                        width + 1.04F, 0.24F, 5.04F, CubeDeformation.NONE)
                .texOffs(0, 28)
                .addBox(minX - 0.52F, 5.56F, -2.52F,
                        width + 1.04F, 0.24F, 5.04F, CubeDeformation.NONE), PartPose.ZERO);

        // Glowing pink spy clasp on the outer (-X) wrist face
        arm.addOrReplaceChild("wrist_clasp", CubeListBuilder.create()
                .texOffs(44, 36)
                .addBox(minX - 0.64F, 4.65F, -0.65F,
                        0.24F, 0.75F, 1.30F, CubeDeformation.NONE), PartPose.ZERO);

        // Gunmetal knuckle claw-housing mounted along the outer (-X) back-of-hand ridge
        arm.addOrReplaceChild("knuckle_housing", CubeListBuilder.create()
                .texOffs(0, 36)
                .addBox(minX - 0.56F, 8.45F, -1.95F,
                        0.42F, 1.60F, 3.90F, CubeDeformation.NONE), PartPose.ZERO);

        // 3 curved metallic cat claws emerging from the outer (-X) knuckles, spaced along Z
        float[] clawZOffsets = {-1.25F, 0.0F, 1.25F};
        CubeListBuilder clawBaseBuilder = CubeListBuilder.create();
        CubeListBuilder clawTipBuilder = CubeListBuilder.create();
        for (float z : clawZOffsets) {
            clawBaseBuilder.texOffs(24, 36)
                    .addBox(-0.24F, 0.0F, z - 0.20F, 0.48F, 2.55F, 0.40F, CubeDeformation.NONE);
            clawTipBuilder.texOffs(24, 38)
                    .addBox(-0.18F, 0.0F, z - 0.15F, 0.36F, 2.15F, 0.30F, CubeDeformation.NONE);
        }

        PartDefinition clawsDef = arm.addOrReplaceChild("claws", clawBaseBuilder,
                PartPose.offsetAndRotation(minX - 0.30F, 9.75F, 0.0F, 0.0F, 0.0F, -0.06F));
        clawsDef.addOrReplaceChild("claw_tips", clawTipBuilder,
                PartPose.offsetAndRotation(0.0F, 2.40F, 0.0F, 0.0F, 0.0F, -0.38F));

        return LayerDefinition.create(mesh, 64, 64);
    }

    public void renderThirdPerson(ModelPart playerArm, ItemStack stack, PoseStack pose,
                                  MultiBufferSource buffer, int light) {
        rightArm.copyFrom(playerArm);
        claws.zRot = -0.06F;
        clawTips.zRot = -0.38F;
        renderArm(stack, pose, buffer, light);
    }

    public void renderFirstPerson(ItemStack stack, float attackAnim, PoseStack pose,
                                  MultiBufferSource buffer, int light) {
        rightArm.resetPose();
        // Matches PlayerRenderer#renderHand and Artifacts' 1.20.1 glove path.
        rightArm.xRot = 0.0F;
        rightArm.yRot = 0.0F;
        rightArm.zRot = 0.1F;

        float strike = attackAnim > 0.0F
                ? Mth.sin(Mth.clamp(attackAnim * 1.45F, 0.0F, 1.0F) * Mth.PI)
                : 0.0F;
        claws.zRot = -0.06F - strike * 0.14F;
        clawTips.zRot = -0.38F - strike * 0.24F;

        renderArm(stack, pose, buffer, light);
    }

    private void renderArm(ItemStack stack, PoseStack pose, MultiBufferSource buffer, int light) {
        claws.visible = CatFightGloveItem.areClawsExtended(stack);
        VertexConsumer consumer = ItemRenderer.getFoilBufferDirect(
                buffer, renderType(TEXTURE), false, stack.hasFoil());
        rightArm.render(pose, consumer, light, OverlayTexture.NO_OVERLAY);
    }
}
