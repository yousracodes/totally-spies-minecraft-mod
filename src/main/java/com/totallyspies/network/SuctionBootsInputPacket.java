package com.totallyspies.network;

import com.totallyspies.movement.SuctionBootsMovement;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record SuctionBootsInputPacket(float forward, float strafe, boolean jump, boolean release, boolean sprint) {
    public static void encode(SuctionBootsInputPacket packet, FriendlyByteBuf buffer) {
        buffer.writeFloat(packet.forward);
        buffer.writeFloat(packet.strafe);
        buffer.writeBoolean(packet.jump);
        buffer.writeBoolean(packet.release);
        buffer.writeBoolean(packet.sprint);
    }

    public static SuctionBootsInputPacket decode(FriendlyByteBuf buffer) {
        return new SuctionBootsInputPacket(buffer.readFloat(), buffer.readFloat(), buffer.readBoolean(),
                buffer.readBoolean(), buffer.readBoolean());
    }

    public static void handle(SuctionBootsInputPacket packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        ServerPlayer player = context.getSender();
        if (player != null) {
            SuctionBootsMovement.setInput(player, packet.forward, packet.strafe, packet.jump, packet.release, packet.sprint);
        }
        context.setPacketHandled(true);
    }
}
