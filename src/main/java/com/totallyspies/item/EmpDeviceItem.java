package com.totallyspies.item;

import com.totallyspies.util.GadgetTargeting;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class EmpDeviceItem extends Item {
    public EmpDeviceItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!level.isClientSide) {
            int disabled = 0;
            for (Mob mob : GadgetTargeting.nearbyMobs(player, 8.0D)) {
                mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 4));
                mob.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 2));
                mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0));
                mob.hurt(player.damageSources().indirectMagic(player, player), 2.0F);
                disabled++;
            }
            player.displayClientMessage(Component.literal("EMP disabled " + disabled + " nearby systems.").withStyle(ChatFormatting.LIGHT_PURPLE), true);
        }

        level.playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.5F, 1.8F);
        player.getCooldowns().addCooldown(this, 300);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
