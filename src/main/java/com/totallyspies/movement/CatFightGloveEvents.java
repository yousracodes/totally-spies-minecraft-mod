package com.totallyspies.movement;

import com.totallyspies.TotallySpies;
import com.totallyspies.item.CatFightGloveItem;
import com.totallyspies.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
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
        boolean heldExtended = held.is(ModItems.CAT_FIGHT_GLOVE.get()) && CatFightGloveItem.areClawsExtended(held);
        boolean wornExtended = !heldExtended && worn.is(ModItems.CAT_FIGHT_GLOVE.get())
                && CatFightGloveItem.areClawsExtended(worn);

        if (!heldExtended && !wornExtended) {
            return;
        }

        if (wornExtended) {
            worn.hurtAndBreak(1, player, wearer -> wearer.broadcastBreakEvent(EquipmentSlot.CHEST));
        }

        // High-speed feline flurry: shorten target hurt immunity from 10 ticks to 4 ticks (zero tick-loop overhead)
        LivingEntity target = event.getEntity();
        if (target.invulnerableTime > 14) {
            target.invulnerableTime = 14;
        }

        // Lightweight slash feedback (1 sweep particle + crisp high-pitched swipe sound)
        if (target.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.SWEEP_ATTACK,
                    target.getX(), target.getY(0.55D), target.getZ(),
                    1, 0.15D, 0.1D, 0.15D, 0.0D);
            float pitch = 1.55F + serverLevel.random.nextFloat() * 0.28F;
            serverLevel.playSound(null, target.getX(), target.getY(0.55D), target.getZ(),
                    SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.45F, pitch);
        }
    }
}
