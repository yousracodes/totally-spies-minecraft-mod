package com.totallyspies.item;

import com.totallyspies.compat.CuriosIntegration;
import com.totallyspies.entity.BananaClipBoomerangEntity;
import com.totallyspies.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Banana Clip Boomerang:
 * - Right-click to throw a spinning boomerang that hits entities and returns to the thrower.
 * - Shift + right-click (or place in helmet / Curios head slot) to wear it as a hair clip.
 * - While worn as a hair clip, can also be thrown via the Gadget Wheel.
 */
public class BananaClipBoomerangItem extends Item implements Equipable {
    public static final int MAX_DURABILITY = 160;
    public static final int THROW_COOLDOWN_TICKS = 16;
    public static final int WORN_THROW_COOLDOWN_TICKS = 26;

    public BananaClipBoomerangItem(Properties properties) {
        super(properties);
    }

    public static boolean isWearing(LivingEntity entity) {
        return entity != null && entity.isAlive() && !getWornStack(entity).isEmpty();
    }

    public static ItemStack getWornStack(LivingEntity entity) {
        if (entity == null) {
            return ItemStack.EMPTY;
        }
        ItemStack head = entity.getItemBySlot(EquipmentSlot.HEAD);
        if (head.is(ModItems.BANANA_CLIP_BOOMERANG.get())) {
            return head;
        }
        return CuriosIntegration.findEquippedCurio(entity, ModItems.BANANA_CLIP_BOOMERANG.get())
                .orElse(ItemStack.EMPTY);
    }

    public static boolean hasBoomerangAvailable(Player player) {
        return isWearing(player);
    }

    @Override
    public EquipmentSlot getEquipmentSlot() {
        return EquipmentSlot.HEAD;
    }

    @Override
    public SoundEvent getEquipSound() {
        return SoundEvents.ARMOR_EQUIP_GENERIC;
    }

    @Override
    public boolean canEquip(ItemStack stack, EquipmentSlot armorType, Entity entity) {
        return armorType == EquipmentSlot.HEAD;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);

        // Shift + right-click equips the boomerang as a hair clip in the head slot (just like the butterfly clip)
        if (player.isShiftKeyDown()) {
            return equipAsHairClip(level, player, hand, held);
        }

        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.pass(held);
        }

        if (!level.isClientSide) {
            ItemStack projectileStack = held.copyWithCount(1);
            boolean shouldReturnItem = !player.getAbilities().instabuild;

            if (shouldReturnItem) {
                boolean broken = projectileStack.hurt(
                        1,
                        level.getRandom(),
                        player instanceof ServerPlayer serverPlayer ? serverPlayer : null
                );
                if (broken) {
                    shouldReturnItem = false;
                    player.broadcastBreakEvent(hand);
                }
                held.shrink(1);
            }

            BananaClipBoomerangEntity boomerang = new BananaClipBoomerangEntity(level, player);
            boomerang.setItem(projectileStack);
            boomerang.configureReturn(shouldReturnItem, hand);
            boomerang.launchFrom(player);
            level.addFreshEntity(boomerang);

            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.TRIDENT_THROW, SoundSource.PLAYERS, 0.85F, 1.35F);
            player.getCooldowns().addCooldown(this, THROW_COOLDOWN_TICKS);
            player.awardStat(Stats.ITEM_USED.get(this));
        }

        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    private InteractionResultHolder<ItemStack> equipAsHairClip(Level level, Player player, InteractionHand hand, ItemStack held) {
        ItemStack currentHead = player.getItemBySlot(EquipmentSlot.HEAD);

        if (currentHead.isEmpty()) {
            if (!level.isClientSide) {
                ItemStack single = held.copyWithCount(1);
                player.setItemSlot(EquipmentSlot.HEAD, single);
                if (!player.getAbilities().instabuild) {
                    held.shrink(1);
                }
                level.playSound(null, player.blockPosition(), getEquipSound(), SoundSource.PLAYERS, 0.8F, 1.25F);
            }
            return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
        }

        if (held.getCount() == 1 && !currentHead.is(this)) {
            return swapWithEquipmentSlot(this, level, player, hand);
        }

        return InteractionResultHolder.pass(held);
    }

    /**
     * Throws a Banana Clip Boomerang directly from the player's worn hair clip (used by the Gadget Wheel).
     */
    public static boolean tryThrowFromWorn(Player player) {
        if (player == null || !player.isAlive() || player.level().isClientSide) {
            return false;
        }
        Item item = ModItems.BANANA_CLIP_BOOMERANG.get();
        if (player.getCooldowns().isOnCooldown(item)) {
            return false;
        }
        ItemStack worn = getWornStack(player);
        if (worn.isEmpty()) {
            return false;
        }

        Level level = player.level();
        ItemStack visualCopy = worn.copyWithCount(1);

        if (!player.getAbilities().instabuild) {
            worn.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(EquipmentSlot.HEAD));
        }

        BananaClipBoomerangEntity boomerang = new BananaClipBoomerangEntity(level, player);
        boomerang.setItem(visualCopy);
        boomerang.configureReturn(false, null);
        boomerang.launchFrom(player);
        level.addFreshEntity(boomerang);

        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.TRIDENT_THROW, SoundSource.PLAYERS, 0.85F, 1.35F);
        player.getCooldowns().addCooldown(item, WORN_THROW_COOLDOWN_TICKS);
        player.awardStat(Stats.ITEM_USED.get(item));
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.totallyspies.banana_clip_boomerang.throw")
                .withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.translatable("tooltip.totallyspies.banana_clip_boomerang.return")
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.totallyspies.banana_clip_boomerang.equip")
                .withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, level, tooltip, flag);
    }
}
