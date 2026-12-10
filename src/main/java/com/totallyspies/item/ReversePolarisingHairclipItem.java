package com.totallyspies.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.totallyspies.TotallySpies;
import com.totallyspies.client.ReversePolarisingHairclipArmorModel;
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
 * Wearable cat-shaped hairclip gadget that reverses the direction of incoming projectiles.
 * Can be equipped in the Curios head / head_accessories slot or in the vanilla helmet slot.
 */
public final class ReversePolarisingHairclipItem extends ArmorItem {
    public ReversePolarisingHairclipItem(Properties properties) {
        super(ArmorMaterials.LEATHER, Type.HELMET, properties);
    }

    public static boolean isWearing(LivingEntity entity) {
        return entity != null && entity.isAlive() && !getWornStack(entity).isEmpty();
    }

    public static ItemStack getWornStack(LivingEntity entity) {
        if (entity == null) {
            return ItemStack.EMPTY;
        }
        ItemStack head = entity.getItemBySlot(EquipmentSlot.HEAD);
        if (head.is(ModItems.REVERSE_POLARISING_HAIRCLIP.get())) {
            return head;
        }
        return CuriosIntegration.findEquippedCurio(entity, ModItems.REVERSE_POLARISING_HAIRCLIP.get())
                .orElse(ItemStack.EMPTY);
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return ImmutableMultimap.of();
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, @Nullable String type) {
        return TotallySpies.MOD_ID + ":textures/entity/reverse_polarising_hairclip.png";
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(ReversePolarisingHairclipArmorModel.clientExtension());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.totallyspies.reverse_polarising_hairclip.equip")
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("tooltip.totallyspies.reverse_polarising_hairclip.reverse")
                .withStyle(ChatFormatting.AQUA));
    }
}
