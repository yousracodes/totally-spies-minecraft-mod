package com.totallyspies.gadget;

import com.totallyspies.TotallySpies;
import com.totallyspies.effect.ModEffects;
import com.totallyspies.entity.MegaFogCloudEntity;
import com.totallyspies.network.ModNetworking;
import com.totallyspies.network.SyncMegaFogConcealmentPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

/**
 * Handles server-side Mega Fog concealment syncing for multiplayer and prevents hostile mobs
 * from locking onto players concealed inside the fog.
 */
@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class MegaFogSprayEvents {
    private MegaFogSprayEvents() {
    }

    public static void syncConcealment(ServerPlayer player, boolean concealed) {
        ModNetworking.CHANNEL.send(
                PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new SyncMegaFogConcealmentPacket(player.getUUID(), concealed)
        );
    }

    @SubscribeEvent
    public static void onLivingChangeTarget(LivingChangeTargetEvent event) {
        LivingEntity newTarget = event.getNewTarget();
        if (newTarget == null || newTarget.level().isClientSide) {
            return;
        }
        if (newTarget instanceof Player player && player.hasEffect(ModEffects.MEGA_FOG_CONCEALMENT.get())) {
            event.setNewTarget(null);
            if (event.getEntity() instanceof Mob mob) {
                MegaFogCloudEntity.clearMobAggro(mob);
            }
        }
    }

    @SubscribeEvent
    public static void onEffectAdded(MobEffectEvent.Added event) {
        if (event.getEntity() instanceof ServerPlayer player
                && event.getEffectInstance().getEffect() == ModEffects.MEGA_FOG_CONCEALMENT.get()) {
            syncConcealment(player, true);
        }
    }

    @SubscribeEvent
    public static void onEffectExpired(MobEffectEvent.Expired event) {
        if (event.getEntity() instanceof ServerPlayer player
                && event.getEffectInstance() != null
                && event.getEffectInstance().getEffect() == ModEffects.MEGA_FOG_CONCEALMENT.get()) {
            syncConcealment(player, false);
        }
    }

    @SubscribeEvent
    public static void onEffectRemoved(MobEffectEvent.Remove event) {
        if (event.getEntity() instanceof ServerPlayer player
                && event.getEffect() == ModEffects.MEGA_FOG_CONCEALMENT.get()) {
            syncConcealment(player, false);
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer tracker
                && event.getTarget() instanceof ServerPlayer target) {
            boolean concealed = target.hasEffect(ModEffects.MEGA_FOG_CONCEALMENT.get());
            if (concealed) {
                ModNetworking.CHANNEL.send(
                        PacketDistributor.PLAYER.with(() -> tracker),
                        new SyncMegaFogConcealmentPacket(target.getUUID(), true)
                );
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer joining) || joining.getServer() == null) {
            return;
        }
        for (ServerPlayer other : joining.getServer().getPlayerList().getPlayers()) {
            if (other.hasEffect(ModEffects.MEGA_FOG_CONCEALMENT.get())) {
                ModNetworking.CHANNEL.send(
                        PacketDistributor.PLAYER.with(() -> joining),
                        new SyncMegaFogConcealmentPacket(other.getUUID(), true)
                );
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            syncConcealment(player, false);
        }
    }
}
