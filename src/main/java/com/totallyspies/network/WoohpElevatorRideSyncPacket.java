package com.totallyspies.network;

import com.totallyspies.client.WoohpElevatorClient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Sent from server -> client to synchronize smooth in-shaft pneumatic elevator rides
 * and pass-through tube pad collision without client rubber-banding.
 */
public record WoohpElevatorRideSyncPacket(boolean active, double shaftX, double shaftZ, double targetY) {
    public static void encode(WoohpElevatorRideSyncPacket packet, FriendlyByteBuf buf) {
        buf.writeBoolean(packet.active());
        buf.writeDouble(packet.shaftX());
        buf.writeDouble(packet.shaftZ());
        buf.writeDouble(packet.targetY());
    }

    public static WoohpElevatorRideSyncPacket decode(FriendlyByteBuf buf) {
        return new WoohpElevatorRideSyncPacket(buf.readBoolean(), buf.readDouble(), buf.readDouble(), buf.readDouble());
    }

    public static void handle(WoohpElevatorRideSyncPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                WoohpElevatorClient.handleRideSync(packet.active(), packet.shaftX(), packet.shaftZ(), packet.targetY())));
        context.setPacketHandled(true);
    }
}
