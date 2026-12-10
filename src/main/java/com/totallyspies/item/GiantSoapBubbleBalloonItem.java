package com.totallyspies.item;

import com.totallyspies.entity.SoapBubbleEntity;
import com.totallyspies.registry.ModParticles;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

public class GiantSoapBubbleBalloonItem extends Item {
    public static final int CHARGE_TICKS = 40; // 2.0 seconds at 20 TPS
    public static final int MIN_RELEASE_TICKS = 16;
    private static final int COOLDOWN_TICKS = 15;
    private static final double LAUNCH_SPEED = 0.62D;

    public GiantSoapBubbleBalloonItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        if (!slotChanged && oldStack.getItem() == newStack.getItem()) {
            return false;
        }
        return super.shouldCauseReequipAnimation(oldStack, newStack, slotChanged);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.totallyspies.giant_soap_bubble_balloon.charge")
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("tooltip.totallyspies.giant_soap_bubble_balloon.trap")
                .withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, level, tooltip, flag);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.PLAYERS, 0.5F, 0.9F);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return CHARGE_TICKS;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    @Override
    public void onUseTick(Level level, LivingEntity livingEntity, ItemStack stack, int remainingUseDuration) {
        if (!(livingEntity instanceof Player player)) {
            return;
        }

        int usedTicks = getUseDuration(stack) - remainingUseDuration;
        float progress = Mth.clamp(usedTicks / (float) CHARGE_TICKS, 0.0F, 1.0F);

        if (!level.isClientSide) {
            if (usedTicks > 0 && usedTicks % 8 == 0) {
                float pitch = 0.85F + progress * 0.75F;
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.PLAYERS, 0.45F, pitch);
            }
        } else if (usedTicks % 4 == 0) {
            Vec3 nozzle = getWorldNozzlePosition(player, player.getUsedItemHand(), 1.0F);
            Vec3 look = player.getLookAngle();
            level.addParticle(ModParticles.SOAP_BUBBLE_POP.get(),
                    nozzle.x + (level.random.nextDouble() - 0.5D) * 0.14D,
                    nozzle.y + (level.random.nextDouble() - 0.5D) * 0.14D,
                    nozzle.z + (level.random.nextDouble() - 0.5D) * 0.14D,
                    look.x * 0.04D, 0.025D, look.z * 0.04D);
        }
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity livingEntity) {
        if (livingEntity instanceof Player player) {
            releaseBubble(level, player, stack, 1.0F);
        }
        return stack;
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity livingEntity, int timeCharged) {
        if (!(livingEntity instanceof Player player)) {
            return;
        }
        int usedTicks = getUseDuration(stack) - timeCharged;
        if (usedTicks >= MIN_RELEASE_TICKS) {
            float chargeRatio = Mth.clamp(usedTicks / (float) CHARGE_TICKS, 0.4F, 1.0F);
            releaseBubble(level, player, stack, chargeRatio);
        } else if (!level.isClientSide) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.PLAYERS, 0.35F, 1.6F);
        }
    }

    private void releaseBubble(Level level, Player player, ItemStack stack, float chargeRatio) {
        if (level.isClientSide) {
            return;
        }

        float scale = Mth.lerp(chargeRatio, 0.65F, 1.08F);
        InteractionHand hand = player.getUsedItemHand();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 nozzle = getWorldNozzlePosition(player, hand, 1.0F);
        Vec3 spawnCenter = nozzle.add(look.scale(scale * 0.55D + 0.18D));

        SoapBubbleEntity bubble = new SoapBubbleEntity(level, player, scale);
        bubble.setPos(spawnCenter.x, spawnCenter.y - scale * 0.5D, spawnCenter.z);
        bubble.setDeltaMovement(look.scale(LAUNCH_SPEED).add(0.0D, 0.03D, 0.0D));
        level.addFreshEntity(bubble);

        level.playSound(null, spawnCenter.x, spawnCenter.y, spawnCenter.z,
                SoundEvents.SLIME_SQUISH_SMALL, SoundSource.PLAYERS, 0.7F, 1.35F);
        level.playSound(null, spawnCenter.x, spawnCenter.y, spawnCenter.z,
                SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.PLAYERS, 0.9F, 1.15F);

        player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        if (!player.getAbilities().instabuild) {
            stack.hurtAndBreak(1, player, broken -> broken.broadcastBreakEvent(hand));
        }
    }

    public static float getChargeProgress(LivingEntity entity, float partialTick) {
        if (!entity.isUsingItem() || !(entity.getUseItem().getItem() instanceof GiantSoapBubbleBalloonItem)) {
            return 0.0F;
        }
        float used = (CHARGE_TICKS - entity.getUseItemRemainingTicks()) + partialTick;
        return Mth.clamp(used / (float) CHARGE_TICKS, 0.0F, 1.0F);
    }

    public static Vec3 getWorldNozzlePosition(Player player, InteractionHand hand, float partialTick) {
        Vec3 eye = player.getEyePosition(partialTick);
        Vec3 forward = player.getViewVector(partialTick).normalize();
        Vec3 right = forward.cross(new Vec3(0.0D, 1.0D, 0.0D));
        if (right.lengthSqr() < 1.0E-5D) {
            right = new Vec3(1.0D, 0.0D, 0.0D);
        } else {
            right = right.normalize();
        }
        Vec3 up = right.cross(forward).normalize();

        HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        double sideSign = arm == HumanoidArm.RIGHT ? 1.0D : -1.0D;
        return eye.add(forward.scale(0.88D))
                .add(right.scale(sideSign * 0.28D))
                .add(up.scale(-0.16D));
    }
}
