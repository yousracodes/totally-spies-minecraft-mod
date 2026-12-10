package com.totallyspies.client;

import net.minecraft.client.model.HumanoidModel;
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
 * Blockbench-authored 3D worn armor model for the Gogo Boot Figure Skates
 * (green, yellow, and red variants). Features a tall glossy gogo boot shaft,
 * iconic rear heel spur, metallic stanchions, and curved steel figure skate blade.
 */
@OnlyIn(Dist.CLIENT)
public final class GogoBootFigureSkateArmorModel {
    private GogoBootFigureSkateArmorModel() {
    }

    public static IClientItemExtensions clientExtension() {
        return new IClientItemExtensions() {
            private HumanoidModel<LivingEntity> model;

            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack,
                                                          EquipmentSlot slot, HumanoidModel<?> original) {
                if (model == null) {
                    model = new HumanoidModel<>(createLayer().bakeRoot());
                }
                return model;
            }
        };
    }

    private static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        for (String name : new String[]{"head", "hat", "body", "right_arm", "left_arm"}) {
            root.addOrReplaceChild(name, CubeListBuilder.create(), PartPose.ZERO);
        }
        addSkateBoot(root, "right_leg", -1.9F);
        addSkateBoot(root, "left_leg", 1.9F);
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static void addSkateBoot(PartDefinition root, String name, float x) {
        PartDefinition leg = root.addOrReplaceChild(name, CubeListBuilder.create(), PartPose.offset(x, 12.0F, 0.0F));

        // Flared glossy boot collar
        leg.addOrReplaceChild("cuff", CubeListBuilder.create()
                .texOffs(32, 0).addBox(-2.35F, 2.60F, -2.35F, 4.70F, 0.85F, 4.70F), PartPose.ZERO);

        // Tall gogo boot shaft, ankle, and sleek pointed toe
        leg.addOrReplaceChild("boot_upper", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-2.20F, 3.30F, -2.20F, 4.40F, 6.00F, 4.40F)
                .texOffs(0, 11).addBox(-2.25F, 8.60F, -2.45F, 4.50F, 2.20F, 4.70F)
                .texOffs(0, 18).addBox(-2.15F, 9.30F, -4.40F, 4.30F, 1.55F, 2.50F)
                .texOffs(0, 23).addBox(-1.70F, 9.80F, -5.00F, 3.40F, 1.05F, 0.90F), PartPose.ZERO);

        // Glossy anime vinyl highlight along the front shin
        leg.addOrReplaceChild("shin_highlight", CubeListBuilder.create()
                .texOffs(56, 0).addBox(-1.35F, 3.60F, -2.28F, 0.85F, 4.80F, 0.15F), PartPose.ZERO);

        // Iconic angled rear heel / gogo spur from the Totally Spies blueprint
        leg.addOrReplaceChild("heel_spur", CubeListBuilder.create()
                .texOffs(48, 16).addBox(-1.60F, -0.85F, 0.00F, 3.20F, 1.70F, 2.50F),
                PartPose.offsetAndRotation(0.0F, 8.85F, 2.00F, 0.35F, 0.0F, 0.0F));

        // Dark under-sole plate
        leg.addOrReplaceChild("sole_plate", CubeListBuilder.create()
                .texOffs(28, 16).addBox(-2.05F, 10.75F, -4.50F, 4.10F, 0.55F, 4.70F), PartPose.ZERO);

        // Metallic skate stanchions connecting sole and heel to the blade
        leg.addOrReplaceChild("stanchions", CubeListBuilder.create()
                .texOffs(32, 32).addBox(-0.65F, 11.20F, -3.50F, 1.30F, 0.95F, 1.80F)
                .texOffs(32, 36).addBox(-0.65F, 10.60F, 0.70F, 1.30F, 1.55F, 1.70F), PartPose.ZERO);

        // Sleek icy-steel figure skate blade with gleaming razor edge and rear tail
        leg.addOrReplaceChild("skate_blade", CubeListBuilder.create()
                .texOffs(0, 32).addBox(-0.35F, 11.95F, -4.80F, 0.70F, 0.85F, 8.20F)
                .texOffs(0, 48).addBox(-0.20F, 12.65F, -5.00F, 0.40F, 0.30F, 8.60F)
                .texOffs(0, 32).addBox(-0.30F, 11.90F, 3.20F, 0.60F, 0.65F, 1.20F), PartPose.ZERO);

        // Curved front serrated toe-pick
        leg.addOrReplaceChild("toe_pick", CubeListBuilder.create()
                .texOffs(48, 32).addBox(-0.32F, -0.40F, -1.15F, 0.64F, 0.85F, 1.30F),
                PartPose.offsetAndRotation(0.0F, 11.90F, -4.85F, -0.44F, 0.0F, 0.0F));
    }
}
