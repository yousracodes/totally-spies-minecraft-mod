package com.totallyspies.block;

import com.totallyspies.blockentity.WoohpDisplayCaseBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Illuminated glass showcase that floats & spins any inserted spy gadget or trophy in 3D.
 * Zero server tick: animation is 100% client-side time-based.
 */
public class WoohpDisplayCaseBlock extends Block implements EntityBlock {
    private static final VoxelShape SHAPE = Block.box(1.0D, 0.0D, 1.0D, 15.0D, 16.0D, 15.0D);

    public WoohpDisplayCaseBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WoohpDisplayCaseBlockEntity(pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (!(level.getBlockEntity(pos) instanceof WoohpDisplayCaseBlockEntity caseBe)) {
            return InteractionResult.PASS;
        }

        ItemStack held = player.getItemInHand(hand);
        ItemStack current = caseBe.getDisplayItem();

        if (!current.isEmpty() && (held.isEmpty() || player.isShiftKeyDown())) {
            if (!player.getInventory().add(current.copy())) {
                player.drop(current.copy(), false);
            }
            caseBe.setDisplayItem(ItemStack.EMPTY);
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.65F, 1.25F);
            return InteractionResult.CONSUME;
        }

        if (!held.isEmpty()) {
            if (!current.isEmpty()) {
                if (!player.getInventory().add(current.copy())) {
                    player.drop(current.copy(), false);
                }
            }
            ItemStack single = held.copy();
            single.setCount(1);
            caseBe.setDisplayItem(single);
            if (!player.getAbilities().instabuild) {
                held.shrink(1);
            }
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.65F, 1.35F);
            return InteractionResult.CONSUME;
        }

        return InteractionResult.PASS;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof WoohpDisplayCaseBlockEntity caseBe) {
            ItemStack stored = caseBe.getDisplayItem();
            if (!stored.isEmpty()) {
                Containers.dropItemStack(level, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, stored);
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }
}
