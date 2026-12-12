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
 * Multi-layer player-fitted humanoid models for Totally Spies outfits:
 * - BASE (0.08F): form-fitting catsuits / base outfits (wide & slim arm variants)
 * - OUTER (0.30F): inflated 3D outerwear like belts, trench coats, jackets & parkas
 * - HEAD (0.55F): headwear & accessories (shades, headsets, berets, holo visors)
 */
@OnlyIn(Dist.CLIENT)
public final class SpyOutfitModel extends HumanoidModel<AbstractClientPlayer> {
    public static final ModelLayerLocation BASE_WIDE =
            new ModelLayerLocation(new ResourceLocation(TotallySpies.MOD_ID, "spy_outfit_base"), "main");
    public static final ModelLayerLocation BASE_SLIM =
            new ModelLayerLocation(new ResourceLocation(TotallySpies.MOD_ID, "spy_outfit_base_slim"), "main");
    public static final ModelLayerLocation OUTER_WIDE =
            new ModelLayerLocation(new ResourceLocation(TotallySpies.MOD_ID, "spy_outfit_outer"), "main");
    public static final ModelLayerLocation OUTER_SLIM =
            new ModelLayerLocation(new ResourceLocation(TotallySpies.MOD_ID, "spy_outfit_outer_slim"), "main");
    public static final ModelLayerLocation HEAD_LAYER =
            new ModelLayerLocation(new ResourceLocation(TotallySpies.MOD_ID, "spy_outfit_head"), "main");

    private static SpyOutfitModel baseWide;
    private static SpyOutfitModel baseSlim;
    private static SpyOutfitModel outerWide;
    private static SpyOutfitModel outerSlim;
    private static SpyOutfitModel headModel;

    private SpyOutfitModel(ModelPart root) {
        super(root, RenderType::entityTranslucent);
    }

    public static SpyOutfitModel getBase(boolean useSlim) {
        if (useSlim) {
            if (baseSlim == null) {
                baseSlim = new SpyOutfitModel(Minecraft.getInstance().getEntityModels().bakeLayer(BASE_SLIM));
            }
            return baseSlim;
        }
        if (baseWide == null) {
            baseWide = new SpyOutfitModel(Minecraft.getInstance().getEntityModels().bakeLayer(BASE_WIDE));
        }
        return baseWide;
    }

    public static SpyOutfitModel getOuter(boolean useSlim) {
        if (useSlim) {
            if (outerSlim == null) {
                outerSlim = new SpyOutfitModel(Minecraft.getInstance().getEntityModels().bakeLayer(OUTER_SLIM));
            }
            return outerSlim;
        }
        if (outerWide == null) {
            outerWide = new SpyOutfitModel(Minecraft.getInstance().getEntityModels().bakeLayer(OUTER_WIDE));
        }
        return outerWide;
    }

    public static SpyOutfitModel getHeadModel() {
        if (headModel == null) {
            headModel = new SpyOutfitModel(Minecraft.getInstance().getEntityModels().bakeLayer(HEAD_LAYER));
        }
        return headModel;
    }

    public static LayerDefinition createBodyLayer(boolean useSlim, float inflation) {
        CubeDeformation deformation = new CubeDeformation(inflation);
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

    public static LayerDefinition createHeadLayer(float inflation) {
        CubeDeformation deformation = new CubeDeformation(inflation);
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 0)
                        .addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, deformation),
                PartPose.ZERO);
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("right_arm", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("left_arm", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.ZERO);

        return LayerDefinition.create(mesh, 64, 64);
    }

    public void renderBodyZones(
            PlayerModel<AbstractClientPlayer> parentModel,
            PoseStack poseStack,
            MultiBufferSource buffer,
            ResourceLocation texture,
            int packedLight,
            int packedOverlay,
            float r,
            float g,
            float b,
            float a,
            boolean renderTorsoAndArms,
            boolean renderLegs
    ) {
        if (!renderTorsoAndArms && !renderLegs) {
            return;
        }
        parentModel.copyPropertiesTo(this);
        this.head.visible = false;
        this.hat.visible = false;
        this.body.visible = renderTorsoAndArms && parentModel.body.visible;
        this.rightArm.visible = renderTorsoAndArms && parentModel.rightArm.visible;
        this.leftArm.visible = renderTorsoAndArms && parentModel.leftArm.visible;
        this.rightLeg.visible = renderLegs && parentModel.rightLeg.visible;
        this.leftLeg.visible = renderLegs && parentModel.leftLeg.visible;

        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(texture));
        this.renderToBuffer(poseStack, consumer, packedLight, packedOverlay, r, g, b, a);
    }

    public void renderHeadZone(
            PlayerModel<AbstractClientPlayer> parentModel,
            PoseStack poseStack,
            MultiBufferSource buffer,
            ResourceLocation texture,
            int packedLight,
            int packedOverlay,
            float r,
            float g,
            float b,
            float a,
            boolean emissive
    ) {
        if (!parentModel.head.visible) {
            return;
        }
        parentModel.copyPropertiesTo(this);
        this.head.visible = true;
        this.hat.visible = false;
        this.body.visible = false;
        this.rightArm.visible = false;
        this.leftArm.visible = false;
        this.rightLeg.visible = false;
        this.leftLeg.visible = false;

        RenderType renderType = emissive ? RenderType.eyes(texture) : RenderType.entityTranslucent(texture);
        VertexConsumer consumer = buffer.getBuffer(renderType);
        this.renderToBuffer(poseStack, consumer, emissive ? 0xF000F0 : packedLight, packedOverlay, r, g, b, a);
    }

    public void renderFirstPersonArm(
            HumanoidArm arm,
            PoseStack poseStack,
            MultiBufferSource buffer,
            ResourceLocation texture,
            int packedLight,
            float r,
            float g,
            float b
    ) {
        ModelPart part = arm == HumanoidArm.RIGHT ? this.rightArm : this.leftArm;
        part.xRot = 0.0F;
        part.yRot = 0.0F;
        part.zRot = 0.0F;
        part.visible = true;

        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(texture));
        part.render(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY, r, g, b, 1.0F);
    }
}
