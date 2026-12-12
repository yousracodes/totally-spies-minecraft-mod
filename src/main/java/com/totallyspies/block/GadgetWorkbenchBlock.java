package com.totallyspies.block;

import com.totallyspies.capability.AgentDataHelper;
import com.totallyspies.network.AgentDataSync;
import com.totallyspies.network.ModNetworking;
import com.totallyspies.network.OpenJerryBriefingPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.PacketDistributor;

public class GadgetWorkbenchBlock extends Block {
    private static final int REPAIR_COST_CREDITS = 15;

    public GadgetWorkbenchBlock(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.CONSUME;
        }

        // Sneak-right-click with a damaged item repairs it for 15 Spy Credits
        if (serverPlayer.isShiftKeyDown()) {
            ItemStack held = serverPlayer.getItemInHand(hand);
            if (!held.isEmpty() && held.isDamageableItem() && held.getDamageValue() > 0) {
                AgentDataHelper.get(serverPlayer).ifPresent(data -> {
                    if (!data.spendSpyCredits(REPAIR_COST_CREDITS)) {
                        serverPlayer.displayClientMessage(Component.literal("Need " + REPAIR_COST_CREDITS + " Spy Credits to repair " + held.getHoverName().getString() + ".")
                                .withStyle(ChatFormatting.RED), true);
                        return;
                    }
                    held.setDamageValue(0);
                    level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.7F, 1.3F);
                    if (level instanceof ServerLevel serverLevel) {
                        serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5D, pos.getY() + 1.1D, pos.getZ() + 0.5D, 10, 0.3D, 0.2D, 0.3D, 0.05D);
                    }
                    serverPlayer.displayClientMessage(Component.literal("WOOHP Lab repaired " + held.getHoverName().getString() + " (-" + REPAIR_COST_CREDITS + " Credits)!")
                            .withStyle(ChatFormatting.GREEN), true);
                    AgentDataSync.sync(serverPlayer, data);
                });
                return InteractionResult.CONSUME;
            }
        }

        // Normal right-click opens Jerry's WOOHP Requisition / Gadget Supply tab
        level.playSound(null, pos, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.6F, 1.15F);
        AgentDataSync.sync(serverPlayer);
        ModNetworking.CHANNEL.send(
                PacketDistributor.PLAYER.with(() -> serverPlayer),
                new OpenJerryBriefingPacket(1)
        );
        return InteractionResult.CONSUME;
    }
}
