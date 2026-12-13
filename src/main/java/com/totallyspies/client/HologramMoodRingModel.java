package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.totallyspies.TotallySpies;
import com.totallyspies.item.HologramProjectingMoodRingItem.MoodState;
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
 * Cached 3D arm model for the Hologram Projecting Mood Ring worn on either hand
 * in third-person and first-person views (wide and slim player skins).
 * Uses a dedicated entity texture file for each mood color.
 */
@OnlyIn(Dist.CLIENT)
public final class HologramMoodRingModel extends HumanoidModel<LivingEntity> {
    public static final ModelLayerLocation WIDE_LAYER = new ModelLayerLocation(
            new ResourceLocation(TotallySpies.MOD_ID, "hologram_projecting_mood_ring"), "wide");
    public static final ModelLayerLocation SLIM_LAYER = new ModelLayerLocation(
            new ResourceLocation(TotallySpies.MOD_ID, "hologram_projecting_mood_ring"), "slim");

    private static final ResourceLocation TEXTURE_CYAN = new ResourceLocation(
            TotallySpies.MOD_ID, "textures/entity/hologram_projecting_mood_ring.png");
    private static final ResourceLocation TEXTURE_BLUE = new ResourceLocation(
            TotallySpies.MOD_ID, "textures/entity/hologram_projecting_mood_ring_blue.png");
    private static final ResourceLocation TEXTURE_GREEN = new ResourceLocation(
            TotallySpies.MOD_ID, "textures/entity/hologram_projecting_mood_ring_green.png");
    private static final ResourceLocation TEXTURE_PINK = new ResourceLocation(
            TotallySpies.MOD_ID, "textures/entity/hologram_projecting_mood_ring_pink.png");
    private static final ResourceLocation TEXTURE_ORANGE = new ResourceLocation(
            TotallySpies.MOD_ID, "textures/entity/hologram_projecting_mood_ring_orange.png");

    private static final float MOOD_FACE_SCALE_XY = 0.27F;
    private static final float MOOD_FACE_SCALE_Z = 0.24F;

    private static HologramMoodRingModel wideModel;
    private static HologramMoodRingModel slimModel;

    private final ArmRingParts rightParts;
    private final ArmRingParts leftParts;

    private HologramMoodRingModel(ModelPart root) {
        super(root, RenderType::entityCutoutNoCull);
        this.rightParts = new ArmRingParts(this.rightArm);
        this.leftParts = new ArmRingParts(this.leftArm);
    }

    public static HologramMoodRingModel get(boolean slim) {
        if (slim) {
            if (slimModel == null) {
                slimModel = new HologramMoodRingModel(Minecraft.getInstance().getEntityModels().bakeLayer(SLIM_LAYER));
            }
            return slimModel;
        }
        if (wideModel == null) {
            wideModel = new HologramMoodRingModel(Minecraft.getInstance().getEntityModels().bakeLayer(WIDE_LAYER));
        }
        return wideModel;
    }

    public static ResourceLocation textureForMood(MoodState mood) {
        return switch (mood) {
            case CALM -> TEXTURE_CYAN;
            case PROJECTING -> TEXTURE_BLUE;
            case PEACEFUL -> TEXTURE_GREEN;
            case HAPPY -> TEXTURE_PINK;
            case ALERT -> TEXTURE_ORANGE;
        };
    }

    public static LayerDefinition createLayer(boolean slim) {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();
        float width = slim ? 3.0F : 4.0F;
        float pivotY = slim ? 2.5F : 2.0F;

        PartDefinition rightArmDef = root.addOrReplaceChild(
                "right_arm", CubeListBuilder.create(), PartPose.offset(-5.0F, pivotY, 0.0F));
        addRingParts(rightArmDef, slim ? -2.0F : -3.0F, width);

        PartDefinition leftArmDef = root.addOrReplaceChild(
                "left_arm", CubeListBuilder.create(), PartPose.offset(5.0F, pivotY, 0.0F));
        addRingParts(leftArmDef, -1.0F, width);

        return LayerDefinition.create(mesh, 64, 64);
    }

