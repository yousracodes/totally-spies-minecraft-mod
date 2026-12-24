package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.totallyspies.TotallySpies;
import com.totallyspies.spy.OutfitOuterwear;
import com.totallyspies.spy.SpySuit;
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
 * - FULL_SLIM / FULL_SLIM_WIDE_FIT (0.08F inner + 0.33F 2nd-layer jacket/sleeves/pants):
 *   renders full 64x64 community outfit skins accurately on both Alex (slim) and Steve (wide) players
 * - OUTER (0.30F): inflated 3D outerwear like belts, trench coats, jackets & parkas
 * - HEAD (0.55F) & HEAD_WITH_HAT (0.15F + 0.55F): headwear, accessories, and outfit head/hat overlays
 */
@OnlyIn(Dist.CLIENT)
public final class SpyOutfitModel extends HumanoidModel<AbstractClientPlayer> {
    public static final ModelLayerLocation BASE_WIDE =
            new ModelLayerLocation(new ResourceLocation(TotallySpies.MOD_ID, "spy_outfit_base"), "main");
    public static final ModelLayerLocation BASE_SLIM =
            new ModelLayerLocation(new ResourceLocation(TotallySpies.MOD_ID, "spy_outfit_base_slim"), "main");
    public static final ModelLayerLocation FULL_SLIM =
            new ModelLayerLocation(new ResourceLocation(TotallySpies.MOD_ID, "spy_outfit_full_slim"), "main");
    public static final ModelLayerLocation FULL_SLIM_WIDE_FIT =
            new ModelLayerLocation(new ResourceLocation(TotallySpies.MOD_ID, "spy_outfit_full_slim_wide_fit"), "main");
    public static final ModelLayerLocation OUTER_WIDE =
            new ModelLayerLocation(new ResourceLocation(TotallySpies.MOD_ID, "spy_outfit_outer"), "main");
    public static final ModelLayerLocation OUTER_SLIM =
            new ModelLayerLocation(new ResourceLocation(TotallySpies.MOD_ID, "spy_outfit_outer_slim"), "main");
    public static final ModelLayerLocation OUTER_FULL_SLIM =
            new ModelLayerLocation(new ResourceLocation(TotallySpies.MOD_ID, "spy_outfit_outer_full_slim"), "main");
    public static final ModelLayerLocation OUTER_FULL_SLIM_WIDE_FIT =
            new ModelLayerLocation(new ResourceLocation(TotallySpies.MOD_ID, "spy_outfit_outer_full_slim_wide_fit"), "main");
    public static final ModelLayerLocation HEAD_LAYER =
            new ModelLayerLocation(new ResourceLocation(TotallySpies.MOD_ID, "spy_outfit_head"), "main");
    public static final ModelLayerLocation HEAD_WITH_HAT_LAYER =
            new ModelLayerLocation(new ResourceLocation(TotallySpies.MOD_ID, "spy_outfit_head_hat"), "main");

    private static final float SLIM_TO_WIDE_X_SCALE = 4.0F / 3.0F;

    private static SpyOutfitModel baseWide;
    private static SpyOutfitModel baseSlim;
    private static SpyOutfitModel fullSlim;
    private static SpyOutfitModel fullSlimWideFit;
    private static SpyOutfitModel outerWide;
    private static SpyOutfitModel outerSlim;
    private static SpyOutfitModel outerFullSlim;
    private static SpyOutfitModel outerFullSlimWideFit;
    private static SpyOutfitModel headModel;
    private static SpyOutfitModel headWithHatModel;

    private SpyOutfitModel(ModelPart root, boolean scaleSlimArmsToWide) {
        super(root, RenderType::entityTranslucent);
        if (scaleSlimArmsToWide) {
            if (this.rightArm.hasChild("arm_fit")) {
                this.rightArm.getChild("arm_fit").xScale = SLIM_TO_WIDE_X_SCALE;
            }
            if (this.leftArm.hasChild("arm_fit")) {
                this.leftArm.getChild("arm_fit").xScale = SLIM_TO_WIDE_X_SCALE;
            }
        }
    }

