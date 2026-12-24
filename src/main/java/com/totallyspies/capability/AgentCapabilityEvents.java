package com.totallyspies.capability;

import com.totallyspies.TotallySpies;
import com.totallyspies.config.TotallySpiesConfig;
import com.totallyspies.mission.MissionService;
import com.totallyspies.network.AgentDataSync;
import com.totallyspies.spy.SpyOutfit;
import com.totallyspies.world.WoohpWorldData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID)
public final class AgentCapabilityEvents {
    private static final ResourceLocation AGENT_DATA_ID = new ResourceLocation(TotallySpies.MOD_ID, "agent_data");

    private AgentCapabilityEvents() {
    }

    @SubscribeEvent
    public static void attachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            AgentDataProvider provider = new AgentDataProvider();
            event.addCapability(AGENT_DATA_ID, provider);
            event.addListener(provider::invalidate);
        }
    }

    @SubscribeEvent
    public static void clonePlayer(PlayerEvent.Clone event) {
        event.getOriginal().reviveCaps();
        event.getOriginal().getCapability(ModCapabilities.AGENT_DATA).ifPresent(oldData ->
                event.getEntity().getCapability(ModCapabilities.AGENT_DATA).ifPresent(newData -> {
                    newData.copyFrom(oldData);
                    if (event.isWasDeath()) {
                        boolean keepInv = event.getEntity().level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY);
                        if (!keepInv && !TotallySpiesConfig.keepOutfitOnDeath()) {
                            newData.setActiveOutfit(SpyOutfit.EMPTY);
                        }
                    }
                })
        );
        event.getOriginal().invalidateCaps();
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            AgentDataHelper.get(serverPlayer).ifPresent(data -> {
                WoohpWorldData.get(serverPlayer.serverLevel())
                        .getReturnPoint(serverPlayer.getUUID())
                        .ifPresent(point -> data.setReturnPoint(point.dimension(), point.blockPos()));
                if (data.isSpyAgentEnabled() && !data.hasActiveMission() && MissionService.nextAvailableMission(data).isPresent()) {
                    data.setPendingJerryCall(true);
                } else if (!data.isSpyAgentEnabled()) {
                    data.setPendingJerryCall(false);
                }
                AgentDataSync.sync(serverPlayer, data);
            });
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            AgentDataSync.sync(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            AgentDataSync.sync(serverPlayer);
        }
    }
}
