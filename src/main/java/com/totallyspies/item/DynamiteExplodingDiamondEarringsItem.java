package com.totallyspies.item;

import com.totallyspies.compat.CuriosIntegration;
import com.totallyspies.entity.DynamiteExplodingDiamondEarringEntity;
import com.totallyspies.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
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
 * Dynamite Exploding Diamond Earrings:
 * - Wearable in the Curios "ear" slot (or vanilla helmet slot via Shift + right-click fallback)
 *   and rendered as a pair of sparkling lozenge diamond earrings on the player's ears.
 * - While worn, can be selected in the WOOHP Gadget Wheel (Tab) and thrown with C.
 * - Explodes on impact dealing high blast damage to mobs without breaking any blocks.
 */
public class DynamiteExplodingDiamondEarringsItem extends Item implements Equipable {
    public static final int THROW_COOLDOWN_TICKS = 18;
    public static final int WORN_THROW_COOLDOWN_TICKS = 22;

    public DynamiteExplodingDiamondEarringsItem(Properties properties) {
        super(properties);
    }

    public static boolean isWearing(LivingEntity entity) {
        return entity != null && entity.isAlive() && !getWornStack(entity).isEmpty();
    }

    public static ItemStack getWornStack(LivingEntity entity) {
        if (entity == null) {
            return ItemStack.EMPTY;
        }
        Item item = ModItems.DYNAMITE_EXPLODING_DIAMOND_EARRINGS.get();
        ItemStack curio = CuriosIntegration.findEquippedCurio(entity, item).orElse(ItemStack.EMPTY);
        if (!curio.isEmpty()) {
            return curio;
        }
        ItemStack head = entity.getItemBySlot(EquipmentSlot.HEAD);
        if (head.is(item)) {
            return head;
        }
        return ItemStack.EMPTY;
    }

    public static boolean hasEarringsAvailable(Player player) {
        return isWearing(player);
    }

    @Override
    public EquipmentSlot getEquipmentSlot() {
        return EquipmentSlot.HEAD;
    }

    @Override
    public SoundEvent getEquipSound() {
        return SoundEvents.AMETHYST_BLOCK_CHIME;
    }

    @Override
    public boolean canEquip(ItemStack stack, EquipmentSlot armorType, Entity entity) {
        return armorType == EquipmentSlot.HEAD;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);

        if (player.isShiftKeyDown()) {
            return equipInHeadFallback(level, player, hand, held);
        }

        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.pass(held);
        }

        if (!level.isClientSide) {
            ItemStack visualCopy = held.copyWithCount(1);
            if (!player.getAbilities().instabuild) {
                held.shrink(1);
            }
            spawnThrownEarring(level, player, visualCopy, THROW_COOLDOWN_TICKS);
        }

        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    private InteractionResultHolder<ItemStack> equipInHeadFallback(Level level, Player player, InteractionHand hand, ItemStack held) {
        ItemStack currentHead = player.getItemBySlot(EquipmentSlot.HEAD);

        if (currentHead.isEmpty()) {
            if (!level.isClientSide) {
                ItemStack single = held.copyWithCount(1);
                player.setItemSlot(EquipmentSlot.HEAD, single);
                if (!player.getAbilities().instabuild) {
                    held.shrink(1);
                }
                level.playSound(null, player.blockPosition(), getEquipSound(), SoundSource.PLAYERS, 0.85F, 1.35F);
            }
            return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
        }

        if (held.getCount() == 1 && !currentHead.is(this)) {
            return swapWithEquipmentSlot(this, level, player, hand);
        }

        return InteractionResultHolder.pass(held);
    }

    /**
     * Throws a Dynamite Exploding Diamond Earring directly from the player's worn earrings
     * (triggered by selecting the gadget in the WOOHP Gadget Wheel and pressing C).
     */
    public static boolean tryThrowFromWorn(Player player) {
        if (player == null || !player.isAlive() || player.level().isClientSide) {
            return false;
        }
        Item item = ModItems.DYNAMITE_EXPLODING_DIAMOND_EARRINGS.get();
        if (player.getCooldowns().isOnCooldown(item)) {
            return false;
        }
        ItemStack worn = getWornStack(player);
        if (worn.isEmpty()) {
            return false;
        }

        ItemStack visualCopy = worn.copyWithCount(1);
        if (!player.getAbilities().instabuild) {
            boolean fromHeadSlot = worn == player.getItemBySlot(EquipmentSlot.HEAD);
            worn.shrink(1);
            if (fromHeadSlot && worn.isEmpty()) {
                player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            }
        }

        spawnThrownEarring(player.level(), player, visualCopy, WORN_THROW_COOLDOWN_TICKS);
        return true;
    }

    private static void spawnThrownEarring(Level level, Player player, ItemStack visualCopy, int cooldownTicks) {
        Item item = ModItems.DYNAMITE_EXPLODING_DIAMOND_EARRINGS.get();
        DynamiteExplodingDiamondEarringEntity projectile = new DynamiteExplodingDiamondEarringEntity(level, player);
        projectile.setItem(visualCopy);
        projectile.launchFrom(player);
        level.addFreshEntity(projectile);

        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.8F, 1.35F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7F, 1.55F);
        player.getCooldowns().addCooldown(item, cooldownTicks);
        player.awardStat(Stats.ITEM_USED.get(item));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.totallyspies.dynamite_exploding_diamond_earrings.throw")
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.totallyspies.dynamite_exploding_diamond_earrings.blast")
                .withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.totallyspies.dynamite_exploding_diamond_earrings.equip")
                .withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, level, tooltip, flag);
    }
}
