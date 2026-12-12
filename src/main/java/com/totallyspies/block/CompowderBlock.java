package com.totallyspies.block;

import com.totallyspies.blockentity.CompowderBlockEntity;
import com.totallyspies.client.ClientHooks;
import com.totallyspies.item.TrackingDeviceItem;
import com.totallyspies.network.CompowderActionPacket;
import com.totallyspies.network.ModNetworking;
import com.totallyspies.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

import javax.annotation.Nullable;

public class CompowderBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty OPEN = BooleanProperty.create("open");

    private static final VoxelShape CLOSED_NS = Block.box(2.0D, 0.0D, 3.0D, 14.0D, 4.5D, 13.0D);
    private static final VoxelShape CLOSED_EW = Block.box(3.0D, 0.0D, 2.0D, 13.0D, 4.5D, 14.0D);
    private static final VoxelShape OPEN_NS = Block.box(2.0D, 0.0D, 2.5D, 14.0D, 11.5D, 13.5D);
    private static final VoxelShape OPEN_EW = Block.box(2.5D, 0.0D, 2.0D, 13.5D, 11.5D, 14.0D);

    public CompowderBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(OPEN, false));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(OPEN, false);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        boolean ew = state.getValue(FACING) == Direction.EAST || state.getValue(FACING) == Direction.WEST;
        if (state.getValue(OPEN)) {
            return ew ? OPEN_EW : OPEN_NS;
        }
        return ew ? CLOSED_EW : CLOSED_NS;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OPEN);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CompowderBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (!level.isClientSide || type != ModBlockEntities.COMPOWDER.get()) {
            return null;
        }
        return (lvl, pos, st, be) -> {
            if (be instanceof CompowderBlockEntity compowder) {
                CompowderBlockEntity.clientTick(lvl, pos, st, compowder);
            }
        };
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        // Right-clicking a placed Compowder with a Tracking Chip pairs the chip to this Compowder's frequency
        if (held.getItem() instanceof TrackingDeviceItem) {
            if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer
                    && level.getBlockEntity(pos) instanceof CompowderBlockEntity be) {
                String freq = be.getOrCreateFrequency();
                TrackingDeviceItem.pairChipToFrequency(serverLevel, serverPlayer, held, freq);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        boolean open = state.getValue(OPEN);

        // Shift + Right-Click closes the Compowder if it is open
        if (player.isShiftKeyDown()) {
            if (!open) {
                return InteractionResult.PASS;
            }
            if (!level.isClientSide) {
                level.setBlock(pos, state.setValue(OPEN, false), Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.45F, 1.65F);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        // 1st Right-Click when closed: flip open the placed 3D clamshell
        if (!open) {
            if (!level.isClientSide) {
                level.setBlock(pos, state.setValue(OPEN, true), Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.45F, 1.75F);
                level.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.get(), SoundSource.BLOCKS, 0.45F, 1.55F);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        // 2nd Right-Click when already open: open the Compowder OS GUI bound to this placed Compowder
        if (level.isClientSide) {
            level.playLocalSound(pos.getX() + 0.5D, pos.getY() + 0.25D, pos.getZ() + 0.5D,
                    SoundEvents.NOTE_BLOCK_CHIME.get(), SoundSource.BLOCKS, 0.55F, 1.45F, false);
            ModNetworking.CHANNEL.sendToServer(new CompowderActionPacket(CompowderActionPacket.Action.OPEN_SYNC));
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.openCompowderScreen(pos));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && !player.isCreative()) {
            ItemStack drop;
            if (level.getBlockEntity(pos) instanceof CompowderBlockEntity be) {
                drop = be.toItemStack(state);
            } else {
                drop = CompowderBlockEntity.createDefaultItemStack(state);
            }
            ItemEntity entity = new ItemEntity(level, pos.getX() + 0.5D, pos.getY() + 0.25D, pos.getZ() + 0.5D, drop);
            entity.setDefaultPickUpDelay();
            level.addFreshEntity(entity);
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos, Player player) {
        if (level.getBlockEntity(pos) instanceof CompowderBlockEntity be) {
            return be.toItemStack(state);
        }
        return CompowderBlockEntity.createDefaultItemStack(state);
    }
}
