package com.totallyspies.blockentity;

import com.totallyspies.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Passive BlockEntity for the 3D Holographic Global Intel Table. Zero server tick.
 */
public class WoohpHoloGlobeBlockEntity extends BlockEntity {
    private static final String TAG_ALERT = "AlertIndex";
    private static final String[] ALERTS = {
            "Beverly Hills — Mall Fashion Anomaly Detected",
            "Paris — Louvre Laser Vault Breach Alert",
            "Tokyo — Cybernetic Signal Spike",
            "London — Suspicious Tea-Time Villains Sighted",
            "WOOHP Orbit — All Spy Satellites Nominal"
    };

    private int alertIndex = 0;

    public WoohpHoloGlobeBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WOOHP_HOLO_GLOBE.get(), pos, state);
    }

    public int getAlertIndex() {
        return alertIndex;
    }

    public String cycleAlert() {
        alertIndex = (alertIndex + 1) % ALERTS.length;
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
        return ALERTS[alertIndex];
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt(TAG_ALERT, alertIndex);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        alertIndex = Math.floorMod(tag.getInt(TAG_ALERT), ALERTS.length);
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
