package com.totallyspies.tracker;

import com.totallyspies.TotallySpies;
import com.totallyspies.item.CompowderItem;
import com.totallyspies.item.TrackingDeviceItem;
import com.totallyspies.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class TrackerWorldData extends SavedData {
    private static final String DATA_NAME = TotallySpies.MOD_ID + "_trackers";

    private final Map<UUID, StoredTracker> trackers = new HashMap<>();

    public static class StoredTracker {
        public UUID trackerId;
        public UUID ownerId;
        public String frequency = "";
        public String name;
        public TrackerKind kind;
        public UUID targetEntityId;
        public ResourceLocation dimension;
        public int x;
        public int y;
        public int z;
        public boolean lost;
        public String lastHolderName;
        public long createdAt;

        public CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putUUID("TrackerId", trackerId);
            tag.putUUID("OwnerId", ownerId);
            if (frequency != null && !frequency.isEmpty()) {
                tag.putString("Frequency", frequency);
            }
            tag.putString("Name", name == null ? "Tracker" : name);
            tag.putString("Kind", kind.name());
            if (targetEntityId != null) {
                tag.putUUID("TargetEntityId", targetEntityId);
            }
            tag.putString("Dimension", dimension.toString());
            tag.putInt("X", x);
            tag.putInt("Y", y);
            tag.putInt("Z", z);
            tag.putBoolean("Lost", lost);
            tag.putString("HolderName", lastHolderName == null ? "" : lastHolderName);
            tag.putLong("CreatedAt", createdAt);
            return tag;
        }

        public static StoredTracker load(CompoundTag tag) {
            if (!tag.hasUUID("TrackerId") || !tag.hasUUID("OwnerId")) {
                return null;
            }
            StoredTracker entry = new StoredTracker();
            entry.trackerId = tag.getUUID("TrackerId");
            entry.ownerId = tag.getUUID("OwnerId");
            String savedFreq = tag.getString("Frequency");
            entry.frequency = CompowderItem.isValidFrequency(savedFreq) ? savedFreq : "";
            entry.name = tag.getString("Name");
            if (entry.name.isBlank()) {
                entry.name = "Tracker";
            }
            try {
                entry.kind = TrackerKind.valueOf(tag.getString("Kind"));
            } catch (IllegalArgumentException e) {
                entry.kind = TrackerKind.BLOCK;
            }
            if (tag.hasUUID("TargetEntityId")) {
                entry.targetEntityId = tag.getUUID("TargetEntityId");
            }
            ResourceLocation dim = ResourceLocation.tryParse(tag.getString("Dimension"));
            entry.dimension = dim != null ? dim : Level.OVERWORLD.location();
            entry.x = tag.getInt("X");
            entry.y = tag.getInt("Y");
            entry.z = tag.getInt("Z");
            entry.lost = tag.getBoolean("Lost");
            entry.lastHolderName = tag.getString("HolderName");
            entry.createdAt = tag.getLong("CreatedAt");
            return entry;
        }
    }

    public static TrackerWorldData get(MinecraftServer server) {
        ServerLevel overworld = server.getLevel(Level.OVERWORLD);
        if (overworld == null) {
            return new TrackerWorldData();
        }
        return overworld.getDataStorage().computeIfAbsent(TrackerWorldData::load, TrackerWorldData::new, DATA_NAME);
    }

    public static TrackerWorldData get(ServerLevel level) {
        return get(level.getServer());
    }

    public static TrackerWorldData load(CompoundTag tag) {
        TrackerWorldData data = new TrackerWorldData();
        if (tag.contains("Trackers", Tag.TAG_LIST)) {
            ListTag list = tag.getList("Trackers", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                StoredTracker entry = StoredTracker.load(list.getCompound(i));
                if (entry != null) {
                    data.trackers.put(entry.trackerId, entry);
                }
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (StoredTracker entry : trackers.values()) {
            list.add(entry.save());
        }
        tag.put("Trackers", list);
        return tag;
    }

    public UUID addMobTracker(UUID existingId, UUID ownerId, String frequency, String name, LivingEntity mob) {
        UUID id = existingId != null ? existingId : UUID.randomUUID();
        StoredTracker entry = new StoredTracker();
        entry.trackerId = id;
        entry.ownerId = ownerId;
        entry.frequency = CompowderItem.isValidFrequency(frequency) ? frequency : "";
        entry.name = sanitizeName(name, mob.getDisplayName().getString());
        entry.kind = TrackerKind.MOB;
        entry.targetEntityId = mob.getUUID();
        entry.dimension = mob.level().dimension().location();
        BlockPos pos = mob.blockPosition();
        entry.x = pos.getX();
        entry.y = pos.getY();
        entry.z = pos.getZ();
        entry.lost = false;
        entry.lastHolderName = mob.getDisplayName().getString();
        entry.createdAt = System.currentTimeMillis();
        trackers.put(id, entry);
        setDirty();
        return id;
    }

    public UUID addBlockTracker(UUID existingId, UUID ownerId, String frequency, String name, ServerLevel level, BlockPos pos) {
        UUID id = existingId != null ? existingId : UUID.randomUUID();
        StoredTracker entry = new StoredTracker();
        entry.trackerId = id;
        entry.ownerId = ownerId;
        entry.frequency = CompowderItem.isValidFrequency(frequency) ? frequency : "";
        entry.name = sanitizeName(name, "Block Tracker");
        entry.kind = TrackerKind.BLOCK;
        entry.targetEntityId = null;
        entry.dimension = level.dimension().location();
        entry.x = pos.getX();
        entry.y = pos.getY();
        entry.z = pos.getZ();
        entry.lost = false;
        entry.lastHolderName = "";
        entry.createdAt = System.currentTimeMillis();
        trackers.put(id, entry);
        setDirty();
        return id;
    }

    public UUID registerPlayerChip(UUID existingId, UUID ownerId, String frequency, String name, ServerPlayer holder) {
        UUID id = existingId != null ? existingId : UUID.randomUUID();
        StoredTracker existing = trackers.get(id);
        StoredTracker entry = existing != null ? existing : new StoredTracker();
        entry.trackerId = id;
        entry.ownerId = ownerId;
        entry.frequency = CompowderItem.isValidFrequency(frequency) ? frequency : "";
        entry.name = sanitizeName(name, "Player Chip");
        entry.kind = TrackerKind.PLAYER;
        entry.targetEntityId = null;
        entry.dimension = holder.level().dimension().location();
        BlockPos pos = holder.blockPosition();
        entry.x = pos.getX();
        entry.y = pos.getY();
        entry.z = pos.getZ();
        entry.lost = false;
        entry.lastHolderName = holder.getGameProfile().getName();
        if (existing == null) {
            entry.createdAt = System.currentTimeMillis();
        }
        trackers.put(id, entry);
        setDirty();
        return id;
    }

    public boolean removeTracker(String frequency, UUID ownerId, UUID trackerId) {
        StoredTracker entry = trackers.get(trackerId);
        if (entry != null && matchesChannel(entry, frequency, ownerId)) {
            trackers.remove(trackerId);
            setDirty();
            return true;
        }
        return false;
    }

    private static boolean matchesChannel(StoredTracker entry, String frequency, UUID ownerId) {
        if (CompowderItem.isValidFrequency(entry.frequency)) {
            return CompowderItem.isValidFrequency(frequency) && entry.frequency.equals(frequency);
        }
        // Backwards compatibility for legacy trackers saved before frequency channels
        return ownerId != null && ownerId.equals(entry.ownerId);
    }

    public void removeTrackerById(UUID trackerId) {
        if (trackerId != null && trackers.remove(trackerId) != null) {
            setDirty();
        }
    }

    public void removeBlockTrackerAt(ResourceLocation dimension, BlockPos pos) {
        boolean changed = false;
        Iterator<Map.Entry<UUID, StoredTracker>> it = trackers.entrySet().iterator();
        while (it.hasNext()) {
            StoredTracker entry = it.next().getValue();
            if (entry.kind == TrackerKind.BLOCK
                    && entry.dimension.equals(dimension)
                    && entry.x == pos.getX()
                    && entry.y == pos.getY()
                    && entry.z == pos.getZ()) {
                it.remove();
                changed = true;
            }
        }
        if (changed) {
            setDirty();
        }
    }

    public void markMobDead(UUID entityId) {
        if (entityId == null) {
            return;
        }
        boolean changed = false;
        for (StoredTracker entry : trackers.values()) {
            if (entry.kind == TrackerKind.MOB && entityId.equals(entry.targetEntityId) && !entry.lost) {
                entry.lost = true;
                changed = true;
            }
        }
        if (changed) {
            setDirty();
        }
    }

    public void refreshLoadedMobPositions(MinecraftServer server) {
        boolean changed = false;
        for (StoredTracker entry : trackers.values()) {
            if (entry.kind != TrackerKind.MOB || entry.lost || entry.targetEntityId == null) {
                continue;
            }
            Entity found = findEntityAcrossLevels(server, entry.targetEntityId);
            if (found != null) {
                if (!found.isAlive()) {
                    entry.lost = true;
                    changed = true;
                } else {
                    BlockPos pos = found.blockPosition();
                    ResourceLocation dim = found.level().dimension().location();
                    if (!dim.equals(entry.dimension) || pos.getX() != entry.x || pos.getY() != entry.y || pos.getZ() != entry.z) {
                        entry.dimension = dim;
                        entry.x = pos.getX();
                        entry.y = pos.getY();
                        entry.z = pos.getZ();
                        changed = true;
                    }
                }
            }
        }
        if (changed) {
            setDirty();
        }
    }

    public List<TrackerEntry> resolveTrackersFor(MinecraftServer server, String frequency, UUID ownerId) {
        boolean dirty = false;
        boolean hasFreq = CompowderItem.isValidFrequency(frequency);

        // 1. Scan all online players' inventories for linked tracking chips matching this frequency
        Set<UUID> livePlayerChipIds = new HashSet<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            List<ItemStack> stacks = collectPlayerStacks(player);
            for (ItemStack stack : stacks) {
                if (!(stack.getItem() instanceof TrackingDeviceItem)) {
                    continue;
                }
                String chipFreq = TrackingDeviceItem.getFrequency(stack);
                UUID chipOwner = TrackingDeviceItem.getOwnerId(stack);
                boolean matches;
                if (chipFreq != null) {
                    matches = hasFreq && chipFreq.equals(frequency);
                } else {
                    matches = ownerId != null && ownerId.equals(chipOwner);
                }
                if (!matches) {
                    continue;
                }
                UUID chipId = TrackingDeviceItem.getTrackerId(stack);
                if (chipId == null) {
                    continue;
                }
                livePlayerChipIds.add(chipId);
                StoredTracker stored = trackers.get(chipId);
                if (stored == null) {
                    stored = new StoredTracker();
                    stored.trackerId = chipId;
                    stored.ownerId = chipOwner != null ? chipOwner : ownerId;
                    stored.frequency = chipFreq != null ? chipFreq : "";
                    stored.kind = TrackerKind.PLAYER;
                    stored.createdAt = System.currentTimeMillis();
                    trackers.put(chipId, stored);
                } else if (chipFreq != null && !chipFreq.equals(stored.frequency)) {
                    stored.frequency = chipFreq;
                    dirty = true;
                }
                if (stored.kind == TrackerKind.PLAYER) {
                    String chipName = stack.hasCustomHoverName()
                            ? stack.getHoverName().getString()
                            : (stored.name == null || stored.name.isBlank() ? player.getGameProfile().getName() : stored.name);
                    BlockPos pos = player.blockPosition();
                    ResourceLocation dim = player.level().dimension().location();
                    String holderName = player.getGameProfile().getName();
                    if (!chipName.equals(stored.name)
                            || !dim.equals(stored.dimension)
                            || pos.getX() != stored.x
                            || pos.getY() != stored.y
                            || pos.getZ() != stored.z
                            || !holderName.equals(stored.lastHolderName)
                            || stored.lost) {
                        stored.name = chipName;
                        stored.dimension = dim;
                        stored.x = pos.getX();
                        stored.y = pos.getY();
                        stored.z = pos.getZ();
                        stored.lastHolderName = holderName;
                        stored.lost = false;
                        dirty = true;
                    }
                }
            }
        }

        // 2. Build resolved entries for all trackers on this frequency
        List<StoredTracker> owned = new ArrayList<>();
        for (StoredTracker stored : trackers.values()) {
            if (matchesChannel(stored, frequency, ownerId)) {
                owned.add(stored);
            }
        }
        owned.sort(Comparator.comparingLong((StoredTracker t) -> t.createdAt).reversed());

        List<TrackerEntry> result = new ArrayList<>(owned.size());
        for (StoredTracker stored : owned) {
            TrackerStatus status;
            switch (stored.kind) {
                case PLAYER -> status = livePlayerChipIds.contains(stored.trackerId)
                        ? TrackerStatus.ONLINE
                        : TrackerStatus.LAST_KNOWN;
                case MOB -> {
                    if (stored.lost) {
                        status = TrackerStatus.LOST;
                    } else {
                        Entity found = stored.targetEntityId != null
                                ? findEntityAcrossLevels(server, stored.targetEntityId)
                                : null;
                        if (found != null) {
                            if (!found.isAlive()) {
                                stored.lost = true;
                                dirty = true;
                                status = TrackerStatus.LOST;
                            } else {
                                BlockPos pos = found.blockPosition();
                                ResourceLocation dim = found.level().dimension().location();
                                if (!dim.equals(stored.dimension) || pos.getX() != stored.x || pos.getY() != stored.y || pos.getZ() != stored.z) {
                                    stored.dimension = dim;
                                    stored.x = pos.getX();
                                    stored.y = pos.getY();
                                    stored.z = pos.getZ();
                                    dirty = true;
                                }
                                status = TrackerStatus.ONLINE;
                            }
                        } else {
                            status = TrackerStatus.LAST_KNOWN;
                        }
                    }
                }
                case BLOCK -> {
                    if (stored.lost) {
                        status = TrackerStatus.LOST;
                    } else {
                        ServerLevel targetLevel = findLevel(server, stored.dimension);
                        BlockPos pos = new BlockPos(stored.x, stored.y, stored.z);
                        if (targetLevel != null && targetLevel.isLoaded(pos)) {
                            if (targetLevel.getBlockState(pos).is(ModBlocks.TRACKING_DEVICE.get())) {
                                status = TrackerStatus.ONLINE;
                            } else {
                                stored.lost = true;
                                dirty = true;
                                status = TrackerStatus.LOST;
                            }
                        } else {
                            status = TrackerStatus.ONLINE;
                        }
                    }
                }
                default -> status = TrackerStatus.LOST;
            }

            result.add(new TrackerEntry(
                    stored.trackerId,
                    stored.name,
                    stored.kind,
                    status,
                    stored.dimension,
                    stored.x,
                    stored.y,
                    stored.z,
                    stored.lastHolderName == null ? "" : stored.lastHolderName
            ));
        }

        if (dirty) {
            setDirty();
        }
        return result;
    }

    private static List<ItemStack> collectPlayerStacks(ServerPlayer player) {
        List<ItemStack> stacks = new ArrayList<>();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty()) {
                stacks.add(stack);
            }
        }
        ItemStack carried = player.containerMenu.getCarried();
        if (!carried.isEmpty()) {
            stacks.add(carried);
        }
        return stacks;
    }

    private static Entity findEntityAcrossLevels(MinecraftServer server, UUID entityId) {
        for (ServerLevel level : server.getAllLevels()) {
            Entity entity = level.getEntity(entityId);
            if (entity != null) {
                return entity;
            }
        }
        return null;
    }

    private static ServerLevel findLevel(MinecraftServer server, ResourceLocation dimId) {
        for (ServerLevel level : server.getAllLevels()) {
            ResourceKey<Level> key = level.dimension();
            if (key.location().equals(dimId)) {
                return level;
            }
        }
        return null;
    }

    private static String sanitizeName(String name, String fallback) {
        if (name == null || name.isBlank()) {
            return fallback;
        }
        String trimmed = name.trim();
        return trimmed.length() > 40 ? trimmed.substring(0, 40) : trimmed;
    }
}
