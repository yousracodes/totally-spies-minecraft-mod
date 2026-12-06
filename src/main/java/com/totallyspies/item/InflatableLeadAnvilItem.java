package com.totallyspies.item;

import com.totallyspies.entity.InflatableAnvilEntity;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class InflatableLeadAnvilItem extends Item {
    private static final int THROW_COOLDOWN_TICKS = 25;

    public InflatableLeadAnvilItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }

        level.playSound(null, player.getX(), player.getEyeY(), player.getZ(),
                SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.7F, 0.7F);

        if (!level.isClientSide) {
            InflatableAnvilEntity anvil = new InflatableAnvilEntity(level, player);
            anvil.shootFromRotation(player, player.getXRot() - 12.0F, player.getYRot(),
                    0.0F, 1.15F, 0.2F);
            level.addFreshEntity(anvil);

            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            player.getCooldowns().addCooldown(this, THROW_COOLDOWN_TICKS);
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
