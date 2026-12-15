package com.totallyspies.item;

import com.totallyspies.gadget.AllWeatherUmbrellaEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/**
 * The All-Weather Umbrella: a sleek pink rod that projects a pink spherical energy barrier
 * around the user and nearby allies, protecting them from weather, fire, lava, lightning,
 * drowning, fall damage, explosions, and incoming projectiles.
 */
public class AllWeatherUmbrellaItem extends Item {
    public static final int MAX_DURABILITY = 480;
    public static final double BARRIER_RADIUS = 3.2D;
    public static final double PULSE_RADIUS = 5.2D;
    public static final int DEPLOY_TICKS = 16;
    public static final int PULSE_COOLDOWN_TICKS = 100;

    private static final String TAG_ACTIVE = "UmbrellaActive";
    private static final String TAG_DEPLOY_TICK = "UmbrellaDeployTick";

    public AllWeatherUmbrellaItem(Properties properties) {
        super(properties);
    }

    public static boolean isActive(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof AllWeatherUmbrellaItem)) {
            return false;
        }
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getBoolean(TAG_ACTIVE);
    }

    public static void setActive(ItemStack stack, boolean active, long gameTime) {
        if (stack.isEmpty() || !(stack.getItem() instanceof AllWeatherUmbrellaItem)) {
            return;
        }
        CompoundTag tag = stack.getOrCreateTag();
        tag.putBoolean(TAG_ACTIVE, active);
        if (active) {
            tag.putLong(TAG_DEPLOY_TICK, gameTime);
        }
    }

    public static long getDeployTick(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null ? tag.getLong(TAG_DEPLOY_TICK) : 0L;
    }

    @Nullable
    public static InteractionHand getActiveHand(@Nullable LivingEntity entity) {
        if (entity == null || !entity.isAlive()) {
            return null;
        }
        if (isActive(entity.getMainHandItem())) {
            return InteractionHand.MAIN_HAND;
        }
        if (isActive(entity.getOffhandItem())) {
            return InteractionHand.OFF_HAND;
        }
        return null;
    }

    public static ItemStack getActiveStack(@Nullable LivingEntity entity) {
        InteractionHand hand = getActiveHand(entity);
        return hand != null && entity != null ? entity.getItemInHand(hand) : ItemStack.EMPTY;
    }

    public static boolean isBarrierActive(@Nullable LivingEntity entity) {
        return getActiveHand(entity) != null;
    }

    public static Vec3 getBarrierCenter(LivingEntity entity) {
        return entity.position().add(0.0D, entity.getBbHeight() * 0.52D, 0.0D);
    }

    public static Vec3 getBarrierCenter(LivingEntity entity, float partialTick) {
        double x = Mth.lerp(partialTick, entity.xo, entity.getX());
        double y = Mth.lerp(partialTick, entity.yo, entity.getY()) + entity.getBbHeight() * 0.52D;
        double z = Mth.lerp(partialTick, entity.zo, entity.getZ());
        return new Vec3(x, y, z);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        if (!slotChanged && oldStack.getItem() == newStack.getItem()) {
            return false;
        }
        return super.shouldCauseReequipAnimation(oldStack, newStack, slotChanged);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return isActive(stack) || super.isFoil(stack);
    }

    @Override
    public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
        return repair.is(Items.PINK_DYE) || repair.is(Items.AMETHYST_SHARD) || super.isValidRepairItem(toRepair, repair);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        // Sneak + Right-click while deployed triggers a repulsive Energy Pulse burst
        if (player.isShiftKeyDown() && isActive(stack)) {
            if (player.getCooldowns().isOnCooldown(this)) {
                return InteractionResultHolder.fail(stack);
            }
            if (!level.isClientSide) {
                AllWeatherUmbrellaEvents.triggerEnergyPulse(player, stack, hand);
                player.getCooldowns().addCooldown(this, PULSE_COOLDOWN_TICKS);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        // Toggle the pink spherical barrier ON / OFF
        boolean nextState = !isActive(stack);
        if (!level.isClientSide) {
            setActive(stack, nextState, level.getGameTime());
            if (nextState) {
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.65F, 1.65F);
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.AMETHYST_CLUSTER_PLACE, SoundSource.PLAYERS, 0.75F, 1.35F);
            } else {
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.55F, 1.55F);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        if (level.isClientSide || !isActive(stack) || !(entity instanceof LivingEntity living)) {
            return;
        }
        boolean heldInHand = living.getMainHandItem() == stack || living.getOffhandItem() == stack;
        if (!heldInHand) {
            setActive(stack, false, level.getGameTime());
            level.playSound(null, living.getX(), living.getY(), living.getZ(),
                    SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.4F, 1.45F);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.totallyspies.all_weather_umbrella.toggle")
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("tooltip.totallyspies.all_weather_umbrella.protect")
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.totallyspies.all_weather_umbrella.pulse")
                .withStyle(ChatFormatting.GRAY));
    }
}
