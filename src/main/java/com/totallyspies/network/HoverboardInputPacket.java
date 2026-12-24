package com.totallyspies.network;

import com.totallyspies.entity.AntigravityMotorcycleEntity;
import com.totallyspies.entity.HoverboardEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record HoverboardInputPacket(int entityId, float forward, float strafe, boolean jump, boolean boost) {
    public static void encode(HoverboardInputPacket packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.entityId);
        buffer.writeFloat(packet.forward);
        buffer.writeFloat(packet.strafe);
        buffer.writeBoolean(packet.jump);
        buffer.writeBoolean(packet.boost);
    }

    public static HoverboardInputPacket decode(FriendlyByteBuf buffer) {
        return new HoverboardInputPacket(buffer.readVarInt(), buffer.readFloat(), buffer.readFloat(), buffer.readBoolean(), buffer.readBoolean());
    }

    public static void handle(HoverboardInputPacket packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        ServerPlayer player = context.getSender();
        if (player != null && player.getVehicle() instanceof HoverboardEntity board && board.getId() == packet.entityId) {
            board.acceptInput(player, packet.forward, packet.strafe, packet.jump, packet.boost);
        } else if (player != null && player.getVehicle() instanceof AntigravityMotorcycleEntity bike && bike.getId() == packet.entityId) {
            bike.acceptInput(player, packet.forward, packet.strafe, packet.jump, packet.boost);
        }
        context.setPacketHandled(true);
    }
}
