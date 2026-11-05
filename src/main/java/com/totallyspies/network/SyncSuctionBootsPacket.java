package com.totallyspies.network;

import com.totallyspies.client.SuctionBootsClientEvents;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import javax.annotation.Nullable;
import java.util.UUID;
import java.util.function.Supplier;

public record SyncSuctionBootsPacket(UUID playerId, ResourceLocation dimension, @Nullable Direction surface) {
    public static void encode(SyncSuctionBootsPacket packet, FriendlyByteBuf buffer) {
        buffer.writeUUID(packet.playerId);
        buffer.writeResourceLocation(packet.dimension);
        buffer.writeByte(packet.surface == null ? -1 : packet.surface.get3DDataValue());
    }

    public static SyncSuctionBootsPacket decode(FriendlyByteBuf buffer) {
        UUID playerId = buffer.readUUID();
        ResourceLocation dimension = buffer.readResourceLocation();
        int face = buffer.readByte();
        Direction surface = face >= 0 && face < 6 ? Direction.from3DDataValue(face) : null;
        return new SyncSuctionBootsPacket(playerId, dimension, surface == Direction.DOWN ? null : surface);
    }

    public static void handle(SyncSuctionBootsPacket packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> SuctionBootsClientEvents.applySync(packet));
        context.setPacketHandled(true);
    }
}
