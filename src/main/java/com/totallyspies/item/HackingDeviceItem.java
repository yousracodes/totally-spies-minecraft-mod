package com.totallyspies.item;

import com.totallyspies.capability.AgentDataHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class HackingDeviceItem extends Item {
    public HackingDeviceItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            String code = String.valueOf(1000 + level.random.nextInt(9000));
            AgentDataHelper.get(player).ifPresent(agentData -> agentData.startHack(code));
            player.displayClientMessage(Component.literal("Hacking minigame started. Decode: " + code).withStyle(ChatFormatting.AQUA), false);
            player.displayClientMessage(Component.literal("Run /totallyspies hack solve " + code + " near a terminal.").withStyle(ChatFormatting.YELLOW), false);
        }
        player.getCooldowns().addCooldown(this, 40);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
