package com.totallyspies.item;

import com.totallyspies.TotallySpies;
import com.totallyspies.client.CashmereDeflectorShieldArmorModel;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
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
 * Wearable cashmere cloak equipped in the chest slot that deflects incoming
 * arrows, tridents, and other projectiles back toward their attackers.
 */
public final class CashmereDeflectorShieldItem extends ArmorItem {
    public CashmereDeflectorShieldItem(Properties properties) {
        super(ArmorMaterials.IRON, Type.CHESTPLATE, properties);
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, @Nullable String type) {
        return TotallySpies.MOD_ID + ":textures/item/cashmere_deflector_shield.png";
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(CashmereDeflectorShieldArmorModel.clientExtension());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.totallyspies.cashmere_deflector_shield.equip")
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("tooltip.totallyspies.cashmere_deflector_shield.reflect")
                .withStyle(ChatFormatting.AQUA));
    }
}
