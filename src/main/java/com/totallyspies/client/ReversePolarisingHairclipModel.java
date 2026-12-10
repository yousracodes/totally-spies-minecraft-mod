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

/**
 * 3D head-mounted model for the worn Reverse Polarising Hairclip.
 * Renders the lavender cat face, pointed ears, teal eyes, magenta chin band, and snap-clip loop on the side of the head.
 */
public final class ReversePolarisingHairclipModel extends HumanoidModel<LivingEntity> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            new ResourceLocation(TotallySpies.MOD_ID, "reverse_polarising_hairclip"), "main");
    private static final ResourceLocation TEXTURE = new ResourceLocation(
            TotallySpies.MOD_ID, "textures/entity/reverse_polarising_hairclip.png");

    private static ReversePolarisingHairclipModel instance;

    private ReversePolarisingHairclipModel(ModelPart root) {
        super(root, RenderType::entityCutoutNoCull);
    }

    public static ReversePolarisingHairclipModel get() {
        if (instance == null) {
            instance = new ReversePolarisingHairclipModel(
                    Minecraft.getInstance().getEntityModels().bakeLayer(LAYER_LOCATION));
        }
        return instance;
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);

        // Mounted on the right side of the player's head, slightly tilted like a real hairclip
        PartDefinition clip = head.addOrReplaceChild("hairclip", CubeListBuilder.create()
                // Lavender cat head body
                .texOffs(0, 0)
                .addBox(0.0F, -1.1F, -1.3F, 0.55F, 2.2F, 2.4F, CubeDeformation.NONE)
                // Left and right pointed cat ears
                .texOffs(0, 8)
                .addBox(0.05F, -1.75F, -1.1F, 0.45F, 0.7F, 0.65F, CubeDeformation.NONE)
                .texOffs(0, 8)
                .addBox(0.05F, -1.75F, 0.25F, 0.45F, 0.7F, 0.65F, CubeDeformation.NONE)
                // Magenta curved bottom chin band
                .texOffs(16, 0)
                .addBox(0.05F, 0.75F, -1.15F, 0.55F, 0.65F, 2.1F, CubeDeformation.NONE)
                // Two small round teal eyes
                .texOffs(16, 8)
                .addBox(0.45F, -0.35F, -0.8F, 0.22F, 0.5F, 0.5F, CubeDeformation.NONE)
                .texOffs(16, 8)
                .addBox(0.45F, -0.35F, 0.15F, 0.22F, 0.5F, 0.5F, CubeDeformation.NONE)
                // Elongated snap-clip upper and lower bars extending backward along the hair
                .texOffs(0, 16)
                .addBox(0.08F, -0.8F, 1.0F, 0.42F, 0.45F, 2.8F, CubeDeformation.NONE)
                .texOffs(0, 16)
                .addBox(0.08F, 0.25F, 1.0F, 0.42F, 0.45F, 2.8F, CubeDeformation.NONE)
                // Rounded snap-clip tip joining the two bars
                .texOffs(0, 22)
                .addBox(0.08F, -0.55F, 3.6F, 0.42F, 1.0F, 0.55F, CubeDeformation.NONE),
                PartPose.offsetAndRotation(4.05F, -5.85F, -1.1F, -0.22F, 0.0F, 0.0F));

        return LayerDefinition.create(mesh, 32, 32);
    }

    public void renderOnHead(ModelPart playerHead, ItemStack stack,
                             PoseStack pose, MultiBufferSource buffer, int light) {
        head.copyFrom(playerHead);
        VertexConsumer consumer = ItemRenderer.getFoilBufferDirect(
                buffer, renderType(TEXTURE), false, stack.hasFoil());
        head.render(pose, consumer, light, OverlayTexture.NO_OVERLAY);
    }
}
