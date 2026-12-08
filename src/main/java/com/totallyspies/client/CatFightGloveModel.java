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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Cached arm models used by both player and first-person arm rendering. */
public final class CatFightGloveModel extends HumanoidModel<LivingEntity> {
    public static final ModelLayerLocation WIDE_LAYER = new ModelLayerLocation(
            new ResourceLocation(TotallySpies.MOD_ID, "cat_fight_glove"), "wide");
    public static final ModelLayerLocation SLIM_LAYER = new ModelLayerLocation(
            new ResourceLocation(TotallySpies.MOD_ID, "cat_fight_glove"), "slim");
    private static final ResourceLocation TEXTURE = new ResourceLocation(
            TotallySpies.MOD_ID, "textures/item/cat_fight_glove.png");

    private static CatFightGloveModel wideModel;
    private static CatFightGloveModel slimModel;
    private final ModelPart claws;

    private CatFightGloveModel(ModelPart root) {
        super(root, RenderType::entityCutoutNoCull);
        claws = rightArm.getChild("claws");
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
        PartDefinition arm = root.getChild("right_arm");
        float width = slim ? 3.0F : 4.0F;

        // UVs sample opaque pink and steel regions of the supplied inventory artwork.
        arm.addOrReplaceChild("glove", CubeListBuilder.create()
                .texOffs(150, 118)
                .addBox(-width / 2.0F - 0.28F, 5.2F, -2.28F,
                        width + 0.56F, 5.2F, 4.56F, CubeDeformation.NONE), PartPose.ZERO);
        arm.addOrReplaceChild("cuff", CubeListBuilder.create()
                .texOffs(146, 118)
                .addBox(-width / 2.0F - 0.48F, 4.6F, -2.48F,
                        width + 0.96F, 1.4F, 4.96F, CubeDeformation.NONE), PartPose.ZERO);

        CubeListBuilder clawBuilder = CubeListBuilder.create();
        float spacing = width / 3.0F;
        for (int claw = 0; claw < 3; claw++) {
            float x = -spacing + claw * spacing - 0.32F;
            clawBuilder.texOffs(264, 8)
                    .addBox(x, 9.7F, -1.72F, 0.64F, 5.0F, 0.72F, CubeDeformation.NONE);
        }
        arm.addOrReplaceChild("claws", clawBuilder, PartPose.rotation(-0.12F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 368, 360);
    }

    public void renderThirdPerson(ModelPart playerArm, ItemStack stack, PoseStack pose,
                                  MultiBufferSource buffer, int light) {
        rightArm.copyFrom(playerArm);
        renderArm(stack, pose, buffer, light);
    }

    public void renderFirstPerson(ItemStack stack, PoseStack pose, MultiBufferSource buffer, int light) {
        rightArm.resetPose();
        // Matches PlayerRenderer#renderHand and Artifacts' 1.20.1 glove path.
        rightArm.xRot = 0.0F;
        rightArm.yRot = 0.0F;
        rightArm.zRot = 0.1F;
        renderArm(stack, pose, buffer, light);
    }

    private void renderArm(ItemStack stack, PoseStack pose, MultiBufferSource buffer, int light) {
        claws.visible = CatFightGloveItem.areClawsExtended(stack);
        VertexConsumer consumer = ItemRenderer.getFoilBufferDirect(
                buffer, renderType(TEXTURE), false, stack.hasFoil());
        rightArm.render(pose, consumer, light, OverlayTexture.NO_OVERLAY);
    }
}