    private static void addRingParts(PartDefinition arm, float minX, float width) {
        float centerX = minX + width / 2.0F;
        float centerY = 8.95F;

        // Gold band wrapping the hand + stepped circular gold bezel + dark inner bezel collar
        arm.addOrReplaceChild("ring_body", CubeListBuilder.create()
                        .texOffs(0, 0)
                        .addBox(minX - 0.35F, 8.25F, -2.35F,
                                width + 0.7F, 1.45F, 4.7F, CubeDeformation.NONE)
                        .texOffs(0, 16)
                        .addBox(centerX - 1.32F, centerY - 0.90F, -2.84F,
                                2.64F, 1.80F, 0.72F, CubeDeformation.NONE)
                        .texOffs(0, 16)
                        .addBox(centerX - 0.90F, centerY - 1.32F, -2.84F,
                                1.80F, 2.64F, 0.72F, CubeDeformation.NONE)
                        .texOffs(30, 16)
                        .addBox(centerX - 1.00F, centerY - 0.68F, -2.97F,
                                2.00F, 1.36F, 0.28F, CubeDeformation.NONE)
                        .texOffs(30, 16)
                        .addBox(centerX - 0.68F, centerY - 1.00F, -2.97F,
                                1.36F, 2.00F, 0.28F, CubeDeformation.NONE),
                PartPose.ZERO);

        // Single 6x6x1 mood stone face mapped to [1..7, 37..43] on each mood's separate texture
        arm.addOrReplaceChild("mood_face", CubeListBuilder.create()
                        .texOffs(0, 36)
                        .addBox(-3.0F, -3.0F, -0.5F, 6.0F, 6.0F, 1.0F, CubeDeformation.NONE),
                PartPose.offset(centerX, centerY, -3.02F));
    }

    public void renderThirdPerson(HumanoidArm armSide, ModelPart playerArm, ItemStack stack, MoodState mood,
                                  PoseStack pose, MultiBufferSource buffer, int light) {
        ArmRingParts parts = armSide == HumanoidArm.RIGHT ? rightParts : leftParts;
        parts.arm.copyFrom(playerArm);
        renderArm(parts, stack, mood, pose, buffer, light);
    }

    public void renderFirstPerson(HumanoidArm armSide, ItemStack stack, MoodState mood,
                                  PoseStack pose, MultiBufferSource buffer, int light) {
        ArmRingParts parts = armSide == HumanoidArm.RIGHT ? rightParts : leftParts;
        parts.arm.resetPose();
        parts.arm.xRot = 0.0F;
        parts.arm.yRot = 0.0F;
        parts.arm.zRot = armSide == HumanoidArm.RIGHT ? 0.1F : -0.1F;
        renderArm(parts, stack, mood, pose, buffer, light);
    }

    private void renderArm(ArmRingParts parts, ItemStack stack, MoodState mood,
                           PoseStack pose, MultiBufferSource buffer, int light) {
        ResourceLocation texture = textureForMood(mood);

        // Pass 1: Metallic gold ring band, circular bezel, and dark inner collar with world lighting
        VertexConsumer baseConsumer = ItemRenderer.getFoilBufferDirect(
                buffer, renderType(texture), false, stack.hasFoil());
        parts.ringBody.visible = true;
        parts.moodFace.visible = false;
        parts.arm.render(pose, baseConsumer, light, OverlayTexture.NO_OVERLAY);

        // Pass 2: Backlit mood stone face rendered at full brightness
        VertexConsumer glowConsumer = buffer.getBuffer(RenderType.entityCutoutNoCull(texture));
        parts.ringBody.visible = false;
        parts.moodFace.visible = true;
        parts.arm.render(pose, glowConsumer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);

        parts.ringBody.visible = true;
        parts.moodFace.visible = true;
    }

    private static final class ArmRingParts {
        final ModelPart arm;
        final ModelPart ringBody;
        final ModelPart moodFace;

        ArmRingParts(ModelPart arm) {
            this.arm = arm;
            this.ringBody = arm.getChild("ring_body");
            this.moodFace = arm.getChild("mood_face");
            this.moodFace.xScale = MOOD_FACE_SCALE_XY;
            this.moodFace.yScale = MOOD_FACE_SCALE_XY;
            this.moodFace.zScale = MOOD_FACE_SCALE_Z;
        }
    }
}
