package com.totallyspies.registry;

import com.totallyspies.TotallySpies;
import com.totallyspies.blockentity.JetpackBackpackBlockEntity;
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

    private ModBlockEntities() {
    }

    public static void register(IEventBus eventBus) {
        BLOCK_ENTITIES.register(eventBus);
    }
}
