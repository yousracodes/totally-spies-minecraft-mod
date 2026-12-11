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
    private static final double HQ_RETURN_RADIUS_SQ = 64.0D * 64.0D;

    private WoohpTeleportService() {
    }

    public static boolean hasCompowder(Player player) {
        if (player == null) {
            return false;
        }
        if (CuriosIntegration.hasCurioEquipped(player, ModItems.COMPOWDER.get())) {
            return true;
        }
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty() && stack.is(ModItems.COMPOWDER.get())) {
                return true;
            }
        }
        return false;
    }

    public static boolean isAtWoohpHq(Player player, BlockPos hqPos) {
        if (player == null || hqPos == null) {
            return false;
        }
        if (!player.level().dimension().equals(Level.OVERWORLD)) {
            return false;
        }
        return player.blockPosition().distSqr(hqPos) <= HQ_RETURN_RADIUS_SQ;
    }

    public static boolean executeTeleport(ServerPlayer player, boolean requireCompowder) {
        if (player == null || player.getServer() == null) {
            return false;
        }
        if (requireCompowder && !hasCompowder(player)) {
            player.displayClientMessage(Component.literal("You need a Compowder to WOOHP-beam!").withStyle(ChatFormatting.RED), true);
            return false;
        }

        Optional<AgentData> dataOpt = AgentDataHelper.get(player);
        if (dataOpt.isEmpty()) {
            return false;
        }
        AgentData data = dataOpt.get();
        long now = player.level().getGameTime();

        if (requireCompowder) {
            if (data.getWoohpTeleportCooldownUntil() > now) {
                long seconds = Math.max(1L, (data.getWoohpTeleportCooldownUntil() - now + 19L) / 20L);
                player.displayClientMessage(Component.literal("WOOHP beam recharging (" + seconds + "s)...").withStyle(ChatFormatting.YELLOW), true);
                AgentDataSync.sync(player, data);
                return false;
            }
            if (player.getLastHurtByMobTimestamp() > 0 && (player.tickCount - player.getLastHurtByMobTimestamp()) < COMBAT_LOCK_TICKS) {
                player.displayClientMessage(Component.literal("Cannot WOOHP-beam while under attack!").withStyle(ChatFormatting.RED), true);
                return false;
            }
        }

        MinecraftServer server = player.getServer();
        ServerLevel overworld = server.getLevel(Level.OVERWORLD);
        if (overworld == null) {
            return false;
        }

        Optional<BlockPos> hqOpt = WoohpLandmarkGenerator.ensureGenerated(server);
        if (hqOpt.isEmpty()) {
            player.displayClientMessage(Component.literal("WOOHP Headquarters is still locating a safe site. Try again shortly.").withStyle(ChatFormatting.YELLOW), true);
            return false;
        }
        BlockPos hqPos = hqOpt.get();

        // Two-way return if already at WOOHP HQ and a return point exists
        if (isAtWoohpHq(player, hqPos) && data.hasReturnPoint()) {
            ResourceLocation dimId = data.getReturnDimension();
            BlockPos returnPos = data.getReturnPos();
            ServerLevel targetLevel = dimId != null ? server.getLevel(ResourceKey.create(Registries.DIMENSION, dimId)) : overworld;
            if (targetLevel == null) {
                targetLevel = overworld;
            }

            spawnBeamEffects(player.serverLevel(), player.getX(), player.getY(), player.getZ());
            player.teleportTo(targetLevel, returnPos.getX() + 0.5D, returnPos.getY() + 0.2D, returnPos.getZ() + 0.5D, player.getYRot(), player.getXRot());
            spawnBeamEffects(targetLevel, returnPos.getX() + 0.5D, returnPos.getY() + 0.2D, returnPos.getZ() + 0.5D);

            data.clearReturnPoint();
            if (requireCompowder) {
                data.setWoohpTeleportCooldownUntil(targetLevel.getGameTime() + TELEPORT_COOLDOWN_TICKS);
            }
            player.displayClientMessage(Component.literal("WOOHP-beamed back to field coordinates!").withStyle(ChatFormatting.AQUA), true);
            AgentDataSync.sync(player, data);
            return true;
        }

        // Save current position as return point (unless already at HQ)
        if (!isAtWoohpHq(player, hqPos)) {
            data.setReturnPoint(player.level().dimension().location(), player.blockPosition());
        }

        spawnBeamEffects(player.serverLevel(), player.getX(), player.getY(), player.getZ());
        player.teleportTo(overworld, hqPos.getX() + 0.5D, hqPos.getY() + 1.0D, hqPos.getZ() + 0.5D, player.getYRot(), player.getXRot());
        spawnBeamEffects(overworld, hqPos.getX() + 0.5D, hqPos.getY() + 1.0D, hqPos.getZ() + 0.5D);

        if (requireCompowder) {
            data.setWoohpTeleportCooldownUntil(overworld.getGameTime() + TELEPORT_COOLDOWN_TICKS);
        }
        player.displayClientMessage(Component.literal("WOOHP-beamed to Headquarters!").withStyle(ChatFormatting.LIGHT_PURPLE), true);
        AgentDataSync.sync(player, data);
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
