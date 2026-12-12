package com.totallyspies.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

/**
 * Sends a private encrypted WOOHP Comms message from the Compowder to another online player.
 */
public record SendCompowderMessagePacket(UUID targetPlayerId, String message) {
    public static final int MAX_MESSAGE_LENGTH = 160;

    public static void encode(SendCompowderMessagePacket packet, FriendlyByteBuf buf) {
        buf.writeUUID(packet.targetPlayerId);
        buf.writeUtf(packet.message == null ? "" : packet.message, MAX_MESSAGE_LENGTH);
    }

    public static SendCompowderMessagePacket decode(FriendlyByteBuf buf) {
        return new SendCompowderMessagePacket(buf.readUUID(), buf.readUtf(MAX_MESSAGE_LENGTH));
    }

    public static void handle(SendCompowderMessagePacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        ServerPlayer sender = context.getSender();
        if (sender != null) {
            CompowderCommsService.sendToPlayerId(sender, packet.targetPlayerId, packet.message);
        }
        context.setPacketHandled(true);
    }
}
