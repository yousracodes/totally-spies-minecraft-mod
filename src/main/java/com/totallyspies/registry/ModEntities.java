package com.totallyspies.registry;

import com.totallyspies.TotallySpies;
import com.totallyspies.entity.BananaClipBoomerangEntity;
import com.totallyspies.entity.DynamiteExplodingDiamondEarringEntity;
import com.totallyspies.entity.EjectabeaMarbleEntity;
import com.totallyspies.entity.GrapplingHookEntity;
import com.totallyspies.entity.HairbrushGrappleEntity;
import com.totallyspies.entity.HologramCloneEntity;
import com.totallyspies.entity.HoverboardEntity;
import com.totallyspies.entity.AntigravityMotorcycleEntity;
import com.totallyspies.entity.InflatableAnvilEntity;
import com.totallyspies.entity.IronFistEntity;
import com.totallyspies.entity.JerryEntity;
import com.totallyspies.entity.LaserBoltEntity;
import com.totallyspies.entity.MegaFogCloudEntity;
import com.totallyspies.entity.SoapBubbleEntity;
import com.totallyspies.entity.TitaniumWebFieldEntity;
import com.totallyspies.entity.TitaniumWebProjectileEntity;
import com.totallyspies.entity.WoohpSeatEntity;
import com.totallyspies.entity.WoohpStaffEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, TotallySpies.MOD_ID);

    public static final RegistryObject<EntityType<LaserBoltEntity>> LASER_BOLT = ENTITY_TYPES.register(
            "laser_bolt",
            () -> EntityType.Builder.<LaserBoltEntity>of(LaserBoltEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .build("laser_bolt")
    );

    public static final RegistryObject<EntityType<GrapplingHookEntity>> GRAPPLING_HOOK = ENTITY_TYPES.register(
            "grappling_hook",
            () -> EntityType.Builder.<GrapplingHookEntity>of(GrapplingHookEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .build("grappling_hook")
    );

    public static final RegistryObject<EntityType<HairbrushGrappleEntity>> HAIRBRUSH_GRAPPLE = ENTITY_TYPES.register(
            "hairbrush_grapple",
            () -> EntityType.Builder.<HairbrushGrappleEntity>of(HairbrushGrappleEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .build("hairbrush_grapple")
    );

    public static final RegistryObject<EntityType<TitaniumWebProjectileEntity>> TITANIUM_WEB_PROJECTILE = ENTITY_TYPES.register(
            "titanium_web_projectile",
            () -> EntityType.Builder.<TitaniumWebProjectileEntity>of(TitaniumWebProjectileEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .build("titanium_web_projectile")
    );

    public static final RegistryObject<EntityType<TitaniumWebFieldEntity>> TITANIUM_WEB_FIELD = ENTITY_TYPES.register(
            "titanium_web_field",
            () -> EntityType.Builder.<TitaniumWebFieldEntity>of(TitaniumWebFieldEntity::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F)
                    .clientTrackingRange(48)
                    .updateInterval(5)
                    .build("titanium_web_field")
    );

    public static final RegistryObject<EntityType<InflatableAnvilEntity>> INFLATABLE_ANVIL = ENTITY_TYPES.register(
            "inflatable_anvil",
            () -> EntityType.Builder.<InflatableAnvilEntity>of(InflatableAnvilEntity::new, MobCategory.MISC)
                    .sized(0.35F, 0.35F)
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .build("inflatable_anvil")
    );

    public static final RegistryObject<EntityType<IronFistEntity>> IRON_FIST = ENTITY_TYPES.register(
            "iron_fist",
            () -> EntityType.Builder.<IronFistEntity>of(IronFistEntity::new, MobCategory.MISC)
                    .sized(0.45F, 0.45F)
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .build("iron_fist")
    );

    public static final RegistryObject<EntityType<SoapBubbleEntity>> SOAP_BUBBLE = ENTITY_TYPES.register(
            "soap_bubble",
            () -> EntityType.Builder.<SoapBubbleEntity>of(SoapBubbleEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .build("soap_bubble")
    );

    public static final RegistryObject<EntityType<JerryEntity>> JERRY = ENTITY_TYPES.register(
            "jerry",
            () -> EntityType.Builder.of(JerryEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(64)
                    .build("jerry")
    );

    public static final RegistryObject<EntityType<WoohpStaffEntity>> WOOHP_STAFF = ENTITY_TYPES.register(
            "woohp_staff",
            () -> EntityType.Builder.of(WoohpStaffEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(48)
                    .build("woohp_staff")
    );

    public static final RegistryObject<EntityType<HoverboardEntity>> HOVERBOARD = ENTITY_TYPES.register(
            "hoverboard",
            () -> EntityType.Builder.<HoverboardEntity>of(HoverboardEntity::new, MobCategory.MISC)
                    .sized(0.9F, 0.28F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .fireImmune()
                    .build("hoverboard")
    );

    public static final RegistryObject<EntityType<AntigravityMotorcycleEntity>> ANTIGRAVITY_MOTORCYCLE = ENTITY_TYPES.register(
            "antigravity_motorcycle",
            () -> EntityType.Builder.<AntigravityMotorcycleEntity>of(AntigravityMotorcycleEntity::new, MobCategory.MISC)
                    .sized(1.2F, 0.9F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .fireImmune()
                    .build("antigravity_motorcycle")
    );

    public static final RegistryObject<EntityType<HologramCloneEntity>> HOLOGRAM_CLONE = ENTITY_TYPES.register(
            "hologram_clone",
            () -> EntityType.Builder.<HologramCloneEntity>of(HologramCloneEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F)
                    .clientTrackingRange(64)
                    .updateInterval(2)
                    .build("hologram_clone")
    );

    public static final RegistryObject<EntityType<EjectabeaMarbleEntity>> EJECTABEA_MARBLE = ENTITY_TYPES.register(
            "ejectabea_marble",
            () -> EntityType.Builder.<EjectabeaMarbleEntity>of(EjectabeaMarbleEntity::new, MobCategory.MISC)
                    .sized(0.22F, 0.22F)
                    .clientTrackingRange(48)
                    .updateInterval(1)
                    .build("ejectabea_marble")
    );

    public static final RegistryObject<EntityType<BananaClipBoomerangEntity>> BANANA_CLIP_BOOMERANG = ENTITY_TYPES.register(
            "banana_clip_boomerang",
            () -> EntityType.Builder.<BananaClipBoomerangEntity>of(BananaClipBoomerangEntity::new, MobCategory.MISC)
                    .sized(0.45F, 0.25F)
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .build("banana_clip_boomerang")
    );

    public static final RegistryObject<EntityType<DynamiteExplodingDiamondEarringEntity>> DYNAMITE_EXPLODING_DIAMOND_EARRING = ENTITY_TYPES.register(
            "dynamite_exploding_diamond_earring",
            () -> EntityType.Builder.<DynamiteExplodingDiamondEarringEntity>of(DynamiteExplodingDiamondEarringEntity::new, MobCategory.MISC)
                    .sized(0.32F, 0.32F)
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .build("dynamite_exploding_diamond_earring")
    );

    public static final RegistryObject<EntityType<MegaFogCloudEntity>> MEGA_FOG_CLOUD = ENTITY_TYPES.register(
            "mega_fog_cloud",
            () -> EntityType.Builder.<MegaFogCloudEntity>of(MegaFogCloudEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(64)
                    .updateInterval(5)
                    .fireImmune()
                    .build("mega_fog_cloud")
    );

    public static final RegistryObject<EntityType<WoohpSeatEntity>> WOOHP_SEAT = ENTITY_TYPES.register(
            "woohp_seat",
            () -> EntityType.Builder.<WoohpSeatEntity>of(WoohpSeatEntity::new, MobCategory.MISC)
                    .sized(0.01F, 0.01F)
                    .clientTrackingRange(32)
                    .updateInterval(10)
                    .fireImmune()
                    .build("woohp_seat")
    );

    private ModEntities() {
    }

    public static void register(IEventBus eventBus) {
        ENTITY_TYPES.register(eventBus);
    }
}
