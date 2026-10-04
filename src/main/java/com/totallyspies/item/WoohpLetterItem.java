package com.totallyspies.item;

import com.totallyspies.world.WoohpLandmarkGenerator;
import com.totallyspies.world.WoohpWorldData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.Optional;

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

        if (!(player instanceof ServerPlayer serverPlayer) || !(level instanceof ServerLevel serverLevel)) {
            return InteractionResultHolder.pass(stack);
        }

        ServerLevel overworld = serverPlayer.getServer().getLevel(Level.OVERWORLD);
        if (overworld == null) {
            serverPlayer.sendSystemMessage(Component.literal("WOOHP cannot access Overworld coordinates right now.")
                    .withStyle(ChatFormatting.RED));
            return InteractionResultHolder.sidedSuccess(stack, false);
        }

        WoohpWorldData data = WoohpWorldData.get(serverLevel);
        if (data.isGenerated()) {
            sendCoordinates(serverPlayer, data.getHeadquartersPos());
            return InteractionResultHolder.sidedSuccess(stack, false);
        }

        Optional<BlockPos> generatedPos = WoohpLandmarkGenerator.ensureGenerated(serverPlayer.getServer());
        if (generatedPos.isPresent()) {
            sendCoordinates(serverPlayer, generatedPos.get());
        } else {
            Optional<Integer> progress = WoohpLandmarkGenerator.getSearchProgress(serverPlayer.getServer());
            String progressText = progress.map(value -> " Search progress: " + value + "%.")
                    .orElse("");
            serverPlayer.sendSystemMessage(Component.literal("CONFIDENTIAL: WOOHP is locating a safe headquarters site." + progressText + " Check this letter again shortly.")
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        }

        return InteractionResultHolder.sidedSuccess(stack, false);
    }

    private static void sendCoordinates(ServerPlayer player, BlockPos pos) {
        player.sendSystemMessage(Component.literal("CONFIDENTIAL: Report to WOOHP Headquarters at X: "
                        + pos.getX() + ", Y: " + pos.getY() + ", Z: " + pos.getZ() + ".")
                .withStyle(ChatFormatting.LIGHT_PURPLE));
    }
}
