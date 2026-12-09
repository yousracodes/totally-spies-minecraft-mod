package com.totallyspies.network;

import com.totallyspies.item.IronFistItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public final class LaunchIronFistPacket {
    public LaunchIronFistPacket() {
    }

    public static void encode(LaunchIronFistPacket packet, FriendlyByteBuf buffer) {
    }

    public static LaunchIronFistPacket decode(FriendlyByteBuf buffer) {
        return new LaunchIronFistPacket();
    }

    public static void handle(LaunchIronFistPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) {
                IronFistItem.launch(player);
            }
        });
        context.setPacketHandled(true);
    }
}
