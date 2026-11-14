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
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

public final class XRayGlassesItemRenderer extends BlockEntityWithoutLevelRenderer {
    private XRayGlassesItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    public static IClientItemExtensions clientExtension() {
        return new IClientItemExtensions() {
            private XRayGlassesItemRenderer renderer;
            private HumanoidModel<LivingEntity> emptyArmorModel;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new XRayGlassesItemRenderer();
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
        // The imported mesh uses Minecraft head coordinates, where positive Y
        // points down. Item displays use positive Y up, so turn it upright here.
        pose.mulPose(Axis.ZP.rotationDegrees(180.0F));
        pose.translate(0.0D, 0.25D, 0.06D);
        pose.scale(1.25F, 1.25F, 1.25F);
        XRayGlassesModel.get().render(pose, buffer, light, overlay, stack.hasFoil());
        pose.popPose();
    }
}
