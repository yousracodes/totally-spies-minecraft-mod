package com.totallyspies.tracker;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

public record TrackerEntry(
        UUID trackerId,
        String name,
        TrackerKind kind,
        TrackerStatus status,
        ResourceLocation dimension,
        int x,
        int y,
        int z,
        String holderName
) {
    public static void encode(TrackerEntry entry, FriendlyByteBuf buf) {
        buf.writeUUID(entry.trackerId);
        buf.writeUtf(entry.name, 64);
        buf.writeEnum(entry.kind);
        buf.writeEnum(entry.status);
        buf.writeResourceLocation(entry.dimension);
        buf.writeInt(entry.x);
        buf.writeInt(entry.y);
        buf.writeInt(entry.z);
        buf.writeUtf(entry.holderName == null ? "" : entry.holderName, 64);
    }

    public static TrackerEntry decode(FriendlyByteBuf buf) {
        UUID id = buf.readUUID();
        String name = buf.readUtf(64);
        TrackerKind kind = buf.readEnum(TrackerKind.class);
        TrackerStatus status = buf.readEnum(TrackerStatus.class);
        ResourceLocation dim = buf.readResourceLocation();
        int x = buf.readInt();
        int y = buf.readInt();
        int z = buf.readInt();
        String holder = buf.readUtf(64);
        return new TrackerEntry(id, name, kind, status, dim, x, y, z, holder);
    }
}
