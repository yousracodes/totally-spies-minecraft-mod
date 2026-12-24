package com.totallyspies.world;

import com.totallyspies.TotallySpies;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public class WoohpWorldData extends SavedData {
    private static final String DATA_NAME = TotallySpies.MOD_ID + "_woohp";

    private boolean generated;
    private int hqVersion;
    private BlockPos headquartersPos = BlockPos.ZERO;
    private final Map<UUID, ReturnPoint> playerReturnPoints = new HashMap<>();
    private final Set<Long> playerPlacedBlocks = new HashSet<>();

    public record ReturnPoint(ResourceLocation dimension, double x, double y, double z, float yRot, float xRot) {
        public BlockPos blockPos() {
            return BlockPos.containing(x, y, z);
        }

        public CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putString("Dimension", dimension.toString());
            tag.putDouble("X", x);
            tag.putDouble("Y", y);
            tag.putDouble("Z", z);
            tag.putFloat("YRot", yRot);
            tag.putFloat("XRot", xRot);
            return tag;
        }

        public static ReturnPoint load(CompoundTag tag) {
            if (tag == null || !tag.contains("Dimension")) {
                return null;
            }
            ResourceLocation dim = ResourceLocation.tryParse(tag.getString("Dimension"));
            if (dim == null) {
                return null;
            }
            return new ReturnPoint(
                    dim,
                    tag.getDouble("X"),
                    tag.getDouble("Y"),
                    tag.getDouble("Z"),
                    tag.getFloat("YRot"),
                    tag.getFloat("XRot")
            );
        }
    }

    public static WoohpWorldData get(ServerLevel level) {
        ServerLevel overworld = level.getServer().getLevel(Level.OVERWORLD);
        if (overworld == null) {
            return new WoohpWorldData();
        }
        return overworld.getDataStorage().computeIfAbsent(WoohpWorldData::load, WoohpWorldData::new, DATA_NAME);
    }

    public static WoohpWorldData load(CompoundTag tag) {
        WoohpWorldData data = new WoohpWorldData();
        data.generated = tag.getBoolean("Generated");
        data.hqVersion = tag.getInt("HqVersion");
        data.headquartersPos = new BlockPos(tag.getInt("X"), tag.getInt("Y"), tag.getInt("Z"));
        if (tag.contains("PlayerReturnPoints", CompoundTag.TAG_COMPOUND)) {
            CompoundTag pointsTag = tag.getCompound("PlayerReturnPoints");
            for (String key : pointsTag.getAllKeys()) {
                try {
                    UUID uuid = UUID.fromString(key);
                    ReturnPoint point = ReturnPoint.load(pointsTag.getCompound(key));
                    if (point != null) {
                        data.playerReturnPoints.put(uuid, point);
                    }
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
        if (tag.contains("PlayerPlacedBlocks")) {
            for (long packed : tag.getLongArray("PlayerPlacedBlocks")) {
                data.playerPlacedBlocks.add(packed);
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putBoolean("Generated", generated);
        tag.putInt("HqVersion", hqVersion);
        tag.putInt("X", headquartersPos.getX());
        tag.putInt("Y", headquartersPos.getY());
        tag.putInt("Z", headquartersPos.getZ());

        CompoundTag pointsTag = new CompoundTag();
        for (Map.Entry<UUID, ReturnPoint> entry : playerReturnPoints.entrySet()) {
            if (entry.getKey() != null && entry.getValue() != null) {
                pointsTag.put(entry.getKey().toString(), entry.getValue().save());
            }
        }
        tag.put("PlayerReturnPoints", pointsTag);
        if (!playerPlacedBlocks.isEmpty()) {
            long[] packed = new long[playerPlacedBlocks.size()];
            int i = 0;
            for (long pos : playerPlacedBlocks) {
                packed[i++] = pos;
            }
            tag.putLongArray("PlayerPlacedBlocks", packed);
        }
        return tag;
    }

    public boolean isGenerated() {
        return generated;
    }

    public int getHqVersion() {
        return hqVersion;
    }

    public BlockPos getHeadquartersPos() {
        return headquartersPos;
    }

    public void markGenerated(BlockPos pos) {
        markGenerated(pos, WoohpHeadquartersBuilder.CURRENT_HQ_VERSION);
    }

    public void markGenerated(BlockPos pos, int version) {
        this.generated = true;
        this.hqVersion = version;
        this.headquartersPos = pos.immutable();
        setDirty();
    }

    public void setReturnPoint(UUID playerId, ReturnPoint point) {
        if (playerId == null) {
            return;
        }
        if (point == null) {
            if (playerReturnPoints.remove(playerId) != null) {
                setDirty();
            }
            return;
        }
        playerReturnPoints.put(playerId, point);
        setDirty();
    }

    public Optional<ReturnPoint> getReturnPoint(UUID playerId) {
        if (playerId == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(playerReturnPoints.get(playerId));
    }

    public void clearReturnPoint(UUID playerId) {
        if (playerId != null && playerReturnPoints.remove(playerId) != null) {
            setDirty();
        }
    }

    public void markPlayerPlaced(BlockPos pos) {
        if (pos != null && playerPlacedBlocks.add(pos.asLong())) {
            setDirty();
        }
    }

    public void clearPlayerPlaced(BlockPos pos) {
        if (pos != null && playerPlacedBlocks.remove(pos.asLong())) {
            setDirty();
        }
    }

    public boolean isPlayerPlaced(BlockPos pos) {
        return pos != null && playerPlacedBlocks.contains(pos.asLong());
    }
}
