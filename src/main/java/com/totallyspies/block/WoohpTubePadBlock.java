package com.totallyspies.block;

import com.totallyspies.client.WoohpElevatorClient;
import com.totallyspies.world.ModDimensions;
import com.totallyspies.world.WoohpElevatorService;
import com.totallyspies.world.WoohpTeleportService;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

/**
 * WOOHP Pneumatic Elevator Pad:
 * - Stand on it inside the glass tube: [Space] smoothly rides UP 1 floor, [Shift] smoothly rides DOWN 1 floor.
 * - Right-click opens the WOOHP Floor-Selector GUI to ride smoothly to any floor in 1 click.
 * - Shift-right-click beams you back to field coordinates (or to WOOHP HQ from the Overworld).
 * - Becomes pass-through while riding so you glide smoothly through intermediate floors inside the glass tube!
 */
public class WoohpTubePadBlock extends Block {
    public WoohpTubePadBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (context instanceof EntityCollisionContext entityCtx) {
            Entity entity = entityCtx.getEntity();
            if (entity != null && WoohpElevatorService.isRiding(entity)) {
                return Shapes.empty();
            }
        }
        return Shapes.block();
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }

        // Sneak-right-click beams the agent back to their field coordinates (or to HQ if in Overworld)
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
                WoohpTeleportService.executeTeleport(serverPlayer, false);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        // Inside WOOHP HQ dimension, normal right-click opens the sleek Floor-Selector GUI!
        if (level.dimension().equals(ModDimensions.WOOHP_LEVEL)) {
            if (level.isClientSide) {
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> WoohpElevatorClient.openElevatorScreen(pos));
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        // Outside WOOHP dimension, right-clicking a placed tube pad beams you to WOOHP HQ
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer && level instanceof ServerLevel) {
            WoohpTeleportService.executeTeleport(serverPlayer, false);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(10) == 0) {
            level.addParticle(ParticleTypes.END_ROD,
                    pos.getX() + 0.5D + (random.nextDouble() - 0.5D) * 0.55D,
                    pos.getY() + 1.05D,
                    pos.getZ() + 0.5D + (random.nextDouble() - 0.5D) * 0.55D,
                    0.0D, 0.11D, 0.0D);
        }
    }
}
