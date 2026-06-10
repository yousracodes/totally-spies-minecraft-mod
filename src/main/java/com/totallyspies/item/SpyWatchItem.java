package com.totallyspies.item;

import com.totallyspies.capability.AgentDataHelper;
import com.totallyspies.mission.MissionRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class SpyWatchItem extends Item {
    public SpyWatchItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!level.isClientSide) {
            AgentDataHelper.get(player).ifPresent(agentData -> {
                player.displayClientMessage(Component.literal("Agent Rank: " + agentData.getRank().getDisplayName()).withStyle(ChatFormatting.AQUA), false);
                player.displayClientMessage(Component.literal("Agent Level: " + agentData.getLevel()).withStyle(ChatFormatting.GREEN), false);
                player.displayClientMessage(Component.literal("Agent XP: " + agentData.getXp()).withStyle(ChatFormatting.YELLOW), false);
                player.displayClientMessage(Component.literal("Spy Credits: " + agentData.getSpyCredits()).withStyle(ChatFormatting.GOLD), false);
                player.displayClientMessage(Component.literal("Unlocked Gadgets: " + agentData.getUnlockedGadgets().size()).withStyle(ChatFormatting.GRAY), false);
                String missionName = MissionRegistry.get(agentData.getActiveMissionId())
                        .map(mission -> mission.title())
                        .orElse("None");
                player.displayClientMessage(Component.literal("Current Mission: " + missionName).withStyle(ChatFormatting.LIGHT_PURPLE), false);
            });
        }

        player.getCooldowns().addCooldown(this, 20);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
