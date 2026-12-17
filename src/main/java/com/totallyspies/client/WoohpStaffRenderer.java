package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.totallyspies.TotallySpies;
import com.totallyspies.entity.WoohpStaffEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Lightweight PlayerModel renderer for WOOHP Staff NPCs (switches cleanly among 3 uniform textures).
 */
public class WoohpStaffRenderer extends HumanoidMobRenderer<WoohpStaffEntity, PlayerModel<WoohpStaffEntity>> {
    private static final ResourceLocation[] TEXTURES = {
            new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/woohp_agent.png"),
            new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/woohp_scientist.png"),
            new ResourceLocation(TotallySpies.MOD_ID, "textures/entity/woohp_analyst.png")
    };

    public WoohpStaffRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
    }

    @Override
    protected void scale(WoohpStaffEntity entity, PoseStack poseStack, float partialTickTime) {
        poseStack.scale(0.9375F, 0.9375F, 0.9375F);
    }

    @Override
    public ResourceLocation getTextureLocation(WoohpStaffEntity entity) {
        int role = entity.getStaffRole();
        return TEXTURES[Math.floorMod(role, TEXTURES.length)];
    }
}
