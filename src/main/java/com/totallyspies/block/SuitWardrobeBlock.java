package com.totallyspies.block;

import com.totallyspies.capability.AgentDataHelper;
import com.totallyspies.network.AgentDataSync;
import com.totallyspies.network.SpySuitSync;
import com.totallyspies.spy.SpySuit;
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

public class SuitWardrobeBlock extends Block {
    public SuitWardrobeBlock(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            AgentDataHelper.get(serverPlayer).ifPresent(data -> {
                SpySuit nextSuit = data.getActiveSpySuit().nextForGui();
                data.setActiveSpySuit(nextSuit);
                SpySuitSync.syncToTracking(serverPlayer, data.getActiveOutfit(), true);
                AgentDataSync.sync(serverPlayer, data);

                level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.PLAYERS, 0.9F, 1.25F);
                if (level instanceof ServerLevel serverLevel) {
                    serverLevel.sendParticles(ParticleTypes.END_ROD, serverPlayer.getX(), serverPlayer.getY() + 1.0D, serverPlayer.getZ(), 14, 0.35D, 0.6D, 0.35D, 0.04D);
                }
                serverPlayer.displayClientMessage(Component.literal("Spy Suit equipped: " + nextSuit.getDisplayName())
                        .withStyle(ChatFormatting.LIGHT_PURPLE), true);
            });
        }
        return InteractionResult.CONSUME;
    }
}
