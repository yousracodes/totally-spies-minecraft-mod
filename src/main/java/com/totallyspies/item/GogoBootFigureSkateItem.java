package com.totallyspies.item;

import com.totallyspies.TotallySpies;
import com.totallyspies.client.GogoBootFigureSkateArmorModel;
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

public final class GogoBootFigureSkateItem extends ArmorItem {
    private final String color;

    public GogoBootFigureSkateItem(Properties properties) {
        this(properties, "green");
    }

    public GogoBootFigureSkateItem(Properties properties, String color) {
        super(ArmorMaterials.IRON, Type.BOOTS, properties);
        this.color = color;
    }

    public String getColorVariant() {
        return color;
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, @Nullable String type) {
        return TotallySpies.MOD_ID + ":textures/entity/" + color + "_gogo_boot_figure_skate.png";
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(GogoBootFigureSkateArmorModel.clientExtension());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.totallyspies.gogo_boot_figure_skate.speed")
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.totallyspies.gogo_boot_figure_skate.turns")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.totallyspies.gogo_boot_figure_skate.stop")
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
