package com.totallyspies.item;

import com.totallyspies.util.GadgetTargeting;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class SpyScannerItem extends Item {
    public SpyScannerItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
            int hostiles = GadgetTargeting.nearbyHostiles(player, 16.0D).size();
            player.displayClientMessage(Component.literal("Scanner: " + hostiles + " hostile entities within 16 blocks.").withStyle(ChatFormatting.AQUA), false);
            GadgetTargeting.nearestOre(serverLevel, player, 8)
                    .ifPresentOrElse(
                            orePos -> player.displayClientMessage(GadgetTargeting.directionMessage(player, Vec3.atCenterOf(orePos)).copy().withStyle(ChatFormatting.GREEN), false),
                            () -> player.displayClientMessage(Component.literal("Scanner: no nearby ore signatures.").withStyle(ChatFormatting.GRAY), false)
                    );
        }

        player.getCooldowns().addCooldown(this, 80);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
