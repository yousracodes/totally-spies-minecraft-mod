package com.totallyspies.item;

import com.totallyspies.entity.MiniDroneEntity;
import com.totallyspies.registry.ModEntities;
import com.totallyspies.util.GadgetTargeting;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class MiniDroneItem extends Item {
    public MiniDroneItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
            MiniDroneEntity drone = ModEntities.MINI_DRONE.get().spawn(serverLevel, player.blockPosition().above(2), MobSpawnType.TRIGGERED);
            if (drone != null) {
                drone.setCustomName(Component.literal("Mini Drone"));
                drone.setCustomNameVisible(true);
            }
            int hostiles = GadgetTargeting.nearbyHostiles(player, 24.0D).size();
            player.displayClientMessage(Component.literal("Drone sweep complete: " + hostiles + " hostiles within 24 blocks.").withStyle(ChatFormatting.AQUA), false);
        }
        player.getCooldowns().addCooldown(this, 200);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
