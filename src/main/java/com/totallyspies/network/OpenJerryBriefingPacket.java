package com.totallyspies.network;

import com.totallyspies.client.ClientHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record OpenJerryBriefingPacket(int initialTab) {
    public static void encode(OpenJerryBriefingPacket packet, FriendlyByteBuf buf) {
        buf.writeVarInt(packet.initialTab);
    }

    public static OpenJerryBriefingPacket decode(FriendlyByteBuf buf) {
        return new OpenJerryBriefingPacket(buf.readVarInt());
    }

    public static void handle(OpenJerryBriefingPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.openJerryBriefingScreen(packet.initialTab));
        context.setPacketHandled(true);
    }
}
