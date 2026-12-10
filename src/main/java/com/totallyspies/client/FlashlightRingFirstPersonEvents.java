package com.totallyspies.client;

import com.totallyspies.TotallySpies;
import com.totallyspies.item.FlashlightRingItem;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderArmEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Renders the worn Flashlight Ring over the first-person right arm. */
@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID, value = Dist.CLIENT)
public final class FlashlightRingFirstPersonEvents {
    private FlashlightRingFirstPersonEvents() {
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void renderArm(RenderArmEvent event) {
        if (event.isCanceled() || event.getArm() != HumanoidArm.RIGHT || event.getPlayer().isSpectator()) {
            return;
        }
        ItemStack ring = FlashlightRingItem.getWornStack(event.getPlayer());
        if (ring.isEmpty()) {
            return;
        }

        FlashlightRingModel.get(event.getPlayer().getModelName().equals("slim"))
                .renderFirstPerson(ring, event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight());
    }
}
