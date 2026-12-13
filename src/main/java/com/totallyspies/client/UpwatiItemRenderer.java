package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/**
 * Custom 3D item renderer for the UPWATI helmet (inventory, ground, hand, item frame)
 * and empty armor model hook so the worn helmet is rendered exclusively by UpwatiRenderLayer.
 */
@OnlyIn(Dist.CLIENT)
public final class UpwatiItemRenderer extends BlockEntityWithoutLevelRenderer {
    private UpwatiItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    public static IClientItemExtensions clientExtension() {
        return new IClientItemExtensions() {
            private UpwatiItemRenderer renderer;
            private HumanoidModel<LivingEntity> emptyArmorModel;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new UpwatiItemRenderer();
                }
                return renderer;
            }

            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack,
                                                          EquipmentSlot slot, HumanoidModel<?> original) {
                if (emptyArmorModel == null) {
                    emptyArmorModel = new HumanoidModel<>(createEmptyArmorLayer().bakeRoot());
                }
                return emptyArmorModel;
            }
        };
    }

    private static LayerDefinition createEmptyArmorLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        for (String name : new String[]{"head", "hat", "body", "right_arm", "left_arm", "right_leg", "left_leg"}) {
            root.addOrReplaceChild(name, CubeListBuilder.create(), PartPose.ZERO);
        }
        return LayerDefinition.create(mesh, 1, 1);
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                             MultiBufferSource buffer, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5D, 0.5D, 0.5D);
        // Entity models use positive Y down; item display space uses positive Y up.
        pose.mulPose(Axis.ZP.rotationDegrees(180.0F));
        pose.translate(0.0D, 0.34D, 0.04D);
        pose.scale(0.84F, 0.84F, 0.84F);
        UpwatiModel.get().renderItem(pose, buffer, light, overlay, stack.hasFoil());
        pose.popPose();
    }
}
