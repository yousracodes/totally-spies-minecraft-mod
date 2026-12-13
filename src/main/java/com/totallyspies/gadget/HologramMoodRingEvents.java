package com.totallyspies.gadget;

import com.totallyspies.TotallySpies;
import com.totallyspies.entity.HologramCloneEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks active Hologram Clones in O(1) per owner and keeps hostile/angered mobs
 * locked onto the active clone while the owner escapes without scanning loaded chunks.
 */
@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID)
public final class HologramMoodRingEvents {
    private static final double REDIRECT_RANGE_SQR = 24.0D * 24.0D;

    private static final Map<UUID, WeakReference<HologramCloneEntity>> ACTIVE_HOLOGRAMS = new ConcurrentHashMap<>();

    private HologramMoodRingEvents() {
    }

    public static void trackActiveHologram(UUID ownerUuid, HologramCloneEntity hologram) {
        ACTIVE_HOLOGRAMS.put(ownerUuid, new WeakReference<>(hologram));
    }

    public static void untrackActiveHologram(@Nullable UUID ownerUuid, HologramCloneEntity hologram) {
        if (ownerUuid == null) {
            return;
        }
        ACTIVE_HOLOGRAMS.computeIfPresent(ownerUuid, (id, ref) -> {
            HologramCloneEntity current = ref.get();
            return (current == null || current == hologram || !current.isAlive()) ? null : ref;
        });
    }

    public static void dismissExistingHolograms(ServerLevel level, UUID ownerUuid) {
        WeakReference<HologramCloneEntity> ref = ACTIVE_HOLOGRAMS.remove(ownerUuid);
        if (ref == null) {
            return;
        }
        HologramCloneEntity existing = ref.get();
        if (existing != null && existing.isAlive() && existing.level() == level) {
            existing.dissolve(false);
        }
    }

    @Nullable
    public static HologramCloneEntity getActiveHologram(UUID ownerUuid) {
        WeakReference<HologramCloneEntity> ref = ACTIVE_HOLOGRAMS.get(ownerUuid);
        if (ref == null) {
            return null;
        }
        HologramCloneEntity hologram = ref.get();
        if (hologram == null || !hologram.isAlive() || hologram.isRemoved()) {
            ACTIVE_HOLOGRAMS.remove(ownerUuid, ref);
            return null;
        }
        return hologram;
    }

    @SubscribeEvent
    public static void onLivingChangeTarget(LivingChangeTargetEvent event) {
        if (ACTIVE_HOLOGRAMS.isEmpty()) {
            return;
        }
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide) {
            return;
        }
        LivingEntity proposedTarget = event.getNewTarget();
        if (!(proposedTarget instanceof Player player)) {
            return;
        }

        UUID playerUuid = player.getUUID();
        HologramCloneEntity activeDecoy = getActiveHologram(playerUuid);
        if (activeDecoy == null || activeDecoy.level() != mob.level()) {
            return;
        }
        if (activeDecoy.distanceToSqr(mob) > REDIRECT_RANGE_SQR) {
            return;
        }
        if (mob instanceof TamableAnimal tamable && playerUuid.equals(tamable.getOwnerUUID())) {
            return;
        }
        if (mob.canAttack(activeDecoy)) {
            event.setNewTarget(activeDecoy);
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        ACTIVE_HOLOGRAMS.clear();
    }
}
