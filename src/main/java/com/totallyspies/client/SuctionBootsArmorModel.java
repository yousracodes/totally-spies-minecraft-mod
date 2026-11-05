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

/** Heeled boots with two purple suction cups per foot, using the supplied sprite's colors. */
@OnlyIn(Dist.CLIENT)
public final class SuctionBootsArmorModel {
    private SuctionBootsArmorModel() {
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
        addBoot(root, "right_leg", -1.9F);
        addBoot(root, "left_leg", 1.9F);
        // All three original sprites have this size. Small UV regions sample the
        // boot, highlight and purple sole colors without modifying the artwork.
        return LayerDefinition.create(mesh, 1774, 887);
    }

    private static void addBoot(PartDefinition root, String name, float x) {
        PartDefinition leg = root.addOrReplaceChild(name, CubeListBuilder.create(), PartPose.offset(x, 12.0F, 0.0F));
        leg.addOrReplaceChild("upper", CubeListBuilder.create()
                .texOffs(620, 300).addBox(-2.1F, 3.2F, -2.1F, 4.2F, 6.6F, 4.2F)
                .texOffs(620, 300).addBox(-2.15F, 8.8F, -3.4F, 4.3F, 2.3F, 4.1F)
                .texOffs(620, 300).addBox(-1.3F, 9.6F, 0.6F, 2.6F, 2.5F, 1.5F), PartPose.ZERO);
        leg.addOrReplaceChild("cuff", CubeListBuilder.create()
                .texOffs(500, 120).addBox(-2.25F, 2.8F, -2.25F, 4.5F, 1.0F, 4.5F), PartPose.ZERO);
        leg.addOrReplaceChild("highlights", CubeListBuilder.create()
                .texOffs(500, 250).addBox(-1.1F, 3.9F, -2.16F, 0.7F, 4.5F, 0.12F)
                .texOffs(500, 250).addBox(-1.45F, 8.76F, -3.1F, 2.9F, 0.12F, 0.8F), PartPose.ZERO);
        leg.addOrReplaceChild("suction_rims", CubeListBuilder.create()
                .texOffs(300, 815).addBox(-2.3F, 11.1F, -3.5F, 4.6F, 0.9F, 2.6F)
                .texOffs(300, 815).addBox(-1.65F, 11.9F, 0.1F, 3.3F, 0.7F, 2.5F), PartPose.ZERO);
        leg.addOrReplaceChild("suction_cups", CubeListBuilder.create()
                .texOffs(300, 775).addBox(-2.5F, 11.25F, -3.2F, 5.0F, 0.55F, 2.0F)
                .texOffs(300, 775).addBox(-1.9F, 12.0F, 0.4F, 3.8F, 0.45F, 1.9F), PartPose.ZERO);
        leg.addOrReplaceChild("cup_centers", CubeListBuilder.create()
                .texOffs(300, 815).addBox(-0.7F, 11.98F, -2.75F, 1.4F, 0.05F, 1.0F)
                .texOffs(300, 815).addBox(-0.5F, 12.58F, 0.8F, 1.0F, 0.05F, 1.0F), PartPose.ZERO);
    }
}
