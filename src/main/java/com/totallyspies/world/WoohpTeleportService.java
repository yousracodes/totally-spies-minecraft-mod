package com.totallyspies.world;

import com.totallyspies.capability.AgentData;
import com.totallyspies.capability.AgentDataHelper;
import com.totallyspies.compat.CuriosIntegration;
import com.totallyspies.network.AgentDataSync;
import com.totallyspies.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.Optional;

public final class WoohpTeleportService {
    public static final int TELEPORT_COOLDOWN_TICKS = 300; // 15 seconds
    private static final int COMBAT_LOCK_TICKS = 60; // 3 seconds

    private WoohpTeleportService() {
    }

    public static ItemStack findCompowder(Player player) {
        if (player == null) {
            return ItemStack.EMPTY;
        }
        ItemStack main = player.getMainHandItem();
        if (!main.isEmpty() && main.is(ModItems.COMPOWDER.get())) {
            return main;
        }
        ItemStack off = player.getOffhandItem();
        if (!off.isEmpty() && off.is(ModItems.COMPOWDER.get())) {
            return off;
        }
        Optional<ItemStack> curio = CuriosIntegration.findEquippedCurio(player, ModItems.COMPOWDER.get());
        if (curio.isPresent() && !curio.get().isEmpty()) {
            return curio.get();
        }
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty() && stack.is(ModItems.COMPOWDER.get())) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    public static boolean hasCompowder(Player player) {
        return !findCompowder(player).isEmpty();
    }

    public static boolean isAtWoohpHq(Player player, BlockPos hqPos) {
        if (player == null) {
            return false;
        }
        return player.level().dimension().equals(ModDimensions.WOOHP_LEVEL);
    }

    public static boolean executeTeleport(ServerPlayer player, boolean requireCompowder) {
        return executeTeleport(player, requireCompowder, false);
    }

