package com.totallyspies.movement;

import com.totallyspies.TotallySpies;
import com.totallyspies.network.ModNetworking;
import com.totallyspies.network.SyncSuctionBootsPacket;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID)
public final class SuctionBootsEvents {
    private SuctionBootsEvents() {
    }

    @SubscribeEvent
    public static void playerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.START || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        Direction before = SuctionBootsMovement.getSurface(player);
        SuctionBootsMovement.tick(player);
        Direction after = SuctionBootsMovement.getSurface(player);
        // Periodic confirmation also corrects a client whose predicted attachment failed.
        if (before != after || ((after != null || SuctionBootsMovement.isWearingBoots(player)) && player.tickCount % 10 == 0)) {
            ModNetworking.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), packet(player));
        }
    }

    @SubscribeEvent
    public static void fall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player player && SuctionBootsMovement.isWearingBoots(player)) {
            Direction surface = SuctionBootsMovement.getSurface(player);
            if (surface != null && SuctionBootsMovement.hasSupport(player, surface)) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void join(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof Player player) {
            // Recover the original gravity when loading a save made while attached.
            SuctionBootsMovement.reset(player);
        }
    }

    @SubscribeEvent
    public static void leave(EntityLeaveLevelEvent event) {
        if (event.getEntity() instanceof Player player) {
            SuctionBootsMovement.reset(player);
        }
    }

    @SubscribeEvent
    public static void clonePlayer(PlayerEvent.Clone event) {
        SuctionBootsMovement.reset(event.getOriginal());
        SuctionBootsMovement.reset(event.getEntity());
    }

    @SubscribeEvent
    public static void track(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer observer && event.getTarget() instanceof ServerPlayer target) {
            ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> observer), packet(target));
        }
    }

    private static SyncSuctionBootsPacket packet(ServerPlayer player) {
        return new SyncSuctionBootsPacket(player.getUUID(), player.level().dimension().location(), SuctionBootsMovement.getSurface(player));
    }
}
