package com.totallyspies.network;

import com.totallyspies.client.ClientSpySuitData;
import com.totallyspies.spy.SpySuit;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

public record SyncSpySuitPacket(UUID playerId, String suitId) {
    public static void encode(SyncSpySuitPacket packet, FriendlyByteBuf buffer) {
        buffer.writeUUID(packet.playerId);
        buffer.writeUtf(packet.suitId);
    }

    public static SyncSpySuitPacket decode(FriendlyByteBuf buffer) {
        return new SyncSpySuitPacket(buffer.readUUID(), buffer.readUtf());
    }

    public static void handle(SyncSpySuitPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientSpySuitData.set(packet.playerId, SpySuit.byId(packet.suitId))
        ));
        context.setPacketHandled(true);
    }
}
