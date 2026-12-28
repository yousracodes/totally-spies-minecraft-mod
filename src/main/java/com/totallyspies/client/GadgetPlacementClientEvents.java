package com.totallyspies.client;

import com.totallyspies.TotallySpies;
import com.totallyspies.gadget.GadgetPlacement;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID, value = Dist.CLIENT)
public final class GadgetPlacementClientEvents {
    private GadgetPlacementClientEvents() {
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        if (GadgetPlacement.poseFor(event.getItemStack()) != null) {
            event.getToolTip().add(Component.translatable("tooltip.totallyspies.gadget.place")
                    .withStyle(ChatFormatting.GRAY));
        }
    }
}
