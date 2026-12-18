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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Cached arm model for the worn Iron Fist in third-person and first-person views. */
public final class IronFistModel extends HumanoidModel<LivingEntity> {
    public static final ModelLayerLocation WIDE_LAYER = new ModelLayerLocation(
            new ResourceLocation(TotallySpies.MOD_ID, "iron_fist"), "wide");
    public static final ModelLayerLocation SLIM_LAYER = new ModelLayerLocation(
            new ResourceLocation(TotallySpies.MOD_ID, "iron_fist"), "slim");
    private static final ResourceLocation TEXTURE = new ResourceLocation(
            TotallySpies.MOD_ID, "textures/item/iron_fist.png");

    private static IronFistModel wideModel;
    private static IronFistModel slimModel;
    private final ModelPart gauntlet;
    private final ModelPart knuckleGuard;
    private final ModelPart knuckleStuds;

    private IronFistModel(ModelPart root) {
        super(root, RenderType::entityCutoutNoCull);
        this.gauntlet = rightArm.getChild("gauntlet");
        this.knuckleGuard = rightArm.getChild("knuckle_guard");
        this.knuckleStuds = rightArm.getChild("knuckle_studs");
    }

    public static IronFistModel get(boolean slim) {
        if (slim) {
            if (slimModel == null) {
                slimModel = new IronFistModel(Minecraft.getInstance().getEntityModels().bakeLayer(SLIM_LAYER));
            }
            return slimModel;
        }
        if (wideModel == null) {
            wideModel = new IronFistModel(Minecraft.getInstance().getEntityModels().bakeLayer(WIDE_LAYER));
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

        // UVs sample verified opaque cuff, pink gauntlet, silver trim, and red stud regions in iron_fist.png.
        arm.addOrReplaceChild("cuff", CubeListBuilder.create()
                .texOffs(64, 208)
                .addBox(minX - 0.5F, 4.4F, -2.5F,
                        width + 1.0F, 1.5F, 5.0F, CubeDeformation.NONE), PartPose.ZERO);
        arm.addOrReplaceChild("gauntlet", CubeListBuilder.create()
                .texOffs(96, 152)
                .addBox(minX - 0.35F, 5.7F, -2.35F,
                        width + 0.7F, 4.8F, 4.7F, CubeDeformation.NONE), PartPose.ZERO);
        arm.addOrReplaceChild("knuckle_guard", CubeListBuilder.create()
                .texOffs(184, 80)
                .addBox(minX - 0.45F, 8.7F, -2.55F,
                        width + 0.9F, 1.2F, 1.2F, CubeDeformation.NONE), PartPose.ZERO);

        CubeListBuilder knuckleStuds = CubeListBuilder.create();
        float startX = minX + 0.15F;
        float stepX = (width - 0.95F) / 3.0F;
        for (int stud = 0; stud < 4; stud++) {
            float x = startX + stud * stepX;
            knuckleStuds.texOffs(144, 104)
                    .addBox(x, 8.9F, -2.85F, 0.65F, 0.75F, 0.55F, CubeDeformation.NONE);
        }
        arm.addOrReplaceChild("knuckle_studs", knuckleStuds, PartPose.ZERO);

        return LayerDefinition.create(mesh, 288, 288);
    }

    public void renderThirdPerson(ModelPart playerArm, ItemStack stack, boolean fistDetached,
                                  PoseStack pose, MultiBufferSource buffer, int light) {
        rightArm.copyFrom(playerArm);
        renderArm(stack, fistDetached, pose, buffer, light);
    }

    public void renderFirstPerson(ItemStack stack, boolean fistDetached,
                                  PoseStack pose, MultiBufferSource buffer, int light) {
        rightArm.resetPose();
        rightArm.xRot = 0.0F;
        rightArm.yRot = 0.0F;
        rightArm.zRot = 0.1F;
        renderArm(stack, fistDetached, pose, buffer, light);
    }

    private void renderArm(ItemStack stack, boolean fistDetached, PoseStack pose, MultiBufferSource buffer, int light) {
        boolean attached = !fistDetached;
        gauntlet.visible = attached;
        knuckleGuard.visible = attached;
        knuckleStuds.visible = attached;
        VertexConsumer consumer = ItemRenderer.getFoilBufferDirect(
                buffer, renderType(TEXTURE), false, stack.hasFoil());
        rightArm.render(pose, consumer, light, OverlayTexture.NO_OVERLAY);
    }
}
