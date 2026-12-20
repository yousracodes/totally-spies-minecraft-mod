package com.totallyspies.submarine;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Where each logged-out player was inside which hull, in hull-local coordinates. Stored with the overworld. */
public class SubmarineOccupancyData extends SavedData {
    public record Entry(UUID sub, String dimension, double lx, double ly, double lz, float localYaw) {}

    private final Map<UUID, Entry> entries = new HashMap<>();

    public static SubmarineOccupancyData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(SubmarineOccupancyData::load, SubmarineOccupancyData::new,
                "totallyspies_submarine_occupants");
    }

    public void put(UUID player, Entry e) { entries.put(player, e); setDirty(); }

    public Entry take(UUID player) {
        Entry e = entries.remove(player);
        if (e != null) setDirty();
        return e;
    }

    public static SubmarineOccupancyData load(CompoundTag tag) {
        SubmarineOccupancyData d = new SubmarineOccupancyData();
        ListTag list = tag.getList("Entries", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            d.entries.put(t.getUUID("Player"), new Entry(t.getUUID("Sub"), t.getString("Dim"),
                    t.getDouble("X"), t.getDouble("Y"), t.getDouble("Z"), t.getFloat("Yaw")));
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        entries.forEach((p, e) -> {
            CompoundTag t = new CompoundTag();
            t.putUUID("Player", p); t.putUUID("Sub", e.sub()); t.putString("Dim", e.dimension());
            t.putDouble("X", e.lx()); t.putDouble("Y", e.ly()); t.putDouble("Z", e.lz()); t.putFloat("Yaw", e.localYaw());
            list.add(t);
        });
        tag.put("Entries", list);
        return tag;
    }
}
