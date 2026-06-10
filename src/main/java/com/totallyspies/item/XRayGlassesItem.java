package com.totallyspies.item;

import com.totallyspies.util.GadgetTargeting;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class XRayGlassesItem extends Item {
    public XRayGlassesItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0));

        if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
            for (LivingEntity hostile : GadgetTargeting.nearbyHostiles(player, 20.0D)) {
                hostile.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160, 0));
            }

            GadgetTargeting.nearestOre(serverLevel, player, 12)
                    .ifPresentOrElse(
                            orePos -> player.displayClientMessage(Component.literal("X-Ray ore signature detected. ").append(GadgetTargeting.directionMessage(player, Vec3.atCenterOf(orePos))).withStyle(ChatFormatting.GREEN), false),
                            () -> player.displayClientMessage(Component.literal("X-Ray scan found no ores within 12 blocks.").withStyle(ChatFormatting.GRAY), false)
                    );
        }

        player.getCooldowns().addCooldown(this, 160);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
