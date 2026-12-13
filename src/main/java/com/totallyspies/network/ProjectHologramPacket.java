package com.totallyspies.network;

import com.totallyspies.item.HologramProjectingMoodRingItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public final class ProjectHologramPacket {
    public ProjectHologramPacket() {
    }

    public static void encode(ProjectHologramPacket packet, FriendlyByteBuf buffer) {
    }

    public static ProjectHologramPacket decode(FriendlyByteBuf buffer) {
        return new ProjectHologramPacket();
    }

    public static void handle(ProjectHologramPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) {
                HologramProjectingMoodRingItem.tryProjectFromPlayer(player);
            }
        });
        context.setPacketHandled(true);
    }
}
