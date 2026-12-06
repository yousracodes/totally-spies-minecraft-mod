package com.totallyspies.item;

import com.totallyspies.TotallySpies;
import com.totallyspies.client.DrillHeelBootsArmorModel;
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

public final class DrillHeelBootsItem extends ArmorItem {
    public DrillHeelBootsItem(Properties properties) {
        super(ArmorMaterials.IRON, Type.BOOTS, properties);
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, @Nullable String type) {
        return TotallySpies.MOD_ID + ":textures/item/drill_heel_boots.png";
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(DrillHeelBootsArmorModel.clientExtension());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.totallyspies.drill_heel_boots.drill")
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("tooltip.totallyspies.drill_heel_boots.collect")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.totallyspies.drill_heel_boots.tier")
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
