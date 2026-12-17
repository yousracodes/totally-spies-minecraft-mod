package com.totallyspies.blockentity;

import com.totallyspies.block.WoohpLaserEmitterBlock;
import com.totallyspies.registry.ModBlockEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * Lightweight Security Laser Emitter BlockEntity.
 * Throttled to check every 4 ticks and early-outs immediately if no player is within 10 blocks.
 */
public class WoohpLaserEmitterBlockEntity extends BlockEntity {
    public static final int MAX_BEAM_LENGTH = 8;
    private int cooldownTicks = 0;

    public WoohpLaserEmitterBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WOOHP_LASER_EMITTER.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, WoohpLaserEmitterBlockEntity be) {
        if (!state.getValue(WoohpLaserEmitterBlock.ACTIVE)) {
            return;
        }
        if (be.cooldownTicks > 0) {
            be.cooldownTicks--;
            return;
        }
        // Staggered 4-tick throttle across emitters so CPU cost stays near zero
        if (((level.getGameTime() + pos.asLong()) & 3L) != 0L) {
            return;
        }
        // Fast O(1) early-out when no players are nearby
        if (!level.hasNearbyAlivePlayer(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, MAX_BEAM_LENGTH + 2.0D)) {
            return;
        }

        Direction facing = state.getValue(WoohpLaserEmitterBlock.FACING);
        int length = computeBeamLength(level, pos, facing);
        if (length <= 0) {
            return;
        }

        double minX = pos.getX() + 0.35D;
        double minY = pos.getY() + 0.35D;
        double minZ = pos.getZ() + 0.35D;
        double maxX = pos.getX() + 0.65D;
        double maxY = pos.getY() + 0.65D;
        double maxZ = pos.getZ() + 0.65D;

        if (facing.getStepX() > 0) {
            maxX += length;
        } else if (facing.getStepX() < 0) {
            minX -= length;
        }
        if (facing.getStepZ() > 0) {
            maxZ += length;
        } else if (facing.getStepZ() < 0) {
            minZ -= length;
        }

        List<Player> players = level.getEntitiesOfClass(Player.class, new AABB(minX, minY, minZ, maxX, maxY, maxZ));
        if (!players.isEmpty()) {
            be.cooldownTicks = 24;
            level.playSound(null, pos, SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.BLOCKS, 0.7F, 0.65F);
            if (level instanceof ServerLevel serverLevel) {
                for (Player p : players) {
                    p.displayClientMessage(Component.literal("SECURITY ALERT: Laser Grid Tripped!")
                            .withStyle(ChatFormatting.RED), true);
                    serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                            p.getX(), p.getY() + 0.9D, p.getZ(), 8, 0.25D, 0.3D, 0.25D, 0.05D);
                }
            }
        }
    }

    public static int computeBeamLength(Level level, BlockPos pos, Direction facing) {
        BlockPos.MutableBlockPos cursor = pos.mutable();
        for (int i = 1; i <= MAX_BEAM_LENGTH; i++) {
            cursor.move(facing);
            BlockState check = level.getBlockState(cursor);
            if (check.isSolidRender(level, cursor)) {
                return i - 1;
            }
        }
        return MAX_BEAM_LENGTH;
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition).inflate(MAX_BEAM_LENGTH, 1.0D, MAX_BEAM_LENGTH);
    }
}
