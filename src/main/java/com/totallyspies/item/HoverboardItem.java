package com.totallyspies.item;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class HoverboardItem extends Item {
    public HoverboardItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 2));
        player.addEffect(new MobEffectInstance(MobEffects.JUMP, 400, 1));
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 400, 0));
        level.playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_ELYTRA, SoundSource.PLAYERS, 0.6F, 1.4F);

        player.getCooldowns().addCooldown(this, 240);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
