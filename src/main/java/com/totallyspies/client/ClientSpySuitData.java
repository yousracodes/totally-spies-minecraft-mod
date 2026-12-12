package com.totallyspies.client;

import com.totallyspies.spy.SpyOutfit;
import com.totallyspies.spy.SpySuit;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import org.joml.Vector3f;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ClientSpySuitData {
    private static final long TRANSITION_DURATION_MS = 720L;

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
            TRANSITIONS.put(playerId, new OutfitTransition(previous, resolved, System.currentTimeMillis(), TRANSITION_DURATION_MS));
            spawnWorldTransformFx(playerId, resolved);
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
            previewTransition = new OutfitTransition(from, to, System.currentTimeMillis(), TRANSITION_DURATION_MS);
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

    private static void spawnWorldTransformFx(UUID playerId, SpyOutfit target) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        Player player = mc.level.getPlayerByUUID(playerId);
        if (player == null) {
            return;
        }

        int rgb = target.resolveHologramRgb();
        float r = ((rgb >> 16) & 0xFF) / 255.0F;
        float g = ((rgb >> 8) & 0xFF) / 255.0F;
        float b = (rgb & 0xFF) / 255.0F;
        DustParticleOptions dust = new DustParticleOptions(new Vector3f(r, g, b), 1.0F);

        for (int i = 0; i < 18; i++) {
            double angle = (Math.PI * 2.0D * i) / 18.0D;
            double radius = 0.62D;
            double py = player.getY() + 0.2D + (i % 6) * 0.28D;
            mc.level.addParticle(dust,
                    player.getX() + Math.cos(angle) * radius,
                    py,
                    player.getZ() + Math.sin(angle) * radius,
                    0.0D, 0.03D, 0.0D);
            if (i % 3 == 0) {
                mc.level.addParticle(ParticleTypes.END_ROD,
                        player.getX() + Math.cos(angle) * (radius * 0.85D),
                        py,
                        player.getZ() + Math.sin(angle) * (radius * 0.85D),
                        0.0D, 0.05D, 0.0D);
            }
        }

        mc.level.playLocalSound(
                player.getX(), player.getY(), player.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.65F, 1.45F, false
        );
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
