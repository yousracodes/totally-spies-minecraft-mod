package com.totallyspies.block;

import com.totallyspies.world.ModDimensions;
import com.totallyspies.world.WoohpHeadquartersBuilder;
import com.totallyspies.world.WoohpTeleportService;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class WoohpTubePadBlock extends Block {
    private static final int[] HQ_FLOOR_YS = {
            WoohpHeadquartersBuilder.FLOOR_0_Y + 1,
            WoohpHeadquartersBuilder.FLOOR_1_Y + 1,
            WoohpHeadquartersBuilder.FLOOR_2_Y + 1,
            WoohpHeadquartersBuilder.ROOF_Y + 1
    };
    private static final String[] HQ_FLOOR_NAMES = {
            "Floor 0 — Arrival Lobby & Training Holodeck",
            "Floor 1 — Gadget Lab & Suit Locker",
            "Floor 2 — Jerry's Office & Mission Control",
            "Roof — WOOHP Sky Launchpad"
    };

    public WoohpTubePadBlock(Properties properties) {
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

        // Sneak-right-click beams the agent back to their field coordinates (or to HQ if in Overworld)
        if (serverPlayer.isShiftKeyDown()) {
            WoohpTeleportService.executeTeleport(serverPlayer, false);
            return InteractionResult.CONSUME;
        }

        // Inside WOOHP HQ dimension, normal right-click zips between HQ floors
        if (serverLevel.dimension().equals(ModDimensions.WOOHP_LEVEL)) {
            int currentFloorIndex = 0;
            int playerY = serverPlayer.blockPosition().getY();
            int bestDiff = Integer.MAX_VALUE;
            for (int i = 0; i < HQ_FLOOR_YS.length; i++) {
                int diff = Math.abs(playerY - HQ_FLOOR_YS[i]);
                if (diff < bestDiff) {
                    bestDiff = diff;
                    currentFloorIndex = i;
                }
            }
            int nextIndex = (currentFloorIndex + 1) % HQ_FLOOR_YS.length;
            double targetX = pos.getX() + 0.5D;
            double targetY = HQ_FLOOR_YS[nextIndex];
            double targetZ = pos.getZ() + 0.5D;

            serverLevel.playSound(null, pos, SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.PLAYERS, 0.7F, 1.4F);
            serverLevel.sendParticles(ParticleTypes.END_ROD, targetX, serverPlayer.getY() + 1.0D, targetZ, 12, 0.25D, 0.5D, 0.25D, 0.04D);

            serverPlayer.teleportTo(serverLevel, targetX, targetY, targetZ, serverPlayer.getYRot(), serverPlayer.getXRot());
            serverPlayer.fallDistance = 0.0F;

            serverLevel.playSound(null, BlockPos.containing(targetX, targetY, targetZ), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.45F, 1.7F);
            serverLevel.sendParticles(ParticleTypes.END_ROD, targetX, targetY + 1.0D, targetZ, 16, 0.3D, 0.6D, 0.3D, 0.04D);

            serverPlayer.displayClientMessage(Component.literal("WOOHP Tube: " + HQ_FLOOR_NAMES[nextIndex])
                    .withStyle(ChatFormatting.AQUA), true);
            return InteractionResult.CONSUME;
        }

        // Outside WOOHP dimension, right-clicking a placed tube pad beams you to WOOHP HQ
        WoohpTeleportService.executeTeleport(serverPlayer, false);
        return InteractionResult.CONSUME;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, net.minecraft.util.RandomSource random) {
        if (random.nextInt(10) == 0) {
            level.addParticle(ParticleTypes.END_ROD,
                    pos.getX() + 0.5D + (random.nextDouble() - 0.5D) * 0.55D,
                    pos.getY() + 1.05D,
                    pos.getZ() + 0.5D + (random.nextDouble() - 0.5D) * 0.55D,
                    0.0D, 0.11D, 0.0D);
        }
    }
}
