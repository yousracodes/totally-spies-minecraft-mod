package com.totallyspies.block;

import com.totallyspies.registry.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

import java.util.List;

public class TrainingConsoleBlock extends Block {
    private static final String TRAINING_TAG = "woohp_training_sim";

    public TrainingConsoleBlock(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (!(player instanceof ServerPlayer serverPlayer) || !(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.CONSUME;
        }

        AABB arenaBox = new AABB(pos).inflate(18.0D, 8.0D, 18.0D);
        List<Zombie> existing = serverLevel.getEntitiesOfClass(
                Zombie.class,
                arenaBox,
                entity -> entity.getTags().contains(TRAINING_TAG)
        );

        // Sneak-right-click clears active training bots and disarms Holodeck lasers
        if (serverPlayer.isShiftKeyDown()) {
            for (Zombie bot : existing) {
                serverLevel.sendParticles(ParticleTypes.POOF, bot.getX(), bot.getY() + 1.0D, bot.getZ(), 8, 0.3D, 0.5D, 0.3D, 0.02D);
                bot.discard();
            }
            setHolodeckDevices(serverLevel, pos, false);
            serverPlayer.displayClientMessage(Component.literal("Training Holodeck reset — lasers disarmed.").withStyle(ChatFormatting.YELLOW), true);
            level.playSound(null, pos, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 0.6F, 1.3F);
            return InteractionResult.CONSUME;
        }

        if (existing.size() >= 6) {
            serverPlayer.displayClientMessage(Component.literal("Holodeck full! Defeat current bots or Shift-click to reset.")
                    .withStyle(ChatFormatting.RED), true);
            return InteractionResult.CONSUME;
        }

        // Spawn 3 holodeck training bots north of the console
        int spawned = 0;
        int[][] offsets = {{-4, -5}, {0, -7}, {4, -5}};
        for (int[] offset : offsets) {
            BlockPos spawnPos = pos.offset(offset[0], 0, offset[1]);
            Zombie bot = EntityType.ZOMBIE.spawn(serverLevel, spawnPos, MobSpawnType.COMMAND);
            if (bot != null) {
                bot.addTag(TRAINING_TAG);
                bot.setCustomName(Component.literal("Holo-Bot Mk.I").withStyle(ChatFormatting.AQUA));
                bot.setCustomNameVisible(true);
                serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, spawnPos.getX() + 0.5D, spawnPos.getY() + 1.0D, spawnPos.getZ() + 0.5D, 12, 0.3D, 0.6D, 0.3D, 0.05D);
                spawned++;
            }
        }

        setHolodeckDevices(serverLevel, pos, true);
        level.playSound(null, pos, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 0.7F, 1.4F);
        serverPlayer.displayClientMessage(Component.literal("Training Drill LIVE! " + spawned + " Holo-Bots, lasers armed & targets popped! (Shift-click to reset)")
                .withStyle(ChatFormatting.AQUA), true);
        return InteractionResult.CONSUME;
    }

    private static void setHolodeckDevices(ServerLevel level, BlockPos consolePos, boolean active) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -21; dx <= 21; dx++) {
            for (int dy = -1; dy <= 4; dy++) {
                for (int dz = -14; dz <= 4; dz++) {
                    cursor.set(consolePos.getX() + dx, consolePos.getY() + dy, consolePos.getZ() + dz);
                    BlockState state = level.getBlockState(cursor);
                    if (state.is(ModBlocks.WOOHP_LASER_EMITTER.get())
                            && state.getValue(WoohpLaserEmitterBlock.ACTIVE) != active) {
                        level.setBlock(cursor, state.setValue(WoohpLaserEmitterBlock.ACTIVE, active), Block.UPDATE_ALL);
                    } else if (active && state.is(ModBlocks.WOOHP_HOLO_TARGET.get())
                            && !state.getValue(WoohpHoloTargetBlock.POPPED)) {
                        level.setBlock(cursor, state.setValue(WoohpHoloTargetBlock.POPPED, true), Block.UPDATE_ALL);
                    }
                }
            }
        }
    }
}
