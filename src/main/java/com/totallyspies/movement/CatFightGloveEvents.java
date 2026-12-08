package com.totallyspies.movement;

import com.totallyspies.TotallySpies;
import com.totallyspies.item.CatFightGloveItem;
import com.totallyspies.registry.ModItems;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Server-authoritative wearable combat and wall-climbing behavior. */
@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID)
public final class CatFightGloveEvents {
    private CatFightGloveEvents() {
    }

    @SubscribeEvent
    public static void playerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Player player = event.player;
        ItemStack glove = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!glove.is(ModItems.CAT_FIGHT_GLOVE.get()) || !CatFightGloveItem.areClawsExtended(glove)
                || player.isShiftKeyDown() || player.isSpectator() || player.getAbilities().flying
                || player.isInWaterOrBubble() || player.isInLava() || !player.horizontalCollision) {
            return;
        }

        Vec3 movement = player.getDeltaMovement();
        // Holding into a wall climbs quickly enough to feel feline, but remains controllable.
        if (player.zza > 0.0F) {
            player.setDeltaMovement(movement.x, Math.max(movement.y, 0.22D), movement.z);
            player.fallDistance = 0.0F;
            player.hurtMarked = true;
        } else if (movement.y < 0.0D) {
            // Grip the wall when idle instead of immediately sliding off it.
            player.setDeltaMovement(movement.x, Math.max(movement.y, -0.04D), movement.z);
            player.fallDistance = 0.0F;
            player.hurtMarked = true;
        }
    }

    @SubscribeEvent
    public static void damageWornGlove(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof Player player)
                || event.getSource().getDirectEntity() != player) {
            return;
        }
        ItemStack held = player.getMainHandItem();
        ItemStack worn = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!held.is(ModItems.CAT_FIGHT_GLOVE.get()) && worn.is(ModItems.CAT_FIGHT_GLOVE.get())
                && CatFightGloveItem.areClawsExtended(worn)) {
            worn.hurtAndBreak(1, player, wearer -> wearer.broadcastBreakEvent(EquipmentSlot.CHEST));
        }
    }
}
