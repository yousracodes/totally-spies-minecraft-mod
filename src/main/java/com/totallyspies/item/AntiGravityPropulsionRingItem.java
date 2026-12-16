package com.totallyspies.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.totallyspies.TotallySpies;
import com.totallyspies.client.AntiGravityPropulsionRingArmorModel;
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
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Wearable WOOHP Anti-Gravity Propulsion Ring that completely negates fall damage while worn.
 * Can be equipped in the Curios "ring" slot (when Curios is installed) or in the chestplate slot.
 */
public final class AntiGravityPropulsionRingItem extends ArmorItem {
    public AntiGravityPropulsionRingItem(Properties properties) {
        super(ArmorMaterials.LEATHER, Type.CHESTPLATE, properties);
    }

    public static boolean isWearing(LivingEntity entity) {
        return !getWornStack(entity).isEmpty();
    }

    public static ItemStack getWornStack(LivingEntity entity) {
        if (entity == null) {
            return ItemStack.EMPTY;
        }
        Optional<ItemStack> curio = CuriosIntegration.findEquippedCurio(entity, ModItems.ANTI_GRAVITY_PROPULSION_RING.get());
        if (curio.isPresent()) {
            return curio.get();
        }
        ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.is(ModItems.ANTI_GRAVITY_PROPULSION_RING.get())) {
            return chest;
        }
        return ItemStack.EMPTY;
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
        return TotallySpies.MOD_ID + ":textures/entity/anti_gravity_propulsion_ring.png";
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(AntiGravityPropulsionRingArmorModel.clientExtension());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.totallyspies.anti_gravity_propulsion_ring.equip")
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("tooltip.totallyspies.anti_gravity_propulsion_ring.effect")
                .withStyle(ChatFormatting.AQUA));
    }
}
