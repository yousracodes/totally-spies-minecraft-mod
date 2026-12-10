package com.totallyspies.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.totallyspies.TotallySpies;
import com.totallyspies.client.FlashlightRingArmorModel;
import com.totallyspies.compat.CuriosIntegration;
import com.totallyspies.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Consumer;

/**
 * Wearable dynamic light source that illuminates caves without placing torches.
 * Active whenever held in either hand, equipped in the Curios "ring" slot, or worn in the chestplate slot.
 */
public final class FlashlightRingItem extends ArmorItem {
    public FlashlightRingItem(Properties properties) {
        super(ArmorMaterials.LEATHER, Type.CHESTPLATE, properties);
    }

    public static boolean isWearing(LivingEntity entity) {
        return !getWornStack(entity).isEmpty();
    }

    public static ItemStack getWornStack(LivingEntity entity) {
        ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.is(ModItems.FLASHLIGHT_RING.get())) {
            return chest;
        }
        return CuriosIntegration.findEquippedCurio(entity, ModItems.FLASHLIGHT_RING.get()).orElse(ItemStack.EMPTY);
    }

    public static boolean isHolding(LivingEntity entity) {
        return entity.getMainHandItem().is(ModItems.FLASHLIGHT_RING.get())
                || entity.getOffhandItem().is(ModItems.FLASHLIGHT_RING.get());
    }

    public static boolean isLightActive(LivingEntity entity) {
        if (entity == null || !entity.isAlive() || entity.isSpectator()) {
            return false;
        }
        return isHolding(entity) || isWearing(entity);
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return ImmutableMultimap.of();
    }

    @Override
    public boolean canBeDepleted() {
        return false;
    }

    @Override
    public boolean isDamageable(ItemStack stack) {
        return false;
    }

    @Override
    public int getMaxDamage(ItemStack stack) {
        return 0;
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, @Nullable String type) {
        return TotallySpies.MOD_ID + ":textures/entity/flashlight_ring.png";
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(FlashlightRingArmorModel.clientExtension());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.totallyspies.flashlight_ring.equip")
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("tooltip.totallyspies.flashlight_ring.light")
                .withStyle(ChatFormatting.AQUA));
    }
}
