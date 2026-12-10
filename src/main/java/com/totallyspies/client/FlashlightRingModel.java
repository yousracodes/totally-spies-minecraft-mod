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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Cached 3D arm model for the worn Flashlight Ring in third-person and first-person views.
 * Renders the lavender ring band, square bezel, sky-blue lens, teal rivets, and a fullbright glowing LED core.
 */
public final class FlashlightRingModel extends HumanoidModel<LivingEntity> {
    public static final ModelLayerLocation WIDE_LAYER = new ModelLayerLocation(
            new ResourceLocation(TotallySpies.MOD_ID, "flashlight_ring"), "wide");
    public static final ModelLayerLocation SLIM_LAYER = new ModelLayerLocation(
            new ResourceLocation(TotallySpies.MOD_ID, "flashlight_ring"), "slim");
    private static final ResourceLocation TEXTURE = new ResourceLocation(
            TotallySpies.MOD_ID, "textures/entity/flashlight_ring.png");

    private static FlashlightRingModel wideModel;
    private static FlashlightRingModel slimModel;

    private final ModelPart ringBody;
    private final ModelPart ledCore;

    private FlashlightRingModel(ModelPart root) {
        super(root, RenderType::entityCutoutNoCull);
        this.ringBody = rightArm.getChild("ring_body");
        this.ledCore = rightArm.getChild("led_core");
    }

    public static FlashlightRingModel get(boolean slim) {
        if (slim) {
            if (slimModel == null) {
                slimModel = new FlashlightRingModel(Minecraft.getInstance().getEntityModels().bakeLayer(SLIM_LAYER));
            }
            return slimModel;
        }
        if (wideModel == null) {
            wideModel = new FlashlightRingModel(Minecraft.getInstance().getEntityModels().bakeLayer(WIDE_LAYER));
        }
        return wideModel;
    }

    public static LayerDefinition createLayer(boolean slim) {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();
        PartDefinition arm = root.addOrReplaceChild("right_arm", CubeListBuilder.create(), PartPose.offset(-5.0F, 2.0F, 0.0F));
        float minX = slim ? -2.0F : -3.0F;
        float width = slim ? 3.0F : 4.0F;
        float centerX = minX + width / 2.0F;

        arm.addOrReplaceChild("ring_body", CubeListBuilder.create()
                // Chunky lavender band wrapping the hand near the knuckles
                .texOffs(0, 0)
                .addBox(minX - 0.35F, 8.2F, -2.35F,
                        width + 0.7F, 1.55F, 4.7F, CubeDeformation.NONE)
                // Raised square lavender bezel on the front/back of the hand
                .texOffs(0, 12)
                .addBox(centerX - 1.35F, 7.8F, -2.75F,
                        2.7F, 2.35F, 0.65F, CubeDeformation.NONE)
                // Recessed icy-blue lens plate on the bezel face
                .texOffs(18, 2)
                .addBox(centerX - 0.95F, 8.15F, -2.92F,
                        1.9F, 1.65F, 0.3F, CubeDeformation.NONE)
                // Teal side rivets on left and right edges of the band
                .texOffs(25, 17)
                .addBox(minX - 0.55F, 8.65F, -0.45F,
                        0.35F, 0.65F, 0.9F, CubeDeformation.NONE)
                .texOffs(25, 17)
                .addBox(minX + width + 0.2F, 8.65F, -0.45F,
                        0.35F, 0.65F, 0.9F, CubeDeformation.NONE),
                PartPose.ZERO);

        // Glowing pink-red LED center bulb rendered at full brightness
        arm.addOrReplaceChild("led_core", CubeListBuilder.create()
                .texOffs(17, 17)
                .addBox(centerX - 0.4F, 8.6F, -3.08F,
                        0.8F, 0.75F, 0.3F, CubeDeformation.NONE),
                PartPose.ZERO);

        return LayerDefinition.create(mesh, 32, 32);
    }

    public void renderThirdPerson(ModelPart playerArm, ItemStack stack,
                                  PoseStack pose, MultiBufferSource buffer, int light) {
        rightArm.copyFrom(playerArm);
        renderArm(stack, pose, buffer, light);
    }

    public void renderFirstPerson(ItemStack stack, PoseStack pose, MultiBufferSource buffer, int light) {
        rightArm.resetPose();
        rightArm.xRot = 0.0F;
        rightArm.yRot = 0.0F;
        rightArm.zRot = 0.1F;
        renderArm(stack, pose, buffer, light);
    }

    private void renderArm(ItemStack stack, PoseStack pose, MultiBufferSource buffer, int light) {
        VertexConsumer baseConsumer = ItemRenderer.getFoilBufferDirect(
                buffer, renderType(TEXTURE), false, stack.hasFoil());

        ringBody.visible = true;
        ledCore.visible = false;
        rightArm.render(pose, baseConsumer, light, OverlayTexture.NO_OVERLAY);

        VertexConsumer glowConsumer = buffer.getBuffer(RenderType.eyes(TEXTURE));
        ringBody.visible = false;
        ledCore.visible = true;
        rightArm.render(pose, glowConsumer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);

        ringBody.visible = true;
        ledCore.visible = true;
    }
}
