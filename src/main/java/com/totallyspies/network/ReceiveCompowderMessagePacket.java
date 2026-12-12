package com.totallyspies.network;

import com.totallyspies.client.ClientCommsData;
import com.totallyspies.client.CompowderClientEvents;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

public record ReceiveCompowderMessagePacket(
        UUID senderId,
        String senderName,
        UUID targetId,
        String targetName,
        String message,
        boolean incoming
) {
    public static void encode(ReceiveCompowderMessagePacket packet, FriendlyByteBuf buf) {
        buf.writeUUID(packet.senderId);
        buf.writeUtf(packet.senderName, 64);
        buf.writeUUID(packet.targetId);
        buf.writeUtf(packet.targetName, 64);
        buf.writeUtf(packet.message, SendCompowderMessagePacket.MAX_MESSAGE_LENGTH);
        buf.writeBoolean(packet.incoming);
    }

    public static ReceiveCompowderMessagePacket decode(FriendlyByteBuf buf) {
        return new ReceiveCompowderMessagePacket(
                buf.readUUID(),
                buf.readUtf(64),
                buf.readUUID(),
                buf.readUtf(64),
                buf.readUtf(SendCompowderMessagePacket.MAX_MESSAGE_LENGTH),
                buf.readBoolean()
        );
    }

    public static void handle(ReceiveCompowderMessagePacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            ClientCommsData.addMessage(packet.senderId, packet.senderName, packet.targetId, packet.targetName, packet.message, packet.incoming);
            if (packet.incoming) {
                CompowderClientEvents.triggerIncomingMessageRing();
            }
        }));
        context.setPacketHandled(true);
    }
}
