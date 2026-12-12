package com.totallyspies.blockentity;

import com.totallyspies.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.UUID;

public class TrackingDeviceBlockEntity extends BlockEntity {
    private UUID trackerId;
    private UUID ownerId;
    private String frequency = "";
    private String trackerName = "";

    public TrackingDeviceBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TRACKING_DEVICE.get(), pos, state);
    }

    public void setTrackerData(UUID trackerId, UUID ownerId, String frequency, String trackerName) {
        this.trackerId = trackerId;
        this.ownerId = ownerId;
        this.frequency = frequency == null ? "" : frequency;
        this.trackerName = trackerName == null ? "" : trackerName;
        setChanged();
    }

    public UUID getTrackerId() {
        return trackerId;
    }

    public UUID getOwnerId() {
        return ownerId;
    }

    public String getFrequency() {
        return frequency;
    }

    public String getTrackerName() {
        return trackerName;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (trackerId != null) {
            tag.putUUID("TrackerId", trackerId);
        }
        if (ownerId != null) {
            tag.putUUID("OwnerId", ownerId);
        }
        if (frequency != null && !frequency.isEmpty()) {
            tag.putString("Frequency", frequency);
        }
        if (trackerName != null && !trackerName.isEmpty()) {
            tag.putString("TrackerName", trackerName);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        trackerId = tag.hasUUID("TrackerId") ? tag.getUUID("TrackerId") : null;
        ownerId = tag.hasUUID("OwnerId") ? tag.getUUID("OwnerId") : null;
        frequency = tag.getString("Frequency");
        trackerName = tag.getString("TrackerName");
    }
}