    public static boolean executeTeleport(ServerPlayer player, boolean requireCompowder, boolean landInJerryOffice) {
        if (player == null || player.getServer() == null) {
            return false;
        }

        MinecraftServer server = player.getServer();
        ServerLevel overworld = server.getLevel(Level.OVERWORLD);
        ServerLevel woohpLevel = server.getLevel(ModDimensions.WOOHP_LEVEL);
        if (overworld == null || woohpLevel == null) {
            player.displayClientMessage(Component.literal("WOOHP HQ dimension is unavailable.").withStyle(ChatFormatting.RED), true);
            return false;
        }

        boolean inWoohp = isAtWoohpHq(player, WoohpHeadquartersBuilder.HQ_ORIGIN);

        if (requireCompowder && !hasCompowder(player)) {
            player.displayClientMessage(Component.literal("You need a Compowder to WOOHP-beam!").withStyle(ChatFormatting.RED), true);
            return false;
        }

        Optional<AgentData> dataOpt = AgentDataHelper.get(player);
        AgentData data = dataOpt.orElse(null);
        WoohpWorldData worldData = WoohpWorldData.get(overworld);
        long now = overworld.getGameTime();

        // Only enforce cooldown & combat lock when beaming INTO WOOHP HQ;
        // returning from WOOHP HQ should always work reliably.
        if (!inWoohp && requireCompowder) {
            if (data != null && data.getWoohpTeleportCooldownUntil() > now) {
                long seconds = Math.max(1L, (data.getWoohpTeleportCooldownUntil() - now + 19L) / 20L);
                player.displayClientMessage(Component.literal("WOOHP beam recharging (" + seconds + "s)...").withStyle(ChatFormatting.YELLOW), true);
                AgentDataSync.sync(player, data);
                return false;
            }
            if (!player.isCreative() && !player.isSpectator()) {
                int lastHurt = player.getLastHurtByMobTimestamp();
                int ticksSinceHurt = player.tickCount - lastHurt;
                if (lastHurt > 0
                        && ticksSinceHurt >= 0
                        && ticksSinceHurt < COMBAT_LOCK_TICKS
                        && player.getLastHurtByMob() != null
                        && player.getLastHurtByMob().isAlive()
                        && player.getLastHurtByMob().level() == player.level()) {
                    player.displayClientMessage(Component.literal("Cannot WOOHP-beam while under attack!").withStyle(ChatFormatting.RED), true);
                    return false;
                }
            }
        }

        // Two-way return if already inside WOOHP HQ dimension
        if (inWoohp) {
            ServerLevel targetLevel = overworld;
            BlockPos fallbackPos = player.getRespawnPosition() != null
                    ? player.getRespawnPosition()
                    : overworld.getSharedSpawnPos();
            double targetX = fallbackPos.getX() + 0.5D;
            double targetY = fallbackPos.getY() + 0.2D;
            double targetZ = fallbackPos.getZ() + 0.5D;
            float targetYRot = player.getYRot();
            float targetXRot = player.getXRot();

            Optional<WoohpWorldData.ReturnPoint> savedWorldPoint = worldData.getReturnPoint(player.getUUID());
            if (savedWorldPoint.isPresent()) {
                WoohpWorldData.ReturnPoint point = savedWorldPoint.get();
                ServerLevel resolved = server.getLevel(ResourceKey.create(Registries.DIMENSION, point.dimension()));
                if (resolved != null && !resolved.dimension().equals(ModDimensions.WOOHP_LEVEL)) {
                    targetLevel = resolved;
                    targetX = point.x();
                    targetY = point.y() + 0.1D;
                    targetZ = point.z();
                    targetYRot = point.yRot();
                    targetXRot = point.xRot();
                }
            } else if (data != null && data.hasReturnPoint()) {
                ResourceLocation dimId = data.getReturnDimension();
                BlockPos savedPos = data.getReturnPos();
                if (dimId != null) {
                    ServerLevel resolved = server.getLevel(ResourceKey.create(Registries.DIMENSION, dimId));
                    if (resolved != null && !resolved.dimension().equals(ModDimensions.WOOHP_LEVEL)) {
                        targetLevel = resolved;
                    }
                }
                if (savedPos != null) {
                    targetX = savedPos.getX() + 0.5D;
                    targetY = savedPos.getY() + 0.2D;
                    targetZ = savedPos.getZ() + 0.5D;
                }
            } else if (player.getRespawnPosition() != null) {
                ServerLevel respawnLevel = server.getLevel(player.getRespawnDimension());
                if (respawnLevel != null && !respawnLevel.dimension().equals(ModDimensions.WOOHP_LEVEL)) {
                    targetLevel = respawnLevel;
                }
            }

            // Ensure destination chunk is loaded and player isn't riding anything before cross-dim teleport
            player.stopRiding();
            targetLevel.getChunk(BlockPos.containing(targetX, targetY, targetZ));

            spawnBeamEffects(player.serverLevel(), player.getX(), player.getY(), player.getZ());
            player.teleportTo(targetLevel, targetX, targetY, targetZ, targetYRot, targetXRot);
            player.fallDistance = 0.0F;
            spawnBeamEffects(targetLevel, targetX, targetY, targetZ);

            worldData.clearReturnPoint(player.getUUID());
            if (data != null) {
                data.clearReturnPoint();
                if (requireCompowder) {
                    data.setWoohpTeleportCooldownUntil(now + TELEPORT_COOLDOWN_TICKS);
                }
                AgentDataSync.sync(player, data);
            }
            player.displayClientMessage(Component.literal("WOOHP-beamed back to field coordinates!").withStyle(ChatFormatting.AQUA), true);
            return true;
        }

        // Ensure unique WOOHP HQ is built in the WOOHP dimension
        Optional<BlockPos> hqOpt = WoohpLandmarkGenerator.ensureGenerated(server);
        BlockPos arrivalPos = landInJerryOffice
                ? hqOpt.map(origin -> origin.offset(0, (WoohpHeadquartersBuilder.FLOOR_2_Y - WoohpHeadquartersBuilder.FLOOR_0_Y) + 1, -7))
                        .orElse(WoohpHeadquartersBuilder.JERRY_OFFICE_ARRIVAL_POS)
                : hqOpt.map(origin -> origin.offset(0, 1, 10))
                        .orElse(WoohpHeadquartersBuilder.ARRIVAL_POS);

        // Save exact field coordinates in BOTH world SavedData (survives log-off/restart) and AgentData
        ResourceLocation currentDim = player.level().dimension().location();
        WoohpWorldData.ReturnPoint returnPoint = new WoohpWorldData.ReturnPoint(
                currentDim,
                player.getX(),
                player.getY(),
                player.getZ(),
                player.getYRot(),
                player.getXRot()
        );
        worldData.setReturnPoint(player.getUUID(), returnPoint);
        if (data != null) {
            data.setReturnPoint(currentDim, player.blockPosition());
        }

        player.stopRiding();
        woohpLevel.getChunk(arrivalPos);

        spawnBeamEffects(player.serverLevel(), player.getX(), player.getY(), player.getZ());
        player.teleportTo(woohpLevel, arrivalPos.getX() + 0.5D, arrivalPos.getY(), arrivalPos.getZ() + 0.5D, 180.0F, 0.0F);
        player.fallDistance = 0.0F;
        spawnBeamEffects(woohpLevel, arrivalPos.getX() + 0.5D, arrivalPos.getY(), arrivalPos.getZ() + 0.5D);

        if (data != null) {
            data.setFirstWoohpCompleted(true);
            if (requireCompowder) {
                data.setWoohpTeleportCooldownUntil(now + TELEPORT_COOLDOWN_TICKS);
            }
            AgentDataSync.sync(player, data);
        }
        String arrivalMsg = landInJerryOffice
                ? "WOOHP-beamed into Jerry's Office! Use your Compowder to return anytime."
                : "WOOHP-beamed to Headquarters! Use the Compowder to return anytime.";
        player.displayClientMessage(Component.literal(arrivalMsg).withStyle(ChatFormatting.LIGHT_PURPLE), true);
        return true;
    }

    private static void spawnBeamEffects(ServerLevel level, double x, double y, double z) {
        level.playSound(null, x, y, z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.7F, 1.35F);
        level.playSound(null, x, y, z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.5F, 1.6F);
        for (int i = 0; i < 24; i++) {
            double angle = (Math.PI * 2.0D * i) / 24.0D;
            double radius = 0.65D;
            double height = (i / 24.0D) * 2.4D;
            level.sendParticles(ParticleTypes.END_ROD,
                    x + Math.cos(angle) * radius,
                    y + height,
                    z + Math.sin(angle) * radius,
                    1, 0.0D, 0.08D, 0.0D, 0.02D);
            level.sendParticles(ParticleTypes.PORTAL,
                    x + Math.cos(angle + Math.PI) * radius * 0.7D,
                    y + height,
                    z + Math.sin(angle + Math.PI) * radius * 0.7D,
                    1, 0.0D, 0.05D, 0.0D, 0.02D);
        }
    }
}
