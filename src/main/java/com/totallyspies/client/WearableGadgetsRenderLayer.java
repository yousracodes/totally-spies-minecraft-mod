package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.totallyspies.config.TotallySpiesConfig;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

// Wraps all worn gadget layers into one PlayerRenderer layer so we only check visibility/config once.
@OnlyIn(Dist.CLIENT)
public final class WearableGadgetsRenderLayer
        extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    private final RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>>[] delegates;

    @SuppressWarnings("unchecked")
    public WearableGadgetsRenderLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
        this.delegates = new RenderLayer[]{
                new XRayGlassesRenderLayer(parent),
                new CatFightGloveRenderLayer(parent),
                new IronFistRenderLayer(parent),
                new FlashlightRingRenderLayer(parent),
                new HologramMoodRingRenderLayer(parent),
                new AntiGravityPropulsionRingRenderLayer(parent),
                new GemstoneCuttingRingRenderLayer(parent),
                new EjectabeaBraceletRenderLayer(parent),
                new TitaniumSpiderWebRenderLayer(parent),
                new GrapplingHookBeltRenderLayer(parent),
                new ReversePolarisingHairclipRenderLayer(parent),
                new ButterflyBarretteBombRenderLayer(parent),
                new ButterflyLaserEmittingPendantRenderLayer(parent),
                new HeadbandIlluminatorRenderLayer(parent),
                new BananaClipBoomerangRenderLayer(parent),
                new DynamiteExplodingDiamondEarringsRenderLayer(parent),
                new UpwatiRenderLayer(parent),
                new SecondSkinRenderLayer(parent),
                new JetpackRenderLayer(parent),
                new FauxSnakeskinParachutePurseRenderLayer(parent)
        };
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        if (!TotallySpiesConfig.renderWornGadgetLayers() || player.isInvisible() || player.isSpectator()) {
            return;
        }
        for (RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> layer : delegates) {
            layer.render(poseStack, buffer, packedLight, player, limbSwing, limbSwingAmount,
                    partialTick, ageInTicks, netHeadYaw, headPitch);
        }
    }
}
