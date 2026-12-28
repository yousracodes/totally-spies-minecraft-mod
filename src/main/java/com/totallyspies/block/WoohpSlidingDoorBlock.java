package com.totallyspies.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * 2-block-tall pneumatic sliding sci-fi blast door.
 * Slides into its side frame on right-click or redstone and auto-closes via scheduleTick (zero BlockEntity, zero continuous tick).
 */
public class WoohpSlidingDoorBlock extends HorizontalDirectionalBlock {
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    /** Remembers the last redstone signal, so unrelated neighbor updates (like the paired door moving) don't close a hand-opened door. */
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    private static final VoxelShape CLOSED_Z = Block.box(0.0D, 0.0D, 6.0D, 16.0D, 16.0D, 10.0D);
    private static final VoxelShape CLOSED_X = Block.box(6.0D, 0.0D, 0.0D, 10.0D, 16.0D, 16.0D);
    private static final VoxelShape OPEN_Z = Shapes.or(
            Block.box(0.0D, 0.0D, 5.5D, 2.0D, 16.0D, 10.5D),
            Block.box(14.0D, 0.0D, 5.5D, 16.0D, 16.0D, 10.5D)
    );
    private static final VoxelShape OPEN_X = Shapes.or(
            Block.box(5.5D, 0.0D, 0.0D, 10.5D, 16.0D, 2.0D),
            Block.box(5.5D, 0.0D, 14.0D, 10.5D, 16.0D, 16.0D)
    );

    public WoohpSlidingDoorBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(HALF, DoubleBlockHalf.LOWER)
                .setValue(OPEN, false)
                .setValue(POWERED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HALF, OPEN, POWERED);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Level level = context.getLevel();
        if (pos.getY() < level.getMaxBuildHeight() - 1 && level.getBlockState(pos.above()).canBeReplaced(context)) {
            boolean powered = level.hasNeighborSignal(pos) || level.hasNeighborSignal(pos.above());
            return this.defaultBlockState()
                    .setValue(FACING, context.getHorizontalDirection())
                    .setValue(HALF, DoubleBlockHalf.LOWER)
                    .setValue(OPEN, powered)
                    .setValue(POWERED, powered);
        }
        return null;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
                                  LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        DoubleBlockHalf half = state.getValue(HALF);
        if (direction.getAxis() == Direction.Axis.Y && (half == DoubleBlockHalf.LOWER) == (direction == Direction.UP)) {
            return neighborState.is(this) && neighborState.getValue(HALF) != half
                    ? state.setValue(FACING, neighborState.getValue(FACING)).setValue(OPEN, neighborState.getValue(OPEN))
                            .setValue(POWERED, neighborState.getValue(POWERED))
                    : Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        // Loot only drops from the lower half; in creative, clear it silently so nothing drops.
        if (!level.isClientSide && player.isCreative() && state.getValue(HALF) == DoubleBlockHalf.UPPER) {
            BlockPos lowerPos = pos.below();
            BlockState lower = level.getBlockState(lowerPos);
            if (lower.is(this) && lower.getValue(HALF) == DoubleBlockHalf.LOWER) {
                level.setBlock(lowerPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
                level.levelEvent(player, 2001, lowerPos, Block.getId(lower));
            }
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        boolean nextOpen = !state.getValue(OPEN);
        BlockPos lowerPos = state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();
        setOpen(level, lowerPos, state, nextOpen);
        if (nextOpen) {
            level.scheduleTick(lowerPos, this, 100);
        }
        // Sync paired adjacent double sliding door if present
        Direction facing = state.getValue(FACING);
        for (Direction side : new Direction[]{facing.getClockWise(), facing.getCounterClockWise()}) {
            BlockPos adjLower = lowerPos.relative(side);
            BlockState adjState = level.getBlockState(adjLower);
            if (adjState.is(this) && adjState.getValue(HALF) == DoubleBlockHalf.LOWER
                    && adjState.getValue(FACING).getAxis() == facing.getAxis()
                    && adjState.getValue(OPEN) != nextOpen) {
                setOpen(level, adjLower, adjState, nextOpen);
                if (nextOpen) {
                    level.scheduleTick(adjLower, this, 100);
                }
            }
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(HALF) == DoubleBlockHalf.LOWER && state.getValue(OPEN)) {
            if (!level.hasNeighborSignal(pos) && !level.hasNeighborSignal(pos.above())) {
                setOpen(level, pos, state, false);
            }
        }
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean movedByPiston) {
        if (!level.isClientSide) {
            BlockPos lowerPos = state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();
            boolean powered = level.hasNeighborSignal(lowerPos) || level.hasNeighborSignal(lowerPos.above());
            BlockState lowerState = level.getBlockState(lowerPos);
            if (lowerState.is(this) && powered != lowerState.getValue(POWERED)) {
                setState(level, lowerPos, powered, powered);
                if (powered != lowerState.getValue(OPEN)) {
                    playMoveSound(level, lowerPos, powered);
                }
            }
        }
    }

    private void setOpen(Level level, BlockPos pos, BlockState state, boolean open) {
        BlockPos lowerPos = state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();
        setState(level, lowerPos, open, state.getValue(POWERED));
        playMoveSound(level, lowerPos, open);
    }

    /** Writes both halves explicitly: neighbor updates are queued, so one half can't rely on copying the other in time. */
    private void setState(Level level, BlockPos lowerPos, boolean open, boolean powered) {
        for (BlockPos half : new BlockPos[]{lowerPos, lowerPos.above()}) {
            BlockState current = level.getBlockState(half);
            if (current.is(this)) {
                level.setBlock(half, current.setValue(OPEN, open).setValue(POWERED, powered), Block.UPDATE_ALL);
            }
        }
    }

    private void playMoveSound(Level level, BlockPos lowerPos, boolean open) {
        level.playSound(null, lowerPos, open ? SoundEvents.PISTON_EXTEND : SoundEvents.PISTON_CONTRACT,
                SoundSource.BLOCKS, 0.5F, open ? 1.5F : 1.15F);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        boolean nsAxis = state.getValue(FACING).getAxis() == Direction.Axis.Z;
        if (state.getValue(OPEN)) {
            return nsAxis ? OPEN_Z : OPEN_X;
        }
        return nsAxis ? CLOSED_Z : CLOSED_X;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (state.getValue(OPEN)) {
            return Shapes.empty();
        }
        return getShape(state, level, pos, context);
    }
}
