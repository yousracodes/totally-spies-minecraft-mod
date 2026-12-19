package com.totallyspies.entity;

import com.totallyspies.block.WoohpLoungeChairBlock;
import com.totallyspies.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/**
 * Invisible seat entity spawned when a player right-clicks a WOOHP Lounge Chair.
 * Automatically removes itself when the player dismounts or the chair is removed.
 */
public final class WoohpSeatEntity extends Entity {
    private BlockPos chairPos;

    public WoohpSeatEntity(EntityType<? extends WoohpSeatEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public WoohpSeatEntity(Level level, BlockPos chairPos, Direction facing) {
        this(ModEntities.WOOHP_SEAT.get(), level);
        this.chairPos = chairPos.immutable();
        // Seat cushion top is at Y=7/16 (0.4375); offset slightly forward away from the backrest
        double x = chairPos.getX() + 0.5D + facing.getStepX() * 0.08D;
        double y = chairPos.getY() + 0.34D;
        double z = chairPos.getZ() + 0.5D + facing.getStepZ() * 0.08D;
        this.setPos(x, y, z);
        this.setYRot(facing.toYRot());
        this.yRotO = facing.toYRot();
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            return;
        }
        BlockPos pos = chairPos != null ? chairPos : blockPosition();
        if (!isVehicle() || !(level().getBlockState(pos).getBlock() instanceof WoohpLoungeChairBlock)) {
            discard();
        }
    }

    @Override
    public double getPassengersRidingOffset() {
        return 0.0D;
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        BlockPos pos = chairPos != null ? chairPos : blockPosition();
        BlockState state = level().getBlockState(pos);
        if (state.getBlock() instanceof WoohpLoungeChairBlock) {
            Direction facing = state.getValue(WoohpLoungeChairBlock.FACING);
            BlockPos front = pos.relative(facing);
            if (level().getBlockState(front).getCollisionShape(level(), front).isEmpty()
                    && level().getBlockState(front.above()).getCollisionShape(level(), front.above()).isEmpty()) {
                return new Vec3(front.getX() + 0.5D, front.getY() + 0.1D, front.getZ() + 0.5D);
            }
        }
        return new Vec3(pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D);
    }

    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        passenger.setYRot(this.getYRot());
        passenger.setYBodyRot(this.getYRot());
        passenger.setYHeadRot(this.getYRot());
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("ChairX")) {
            this.chairPos = new BlockPos(tag.getInt("ChairX"), tag.getInt("ChairY"), tag.getInt("ChairZ"));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (this.chairPos != null) {
            tag.putInt("ChairX", this.chairPos.getX());
            tag.putInt("ChairY", this.chairPos.getY());
            tag.putInt("ChairZ", this.chairPos.getZ());
        }
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
