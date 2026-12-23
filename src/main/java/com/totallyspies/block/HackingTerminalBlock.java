package com.totallyspies.block;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Interactive WOOHP Cyber & Hacking Terminal with dual holographic monitors.
 * Replaces vanilla Observer placeholders across the HQ. Zero BlockEntity, zero tick.
 */
public class HackingTerminalBlock extends WoohpDirectionalDecorBlock {
    private static final VoxelShape SHAPE = Block.box(1.0D, 0.0D, 1.0D, 15.0D, 16.0D, 15.0D);

    private static final String[] INTEL_MESSAGES = {
            "WOOHP CyberNet: Firewall integrity 99.8% — All satellite uplinks nominal.",
            "WOOHP CyberNet: Decrypted villain transmission near Beverly Hills Mall.",
            "WOOHP CyberNet: Global threat radar synced with Jerry's Mission Control.",
            "WOOHP CyberNet: G.L.A.D.I.S. gadget telemetry calibrated & ready.",
            "WOOHP CyberNet: Sub-Level B1 Containment Vault force-fields online."
    };

    public HackingTerminalBlock(Properties properties) {
        super(properties, SHAPE);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (level instanceof ServerLevel serverLevel) {
            String msg = INTEL_MESSAGES[level.random.nextInt(INTEL_MESSAGES.length)];
            player.displayClientMessage(Component.literal(msg).withStyle(ChatFormatting.AQUA), true);
            serverLevel.playSound(null, pos, SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.BLOCKS, 0.55F, 1.55F);
            serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    pos.getX() + 0.5D, pos.getY() + 0.95D, pos.getZ() + 0.5D,
                    6, 0.25D, 0.15D, 0.25D, 0.02D);
        }
        return InteractionResult.CONSUME;
    }
}
