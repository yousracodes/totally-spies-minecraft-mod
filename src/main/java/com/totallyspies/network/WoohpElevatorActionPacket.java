package com.totallyspies.network;

import com.totallyspies.world.WoohpElevatorService;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Sent from client -> server when the player jumps/sneaks on a WOOHP Tube Pad
 * or selects a floor in the WOOHP Elevator Floor-Picker GUI.
 */
public record WoohpElevatorActionPacket(int actionOrFloor, BlockPos padPos) {
    public static void encode(WoohpElevatorActionPacket packet, FriendlyByteBuf buf) {
        buf.writeVarInt(packet.actionOrFloor());
        buf.writeBlockPos(packet.padPos());
    }

    public static WoohpElevatorActionPacket decode(FriendlyByteBuf buf) {
        return new WoohpElevatorActionPacket(buf.readVarInt(), buf.readBlockPos());
    }

    public static void handle(WoohpElevatorActionPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) {
                WoohpElevatorService.handleAction(player, packet.actionOrFloor(), packet.padPos());
            }
        });
        context.setPacketHandled(true);
    }
}
