package com.totallyspies.block;

import com.totallyspies.blockentity.GadgetDisplayBlockEntity;
import com.totallyspies.gadget.GadgetPlacement;
import com.totallyspies.world.WoohpProtectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/** A gadget set down in the world. The block entity keeps the exact stack, so durability and data survive. */
public class GadgetDisplayBlock extends HorizontalDirectionalBlock implements EntityBlock {
    private static final VoxelShape DEFAULT_SHAPE = Block.box(4.0D, 0.0D, 4.0D, 12.0D, 8.0D, 12.0D);
    private static final float MIN_SIZE = 3.0F;

    public GadgetDisplayBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GadgetDisplayBlockEntity(pos, state);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        GadgetPlacement.Pose pose = GadgetPlacement.poseFor(gadgetAt(level, pos));
        if (pose == null) {
            return DEFAULT_SHAPE;
        }
        boolean alongX = state.getValue(FACING).getAxis() == Direction.Axis.X;
        double halfX = Math.max(MIN_SIZE, alongX ? pose.depth() : pose.width()) / 2.0D;
        double halfZ = Math.max(MIN_SIZE, alongX ? pose.width() : pose.depth()) / 2.0D;
        return Block.box(8.0D - halfX, 0.0D, 8.0D - halfZ,
                8.0D + halfX, Math.max(MIN_SIZE, pose.height()), 8.0D + halfZ);
    }

    /** Right-click with an empty hand to pick the gadget back up. */
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND || !player.getMainHandItem().isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            ItemStack gadget = gadgetAt(level, pos).copy();
            level.removeBlock(pos, false);
            WoohpProtectionEvents.clearPlayerPlaced(level, pos);
            level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.5F, 1.2F);
            player.setItemInHand(hand, gadget);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof GadgetDisplayBlockEntity display
                && !display.getGadget().isEmpty() ? List.of(display.getGadget().copy()) : List.of();
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos, Player player) {
        return gadgetAt(level, pos).copy();
    }

    private static ItemStack gadgetAt(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof GadgetDisplayBlockEntity display ? display.getGadget() : ItemStack.EMPTY;
    }
}
