package com.totallyspies.registry;

import com.totallyspies.TotallySpies;
import com.totallyspies.blockentity.ButterflyBarretteBombBlockEntity;
import com.totallyspies.blockentity.CompowderBlockEntity;
import com.totallyspies.blockentity.JetpackBackpackBlockEntity;
import com.totallyspies.blockentity.TrackingDeviceBlockEntity;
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

    private ModBlockEntities() {
    }

    public static void register(IEventBus eventBus) {
        BLOCK_ENTITIES.register(eventBus);
    }
}
