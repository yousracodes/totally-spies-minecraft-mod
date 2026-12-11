package com.totallyspies.network;

import com.totallyspies.world.WoohpTeleportService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record WoohpTeleportPacket() {
    public static void encode(WoohpTeleportPacket packet, FriendlyByteBuf buf) {
    }

    public static WoohpTeleportPacket decode(FriendlyByteBuf buf) {
        return new WoohpTeleportPacket();
    }

    public static void handle(WoohpTeleportPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        ServerPlayer player = context.getSender();
        if (player != null) {
            WoohpTeleportService.executeTeleport(player, true);
        }
        context.setPacketHandled(true);
    }
}
