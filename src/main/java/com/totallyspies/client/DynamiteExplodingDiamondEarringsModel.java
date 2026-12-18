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
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * 3D head-mounted model for the Dynamite Exploding Diamond Earrings.
 * Renders a symmetrical pair of sparkling cyan lozenge-shaped diamond earrings
 * mounted on both the left and right ears of the player's head.
 */
@OnlyIn(Dist.CLIENT)
public final class DynamiteExplodingDiamondEarringsModel extends HumanoidModel<LivingEntity> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            new ResourceLocation(TotallySpies.MOD_ID, "dynamite_exploding_diamond_earrings"), "main");
    private static final ResourceLocation TEXTURE = new ResourceLocation(
            TotallySpies.MOD_ID, "textures/entity/dynamite_exploding_diamond_earrings.png");

    private static final float FORTY_FIVE_DEG = (float) (Math.PI / 4.0D);
    private static DynamiteExplodingDiamondEarringsModel instance;

    private DynamiteExplodingDiamondEarringsModel(ModelPart root) {
        super(root, RenderType::entityCutoutNoCull);
    }

    public static DynamiteExplodingDiamondEarringsModel get() {
        if (instance == null) {
            instance = new DynamiteExplodingDiamondEarringsModel(
                    Minecraft.getInstance().getEntityModels().bakeLayer(LAYER_LOCATION));
        }
        return instance;
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);

        addEarringSide(head, "left_ear", 4.35F);
        addEarringSide(head, "right_ear", -4.35F);

        return LayerDefinition.create(mesh, 32, 32);
    }

    private static void addEarringSide(PartDefinition head, String name, float xOffset) {
        float dir = Math.signum(xOffset);
        // Anchor at the earlobe on the side of the 8x8x8 player head (just clear of the hat layer)
        PartDefinition earMount = head.addOrReplaceChild(
                name,
                CubeListBuilder.create()
                        // Small silver/platinum stud & clasp connecting to the earlobe
                        .texOffs(0, 16)
                        .addBox(-0.35F * dir - 0.2F, -1.15F, -0.25F, 0.55F, 0.55F, 0.5F, CubeDeformation.NONE),
                PartPose.offset(xOffset, -2.35F, -0.35F)
        );

        // Hanging lozenge (diamond / rhombus) crystal rotated 45 degrees in the Y-Z plane
        earMount.addOrReplaceChild(
                name + "_lozenge",
                CubeListBuilder.create()
                        // Outer cyan faceted diamond lozenge
                        .texOffs(0, 0)
                        .addBox(-0.28F, -0.78F, -0.78F, 0.56F, 1.56F, 1.56F, CubeDeformation.NONE)
                        // Raised glowing bright diamond core for 3D faceted depth
                        .texOffs(16, 0)
                        .addBox(-0.38F, -0.46F, -0.46F, 0.76F, 0.92F, 0.92F, CubeDeformation.NONE),
                PartPose.offsetAndRotation(0.15F * dir, 0.35F, 0.0F, FORTY_FIVE_DEG, 0.0F, 0.0F)
        );
    }

    public void renderOnHead(ModelPart playerHead, ItemStack stack,
                             PoseStack pose, MultiBufferSource buffer, int light) {
        head.copyFrom(playerHead);
        VertexConsumer consumer = ItemRenderer.getFoilBufferDirect(
                buffer, renderType(TEXTURE), false, stack.hasFoil());
        // Full-bright so the glowing cyan diamond earrings sparkle clearly on the player's ears
        head.render(pose, consumer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
    }
}
