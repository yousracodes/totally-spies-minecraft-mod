package com.totallyspies.network;

import com.totallyspies.client.ClientJetpackState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public final class SyncJetpackStatePacket {
    private final int entityId;
    private final boolean flightMode;
    private final boolean thrusting;

    public SyncJetpackStatePacket(int entityId, boolean flightMode, boolean thrusting) {
        this.entityId = entityId;
        this.flightMode = flightMode;
        this.thrusting = thrusting;
    }

    public static void encode(SyncJetpackStatePacket packet, FriendlyByteBuf buf) {
        buf.writeVarInt(packet.entityId);
        buf.writeBoolean(packet.flightMode);
        buf.writeBoolean(packet.thrusting);
    }

    public static SyncJetpackStatePacket decode(FriendlyByteBuf buf) {
        return new SyncJetpackStatePacket(buf.readVarInt(), buf.readBoolean(), buf.readBoolean());
    }

    public static void handle(SyncJetpackStatePacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientJetpackState.update(packet.entityId, packet.flightMode, packet.thrusting));
        context.setPacketHandled(true);
    }
}
