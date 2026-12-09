package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.totallyspies.TotallySpies;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

/**
 * Cached 3D mechanical fist tip and 1-block unit elongating arm rod, both oriented along +Z.
 */
public final class IronFistProjectileModel<T extends Entity> extends EntityModel<T> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            new ResourceLocation(TotallySpies.MOD_ID, "iron_fist_projectile"), "main");
    public static final ResourceLocation TEXTURE = new ResourceLocation(
            TotallySpies.MOD_ID, "textures/item/iron_fist.png");

    private final ModelPart fist;
    private final ModelPart armRod;

    public IronFistProjectileModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        this.fist = root.getChild("fist");
        this.armRod = root.getChild("arm_rod");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // UVs sample verified opaque regions of iron_fist.png (288x288).
        PartDefinition fist = root.addOrReplaceChild("fist", CubeListBuilder.create()
                        // Dark wrist collar connecting the fist to the elongated arm
                        .texOffs(64, 208)
                        .addBox(-2.1F, -2.1F, -2.8F, 4.2F, 4.2F, 1.8F, CubeDeformation.NONE)
                        // Pink metallic palm/gauntlet block
                        .texOffs(96, 152)
                        .addBox(-2.45F, -2.45F, -1.0F, 4.9F, 4.9F, 4.4F, CubeDeformation.NONE)
                        // Curled thumb
                        .texOffs(96, 152)
                        .addBox(2.05F, -1.2F, -0.2F, 1.35F, 2.3F, 2.6F, CubeDeformation.NONE)
                        // Silver knuckle bar
                        .texOffs(184, 80)
                        .addBox(-2.55F, -2.2F, 2.8F, 5.1F, 1.6F, 1.1F, CubeDeformation.NONE),
                PartPose.ZERO);

        for (int stud = 0; stud < 4; stud++) {
            float x = -2.0F + stud * 1.15F;
            fist.addOrReplaceChild("knuckle_" + stud, CubeListBuilder.create()
                            .texOffs(144, 104)
                            .addBox(x, -1.9F, 3.55F, 0.75F, 1.0F, 0.65F, CubeDeformation.NONE),
                    PartPose.ZERO);
        }

        // Unit-length (16 model units = 1 world block) elongated mechanical arm spanning z = [-16, 0].
        root.addOrReplaceChild("arm_rod", CubeListBuilder.create()
                        .texOffs(96, 152)
                        .addBox(-1.45F, -1.45F, -16.0F, 2.9F, 2.9F, 16.0F, CubeDeformation.NONE)
                        .texOffs(184, 80)
                        .addBox(-1.6F, -0.55F, -16.0F, 3.2F, 1.1F, 16.0F, CubeDeformation.NONE),
                PartPose.ZERO);

        return LayerDefinition.create(mesh, 288, 288);
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay,
                               float red, float green, float blue, float alpha) {
        fist.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }

    public void renderFist(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay) {
        fist.render(poseStack, buffer, packedLight, packedOverlay, 1.0F, 1.0F, 1.0F, 1.0F);
    }

    public void renderArmRod(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay) {
        armRod.render(poseStack, buffer, packedLight, packedOverlay, 1.0F, 1.0F, 1.0F, 1.0F);
    }
}
