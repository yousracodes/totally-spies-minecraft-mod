package com.totallyspies.client;

import com.totallyspies.TotallySpies;
import com.totallyspies.gui.CompowderScreen;
import com.totallyspies.spy.SpyOutfit;
import com.totallyspies.spy.SpySuit;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID, value = Dist.CLIENT)
public final class ClientSpySuitData {
    private static final long PREVIEW_TRANSITION_MS = 720L;
    private static final long WORLD_TRANSITION_MS = 2100L; // matches Dressing Pod 42-tick sweep

    private static final Map<UUID, SpyOutfit> ACTIVE_OUTFITS = new ConcurrentHashMap<>();
    private static final Map<UUID, OutfitTransition> TRANSITIONS = new ConcurrentHashMap<>();

    private static SpyOutfit previewOutfit;
    private static OutfitTransition previewTransition;

    private ClientSpySuitData() {
    }

    public static void set(UUID playerId, SpySuit suit) {
        setOutfit(playerId, getOutfit(playerId).withBaseSuit(suit), true);
    }

    public static void setOutfit(UUID playerId, SpyOutfit outfit, boolean animate) {
        SpyOutfit resolved = outfit == null ? SpyOutfit.EMPTY : outfit;
        SpyOutfit previous = getOutfit(playerId);

        if (resolved.equals(SpyOutfit.EMPTY)) {
            ACTIVE_OUTFITS.remove(playerId);
        } else {
            ACTIVE_OUTFITS.put(playerId, resolved);
        }

        if (animate && !previous.equals(resolved)) {
            TRANSITIONS.put(playerId, new OutfitTransition(previous, resolved, System.currentTimeMillis(), WORLD_TRANSITION_MS));
            playTransformStartSound(playerId);
        } else if (!animate) {
            TRANSITIONS.remove(playerId);
        }
    }

    public static SpySuit get(UUID playerId) {
        return getOutfit(playerId).baseSuit();
    }

    public static SpyOutfit getOutfit(UUID playerId) {
        return ACTIVE_OUTFITS.getOrDefault(playerId, SpyOutfit.EMPTY);
    }

    public static void setPreviewSuit(SpySuit suit) {
        setPreviewOutfit(SpyOutfit.ofSuit(suit));
    }

    public static void setPreviewOutfit(SpyOutfit outfit) {
        previewOutfit = outfit;
    }

    public static void triggerPreviewTransition(SpyOutfit from, SpyOutfit to) {
        if (from != null && to != null && !from.equals(to)) {
            previewTransition = new OutfitTransition(from, to, System.currentTimeMillis(), PREVIEW_TRANSITION_MS);
        }
    }

    public static void clearPreviewSuit() {
        previewOutfit = null;
    }

    public static void clearPreviewTransition() {
        previewTransition = null;
    }

    public static SpySuit getRenderSuit(UUID playerId, boolean allowPreview) {
        return getRenderOutfit(playerId, allowPreview).baseSuit();
    }

    public static SpyOutfit getRenderOutfit(UUID playerId, boolean allowPreview) {
        if (allowPreview && previewOutfit != null) {
            return previewOutfit;
        }
        return getOutfit(playerId);
    }

    public static OutfitTransition getActiveTransition(UUID playerId, boolean allowPreview) {
        if (allowPreview && previewOutfit != null) {
            if (previewTransition != null) {
                if (previewTransition.isFinished()) {
                    previewTransition = null;
                } else {
                    return previewTransition;
                }
            }
            return null;
        }
        OutfitTransition transition = TRANSITIONS.get(playerId);
        if (transition != null && transition.isFinished()) {
            TRANSITIONS.remove(playerId);
            return null;
        }
        return transition;
    }

    public static boolean shouldHideVanillaArmor(UUID playerId, boolean allowPreview) {
        return getRenderOutfit(playerId, allowPreview).hideArmor();
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || TRANSITIONS.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            TRANSITIONS.clear();
            return;
        }

        long gameTime = mc.level.getGameTime();
        Iterator<Map.Entry<UUID, OutfitTransition>> it = TRANSITIONS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, OutfitTransition> entry = it.next();
            OutfitTransition transition = entry.getValue();
            if (transition.isFinished()) {
                it.remove();
                continue;
            }
            UUID playerId = entry.getKey();
            // Don't spawn world particles/sounds on our own client while we're inside the Compowder GUI
            if (mc.player != null && playerId.equals(mc.player.getUUID()) && mc.screen instanceof CompowderScreen) {
                continue;
            }
            Player player = mc.level.getPlayerByUUID(playerId);
            if (player == null) {
                continue;
            }
            spawnSweepParticles(mc, player, transition, gameTime);
        }
    }

    private static void playTransformStartSound(UUID playerId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        if (mc.player != null && playerId.equals(mc.player.getUUID()) && mc.screen instanceof CompowderScreen) {
            return;
        }
        Player player = mc.level.getPlayerByUUID(playerId);
        if (player == null) {
            return;
        }
        mc.level.playLocalSound(
                player.getX(), player.getY(), player.getZ(),
                SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.65F, 1.45F, false
        );
        mc.level.playLocalSound(
                player.getX(), player.getY(), player.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.65F, 1.45F, false
        );
    }

    private static void spawnSweepParticles(Minecraft mc, Player player, OutfitTransition transition, long gameTime) {
        float progress = transition.progress();
        float sweep = progress < 0.5F ? (progress * 2.0F) : ((1.0F - progress) * 2.0F);
        double ringY = player.getY() + 0.12D + sweep * 1.90D;

        int rgb = transition.to().hasAnyVisualLayer() ? transition.to().resolveHologramRgb() : 0xFF5FB8;
        float r = ((rgb >> 16) & 0xFF) / 255.0F;
        float g = ((rgb >> 8) & 0xFF) / 255.0F;
        float b = (rgb & 0xFF) / 255.0F;
        DustParticleOptions dust = new DustParticleOptions(new Vector3f(r, g, b), 0.95F);

        for (int i = 0; i < 5; i++) {
            double angle = (gameTime * 0.45D) + (i * (Math.PI * 2.0D / 5.0D));
            mc.level.addParticle(dust,
                    player.getX() + Math.cos(angle) * 0.62D,
                    ringY,
                    player.getZ() + Math.sin(angle) * 0.62D,
                    0.0D, 0.02D, 0.0D);
        }
        if ((gameTime & 1L) == 0L) {
            double angle = gameTime * 0.7D;
            mc.level.addParticle(ParticleTypes.END_ROD,
                    player.getX() + Math.cos(angle) * 0.52D,
                    ringY,
                    player.getZ() + Math.sin(angle) * 0.52D,
                    0.0D, 0.04D, 0.0D);
        }
    }

    public record OutfitTransition(SpyOutfit from, SpyOutfit to, long startMs, long durationMs) {
        public float progress() {
            if (durationMs <= 0L) {
                return 1.0F;
            }
            float raw = (System.currentTimeMillis() - startMs) / (float) durationMs;
            return Math.max(0.0F, Math.min(1.0F, raw));
        }

        public boolean isFinished() {
            return System.currentTimeMillis() - startMs >= durationMs;
        }
    }
}
