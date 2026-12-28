package com.totallyspies.submarine;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Move these into your existing DeferredRegisters if you already have them. */
public final class SubmarineRegistry {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, SubmarineModule.MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, SubmarineModule.MODID);

    public static final RegistryObject<EntityType<SubmarineEntity>> SUBMARINE = ENTITIES.register("submarine_hq",
            () -> EntityType.Builder.<SubmarineEntity>of(SubmarineEntity::new, MobCategory.MISC)
                    .sized(7.0F, 5.0F)                 // only used for spawn checks; the real box is makeBoundingBox()
                    .clientTrackingRange(10)
                    .updateInterval(1)                 // position every tick while moving; clients interpolate over 3
                    .setShouldReceiveVelocityUpdates(false)
                    .fireImmune()
                    .build("submarine_hq"));

    public static final RegistryObject<Item> SUBMARINE_ITEM = ITEMS.register("submarine_hq",
            () -> new SubmarineItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<EntityType<JetEntity>> JET = ENTITIES.register("heartwing_jet",
            () -> EntityType.Builder.<JetEntity>of(JetEntity::new, MobCategory.MISC)
                    .sized(8.0F, 6.0F)                 // only used for spawn checks, like the submarine's
                    .clientTrackingRange(12)
                    .updateInterval(1)
                    .setShouldReceiveVelocityUpdates(false)
                    .fireImmune()
                    .build("heartwing_jet"));

    public static final RegistryObject<Item> JET_ITEM = ITEMS.register("heartwing_jet",
            () -> new JetItem(new Item.Properties().stacksTo(1)));

    private SubmarineRegistry() {}
}
