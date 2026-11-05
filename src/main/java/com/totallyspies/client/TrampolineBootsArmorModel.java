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

/** Magenta shoes with red heart buckles, sampling colors from the supplied sprite. */
@OnlyIn(Dist.CLIENT)
public final class TrampolineBootsArmorModel {
    private TrampolineBootsArmorModel() {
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
        addShoe(root, "right_leg", -1.9F);
        addShoe(root, "left_leg", 1.9F);
        return LayerDefinition.create(mesh, 1774, 887);
    }

    private static void addShoe(PartDefinition root, String name, float x) {
        PartDefinition leg = root.addOrReplaceChild(name, CubeListBuilder.create(), PartPose.offset(x, 12.0F, 0.0F));
        leg.addOrReplaceChild("shoe", CubeListBuilder.create()
                .texOffs(600, 250).addBox(-2.1F, 8.3F, -2.1F, 4.2F, 2.5F, 4.2F)
                .texOffs(600, 250).addBox(-2.15F, 9.1F, -3.5F, 4.3F, 2.2F, 5.7F)
                .texOffs(450, 810).addBox(-2.3F, 11.1F, -3.6F, 4.6F, 1.0F, 6.0F), PartPose.ZERO);
        leg.addOrReplaceChild("trim", CubeListBuilder.create()
                .texOffs(560, 125).addBox(-2.2F, 8.2F, -2.2F, 4.4F, 0.5F, 4.4F)
                .texOffs(560, 125).addBox(-2.32F, 11.15F, -3.62F, 4.64F, 0.3F, 6.04F)
                .texOffs(270, 600).addBox(-1.95F, 9.3F, -3.65F, 3.9F, 0.7F, 0.2F), PartPose.ZERO);
        leg.addOrReplaceChild("heart_outline", CubeListBuilder.create()
                .texOffs(410, 710).addBox(-1.3F, 8.7F, -3.8F, 1.1F, 0.6F, 0.2F)
                .texOffs(410, 710).addBox(0.2F, 8.7F, -3.8F, 1.1F, 0.6F, 0.2F)
                .texOffs(410, 710).addBox(-1.6F, 9.2F, -3.8F, 3.2F, 0.8F, 0.2F)
                .texOffs(410, 710).addBox(-1.1F, 10.0F, -3.8F, 2.2F, 0.55F, 0.2F)
                .texOffs(410, 710).addBox(-0.5F, 10.55F, -3.8F, 1.0F, 0.5F, 0.2F), PartPose.ZERO);
        leg.addOrReplaceChild("heart", CubeListBuilder.create()
                .texOffs(450, 600).addBox(-1.1F, 8.9F, -3.86F, 0.9F, 0.6F, 0.2F)
                .texOffs(450, 600).addBox(0.2F, 8.9F, -3.86F, 0.9F, 0.6F, 0.2F)
                .texOffs(450, 600).addBox(-1.4F, 9.4F, -3.86F, 2.8F, 0.6F, 0.2F)
                .texOffs(450, 600).addBox(-0.9F, 10.0F, -3.86F, 1.8F, 0.4F, 0.2F)
                .texOffs(450, 600).addBox(-0.35F, 10.4F, -3.86F, 0.7F, 0.4F, 0.2F)
                .texOffs(470, 540).addBox(-1.0F, 9.0F, -3.9F, 0.6F, 0.25F, 0.1F), PartPose.ZERO);
    }
}
