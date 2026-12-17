package com.totallyspies.block;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * WOOHP Tea & Espresso Station for Jerry's Office and the Lobby Cafe.
 * Right-click serves Jerry's Earl Grey Tea; sneak-right-click serves a Beverly Hills Latte.
 * Zero BlockEntity, zero server tick.
 */
public class WoohpBeverageBarBlock extends WoohpDirectionalDecorBlock {
    public WoohpBeverageBarBlock(Properties properties) {
        super(properties, Block.box(1.0D, 0.0D, 2.0D, 15.0D, 14.0D, 14.0D));
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (player.isShiftKeyDown()) {
            player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 20 * 45, 0, false, false, true));
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 45, 0, false, false, true));
            player.displayClientMessage(Component.literal("Served: Beverly Hills Iced Latte (Speed + Haste)")
                    .withStyle(ChatFormatting.GOLD), true);
        } else {
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20 * 20, 0, false, false, true));
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 45, 0, false, false, true));
            player.displayClientMessage(Component.literal("Served: Jerry's Earl Grey Tea (Regeneration + Speed)")
                    .withStyle(ChatFormatting.AQUA), true);
        }
        level.playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.5F, 1.35F);
        return InteractionResult.CONSUME;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(12) == 0) {
            level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                    pos.getX() + 0.5D + (random.nextDouble() - 0.5D) * 0.25D,
                    pos.getY() + 0.9D,
                    pos.getZ() + 0.5D + (random.nextDouble() - 0.5D) * 0.25D,
                    0.0D, 0.025D, 0.0D);
        }
    }
}
