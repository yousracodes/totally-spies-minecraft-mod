package com.totallyspies.client;

import com.totallyspies.TotallySpies;
import com.totallyspies.item.IronFistItem;
import com.totallyspies.registry.ModItems;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderArmEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Renders the worn Iron Fist over the first-person right arm. */
@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID, value = Dist.CLIENT)
public final class IronFistFirstPersonEvents {
    private IronFistFirstPersonEvents() {
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void renderArm(RenderArmEvent event) {
        if (event.isCanceled() || event.getArm() != HumanoidArm.RIGHT || event.getPlayer().isSpectator()) {
            return;
        }
        ItemStack fist = IronFistItem.getWornStack(event.getPlayer());
        if (fist.isEmpty()) {
            return;
        }

        boolean fistDetached = event.getPlayer().getCooldowns().getCooldownPercent(ModItems.IRON_FIST.get(), 0.0F) > 0.55F;
        IronFistModel.get(event.getPlayer().getModelName().equals("slim"))
                .renderFirstPerson(fist, fistDetached, event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight());
    }
}
