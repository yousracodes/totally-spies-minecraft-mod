package com.totallyspies.tracker;

import com.totallyspies.TotallySpies;
import com.totallyspies.blockentity.CompowderBlockEntity;
import com.totallyspies.item.CompowderItem;
import com.totallyspies.network.ModNetworking;
import com.totallyspies.network.SyncTrackersPacket;
import com.totallyspies.world.WoohpTeleportService;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.List;

@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class TrackerEvents {
    private static int tickCounter = 0;

    private TrackerEvents() {
    }

    public static String resolveActiveFrequency(ServerPlayer player, @Nullable BlockPos compowderPos) {
        if (player == null) {
            return "";
        }
        if (compowderPos != null
                && player.blockPosition().distSqr(compowderPos) <= 100.0D
                && player.level().getBlockEntity(compowderPos) instanceof CompowderBlockEntity be) {
            return be.getOrCreateFrequency();
        }
        ItemStack compowder = WoohpTeleportService.findCompowder(player);
        if (!compowder.isEmpty()) {
            return CompowderItem.getOrCreateFrequency(compowder);
        }
        return "";
    }

    public static boolean setActiveFrequency(ServerPlayer player, @Nullable BlockPos compowderPos, String newFreq) {
        if (player == null || !CompowderItem.isValidFrequency(newFreq)) {
            return false;
        }
        if (compowderPos != null
                && player.blockPosition().distSqr(compowderPos) <= 100.0D
                && player.level().getBlockEntity(compowderPos) instanceof CompowderBlockEntity be) {
            be.setFrequency(newFreq);
            return true;
        }
        ItemStack compowder = WoohpTeleportService.findCompowder(player);
        if (!compowder.isEmpty()) {
            CompowderItem.setFrequency(compowder, newFreq);
            return true;
        }
        return false;
    }

    public static void syncToPlayer(ServerPlayer player) {
        syncToPlayer(player, null);
    }

    public static void syncToPlayer(ServerPlayer player, @Nullable BlockPos compowderPos) {
        if (player == null || player.getServer() == null) {
            return;
        }
        String freq = resolveActiveFrequency(player, compowderPos);
        TrackerWorldData data = TrackerWorldData.get(player.getServer());
        List<TrackerEntry> entries = data.resolveTrackersFor(player.getServer(), freq, player.getUUID());
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncTrackersPacket(freq, entries));
    }

    public static void syncFrequency(MinecraftServer server, String frequency) {
        if (server == null || !CompowderItem.isValidFrequency(frequency)) {
            return;
        }
        TrackerWorldData data = TrackerWorldData.get(server);
        for (ServerPlayer online : server.getPlayerList().getPlayers()) {
            ItemStack compowder = WoohpTeleportService.findCompowder(online);
            if (!compowder.isEmpty() && frequency.equals(CompowderItem.getFrequency(compowder))) {
                List<TrackerEntry> entries = data.resolveTrackersFor(server, frequency, online.getUUID());
                ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> online), new SyncTrackersPacket(frequency, entries));
            }
        }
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
