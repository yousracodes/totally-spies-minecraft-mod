package com.totallyspies.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpyglassItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Totally Spies Binoculars gadget.
 * Behaves identically to the vanilla Spyglass (hold right-click to zoom in with
 * smooth optical sensitivity and spyglass sounds) while rendering a custom
 * twin-lens Totally Spies binocular scope overlay and two-handed eye-level pose.
 */
public class BinocularsItem extends SpyglassItem {
    public static final float ZOOM_FOV_MODIFIER = 0.1F;

    public BinocularsItem(Properties properties) {
        super(properties);
    }

    public static boolean isScopingWithBinoculars(@Nullable LivingEntity entity) {
        return entity != null
                && entity.isUsingItem()
                && entity.getUseItem().getItem() instanceof BinocularsItem;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.totallyspies.binoculars.use")
                .withStyle(ChatFormatting.AQUA));
        super.appendHoverText(stack, level, tooltip, flag);
    }
}
