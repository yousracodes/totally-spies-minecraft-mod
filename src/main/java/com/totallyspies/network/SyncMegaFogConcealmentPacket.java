package com.totallyspies.network;

import com.totallyspies.client.MegaFogClientState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

/**
 * Syncs whether a player is currently concealed by the Instant Highly Concentrated Mega Fog Spray
 * to all tracking clients so multiplayer observers see dense fog instead of the player.
 */
public final class SyncMegaFogConcealmentPacket {
    private final UUID playerUuid;
    private final boolean concealed;

    public SyncMegaFogConcealmentPacket(UUID playerUuid, boolean concealed) {
        this.playerUuid = playerUuid;
        this.concealed = concealed;
    }

    public static void encode(SyncMegaFogConcealmentPacket packet, FriendlyByteBuf buffer) {
        buffer.writeUUID(packet.playerUuid);
        buffer.writeBoolean(packet.concealed);
    }

    public static SyncMegaFogConcealmentPacket decode(FriendlyByteBuf buffer) {
        return new SyncMegaFogConcealmentPacket(buffer.readUUID(), buffer.readBoolean());
    }

    public static void handle(SyncMegaFogConcealmentPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> MegaFogClientState.setConcealed(packet.playerUuid, packet.concealed)));
        context.setPacketHandled(true);
    }
}
