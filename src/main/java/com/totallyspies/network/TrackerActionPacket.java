package com.totallyspies.network;

import com.totallyspies.item.CompowderItem;
import com.totallyspies.tracker.TrackerEvents;
import com.totallyspies.tracker.TrackerWorldData;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import javax.annotation.Nullable;
import java.util.UUID;
import java.util.function.Supplier;

public record TrackerActionPacket(
        Action action,
        @Nullable UUID trackerId,
        @Nullable BlockPos compowderPos,
        @Nullable String frequency
) {
    public enum Action {
        REQUEST_SYNC,
        REMOVE_TRACKER,
        SET_FREQUENCY
    }

    public static TrackerActionPacket requestSync() {
        return new TrackerActionPacket(Action.REQUEST_SYNC, null, null, null);
    }

    public static TrackerActionPacket requestSync(@Nullable BlockPos compowderPos) {
        return new TrackerActionPacket(Action.REQUEST_SYNC, null, compowderPos, null);
    }

    public static TrackerActionPacket removeTracker(UUID trackerId, @Nullable BlockPos compowderPos) {
        return new TrackerActionPacket(Action.REMOVE_TRACKER, trackerId, compowderPos, null);
    }

    public static TrackerActionPacket setFrequency(String frequency, @Nullable BlockPos compowderPos) {
        return new TrackerActionPacket(Action.SET_FREQUENCY, null, compowderPos, frequency);
    }

    public static void encode(TrackerActionPacket packet, FriendlyByteBuf buf) {
        buf.writeEnum(packet.action);
        buf.writeBoolean(packet.trackerId != null);
        if (packet.trackerId != null) {
            buf.writeUUID(packet.trackerId);
        }
        buf.writeBoolean(packet.compowderPos != null);
        if (packet.compowderPos != null) {
            buf.writeBlockPos(packet.compowderPos);
        }
        buf.writeBoolean(packet.frequency != null);
        if (packet.frequency != null) {
            buf.writeUtf(packet.frequency, 16);
        }
    }

    public static TrackerActionPacket decode(FriendlyByteBuf buf) {
        Action action = buf.readEnum(Action.class);
        UUID id = buf.readBoolean() ? buf.readUUID() : null;
        BlockPos pos = buf.readBoolean() ? buf.readBlockPos() : null;
        String freq = buf.readBoolean() ? buf.readUtf(16) : null;
        return new TrackerActionPacket(action, id, pos, freq);
    }

    public static void handle(TrackerActionPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        ServerPlayer player = context.getSender();
        if (player != null && player.getServer() != null) {
            switch (packet.action) {
                case REQUEST_SYNC -> TrackerEvents.syncToPlayer(player, packet.compowderPos);
                case REMOVE_TRACKER -> {
                    if (packet.trackerId != null) {
                        String freq = TrackerEvents.resolveActiveFrequency(player, packet.compowderPos);
                        TrackerWorldData.get(player.getServer()).removeTracker(freq, player.getUUID(), packet.trackerId);
                        if (CompowderItem.isValidFrequency(freq)) {
                            TrackerEvents.syncFrequency(player.getServer(), freq);
                        }
                    }
                    TrackerEvents.syncToPlayer(player, packet.compowderPos);
                }
                case SET_FREQUENCY -> {
                    if (CompowderItem.isValidFrequency(packet.frequency)) {
                        TrackerEvents.setActiveFrequency(player, packet.compowderPos, packet.frequency);
                    }
                    TrackerEvents.syncToPlayer(player, packet.compowderPos);
                }
            }
        }
        context.setPacketHandled(true);
    }
}
