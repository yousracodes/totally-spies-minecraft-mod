package com.totallyspies.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Directional architectural prop with pre-computed per-direction VoxelShapes (zero runtime allocation).
 */
public class WoohpWallDecorBlock extends HorizontalDirectionalBlock {
    private final VoxelShape northShape;
    private final VoxelShape southShape;
    private final VoxelShape westShape;
    private final VoxelShape eastShape;

    /**
     * @param minX..maxZ Coordinates in 0..16 space assuming the block faces NORTH (back against SOUTH wall or front facing NORTH).
     */
    public WoohpWallDecorBlock(Properties properties,
                               double minX, double minY, double minZ,
                               double maxX, double maxY, double maxZ) {
        super(properties);
        this.northShape = Block.box(minX, minY, minZ, maxX, maxY, maxZ);
        this.southShape = Block.box(16.0D - maxX, minY, 16.0D - maxZ, 16.0D - minX, maxY, 16.0D - minZ);
        this.westShape = Block.box(minZ, minY, 16.0D - maxX, maxZ, maxY, 16.0D - minX);
        this.eastShape = Block.box(16.0D - maxZ, minY, minX, 16.0D - minZ, maxY, maxX);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> southShape;
            case WEST -> westShape;
            case EAST -> eastShape;
            default -> northShape;
        };
    }
}
