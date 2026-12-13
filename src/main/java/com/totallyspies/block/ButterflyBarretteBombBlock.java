package com.totallyspies.block;

import com.totallyspies.blockentity.ButterflyBarretteBombBlockEntity;
import com.totallyspies.registry.ModBlockEntities;
import com.totallyspies.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

public class ButterflyBarretteBombBlock extends DirectionalBlock implements EntityBlock {
    private static final VoxelShape SHAPE_UP = Block.box(3.0D, 0.0D, 3.0D, 13.0D, 2.5D, 13.0D);
    private static final VoxelShape SHAPE_DOWN = Block.box(3.0D, 13.5D, 3.0D, 13.0D, 16.0D, 13.0D);
    private static final VoxelShape SHAPE_NORTH = Block.box(3.0D, 3.5D, 13.5D, 13.0D, 12.5D, 16.0D);
    private static final VoxelShape SHAPE_SOUTH = Block.box(3.0D, 3.5D, 0.0D, 13.0D, 12.5D, 2.5D);
    private static final VoxelShape SHAPE_WEST = Block.box(13.5D, 3.5D, 3.0D, 16.0D, 12.5D, 13.0D);
    private static final VoxelShape SHAPE_EAST = Block.box(0.0D, 3.5D, 3.0D, 2.5D, 12.5D, 13.0D);

    public ButterflyBarretteBombBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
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

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ButterflyBarretteBombBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return type == ModBlockEntities.BUTTERFLY_BARRETTE_BOMB.get()
                ? (lvl, pos, st, be) -> ButterflyBarretteBombBlockEntity.serverTick(lvl, pos, st, (ButterflyBarretteBombBlockEntity) be)
                : null;
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && !player.isCreative()) {
            ItemStack drop = new ItemStack(ModItems.BUTTERFLY_BARRETTE_BOMB.get());
            Containers.dropItemStack(level, pos.getX() + 0.5D, pos.getY() + 0.25D, pos.getZ() + 0.5D, drop);
        }
        super.playerWillDestroy(level, pos, state, player);
    }
}
