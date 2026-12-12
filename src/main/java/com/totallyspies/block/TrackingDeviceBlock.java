package com.totallyspies.block;

import com.totallyspies.blockentity.TrackingDeviceBlockEntity;
import com.totallyspies.registry.ModItems;
import com.totallyspies.tracker.TrackerEvents;
import com.totallyspies.tracker.TrackerWorldData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.UUID;

public class TrackingDeviceBlock extends DirectionalBlock implements EntityBlock {
    private static final VoxelShape SHAPE_UP = Block.box(5.0D, 0.0D, 5.0D, 11.0D, 2.0D, 11.0D);
    private static final VoxelShape SHAPE_DOWN = Block.box(5.0D, 14.0D, 5.0D, 11.0D, 16.0D, 11.0D);
    private static final VoxelShape SHAPE_NORTH = Block.box(5.0D, 5.0D, 14.0D, 11.0D, 11.0D, 16.0D);
    private static final VoxelShape SHAPE_SOUTH = Block.box(5.0D, 5.0D, 0.0D, 11.0D, 11.0D, 2.0D);
    private static final VoxelShape SHAPE_WEST = Block.box(14.0D, 5.0D, 5.0D, 16.0D, 11.0D, 11.0D);
    private static final VoxelShape SHAPE_EAST = Block.box(0.0D, 5.0D, 5.0D, 2.0D, 11.0D, 11.0D);

    public TrackingDeviceBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case DOWN -> SHAPE_DOWN;
            case NORTH -> SHAPE_NORTH;
            case SOUTH -> SHAPE_SOUTH;
            case WEST -> SHAPE_WEST;
            case EAST -> SHAPE_EAST;
            case UP -> SHAPE_UP;
        };
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TrackingDeviceBlockEntity(pos, state);
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && !player.isCreative()) {
            ItemStack drop = new ItemStack(ModItems.TRACKING_DEVICE.get());
            if (level.getBlockEntity(pos) instanceof TrackingDeviceBlockEntity be) {
                String name = be.getTrackerName();
                if (name != null && !name.isBlank()) {
                    drop.setHoverName(Component.literal(name));
                }
            }
            Containers.dropItemStack(level, pos.getX() + 0.5D, pos.getY() + 0.25D, pos.getZ() + 0.5D, drop);
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel serverLevel) {
            UUID ownerId = null;
            UUID trackerId = null;
            String frequency = "";
            if (level.getBlockEntity(pos) instanceof TrackingDeviceBlockEntity be) {
                ownerId = be.getOwnerId();
                trackerId = be.getTrackerId();
                frequency = be.getFrequency();
            }
            TrackerWorldData data = TrackerWorldData.get(serverLevel);
            if (trackerId != null) {
                data.removeTrackerById(trackerId);
            } else {
                data.removeBlockTrackerAt(serverLevel.dimension().location(), pos);
            }
            if (serverLevel.getServer() != null) {
                if (frequency != null && !frequency.isEmpty()) {
                    TrackerEvents.syncFrequency(serverLevel.getServer(), frequency);
                } else if (ownerId != null) {
                    ServerPlayer owner = serverLevel.getServer().getPlayerList().getPlayer(ownerId);
                    if (owner != null) {
                        TrackerEvents.syncToPlayer(owner);
                    }
                }
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }
}
