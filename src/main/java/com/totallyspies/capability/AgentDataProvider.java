package com.totallyspies.capability;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;

public class AgentDataProvider implements ICapabilitySerializable<CompoundTag> {
    private final AgentData agentData = new AgentData();
    private LazyOptional<AgentData> optional = LazyOptional.of(() -> agentData);

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side) {
        if (capability == ModCapabilities.AGENT_DATA) {
            // Re-wrap if invalidated during cross-dimension teleport (ServerPlayer.teleportTo -> reviveCaps)
            if (!optional.isPresent()) {
                optional = LazyOptional.of(() -> agentData);
            }
            return optional.cast();
        }
        return LazyOptional.empty();
    }

    @Override
    public CompoundTag serializeNBT() {
        return agentData.save();
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        agentData.load(tag);
    }

    public void invalidate() {
        optional.invalidate();
    }
}
