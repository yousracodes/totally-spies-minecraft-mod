package com.totallyspies.item;

import com.totallyspies.capability.AgentDataHelper;
import com.totallyspies.mission.MissionRegistry;
import com.totallyspies.util.GadgetTargeting;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class TrackingDeviceItem extends Item {
    public TrackingDeviceItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!level.isClientSide) {
            AgentDataHelper.get(player).ifPresent(agentData -> {
                MissionRegistry.get(agentData.getActiveMissionId()).ifPresentOrElse(
                        mission -> player.displayClientMessage(Component.literal("Tracking mission: " + mission.title()).withStyle(ChatFormatting.AQUA), false),
                        () -> player.displayClientMessage(Component.literal("No active mission. Tracking nearest hostile.").withStyle(ChatFormatting.GRAY), false)
                );
            });

            GadgetTargeting.nearestHostile(player, 48.0D)
                    .map(LivingEntity::position)
                    .map(target -> GadgetTargeting.directionMessage(player, target))
                    .ifPresentOrElse(
                            message -> player.displayClientMessage(message.copy().withStyle(ChatFormatting.YELLOW), false),
                            () -> player.displayClientMessage(Component.literal("No hostile targets detected within 48 blocks.").withStyle(ChatFormatting.RED), false)
                    );
        }

        player.getCooldowns().addCooldown(this, 40);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
