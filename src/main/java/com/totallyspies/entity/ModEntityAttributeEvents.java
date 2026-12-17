package com.totallyspies.entity;

import com.totallyspies.TotallySpies;
import com.totallyspies.registry.ModEntities;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModEntityAttributeEvents {
    private ModEntityAttributeEvents() {
    }

    @SubscribeEvent
    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.JERRY.get(), JerryEntity.createAttributes().build());
        event.put(ModEntities.WOOHP_STAFF.get(), WoohpStaffEntity.createAttributes().build());
        event.put(ModEntities.HOLOGRAM_CLONE.get(), HologramCloneEntity.createAttributes().build());
    }
}
