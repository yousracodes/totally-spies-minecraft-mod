package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.totallyspies.TotallySpies;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Full-body translucent baby-pink membrane model worn over the player's torso, arms, and legs.
 * Inflated slightly past the player's outer skin layer (0.25F) to avoid z-fighting while
 * staying form-fitting.
 */
@OnlyIn(Dist.CLIENT)
public final class SecondSkinModel extends HumanoidModel<AbstractClientPlayer> {
    public static final ResourceLocation TEXTURE =
            new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/second_skin.png");
    public static final ModelLayerLocation WIDE_LAYER =
            new ModelLayerLocation(new ResourceLocation(TotallySpies.MOD_ID, "second_skin"), "main");
    public static final ModelLayerLocation SLIM_LAYER =
            new ModelLayerLocation(new ResourceLocation(TotallySpies.MOD_ID, "second_skin_slim"), "main");

    private static final float LAYER_INFLATION = 0.32F;
    private static final float TINT_R = 1.0F;
    private static final float TINT_G = 0.86F;
    private static final float TINT_B = 0.93F;
    private static final float TINT_ALPHA = 0.46F;

    private static SecondSkinModel wide;
    private static SecondSkinModel slim;

    private SecondSkinModel(ModelPart root) {
        super(root, RenderType::entityTranslucent);
        this.head.visible = false;
        this.hat.visible = false;
    }

    public static SecondSkinModel get(boolean useSlim) {
        if (useSlim) {
            if (slim == null) {
                slim = new SecondSkinModel(Minecraft.getInstance().getEntityModels().bakeLayer(SLIM_LAYER));
            }
            return slim;
        }
        if (wide == null) {
            wide = new SecondSkinModel(Minecraft.getInstance().getEntityModels().bakeLayer(WIDE_LAYER));
        }
        return wide;
    }

    public static LayerDefinition createLayer(boolean useSlim) {
        CubeDeformation deformation = new CubeDeformation(LAYER_INFLATION);
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);

        root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(16, 16)
                        .addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, deformation),
                PartPose.ZERO);

        if (useSlim) {
            root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                            .texOffs(40, 16)
                            .addBox(-2.0F, -2.0F, -2.0F, 3.0F, 12.0F, 4.0F, deformation),
                    PartPose.offset(-5.0F, 2.5F, 0.0F));
            root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                            .texOffs(32, 48)
                            .addBox(-1.0F, -2.0F, -2.0F, 3.0F, 12.0F, 4.0F, deformation),
                    PartPose.offset(5.0F, 2.5F, 0.0F));
        } else {
            root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                            .texOffs(40, 16)
                            .addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, deformation),
                    PartPose.offset(-5.0F, 2.0F, 0.0F));
            root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                            .texOffs(32, 48)
                            .addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, deformation),
                    PartPose.offset(5.0F, 2.0F, 0.0F));
        }

        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(0, 16)
                        .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, deformation),
                PartPose.offset(-1.9F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                        .texOffs(16, 48)
                        .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, deformation),
                PartPose.offset(1.9F, 12.0F, 0.0F));

        return LayerDefinition.create(mesh, 64, 64);
    }

    public void renderThirdPerson(PlayerModel<AbstractClientPlayer> parentModel, PoseStack poseStack,
                                  MultiBufferSource buffer, int packedLight, int packedOverlay) {
        parentModel.copyPropertiesTo(this);
        this.head.visible = false;
        this.hat.visible = false;
        this.body.visible = parentModel.body.visible;
        this.rightArm.visible = parentModel.rightArm.visible;
        this.leftArm.visible = parentModel.leftArm.visible;
        this.rightLeg.visible = parentModel.rightLeg.visible;
        this.leftLeg.visible = parentModel.leftLeg.visible;

        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(TEXTURE));
        this.renderToBuffer(poseStack, consumer, packedLight, packedOverlay, TINT_R, TINT_G, TINT_B, TINT_ALPHA);
    }

    public void renderFirstPersonArm(HumanoidArm arm, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        ModelPart part = arm == HumanoidArm.RIGHT ? this.rightArm : this.leftArm;
        part.resetPose();
        part.xRot = 0.0F;
        part.visible = true;

        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(TEXTURE));
        part.render(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY, TINT_R, TINT_G, TINT_B, TINT_ALPHA);
    }
}
