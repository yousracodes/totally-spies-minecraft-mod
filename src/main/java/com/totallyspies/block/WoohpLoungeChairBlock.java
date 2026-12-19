package com.totallyspies.block;

import com.totallyspies.entity.WoohpSeatEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/**
 * WOOHP Lounge Chair that players can sit on by right-clicking.
 */
public class WoohpLoungeChairBlock extends WoohpDirectionalDecorBlock {
    public WoohpLoungeChairBlock(Properties properties, VoxelShape shape) {
        super(properties, shape);
    }

    @Override
    public InteractionResult use(
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            InteractionHand hand,
            BlockHitResult hit
    ) {
        if (hand != InteractionHand.MAIN_HAND || player.isShiftKeyDown() || player.isPassenger()) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        AABB seatArea = new AABB(pos);
        List<WoohpSeatEntity> existingSeats = level.getEntitiesOfClass(WoohpSeatEntity.class, seatArea);
        for (WoohpSeatEntity existing : existingSeats) {
            if (existing.isVehicle()) {
                return InteractionResult.CONSUME;
            }
            existing.discard();
        }

        Direction facing = state.getValue(FACING);
        WoohpSeatEntity seat = new WoohpSeatEntity(level, pos, facing);
        level.addFreshEntity(seat);
        player.startRiding(seat);
        return InteractionResult.CONSUME;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock()) && !level.isClientSide) {
            for (WoohpSeatEntity seat : level.getEntitiesOfClass(WoohpSeatEntity.class, new AABB(pos))) {
                seat.discard();
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }
}
