package com.totallyspies.network;

import com.totallyspies.client.ClientTrackerData;
import com.totallyspies.tracker.TrackerEntry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public record SyncTrackersPacket(String activeFrequency, List<TrackerEntry> entries) {
    public static void encode(SyncTrackersPacket packet, FriendlyByteBuf buf) {
        buf.writeUtf(packet.activeFrequency == null ? "" : packet.activeFrequency, 16);
        buf.writeVarInt(packet.entries.size());
        for (TrackerEntry entry : packet.entries) {
            TrackerEntry.encode(entry, buf);
        }
    }

    public static SyncTrackersPacket decode(FriendlyByteBuf buf) {
        String freq = buf.readUtf(16);
        int size = buf.readVarInt();
        List<TrackerEntry> list = new ArrayList<>(Math.min(size, 256));
        for (int i = 0; i < size; i++) {
            list.add(TrackerEntry.decode(buf));
        }
        return new SyncTrackersPacket(freq, list);
    }

    public static void handle(SyncTrackersPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientTrackerData.setTrackers(packet.activeFrequency, packet.entries));
        context.setPacketHandled(true);
    }
}
