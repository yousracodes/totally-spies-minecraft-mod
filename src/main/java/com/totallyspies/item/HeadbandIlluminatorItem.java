package com.totallyspies.item;

import com.totallyspies.compat.CuriosIntegration;
import com.totallyspies.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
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
 * Heart-shaped jewelled headband that works exactly like the Flashlight Ring: an infinite dynamic
 * light source while held in either hand, worn in the helmet slot, or equipped in a Curios head slot.
 * The light itself is driven by {@link com.totallyspies.gadget.FlashlightRingEvents}.
 */
public final class HeadbandIlluminatorItem extends Item implements Equipable {
    public HeadbandIlluminatorItem(Properties properties) {
        super(properties);
    }

    public static boolean isWearing(LivingEntity entity) {
        return !getWornStack(entity).isEmpty();
    }

    public static ItemStack getWornStack(LivingEntity entity) {
        ItemStack head = entity.getItemBySlot(EquipmentSlot.HEAD);
        if (head.is(ModItems.HEADBAND_ILLUMINATOR.get())) {
            return head;
        }
        return CuriosIntegration.findEquippedCurio(entity, ModItems.HEADBAND_ILLUMINATOR.get()).orElse(ItemStack.EMPTY);
    }

    public static boolean isHolding(LivingEntity entity) {
        return entity.getMainHandItem().is(ModItems.HEADBAND_ILLUMINATOR.get())
                || entity.getOffhandItem().is(ModItems.HEADBAND_ILLUMINATOR.get());
    }

    public static boolean isLightActive(LivingEntity entity) {
        if (entity == null || !entity.isAlive() || entity.isSpectator()) {
            return false;
        }
        return isHolding(entity) || isWearing(entity);
    }

    @Override
    public EquipmentSlot getEquipmentSlot() {
        return EquipmentSlot.HEAD;
    }

    @Override
    public SoundEvent getEquipSound() {
        return SoundEvents.ARMOR_EQUIP_GOLD;
    }

    @Override
    public boolean canEquip(ItemStack stack, EquipmentSlot armorType, Entity entity) {
        return armorType == EquipmentSlot.HEAD;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return swapWithEquipmentSlot(this, level, player, hand);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.totallyspies.headband_illuminator.equip")
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("tooltip.totallyspies.headband_illuminator.light")
                .withStyle(ChatFormatting.AQUA));
    }
}
