package com.totallyspies.tracker;

import com.totallyspies.TotallySpies;
import com.totallyspies.network.ModNetworking;
import com.totallyspies.network.SyncTrackersPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import java.util.List;

@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class TrackerEvents {
    private static int tickCounter = 0;

    private TrackerEvents() {
    }

    public static void syncToPlayer(ServerPlayer player) {
        if (player == null || player.getServer() == null) {
            return;
        }
        TrackerWorldData data = TrackerWorldData.get(player.getServer());
        List<TrackerEntry> entries = data.resolveTrackersFor(player.getServer(), player.getUUID());
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncTrackersPacket(entries));
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            syncToPlayer(player);
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity().level() instanceof ServerLevel level) {
            TrackerWorldData.get(level).markMobDead(event.getEntity().getUUID());
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        tickCounter++;
        if (tickCounter % 20 == 0) {
            MinecraftServer server = event.getServer();
            if (server != null) {
                TrackerWorldData.get(server).refreshLoadedMobPositions(server);
            }
        }
    }
}
