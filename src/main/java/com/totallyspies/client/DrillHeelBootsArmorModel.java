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
 * Knee-high magenta boots with steel drill heels. Every part samples the supplied
 * sprite itself, preserving its magenta, pink, gold, and steel pixel palette.
 */
@OnlyIn(Dist.CLIENT)
public final class DrillHeelBootsArmorModel {
    private DrillHeelBootsArmorModel() {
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
        addBoot(root, "right_leg", -1.9F, false);
        addBoot(root, "left_leg", 1.9F, true);
        return LayerDefinition.create(mesh, 648, 328);
    }

    private static void addBoot(PartDefinition root, String name, float x, boolean left) {
        PartDefinition leg = root.addOrReplaceChild(name, CubeListBuilder.create(), PartPose.offset(x, 12.0F, 0.0F));

        // Tall curved-looking shaft and pointed toe from the sprite's magenta regions.
        leg.addOrReplaceChild("boot", CubeListBuilder.create()
                .texOffs(216, 152).addBox(-2.15F, 2.7F, -2.15F, 4.3F, 6.8F, 4.3F)
                .texOffs(208, 168).addBox(-2.2F, 8.2F, -2.3F, 4.4F, 2.8F, 4.5F)
                .texOffs(160, 232).addBox(-2.2F, 9.0F, -4.25F, 4.4F, 2.15F, 4.2F), PartPose.ZERO);

        leg.addOrReplaceChild("cuff_and_sole", CubeListBuilder.create()
                .texOffs(184, 48).addBox(-2.35F, 2.45F, -2.35F, 4.7F, 0.75F, 4.7F)
                .texOffs(120, 280).addBox(-2.3F, 10.85F, -4.35F, 4.6F, 0.55F, 4.55F), PartPose.ZERO);

        // Pale vertical shine and the small gold ankle accent visible in the reference.
        float outerX = left ? 2.16F : -2.34F;
        leg.addOrReplaceChild("highlights", CubeListBuilder.create()
                .texOffs(224, 176).addBox(-1.45F, 3.35F, -2.2F, 0.65F, 4.6F, 0.12F)
                .texOffs(168, 232).addBox(-1.4F, 9.15F, -4.32F, 2.8F, 0.35F, 0.12F)
                .texOffs(200, 104).addBox(outerX, 5.35F, -1.0F, 0.18F, 1.15F, 1.2F), PartPose.ZERO);

        // A block-built cone keeps the drill readable from every camera angle.
        leg.addOrReplaceChild("drill", CubeListBuilder.create()
                .texOffs(256, 208).addBox(-1.45F, 10.65F, 0.45F, 2.9F, 1.0F, 2.1F)
                .texOffs(264, 224).addBox(-1.15F, 11.55F, 0.7F, 2.3F, 0.9F, 1.65F)
                .texOffs(256, 240).addBox(-0.85F, 12.35F, 0.95F, 1.7F, 0.85F, 1.2F)
                .texOffs(272, 272).addBox(-0.55F, 13.1F, 1.15F, 1.1F, 0.8F, 0.8F)
                .texOffs(272, 280).addBox(-0.25F, 13.8F, 1.35F, 0.5F, 0.65F, 0.45F), PartPose.ZERO);
    }
}
