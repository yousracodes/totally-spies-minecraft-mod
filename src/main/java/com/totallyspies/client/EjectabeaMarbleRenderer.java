package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.totallyspies.TotallySpies;
import com.totallyspies.entity.EjectabeaMarbleEntity;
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
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Renders each glossy ruby-red Ejectabea marble as a faceted 3D rolling sphere on the floor.
 */
@OnlyIn(Dist.CLIENT)
public final class EjectabeaMarbleRenderer extends EntityRenderer<EjectabeaMarbleEntity> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            new ResourceLocation(TotallySpies.MOD_ID, "ejectabea_marble"), "main");
    private static final ResourceLocation TEXTURE = new ResourceLocation(
            TotallySpies.MOD_ID, "textures/entity/ejectabea_marble.png");

    private final ModelPart marble;

    public EjectabeaMarbleRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.10F;
        this.shadowStrength = 0.35F;
        this.marble = context.bakeLayer(LAYER_LOCATION).getChild("marble");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // Rounded voxel sphere from intersecting core + 3 subtle axis caps (~3.2 px diameter)
        root.addOrReplaceChild("marble", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.3F, -1.3F, -1.3F, 2.6F, 2.6F, 2.6F, CubeDeformation.NONE)
                        .texOffs(0, 8).addBox(-1.6F, -1.0F, -1.0F, 3.2F, 2.0F, 2.0F, CubeDeformation.NONE)
                        .texOffs(8, 16).addBox(-1.0F, -1.6F, -1.0F, 2.0F, 3.2F, 2.0F, CubeDeformation.NONE)
                        .texOffs(16, 8).addBox(-1.0F, -1.0F, -1.6F, 2.0F, 2.0F, 3.2F, CubeDeformation.NONE),
                PartPose.ZERO);
        return LayerDefinition.create(mesh, 32, 32);
    }

    @Override
    public void render(EjectabeaMarbleEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        // Lift to sphere radius so marble rests flush on the floor
        poseStack.translate(0.0D, 0.105D, 0.0D);
        poseStack.mulPose(Axis.YP.rotation(entity.getRollYaw()));
        poseStack.mulPose(Axis.XP.rotation(entity.getRollAngle(partialTick)));

        VertexConsumer consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        marble.render(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(EjectabeaMarbleEntity entity) {
        return TEXTURE;
    }
}