    public static void invalidateCache() {
        baseWide = null;
        baseSlim = null;
        fullSlim = null;
        fullSlimWideFit = null;
        outerWide = null;
        outerSlim = null;
        outerFullSlim = null;
        outerFullSlimWideFit = null;
        headModel = null;
        headWithHatModel = null;
    }

    public static SpyOutfitModel getForSuit(SpySuit suit, boolean playerUsesSlim) {
        if (suit != null && suit.hasSecondLayer() && suit.isSlimAuthored()) {
            return playerUsesSlim ? getFullSlim() : getFullSlimWideFit();
        }
        return getBase(playerUsesSlim);
    }

    public static SpyOutfitModel getBase(boolean useSlim) {
        if (useSlim) {
            if (baseSlim == null) {
                baseSlim = new SpyOutfitModel(Minecraft.getInstance().getEntityModels().bakeLayer(BASE_SLIM), false);
            }
            return baseSlim;
        }
        if (baseWide == null) {
            baseWide = new SpyOutfitModel(Minecraft.getInstance().getEntityModels().bakeLayer(BASE_WIDE), false);
        }
        return baseWide;
    }

    public static SpyOutfitModel getFullSlim() {
        if (fullSlim == null) {
            fullSlim = new SpyOutfitModel(Minecraft.getInstance().getEntityModels().bakeLayer(FULL_SLIM), false);
        }
        return fullSlim;
    }

    public static SpyOutfitModel getFullSlimWideFit() {
        if (fullSlimWideFit == null) {
            fullSlimWideFit = new SpyOutfitModel(Minecraft.getInstance().getEntityModels().bakeLayer(FULL_SLIM_WIDE_FIT), true);
        }
        return fullSlimWideFit;
    }

    public static SpyOutfitModel getForOuterwear(OutfitOuterwear outerwear, boolean playerUsesSlim) {
        if (outerwear != null && outerwear.hasSecondLayer() && outerwear.isSlimAuthored()) {
            return playerUsesSlim ? getOuterFullSlim() : getOuterFullSlimWideFit();
        }
        return getOuter(playerUsesSlim);
    }

    public static SpyOutfitModel getOuter(boolean useSlim) {
        if (useSlim) {
            if (outerSlim == null) {
                outerSlim = new SpyOutfitModel(Minecraft.getInstance().getEntityModels().bakeLayer(OUTER_SLIM), false);
            }
            return outerSlim;
        }
        if (outerWide == null) {
            outerWide = new SpyOutfitModel(Minecraft.getInstance().getEntityModels().bakeLayer(OUTER_WIDE), false);
        }
        return outerWide;
    }

    public static SpyOutfitModel getOuterFullSlim() {
        if (outerFullSlim == null) {
            outerFullSlim = new SpyOutfitModel(Minecraft.getInstance().getEntityModels().bakeLayer(OUTER_FULL_SLIM), false);
        }
        return outerFullSlim;
    }

    public static SpyOutfitModel getOuterFullSlimWideFit() {
        if (outerFullSlimWideFit == null) {
            outerFullSlimWideFit = new SpyOutfitModel(Minecraft.getInstance().getEntityModels().bakeLayer(OUTER_FULL_SLIM_WIDE_FIT), true);
        }
        return outerFullSlimWideFit;
    }

    public static SpyOutfitModel getHeadModel() {
        if (headModel == null) {
            headModel = new SpyOutfitModel(Minecraft.getInstance().getEntityModels().bakeLayer(HEAD_LAYER), false);
        }
        return headModel;
    }

