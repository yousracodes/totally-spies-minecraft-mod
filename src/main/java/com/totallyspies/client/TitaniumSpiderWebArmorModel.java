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
 * Suppresses vanilla chestplate armor rendering; the Titanium Spider Web bracelet is rendered
 * on the player's wrist by TitaniumSpiderWebRenderLayer and TitaniumSpiderWebFirstPersonEvents.
 */
@OnlyIn(Dist.CLIENT)
public final class TitaniumSpiderWebArmorModel {
    private TitaniumSpiderWebArmorModel() {
    }

    public static IClientItemExtensions clientExtension() {
        return new IClientItemExtensions() {
            private HumanoidModel<LivingEntity> emptyModel;

            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack,
                                                          EquipmentSlot slot, HumanoidModel<?> original) {
                if (emptyModel == null) {
                    MeshDefinition mesh = new MeshDefinition();
                    PartDefinition root = mesh.getRoot();
                    for (String part : new String[]{"head", "hat", "body", "right_arm", "left_arm", "right_leg", "left_leg"}) {
                        root.addOrReplaceChild(part, CubeListBuilder.create(), PartPose.ZERO);
                    }
                    emptyModel = new HumanoidModel<>(LayerDefinition.create(mesh, 1, 1).bakeRoot());
                }
                return emptyModel;
            }
        };
    }
}
