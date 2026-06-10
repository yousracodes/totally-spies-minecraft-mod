package com.totallyspies.mission;

import com.totallyspies.TotallySpies;
import com.totallyspies.capability.AgentDataHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID)
public final class MissionEvents {
    private MissionEvents() {
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        Entity attacker = event.getSource().getEntity();
        if (!(attacker instanceof ServerPlayer player)) {
            return;
        }

        ResourceLocation killedEntityId = ForgeRegistries.ENTITY_TYPES.getKey(event.getEntity().getType());
        if (killedEntityId == null) {
            return;
        }

        AgentDataHelper.get(player).ifPresent(agentData ->
                MissionService.recordKill(player, agentData, killedEntityId.toString())
        );
    }
}
