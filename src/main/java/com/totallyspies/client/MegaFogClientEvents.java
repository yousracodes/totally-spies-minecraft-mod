package com.totallyspies.client;

import com.totallyspies.TotallySpies;
import com.totallyspies.effect.ModEffects;
import com.totallyspies.entity.MegaFogCloudEntity;
import com.totallyspies.registry.ModParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderNameTagEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

/**
 * Client-side multiplayer stealth and fog visuals for the Instant Highly Concentrated Mega Fog Spray:
 * - Other players in multiplayer cannot see concealed players (hides model, armor, held items, layers, and nametag).
 * - Other players see dense, billowing smoke fog swirling around the concealed player.
 */
@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class MegaFogClientEvents {
    private MegaFogClientEvents() {
    }

    private static boolean isConcealedPlayer(Player target) {
        return MegaFogClientState.isConcealed(target.getUUID())
                || target.hasEffect(ModEffects.MEGA_FOG_CONCEALMENT.get());
    }

    @SubscribeEvent
    public static void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        if (isConcealedPlayer(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRenderNameTag(RenderNameTagEvent event) {
        if (event.getEntity() instanceof Player player && isConcealedPlayer(player)) {
            event.setResult(Event.Result.DENY);
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        Player local = mc.player;
        if (level == null || local == null || mc.isPaused()) {
            return;
        }

        RandomSource random = level.random;
        for (Player player : level.players()) {
            boolean concealed = MegaFogClientState.isConcealed(player.getUUID())
                    || (player == local && player.hasEffect(ModEffects.MEGA_FOG_CONCEALMENT.get()));
            if (!concealed || !player.isAlive()) {
                continue;
            }

            if (player == local) {
                // Subtle peripheral mist around the user's feet so their own view stays clear
                if (player.tickCount % 2 == 0) {
                    for (int i = 0; i < 3; i++) {
                        double angle = random.nextDouble() * Math.PI * 2.0D;
                        double dist = 0.75D + random.nextDouble() * 1.4D;
                        double px = player.getX() + Math.cos(angle) * dist;
                        double pz = player.getZ() + Math.sin(angle) * dist;
                        double py = player.getY() + 0.1D + random.nextDouble() * 0.7D;
                        level.addParticle(ModParticles.MEGA_FOG.get(), true, px, py, pz,
                                (random.nextDouble() - 0.5D) * 0.02D, 0.01D, (random.nextDouble() - 0.5D) * 0.02D);
                    }
                }
            } else {
                // Dense, thick, swirling smoke fog around concealed players so other players see lots of fog, not them
                for (int i = 0; i < 10; i++) {
                    double angle = random.nextDouble() * Math.PI * 2.0D;
                    double dist = Math.sqrt(random.nextDouble()) * 2.4D;
                    double px = player.getX() + Math.cos(angle) * dist;
                    double pz = player.getZ() + Math.sin(angle) * dist;
                    double py = player.getY() + 0.1D + random.nextDouble() * 2.3D;
                    level.addParticle(ModParticles.MEGA_FOG.get(), true, px, py, pz,
                            (random.nextDouble() - 0.5D) * 0.03D, 0.012D + random.nextDouble() * 0.018D,
                            (random.nextDouble() - 0.5D) * 0.03D);
                }
                for (int i = 0; i < 4; i++) {
                    double angle = random.nextDouble() * Math.PI * 2.0D;
                    double dist = Math.sqrt(random.nextDouble()) * 2.1D;
                    double px = player.getX() + Math.cos(angle) * dist;
                    double pz = player.getZ() + Math.sin(angle) * dist;
                    double py = player.getY() + 0.15D + random.nextDouble() * 2.0D;
                    level.addParticle(
                            i % 2 == 0 ? ParticleTypes.CAMPFIRE_COSY_SMOKE : ParticleTypes.CLOUD,
                            true, px, py, pz,
                            (random.nextDouble() - 0.5D) * 0.02D, 0.016D, (random.nextDouble() - 0.5D) * 0.02D);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        MegaFogClientState.clear();
    }

    public static void spawnCloudParticles(MegaFogCloudEntity cloud, int maxLife) {
        Minecraft mc = Minecraft.getInstance();
        Player viewer = mc.player;
        UUID ownerUuid = cloud.getOwnerUuid();
        boolean viewerIsOwner = viewer != null && ownerUuid != null && ownerUuid.equals(viewer.getUUID());

        RandomSource random = cloud.level().random;
        float radius = cloud.getCloudRadius();
        float remainingFrac = Math.max(0.0F, 1.0F - (float) cloud.tickCount / (float) maxLife);
        float intensity = cloud.tickCount <= 12 ? 1.8F : (0.35F + 0.65F * remainingFrac);

        int fogPuffs = Math.max(4, Math.round((viewerIsOwner ? 10 : 18) * intensity));
        for (int i = 0; i < fogPuffs; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double r = Math.sqrt(random.nextDouble()) * radius;
            double px = cloud.getX() + Math.cos(angle) * r;
            double pz = cloud.getZ() + Math.sin(angle) * r;
            double py = cloud.getY() + 0.15D + random.nextDouble() * 3.1D;

            if (viewerIsOwner && viewer != null && viewer.getEyePosition().distanceToSqr(px, py, pz) < 2.25D) {
                continue;
            }

            double vx = (random.nextDouble() - 0.5D) * 0.035D;
            double vy = 0.008D + random.nextDouble() * 0.022D;
            double vz = (random.nextDouble() - 0.5D) * 0.035D;

            cloud.level().addParticle(ModParticles.MEGA_FOG.get(), true, px, py, pz, vx, vy, vz);
        }

        int smokePuffs = Math.max(2, Math.round((viewerIsOwner ? 3 : 7) * intensity));
        for (int i = 0; i < smokePuffs; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double r = Math.sqrt(random.nextDouble()) * radius * 0.95D;
            double px = cloud.getX() + Math.cos(angle) * r;
            double pz = cloud.getZ() + Math.sin(angle) * r;
            double py = cloud.getY() + 0.2D + random.nextDouble() * 2.6D;

            if (viewerIsOwner && viewer != null && viewer.getEyePosition().distanceToSqr(px, py, pz) < 2.5D) {
                continue;
            }

            cloud.level().addParticle(
                    i % 2 == 0 ? ParticleTypes.CAMPFIRE_COSY_SMOKE : ParticleTypes.CLOUD,
                    true,
                    px,
                    py,
                    pz,
                    (random.nextDouble() - 0.5D) * 0.02D,
                    0.015D + random.nextDouble() * 0.02D,
                    (random.nextDouble() - 0.5D) * 0.02D
            );
        }
    }
}
