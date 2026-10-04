package com.totallyspies.world;

import com.totallyspies.TotallySpies;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

public class WoohpWorldData extends SavedData {
    private static final String DATA_NAME = TotallySpies.MOD_ID + "_woohp";

    private boolean generated;
    private BlockPos headquartersPos = BlockPos.ZERO;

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
        data.headquartersPos = new BlockPos(tag.getInt("X"), tag.getInt("Y"), tag.getInt("Z"));
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putBoolean("Generated", generated);
        tag.putInt("X", headquartersPos.getX());
        tag.putInt("Y", headquartersPos.getY());
        tag.putInt("Z", headquartersPos.getZ());
        return tag;
    }

    public boolean isGenerated() {
        return generated;
    }

    public BlockPos getHeadquartersPos() {
        return headquartersPos;
    }

    public void markGenerated(BlockPos pos) {
        this.generated = true;
        this.headquartersPos = pos.immutable();
        setDirty();
    }
}
