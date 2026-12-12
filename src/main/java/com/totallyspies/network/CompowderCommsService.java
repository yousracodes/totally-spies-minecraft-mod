package com.totallyspies.network;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

import java.util.UUID;

/**
 * Handles server-side validation and delivery of private WOOHP Compowder direct messages.
 */
public final class CompowderCommsService {
    public enum DeliveryResult {
        DELIVERED,
        EMPTY_MESSAGE,
        TARGET_OFFLINE
    }

    private CompowderCommsService() {
    }

    public static String sanitizeMessage(String rawMessage) {
        if (rawMessage == null) {
            return "";
        }
        String trimmed = rawMessage.trim();
        if (trimmed.length() > SendCompowderMessagePacket.MAX_MESSAGE_LENGTH) {
            return trimmed.substring(0, SendCompowderMessagePacket.MAX_MESSAGE_LENGTH);
        }
        return trimmed;
    }

    public static DeliveryResult sendToPlayerId(ServerPlayer sender, UUID targetPlayerId, String rawMessage) {
        if (sender == null || sender.getServer() == null) {
            return DeliveryResult.TARGET_OFFLINE;
        }
        String clean = sanitizeMessage(rawMessage);
        if (clean.isEmpty()) {
            return DeliveryResult.EMPTY_MESSAGE;
        }
        MinecraftServer server = sender.getServer();
        ServerPlayer target = server.getPlayerList().getPlayer(targetPlayerId);
        if (target == null) {
            sender.displayClientMessage(Component.literal("WOOHP Comms: Agent is offline.").withStyle(ChatFormatting.RED), true);
            return DeliveryResult.TARGET_OFFLINE;
        }
        return deliverDirect(sender, target, clean, true);
    }

    public static DeliveryResult deliverDirect(ServerPlayer sender, ServerPlayer target, String rawMessage, boolean sendNetworkPackets) {
        if (sender == null || target == null) {
            return DeliveryResult.TARGET_OFFLINE;
        }
        String clean = sanitizeMessage(rawMessage);
        if (clean.isEmpty()) {
            return DeliveryResult.EMPTY_MESSAGE;
        }

        String senderName = sender.getGameProfile().getName();
        String targetName = target.getGameProfile().getName();
        boolean isSelf = target.getUUID().equals(sender.getUUID());

        sender.sendSystemMessage(Component.literal("[WOOHP -> " + targetName + "] ")
                .withStyle(ChatFormatting.LIGHT_PURPLE)
                .append(Component.literal(clean).withStyle(ChatFormatting.WHITE)));

        if (!isSelf) {
            target.sendSystemMessage(Component.literal("[WOOHP <- " + senderName + "] ")
                    .withStyle(ChatFormatting.AQUA)
                    .append(Component.literal(clean).withStyle(ChatFormatting.WHITE)));
        }

        if (sendNetworkPackets) {
            if (sender.connection != null) {
                ModNetworking.CHANNEL.send(
                        PacketDistributor.PLAYER.with(() -> sender),
                        new ReceiveCompowderMessagePacket(sender.getUUID(), senderName, target.getUUID(), targetName, clean, false)
                );
            }
            if (!isSelf && target.connection != null) {
                ModNetworking.CHANNEL.send(
                        PacketDistributor.PLAYER.with(() -> target),
                        new ReceiveCompowderMessagePacket(sender.getUUID(), senderName, target.getUUID(), targetName, clean, true)
                );
            }
        }

        return DeliveryResult.DELIVERED;
    }
}
