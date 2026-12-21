package com.totallyspies.network;

import com.totallyspies.entity.HairbrushGrappleEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record HairbrushGrappleInputPacket(boolean reelUp, float forward, float strafe) {
    public static void encode(HairbrushGrappleInputPacket packet, FriendlyByteBuf buffer) {
        buffer.writeBoolean(packet.reelUp);
        buffer.writeFloat(packet.forward);
        buffer.writeFloat(packet.strafe);
    }

    public static HairbrushGrappleInputPacket decode(FriendlyByteBuf buffer) {
        return new HairbrushGrappleInputPacket(
                buffer.readBoolean(),
                buffer.readFloat(),
                buffer.readFloat()
        );
    }

    public static void handle(HairbrushGrappleInputPacket packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        ServerPlayer player = context.getSender();
        if (player != null) {
            HairbrushGrappleEntity hook = HairbrushGrappleEntity.getActiveHook(player);
            if (hook != null && hook.isLatchedToBlock()) {
                hook.setPlayerInput(packet.reelUp, packet.forward, packet.strafe);
            }
        }
        context.setPacketHandled(true);
    }
}
