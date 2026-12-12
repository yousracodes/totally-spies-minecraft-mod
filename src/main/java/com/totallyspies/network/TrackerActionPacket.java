package com.totallyspies.network;

import com.totallyspies.tracker.TrackerEvents;
import com.totallyspies.tracker.TrackerWorldData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

public record TrackerActionPacket(Action action, UUID trackerId) {
    public enum Action {
        REQUEST_SYNC,
        REMOVE_TRACKER
    }

    public static TrackerActionPacket requestSync() {
        return new TrackerActionPacket(Action.REQUEST_SYNC, null);
    }

    public static TrackerActionPacket removeTracker(UUID trackerId) {
        return new TrackerActionPacket(Action.REMOVE_TRACKER, trackerId);
    }

    public static void encode(TrackerActionPacket packet, FriendlyByteBuf buf) {
        buf.writeEnum(packet.action);
        buf.writeBoolean(packet.trackerId != null);
        if (packet.trackerId != null) {
            buf.writeUUID(packet.trackerId);
        }
    }

    public static TrackerActionPacket decode(FriendlyByteBuf buf) {
        Action action = buf.readEnum(Action.class);
        UUID id = buf.readBoolean() ? buf.readUUID() : null;
        return new TrackerActionPacket(action, id);
    }

    public static void handle(TrackerActionPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        ServerPlayer player = context.getSender();
        if (player != null && player.getServer() != null) {
            switch (packet.action) {
                case REQUEST_SYNC -> TrackerEvents.syncToPlayer(player);
                case REMOVE_TRACKER -> {
                    if (packet.trackerId != null) {
                        TrackerWorldData.get(player.getServer()).removeTracker(player.getUUID(), packet.trackerId);
                    }
                    TrackerEvents.syncToPlayer(player);
                }
            }
        }
        context.setPacketHandled(true);
    }
}
