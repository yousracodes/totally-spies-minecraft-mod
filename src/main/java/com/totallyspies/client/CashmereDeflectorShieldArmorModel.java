package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/**
 * Hooded cashmere cloak armor model worn in the chest slot.
 * Renders both a head-mounted hood (framing the face) and a body/shoulder cloak
 * while sampling UVs directly from the supplied Cashmere Deflector Shield sprite.
 */
@OnlyIn(Dist.CLIENT)
public final class CashmereDeflectorShieldArmorModel {
    private CashmereDeflectorShieldArmorModel() {
    }

    public static IClientItemExtensions clientExtension() {
        return new IClientItemExtensions() {
            private CloakModel model;

            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack,
                                                          EquipmentSlot slot, HumanoidModel<?> original) {
                if (model == null) {
                    model = new CloakModel(createLayer().bakeRoot());
                }
                return model;
            }
        };
    }

    private static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        for (String unused : new String[]{"hat", "right_leg", "left_leg"}) {
            root.addOrReplaceChild(unused, CubeListBuilder.create(), PartPose.ZERO);
        }

        // Hood attached to the head part so it turns naturally with the wearer's gaze while leaving the face open.
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(104, 160).addBox(-4.7F, -8.8F, -4.7F, 9.4F, 1.8F, 9.4F)
                .texOffs(120, 56).addBox(-3.2F, -9.8F, -3.5F, 6.4F, 1.1F, 7.2F)
                .texOffs(136, 48).addBox(-1.8F, -10.5F, -2.0F, 3.6F, 0.8F, 4.4F)
                .texOffs(112, 184).addBox(-4.7F, -7.2F, 2.6F, 9.4F, 7.6F, 2.1F)
                .texOffs(112, 184).addBox(-4.75F, -7.2F, -4.4F, 1.6F, 7.6F, 7.2F)
                .texOffs(112, 184).addBox(3.15F, -7.2F, -4.4F, 1.6F, 7.6F, 7.2F)
                .texOffs(120, 64).addBox(-4.5F, -7.2F, -4.75F, 9.0F, 1.3F, 1.6F), PartPose.ZERO);

        head.addOrReplaceChild("hood_lining", CubeListBuilder.create()
                .texOffs(144, 80).addBox(-3.2F, -7.1F, -4.45F, 6.4F, 0.7F, 0.5F), PartPose.ZERO);

        head.addOrReplaceChild("hood_sheen", CubeListBuilder.create()
                .texOffs(136, 40).addBox(-3.6F, -9.0F, -4.8F, 1.2F, 1.4F, 0.4F)
                .texOffs(136, 40).addBox(-2.6F, -9.85F, -3.55F, 1.3F, 0.9F, 0.4F), PartPose.ZERO);

        // Torso collar, front split drapes, vertical fold seams, and back cloak.
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(104, 160).addBox(-4.9F, -0.4F, -2.7F, 9.8F, 2.1F, 5.4F)
                .texOffs(104, 184).addBox(-4.6F, 1.5F, 1.5F, 9.2F, 10.5F, 1.5F)
                .texOffs(104, 192).addBox(-4.5F, 1.5F, -2.65F, 3.6F, 11.5F, 1.25F)
                .texOffs(176, 192).addBox(0.9F, 1.5F, -2.65F, 3.6F, 11.5F, 1.25F), PartPose.ZERO);

        body.addOrReplaceChild("cloak_skirt", CubeListBuilder.create()
                .texOffs(88, 208).addBox(-5.2F, 0.0F, -0.7F, 10.4F, 7.5F, 1.4F),
                PartPose.offsetAndRotation(0.0F, 11.5F, 2.2F, 0.14F, 0.0F, 0.0F));

        body.addOrReplaceChild("front_seams", CubeListBuilder.create()
                .texOffs(176, 240).addBox(-1.5F, 1.6F, -2.72F, 0.65F, 11.2F, 0.25F)
                .texOffs(176, 240).addBox(0.85F, 1.6F, -2.72F, 0.65F, 11.2F, 0.25F), PartPose.ZERO);

        body.addOrReplaceChild("cloak_highlights", CubeListBuilder.create()
                .texOffs(136, 40).addBox(-3.3F, 4.5F, -2.74F, 1.0F, 2.2F, 0.2F)
                .texOffs(136, 40).addBox(2.3F, 4.5F, -2.74F, 1.0F, 2.2F, 0.2F), PartPose.ZERO);

        // Shoulder mantles follow the upper arms so arm swings keep the silhouette cohesive.
        root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(104, 184).addBox(-3.35F, -2.35F, -2.45F, 4.7F, 6.2F, 4.9F),
                PartPose.offset(-5.0F, 2.0F, 0.0F));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(168, 184).addBox(-1.35F, -2.35F, -2.45F, 4.7F, 6.2F, 4.9F),
                PartPose.offset(5.0F, 2.0F, 0.0F));

        return LayerDefinition.create(mesh, 328, 328);
    }

    private static final class CloakModel extends HumanoidModel<LivingEntity> {
        private CloakModel(ModelPart root) {
            super(root);
        }

        @Override
        public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay,
                                   float red, float green, float blue, float alpha) {
            // HumanoidArmorLayer forces head invisible for chestplate slots; re-enable the hood here.
            this.head.visible = true;
            this.hat.visible = false;
            this.body.visible = true;
            this.rightArm.visible = true;
            this.leftArm.visible = true;
            this.rightLeg.visible = false;
            this.leftLeg.visible = false;
            super.renderToBuffer(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
        }
    }
}
