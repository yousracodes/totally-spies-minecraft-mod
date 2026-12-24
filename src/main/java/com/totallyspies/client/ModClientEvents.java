package com.totallyspies.client;

import com.totallyspies.TotallySpies;
import com.totallyspies.block.glam.GlamGadgetRenderer;
import com.totallyspies.item.HologramProjectingMoodRingItem;
import com.totallyspies.registry.ModBlockEntities;
import com.totallyspies.registry.ModEntities;
import com.totallyspies.registry.ModItems;
import com.totallyspies.registry.ModMenus;
import com.totallyspies.registry.ModParticles;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.client.renderer.ShaderInstance;
import java.io.IOException;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ModClientEvents {
    private ModClientEvents() {
    }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(ModMenus.HOVERBOARD.get(), HoverboardScreen::new);
            MenuScreens.register(ModMenus.ANTIGRAVITY_MOTORCYCLE.get(), AntigravityMotorcycleScreen::new);
            MenuScreens.register(ModMenus.JETPACK.get(), JetpackScreen::new);
            MenuScreens.register(ModMenus.WOOHP_CRAFTING.get(), WoohpCraftingScreen::new);
            ItemProperties.register(
                ModItems.LASER_LIPSTICK.get(),
                new ResourceLocation(TotallySpies.MOD_ID, "firing"),
                (stack, level, entity, seed) -> entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F
            );
            ItemProperties.register(
                ModItems.FAUX_SNAKESKIN_PARACHUTE_PURSE.get(),
                new ResourceLocation(TotallySpies.MOD_ID, "deployed"),
                (stack, level, entity, seed) -> com.totallyspies.item.FauxSnakeskinParachutePurseItem.isDeployed(stack) ? 1.0F : 0.0F
            );
            ItemProperties.register(
                ModItems.HOLOGRAM_PROJECTING_MOOD_RING.get(),
                new ResourceLocation(TotallySpies.MOD_ID, "mood"),
                (stack, level, entity, seed) -> HologramProjectingMoodRingItem.resolveMood(entity).propertyValue()
            );
        });
    }

    @SubscribeEvent
    public static void registerReloadListeners(net.minecraftforge.client.event.RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener) HoverboardModel::reload);
        event.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener) XRayGlassesModel::reload);
        event.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener) JetpackModel::reload);
        event.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener)
                resourceManager -> {
                    GoldenPetrificationRenderer.clearRenderTypeCache();
                    CompowderClientEvents.invalidateResourceCache();
                    CompowderModel.invalidateCache();
                    UpwatiModel.invalidateCache();
                    SoapBubbleModelRenderer.invalidateCache();
                });
    }

    @SubscribeEvent
    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(CatFightGloveModel.WIDE_LAYER, () -> CatFightGloveModel.createLayer(false));
        event.registerLayerDefinition(CatFightGloveModel.SLIM_LAYER, () -> CatFightGloveModel.createLayer(true));
        event.registerLayerDefinition(IronFistModel.WIDE_LAYER, () -> IronFistModel.createLayer(false));
        event.registerLayerDefinition(IronFistModel.SLIM_LAYER, () -> IronFistModel.createLayer(true));
        event.registerLayerDefinition(IronFistProjectileModel.LAYER_LOCATION, IronFistProjectileModel::createBodyLayer);
        event.registerLayerDefinition(FlashlightRingModel.WIDE_LAYER, () -> FlashlightRingModel.createLayer(false));
        event.registerLayerDefinition(FlashlightRingModel.SLIM_LAYER, () -> FlashlightRingModel.createLayer(true));
        event.registerLayerDefinition(HologramMoodRingModel.WIDE_LAYER, () -> HologramMoodRingModel.createLayer(false));
        event.registerLayerDefinition(HologramMoodRingModel.SLIM_LAYER, () -> HologramMoodRingModel.createLayer(true));
        event.registerLayerDefinition(AntiGravityPropulsionRingModel.WIDE_LAYER, () -> AntiGravityPropulsionRingModel.createLayer(false));
        event.registerLayerDefinition(AntiGravityPropulsionRingModel.SLIM_LAYER, () -> AntiGravityPropulsionRingModel.createLayer(true));
        event.registerLayerDefinition(GemstoneCuttingRingModel.WIDE_LAYER, () -> GemstoneCuttingRingModel.createLayer(false));
        event.registerLayerDefinition(GemstoneCuttingRingModel.SLIM_LAYER, () -> GemstoneCuttingRingModel.createLayer(true));
        event.registerLayerDefinition(EjectabeaBraceletModel.WIDE_LAYER, () -> EjectabeaBraceletModel.createLayer(false));
        event.registerLayerDefinition(EjectabeaBraceletModel.SLIM_LAYER, () -> EjectabeaBraceletModel.createLayer(true));
        event.registerLayerDefinition(TitaniumSpiderWebModel.WIDE_LAYER, () -> TitaniumSpiderWebModel.createLayer(false));
        event.registerLayerDefinition(TitaniumSpiderWebModel.SLIM_LAYER, () -> TitaniumSpiderWebModel.createLayer(true));
        event.registerLayerDefinition(GrapplingHookBeltModel.LAYER_LOCATION, GrapplingHookBeltModel::createLayer);
        event.registerLayerDefinition(GrapplingHookRenderer.LAYER_LOCATION, GrapplingHookRenderer::createBodyLayer);
        event.registerLayerDefinition(HairbrushGrappleRenderer.LAYER_LOCATION, HairbrushGrappleRenderer::createBodyLayer);
        event.registerLayerDefinition(EjectabeaMarbleRenderer.LAYER_LOCATION, EjectabeaMarbleRenderer::createBodyLayer);
        event.registerLayerDefinition(ReversePolarisingHairclipModel.LAYER_LOCATION, ReversePolarisingHairclipModel::createLayer);
        event.registerLayerDefinition(DynamiteExplodingDiamondEarringsModel.LAYER_LOCATION, DynamiteExplodingDiamondEarringsModel::createLayer);
        event.registerLayerDefinition(UpwatiModel.LAYER_LOCATION, UpwatiModel::createLayer);
        event.registerLayerDefinition(SecondSkinModel.WIDE_LAYER, () -> SecondSkinModel.createLayer(false));
        event.registerLayerDefinition(SecondSkinModel.SLIM_LAYER, () -> SecondSkinModel.createLayer(true));
        event.registerLayerDefinition(SpyOutfitModel.BASE_WIDE, () -> SpyOutfitModel.createBodyLayer(false, 0.08F));
        event.registerLayerDefinition(SpyOutfitModel.BASE_SLIM, () -> SpyOutfitModel.createBodyLayer(true, 0.08F));
        event.registerLayerDefinition(SpyOutfitModel.FULL_SLIM, () -> SpyOutfitModel.createFullSlimOutfitLayer(false));
        event.registerLayerDefinition(SpyOutfitModel.FULL_SLIM_WIDE_FIT, () -> SpyOutfitModel.createFullSlimOutfitLayer(true));
        event.registerLayerDefinition(SpyOutfitModel.OUTER_WIDE, () -> SpyOutfitModel.createBodyLayer(false, 0.30F));
        event.registerLayerDefinition(SpyOutfitModel.OUTER_SLIM, () -> SpyOutfitModel.createBodyLayer(true, 0.30F));
        event.registerLayerDefinition(SpyOutfitModel.OUTER_FULL_SLIM, () -> SpyOutfitModel.createFullSlimOutfitLayer(false, 0.22F, 0.45F));
        event.registerLayerDefinition(SpyOutfitModel.OUTER_FULL_SLIM_WIDE_FIT, () -> SpyOutfitModel.createFullSlimOutfitLayer(true, 0.22F, 0.45F));
        event.registerLayerDefinition(SpyOutfitModel.HEAD_LAYER, () -> SpyOutfitModel.createHeadLayer(0.55F));
        event.registerLayerDefinition(SpyOutfitModel.HEAD_WITH_HAT_LAYER, SpyOutfitModel::createHeadWithHatLayer);
        event.registerLayerDefinition(CompowderModel.LAYER_LOCATION, CompowderModel::createBodyLayer);
        event.registerLayerDefinition(AntigravityMotorcycleModel.LAYER_LOCATION, AntigravityMotorcycleModel::createBodyLayer);
    }

    @SubscribeEvent
    public static void registerEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.LASER_BOLT.get(), EmptyEntityRenderer::new);
        event.registerEntityRenderer(ModEntities.GRAPPLING_HOOK.get(), GrapplingHookRenderer::new);
        event.registerEntityRenderer(ModEntities.HAIRBRUSH_GRAPPLE.get(), HairbrushGrappleRenderer::new);
        event.registerEntityRenderer(ModEntities.TITANIUM_WEB_PROJECTILE.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(ModEntities.TITANIUM_WEB_FIELD.get(), TitaniumWebFieldRenderer::new);
        event.registerEntityRenderer(ModEntities.INFLATABLE_ANVIL.get(), InflatableAnvilRenderer::new);
        event.registerEntityRenderer(ModEntities.IRON_FIST.get(), IronFistRenderer::new);
        event.registerEntityRenderer(ModEntities.SOAP_BUBBLE.get(), SoapBubbleRenderer::new);
        event.registerEntityRenderer(ModEntities.JERRY.get(), JerryRenderer::new);
        event.registerEntityRenderer(ModEntities.WOOHP_STAFF.get(), WoohpStaffRenderer::new);
        event.registerEntityRenderer(ModEntities.HOVERBOARD.get(), HoverboardRenderer::new);
        event.registerEntityRenderer(ModEntities.ANTIGRAVITY_MOTORCYCLE.get(), AntigravityMotorcycleRenderer::new);
        event.registerEntityRenderer(ModEntities.HOLOGRAM_CLONE.get(), HologramCloneRenderer::new);
        event.registerEntityRenderer(ModEntities.EJECTABEA_MARBLE.get(), EjectabeaMarbleRenderer::new);
        event.registerEntityRenderer(ModEntities.BANANA_CLIP_BOOMERANG.get(), BananaClipBoomerangRenderer::new);
        event.registerEntityRenderer(ModEntities.DYNAMITE_EXPLODING_DIAMOND_EARRING.get(), DynamiteExplodingDiamondEarringRenderer::new);
        event.registerEntityRenderer(ModEntities.MEGA_FOG_CLOUD.get(), EmptyEntityRenderer::new);
        event.registerEntityRenderer(ModEntities.WOOHP_SEAT.get(), EmptyEntityRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.COMPOWDER.get(), CompowderBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.WOOHP_DISPLAY_CASE.get(), WoohpDisplayCaseRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.WOOHP_CRAFTING_TABLE.get(), WoohpCraftingTableRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.WOOHP_HOLO_GLOBE.get(), WoohpHoloGlobeRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.WOOHP_SECURITY_CAMERA.get(), WoohpSecurityCameraRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.WOOHP_LASER_EMITTER.get(), WoohpLaserEmitterRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.GLAM_GADGETS.get(), GlamGadgetRenderer::new);
    }

    @SubscribeEvent
    public static void addEntityRenderLayers(EntityRenderersEvent.AddLayers event) {
        addSpySuitLayer(event, "default");
        addSpySuitLayer(event, "slim");
    }

    private static void addSpySuitLayer(EntityRenderersEvent.AddLayers event, String skinName) {
        PlayerRenderer renderer = event.getSkin(skinName);
        if (renderer != null) {
            renderer.addLayer(new SpySuitRenderLayer(renderer));
            renderer.addLayer(new XRayGlassesRenderLayer(renderer));
            renderer.addLayer(new CatFightGloveRenderLayer(renderer));
            renderer.addLayer(new IronFistRenderLayer(renderer));
            renderer.addLayer(new FlashlightRingRenderLayer(renderer));
            renderer.addLayer(new HologramMoodRingRenderLayer(renderer));
            renderer.addLayer(new AntiGravityPropulsionRingRenderLayer(renderer));
            renderer.addLayer(new GemstoneCuttingRingRenderLayer(renderer));
            renderer.addLayer(new EjectabeaBraceletRenderLayer(renderer));
            renderer.addLayer(new TitaniumSpiderWebRenderLayer(renderer));
            renderer.addLayer(new GrapplingHookBeltRenderLayer(renderer));
            renderer.addLayer(new ReversePolarisingHairclipRenderLayer(renderer));
            renderer.addLayer(new ButterflyBarretteBombRenderLayer(renderer));
            renderer.addLayer(new ButterflyLaserEmittingPendantRenderLayer(renderer));
            renderer.addLayer(new HeadbandIlluminatorRenderLayer(renderer));
            renderer.addLayer(new BananaClipBoomerangRenderLayer(renderer));
            renderer.addLayer(new DynamiteExplodingDiamondEarringsRenderLayer(renderer));
            renderer.addLayer(new UpwatiRenderLayer(renderer));
            renderer.addLayer(new SecondSkinRenderLayer(renderer));
            renderer.addLayer(new JetpackRenderLayer(renderer));
            renderer.addLayer(new FauxSnakeskinParachutePurseRenderLayer(renderer));
        }
    }

    @SubscribeEvent
    public static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(JetpackClientEvents.KEY_OPEN_BACKPACK);
        event.register(JetpackClientEvents.KEY_TOGGLE_FLIGHT);
        event.register(CompowderClientEvents.KEY_OPEN_COMPOWDER);
        event.register(HologramMoodRingFirstPersonEvents.KEY_PROJECT_HOLOGRAM);
        event.register(GadgetWheelClientEvents.KEY_GADGET_WHEEL);
        event.register(GadgetWheelClientEvents.KEY_USE_ACTIVE_GADGET);
    }

    @SubscribeEvent
    public static void registerShaders(RegisterShadersEvent event) throws IOException {
        event.registerShader(
                new ShaderInstance(
                        event.getResourceProvider(),
                        new ResourceLocation(TotallySpies.MOD_ID, "golden_entity"),
                        DefaultVertexFormat.NEW_ENTITY
                ),
                GoldenPetrificationRenderer::setShader
        );
    }

    @SubscribeEvent
    public static void registerAdditionalModels(ModelEvent.RegisterAdditional event) {
        event.register(SoapBubbleModelRenderer.BUBBLE_MODEL_LOCATION);
        event.register(FauxSnakeskinParachutePurseRenderLayer.CANOPY_MODEL);
        event.register(CompowderModel.BASE_MODEL_LOCATION);
        event.register(CompowderModel.BASE_INTERIOR_MODEL_LOCATION);
        event.register(CompowderModel.LID_MODEL_LOCATION);
        event.register(CompowderModel.ORB_MODEL_LOCATION);
        event.register(CompowderModel.SCREEN_MODEL_LOCATION);
    }

    @SubscribeEvent
    public static void onModelsBaked(ModelEvent.BakingCompleted event) {
        CompowderModel.invalidateCache();
        SoapBubbleModelRenderer.invalidateCache();
    }

    @SubscribeEvent
    public static void registerParticleProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.SNOWFLAKE.get(), SnowflakeParticle.Provider::new);
        event.registerSpriteSet(ModParticles.AIRFLOW.get(), AirflowParticle.Provider::new);
        event.registerSpriteSet(ModParticles.SOUNDWAVE.get(), SoundwaveParticle.Provider::new);
        event.registerSpriteSet(ModParticles.SOAP_BUBBLE_POP.get(), SoapBubblePopParticle.Provider::new);
        event.registerSpriteSet(ModParticles.MEGA_FOG.get(), MegaFogParticle.Provider::new);
    }
}
