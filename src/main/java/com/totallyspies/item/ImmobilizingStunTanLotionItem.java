package com.totallyspies.item;

import com.totallyspies.effect.GoldenPetrificationEvents;
import com.totallyspies.effect.ModEffects;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

public final class ImmobilizingStunTanLotionItem extends Item {
    public static final int PETRIFICATION_TICKS = 10 * 20;
    private static final int USE_COOLDOWN_TICKS = 20;

    public ImmobilizingStunTanLotionItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof Mob mob) || !mob.isAlive() || player.getCooldowns().isOnCooldown(this)) {
            return InteractionResult.PASS;
        }

        if (!player.level().isClientSide) {
            boolean applied = mob.addEffect(new MobEffectInstance(
                    ModEffects.GOLDEN_PETRIFICATION.get(),
                    PETRIFICATION_TICKS,
                    0,
                    false,
                    false,
                    true
            ), player);
            if (!applied && !mob.hasEffect(ModEffects.GOLDEN_PETRIFICATION.get())) {
                return InteractionResult.FAIL;
            }
            GoldenPetrificationEvents.petrify(mob);
            player.getCooldowns().addCooldown(this, USE_COOLDOWN_TICKS);
            player.level().playSound(null, mob.blockPosition(), SoundEvents.HONEY_BLOCK_PLACE, SoundSource.PLAYERS, 0.8F, 1.35F);
            stack.hurtAndBreak(1, player, user -> user.broadcastBreakEvent(hand));
        }

        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.totallyspies.immobilizing_stun_tan_lotion.use")
                .withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.totallyspies.immobilizing_stun_tan_lotion.duration")
                .withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, level, tooltip, flag);
    }
}
