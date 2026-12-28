package com.totallyspies.registry;

import com.totallyspies.TotallySpies;
import com.totallyspies.block.glam.GlamGadgetBlockEntity;
import com.totallyspies.blockentity.ButterflyBarretteBombBlockEntity;
import com.totallyspies.blockentity.CompowderBlockEntity;
import com.totallyspies.blockentity.GadgetDisplayBlockEntity;
import com.totallyspies.blockentity.JetpackBackpackBlockEntity;
import com.totallyspies.blockentity.TrackingDeviceBlockEntity;
import com.totallyspies.blockentity.WoohpCraftingTableBlockEntity;
import com.totallyspies.blockentity.WoohpDisplayCaseBlockEntity;
import com.totallyspies.blockentity.WoohpHoloGlobeBlockEntity;
import com.totallyspies.blockentity.WoohpLaserEmitterBlockEntity;
import com.totallyspies.blockentity.WoohpSecurityCameraBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, TotallySpies.MOD_ID);

    public static final RegistryObject<BlockEntityType<JetpackBackpackBlockEntity>> JETPACK_BACKPACK =
            BLOCK_ENTITIES.register(
                    "jetpack_backpack",
                    () -> BlockEntityType.Builder.of(
                            JetpackBackpackBlockEntity::new,
                            ModBlocks.JETPACK_BACKPACK.get()
                    ).build(null)
            );

    public static final RegistryObject<BlockEntityType<CompowderBlockEntity>> COMPOWDER =
            BLOCK_ENTITIES.register(
                    "compowder",
                    () -> BlockEntityType.Builder.of(
                            CompowderBlockEntity::new,
                            ModBlocks.COMPOWDER.get()
                    ).build(null)
            );

    public static final RegistryObject<BlockEntityType<TrackingDeviceBlockEntity>> TRACKING_DEVICE =
            BLOCK_ENTITIES.register(
                    "tracking_device",
                    () -> BlockEntityType.Builder.of(
                            TrackingDeviceBlockEntity::new,
                            ModBlocks.TRACKING_DEVICE.get()
                    ).build(null)
            );

    public static final RegistryObject<BlockEntityType<ButterflyBarretteBombBlockEntity>> BUTTERFLY_BARRETTE_BOMB =
            BLOCK_ENTITIES.register(
                    "butterfly_barrette_bomb",
                    () -> BlockEntityType.Builder.of(
                            ButterflyBarretteBombBlockEntity::new,
                            ModBlocks.BUTTERFLY_BARRETTE_BOMB.get()
                    ).build(null)
            );

    public static final RegistryObject<BlockEntityType<WoohpDisplayCaseBlockEntity>> WOOHP_DISPLAY_CASE =
            BLOCK_ENTITIES.register(
                    "woohp_display_case",
                    () -> BlockEntityType.Builder.of(
                            WoohpDisplayCaseBlockEntity::new,
                            ModBlocks.WOOHP_DISPLAY_CASE.get()
                    ).build(null)
            );

    public static final RegistryObject<BlockEntityType<WoohpCraftingTableBlockEntity>> WOOHP_CRAFTING_TABLE =
            BLOCK_ENTITIES.register(
                    "woohp_crafting_table",
                    () -> BlockEntityType.Builder.of(
                            WoohpCraftingTableBlockEntity::new,
                            ModBlocks.WOOHP_CRAFTING_TABLE.get()
                    ).build(null)
            );

    public static final RegistryObject<BlockEntityType<WoohpHoloGlobeBlockEntity>> WOOHP_HOLO_GLOBE =
            BLOCK_ENTITIES.register(
                    "woohp_holo_globe",
                    () -> BlockEntityType.Builder.of(
                            WoohpHoloGlobeBlockEntity::new,
                            ModBlocks.WOOHP_HOLO_GLOBE.get()
                    ).build(null)
            );

    public static final RegistryObject<BlockEntityType<WoohpSecurityCameraBlockEntity>> WOOHP_SECURITY_CAMERA =
            BLOCK_ENTITIES.register(
                    "woohp_security_camera",
                    () -> BlockEntityType.Builder.of(
                            WoohpSecurityCameraBlockEntity::new,
                            ModBlocks.WOOHP_SECURITY_CAMERA.get()
                    ).build(null)
            );

    public static final RegistryObject<BlockEntityType<WoohpLaserEmitterBlockEntity>> WOOHP_LASER_EMITTER =
            BLOCK_ENTITIES.register(
                    "woohp_laser_emitter",
                    () -> BlockEntityType.Builder.of(
                            WoohpLaserEmitterBlockEntity::new,
                            ModBlocks.WOOHP_LASER_EMITTER.get()
                    ).build(null)
            );

    public static final RegistryObject<BlockEntityType<GlamGadgetBlockEntity>> GLAM_GADGETS =
            BLOCK_ENTITIES.register(
                    "glam_gadgets",
                    () -> BlockEntityType.Builder.of(
                            GlamGadgetBlockEntity::new,
                            ModBlocks.GLAM_VANITY_WALL.get(),
                            ModBlocks.WOOHP_DRESSING_POD.get()
                    ).build(null)
            );

    public static final RegistryObject<BlockEntityType<GadgetDisplayBlockEntity>> GADGET_DISPLAY =
            BLOCK_ENTITIES.register(
                    "gadget_display",
                    () -> BlockEntityType.Builder.of(
                            GadgetDisplayBlockEntity::new,
                            ModBlocks.GADGET_DISPLAY.get()
                    ).build(null)
            );

    private ModBlockEntities() {
    }

    public static void register(IEventBus eventBus) {
        BLOCK_ENTITIES.register(eventBus);
    }
}
