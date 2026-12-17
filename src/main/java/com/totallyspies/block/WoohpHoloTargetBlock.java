package com.totallyspies.block;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Retractable Holographic Combat Target for the WOOHP Training Holodeck.
 * Shatters into sparks when hit by a projectile or interacted with, then pops back up via scheduleTick.
 * Zero BlockEntity, zero continuous server tick.
 */
public class WoohpHoloTargetBlock extends WoohpDirectionalDecorBlock {
    public static final BooleanProperty POPPED = BooleanProperty.create("popped");
    private static final VoxelShape POPPED_SHAPE = Block.box(2.0D, 0.0D, 2.0D, 14.0D, 16.0D, 14.0D);
    private static final VoxelShape RETRACTED_SHAPE = Block.box(2.0D, 0.0D, 2.0D, 14.0D, 3.0D, 14.0D);

    public WoohpHoloTargetBlock(Properties properties) {
        super(properties, POPPED_SHAPE);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(POPPED, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(POPPED);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(POPPED) ? POPPED_SHAPE : RETRACTED_SHAPE;
    }

    @Override
    public void onProjectileHit(Level level, BlockState state, BlockHitResult hit, Projectile projectile) {
        if (!level.isClientSide && state.getValue(POPPED) && level instanceof ServerLevel serverLevel) {
            Entity owner = projectile.getOwner();
            hitTarget(serverLevel, hit.getBlockPos(), state, owner instanceof Player p ? p : null);
        }
        super.onProjectileHit(level, state, hit, projectile);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (state.getValue(POPPED) && level instanceof ServerLevel serverLevel) {
            hitTarget(serverLevel, pos, state, player);
        }
        return InteractionResult.CONSUME;
    }

    private void hitTarget(ServerLevel level, BlockPos pos, BlockState state, Player attacker) {
        level.setBlock(pos, state.setValue(POPPED, false), Block.UPDATE_ALL);
        level.scheduleTick(pos, this, 60);
        level.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.85F, 1.6F);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5D, pos.getY() + 0.7D, pos.getZ() + 0.5D, 14, 0.3D, 0.35D, 0.3D, 0.08D);
        if (attacker != null) {
            attacker.displayClientMessage(Component.literal("Holodeck Target Neutralized! (+100 pts)")
                    .withStyle(ChatFormatting.GREEN), true);
        }
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(POPPED)) {
            level.setBlock(pos, state.setValue(POPPED, true), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.3F, 1.8F);
        }
    }
}
