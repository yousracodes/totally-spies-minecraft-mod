package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.totallyspies.TotallySpies;
import com.totallyspies.entity.JerryEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

public class JerryRenderer extends HumanoidMobRenderer<JerryEntity, PlayerModel<JerryEntity>> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/jerry.png");

    public JerryRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
    }

    @Override
    protected void scale(JerryEntity entity, PoseStack poseStack, float partialTickTime) {
        poseStack.scale(0.9375F, 0.9375F, 0.9375F);
    }

    @Override
    public ResourceLocation getTextureLocation(JerryEntity entity) {
        return TEXTURE;
    }
}
