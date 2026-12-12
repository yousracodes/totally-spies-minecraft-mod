package com.totallyspies.item;

import com.totallyspies.world.WoohpTeleportService;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class WoohpLetterItem extends Item {
    public WoohpLetterItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.sidedSuccess(stack, true);
        }

        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.pass(stack);
        }

        serverPlayer.sendSystemMessage(Component.literal("CONFIDENTIAL: Activating one-click WOOHP transport beam...")
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        WoohpTeleportService.executeTeleport(serverPlayer, false);
        return InteractionResultHolder.sidedSuccess(stack, false);
    }
}
