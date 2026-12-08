package com.totallyspies.client;

import com.totallyspies.TotallySpies;
import com.totallyspies.registry.ModItems;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderArmEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Adds the glove after vanilla renders the first-person right arm. */
@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID, value = Dist.CLIENT)
public final class CatFightGloveFirstPersonEvents {
    private CatFightGloveFirstPersonEvents() {
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void renderArm(RenderArmEvent event) {
        if (event.isCanceled() || event.getArm() != HumanoidArm.RIGHT || event.getPlayer().isSpectator()) {
            return;
        }
        ItemStack glove = event.getPlayer().getItemBySlot(EquipmentSlot.CHEST);
        if (!glove.is(ModItems.CAT_FIGHT_GLOVE.get())) {
            return;
        }

        CatFightGloveModel.get(event.getPlayer().getModelName().equals("slim"))
                .renderFirstPerson(glove, event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight());
    }
}
