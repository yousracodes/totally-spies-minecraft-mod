package com.totallyspies.item.lasergadget;

import com.totallyspies.block.LaserLipstickBlock;
import com.totallyspies.registry.ModBlocks;
import com.totallyspies.world.WoohpProtectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.Level;
import java.util.List;

public class LaserLipstickItem extends Item implements LaserGadget {
    public LaserLipstickItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        if (oldStack.getItem() == newStack.getItem() && oldStack.getDamageValue() != newStack.getDamageValue()) {
            return false;
        }
        return super.shouldCauseReequipAnimation(oldStack, newStack, slotChanged);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Breaks glass instantly").withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.literal("Deals 7.5 damage per second").withStyle(ChatFormatting.LIGHT_PURPLE));
        super.appendHoverText(stack, level, tooltip, flag);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        player.startUsingItem(hand);

        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.45F, 1.8F);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }

        Level level = context.getLevel();
        BlockPos placePos = context.getClickedPos();
        if (!level.getBlockState(placePos).canBeReplaced()) {
            placePos = placePos.relative(context.getClickedFace());
        }

        BlockState state = ModBlocks.LASER_LIPSTICK.get()
                .defaultBlockState()
                .setValue(LaserLipstickBlock.FACING, player.getDirection().getOpposite());

        if (!level.getBlockState(placePos).canBeReplaced() || !state.canSurvive(level, placePos)) {
            return InteractionResult.FAIL;
        }

        if (!level.isClientSide) {
            level.setBlock(placePos, state, Block.UPDATE_ALL);
            WoohpProtectionEvents.markPlayerPlaced(level, placePos);
            level.playSound(null, placePos, SoundEvents.STONE_PLACE, SoundSource.BLOCKS, 0.6F, 1.3F);
            if (!player.getAbilities().instabuild) {
                context.getItemInHand().shrink(1);
            }
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onUseTick(Level level, LivingEntity livingEntity, ItemStack stack, int remainingUseDuration) {
        if (livingEntity instanceof Player player) {
            fireLaser(level, player, stack);
        }
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72_000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    @Override
    public float laserDamage(ItemStack stack) {
        return 1.5F;
    }
}