    public static SpyOutfitModel getHeadWithHatModel() {
        if (headWithHatModel == null) {
            headWithHatModel = new SpyOutfitModel(Minecraft.getInstance().getEntityModels().bakeLayer(HEAD_WITH_HAT_LAYER), false);
        }
        return headWithHatModel;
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

    /**
     * Full 64x64 slim-authored skin layer with both base clothing (0.08F) and 2nd-layer
     * jacket/sleeves/pants overlays (0.33F). When fitWideArm is true, the 3px slim arm UVs
     * are neatly scaled horizontally to wrap a 4px wide (Steve) player arm without UV shift.
     */
    public static LayerDefinition createFullSlimOutfitLayer(boolean fitWideArm) {
        return createFullSlimOutfitLayer(fitWideArm, 0.27F, 0.42F);
    }

    public static LayerDefinition createFullSlimOutfitLayer(boolean fitWideArm, float innerInflation, float outerInflation) {
        CubeDeformation inner = new CubeDeformation(innerInflation);
        CubeDeformation outer = new CubeDeformation(outerInflation);
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);

        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(16, 16)
                        .addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, inner),
                PartPose.ZERO);
        body.addOrReplaceChild("jacket", CubeListBuilder.create()
                        .texOffs(16, 32)
                        .addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, outer),
                PartPose.ZERO);

        if (fitWideArm) {
            PartDefinition rightArm = root.addOrReplaceChild("right_arm", CubeListBuilder.create(),
                    PartPose.offset(-5.0F, 2.0F, 0.0F));
            rightArm.addOrReplaceChild("arm_fit", CubeListBuilder.create()
                            .texOffs(40, 16)
                            .addBox(-2.0F, -2.0F, -2.0F, 3.0F, 12.0F, 4.0F, inner)
                            .texOffs(40, 32)
                            .addBox(-2.0F, -2.0F, -2.0F, 3.0F, 12.0F, 4.0F, outer),
                    PartPose.offset(-0.3333F, 0.0F, 0.0F));

            PartDefinition leftArm = root.addOrReplaceChild("left_arm", CubeListBuilder.create(),
                    PartPose.offset(5.0F, 2.0F, 0.0F));
            leftArm.addOrReplaceChild("arm_fit", CubeListBuilder.create()
                            .texOffs(32, 48)
                            .addBox(-1.0F, -2.0F, -2.0F, 3.0F, 12.0F, 4.0F, inner)
                            .texOffs(48, 48)
                            .addBox(-1.0F, -2.0F, -2.0F, 3.0F, 12.0F, 4.0F, outer),
                    PartPose.offset(0.3333F, 0.0F, 0.0F));
        } else {
            PartDefinition rightArm = root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                            .texOffs(40, 16)
                            .addBox(-2.0F, -2.0F, -2.0F, 3.0F, 12.0F, 4.0F, inner),
                    PartPose.offset(-5.0F, 2.5F, 0.0F));
            rightArm.addOrReplaceChild("right_sleeve", CubeListBuilder.create()
                            .texOffs(40, 32)
                            .addBox(-2.0F, -2.0F, -2.0F, 3.0F, 12.0F, 4.0F, outer),
                    PartPose.ZERO);

            PartDefinition leftArm = root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                            .texOffs(32, 48)
                            .addBox(-1.0F, -2.0F, -2.0F, 3.0F, 12.0F, 4.0F, inner),
                    PartPose.offset(5.0F, 2.5F, 0.0F));
            leftArm.addOrReplaceChild("left_sleeve", CubeListBuilder.create()
                            .texOffs(48, 48)
                            .addBox(-1.0F, -2.0F, -2.0F, 3.0F, 12.0F, 4.0F, outer),
                    PartPose.ZERO);
        }

        PartDefinition rightLeg = root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(0, 16)
                        .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, inner),
                PartPose.offset(-1.9F, 12.0F, 0.0F));
        rightLeg.addOrReplaceChild("right_pants", CubeListBuilder.create()
                        .texOffs(0, 32)
                        .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, outer),
                PartPose.ZERO);

        PartDefinition leftLeg = root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                        .texOffs(16, 48)
                        .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, inner),
                PartPose.offset(1.9F, 12.0F, 0.0F));
        leftLeg.addOrReplaceChild("left_pants", CubeListBuilder.create()
                        .texOffs(0, 48)
                        .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, outer),
                PartPose.ZERO);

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

    public static LayerDefinition createHeadWithHatLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 0)
                        .addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.15F)),
                PartPose.ZERO);
        head.addOrReplaceChild("hat_overlay", CubeListBuilder.create()
                        .texOffs(32, 0)
                        .addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.55F)),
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
        // Reset pivot/scale/rotation so third-person poses (crouch, swim, vehicle, GUI preview) don't leak into first-person
        part.resetPose();
        part.visible = true;

        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(texture));
        part.render(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY, r, g, b, 1.0F);
    }
}
