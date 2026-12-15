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
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Cached 3D waist-belt model for the Totally Spies Grappling Hook Belt:
 * metallic chrome open-back waist band with beveled silver rims and a sculpted
 * chrome-outlined glossy indigo-blue heart buckle on the front.
 */
@OnlyIn(Dist.CLIENT)
public final class GrapplingHookBeltModel extends HumanoidModel<LivingEntity> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            new ResourceLocation(TotallySpies.MOD_ID, "grappling_hook_belt"), "main");

    private static final ResourceLocation TEXTURE = new ResourceLocation(
            TotallySpies.MOD_ID, "textures/entity/grappling_hook_belt.png");

    private static GrapplingHookBeltModel instance;

    private GrapplingHookBeltModel(ModelPart root) {
        super(root, RenderType::entityCutoutNoCull);
    }

    public static GrapplingHookBeltModel get() {
        if (instance == null) {
            instance = new GrapplingHookBeltModel(Minecraft.getInstance().getEntityModels().bakeLayer(LAYER_LOCATION));
        }
        return instance;
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();

        // Player torso is x: [-4..4], y: [0..12], z: [-2..2]. Waist sits around y = 9.2..11.4.
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);

        float beltY = 9.35F;
        float beltH = 2.05F;
        float frontZ = -2.42F;
        float backZ = 2.42F;
        float thickness = 0.42F;

        // Front & side chrome band wrapping tightly around the waist, with open-back tapered ends
        CubeListBuilder band = CubeListBuilder.create()
                // Front metallic silver plate
                .texOffs(0, 0).addBox(-4.42F, beltY, frontZ, 8.84F, beltH, thickness, CubeDeformation.NONE)
                // Left side chrome strap
                .texOffs(0, 0).addBox(4.00F, beltY, frontZ, thickness, beltH, 4.84F, CubeDeformation.NONE)
                // Right side chrome strap
                .texOffs(0, 0).addBox(-4.42F, beltY, frontZ, thickness, beltH, 4.84F, CubeDeformation.NONE)
                // Rear-left & rear-right open-back ends (leaving the iconic center back gap)
                .texOffs(0, 0).addBox(1.55F, beltY + 0.15F, backZ - thickness, 2.87F, beltH - 0.30F, thickness, CubeDeformation.NONE)
                .texOffs(0, 0).addBox(-4.42F, beltY + 0.15F, backZ - thickness, 2.87F, beltH - 0.30F, thickness, CubeDeformation.NONE)
                // Top and bottom subtle chrome bevel rims along the front
                .texOffs(0, 16).addBox(-4.48F, beltY - 0.10F, frontZ - 0.05F, 8.96F, 0.22F, 0.48F, CubeDeformation.NONE)
                .texOffs(0, 16).addBox(-4.48F, beltY + beltH - 0.12F, frontZ - 0.05F, 8.96F, 0.22F, 0.48F, CubeDeformation.NONE);
        body.addOrReplaceChild("chrome_band", band, PartPose.ZERO);

        // Sculpted chrome heart buckle frame (positioned at front-center of waist)
        float hz = frontZ - 0.32F;
        CubeListBuilder heartFrame = CubeListBuilder.create()
                // Upper left & right heart lobes (chrome rim)
                .texOffs(0, 32).addBox(-1.75F, beltY - 0.48F, hz, 1.55F, 1.25F, 0.36F, CubeDeformation.NONE)
                .texOffs(0, 32).addBox(0.20F, beltY - 0.48F, hz, 1.55F, 1.25F, 0.36F, CubeDeformation.NONE)
                // Middle wide heart body (chrome rim)
                .texOffs(0, 32).addBox(-1.90F, beltY + 0.15F, hz, 3.80F, 1.15F, 0.36F, CubeDeformation.NONE)
                // Lower tapered heart chevron & tip (chrome rim)
                .texOffs(0, 32).addBox(-1.30F, beltY + 1.20F, hz, 2.60F, 0.72F, 0.36F, CubeDeformation.NONE)
                .texOffs(0, 32).addBox(-0.68F, beltY + 1.82F, hz, 1.36F, 0.52F, 0.36F, CubeDeformation.NONE)
                .texOffs(0, 32).addBox(-0.28F, beltY + 2.26F, hz, 0.56F, 0.34F, 0.36F, CubeDeformation.NONE);
        body.addOrReplaceChild("heart_chrome_frame", heartFrame, PartPose.ZERO);

        // Glossy indigo-periwinkle inner heart gem (proud of the chrome frame by 0.14)
        float gz = hz - 0.14F;
        CubeListBuilder heartGem = CubeListBuilder.create()
                // Upper lobes
                .texOffs(16, 32).addBox(-1.35F, beltY - 0.16F, gz, 1.15F, 0.85F, 0.22F, CubeDeformation.NONE)
                .texOffs(16, 32).addBox(0.20F, beltY - 0.16F, gz, 1.15F, 0.85F, 0.22F, CubeDeformation.NONE)
                // Core heart fill
                .texOffs(16, 32).addBox(-1.42F, beltY + 0.30F, gz, 2.84F, 0.85F, 0.22F, CubeDeformation.NONE)
                // Lower taper
                .texOffs(16, 32).addBox(-0.88F, beltY + 1.08F, gz, 1.76F, 0.55F, 0.22F, CubeDeformation.NONE)
                .texOffs(16, 32).addBox(-0.36F, beltY + 1.58F, gz, 0.72F, 0.38F, 0.22F, CubeDeformation.NONE)
                // Glossy white highlight glint on lower-right of the heart
                .texOffs(32, 32).addBox(0.32F, beltY + 0.75F, gz - 0.04F, 0.42F, 0.45F, 0.08F, CubeDeformation.NONE);
        body.addOrReplaceChild("heart_indigo_gem", heartGem, PartPose.ZERO);

        return LayerDefinition.create(mesh, 64, 64);
    }

    public void renderOnBody(ModelPart playerBody, ItemStack stack,
                             PoseStack pose, MultiBufferSource buffer, int light) {
        this.body.copyFrom(playerBody);
        VertexConsumer consumer = ItemRenderer.getFoilBufferDirect(
                buffer, renderType(TEXTURE), false, stack.hasFoil());
        this.body.render(pose, consumer, light, OverlayTexture.NO_OVERLAY);
    }
}
