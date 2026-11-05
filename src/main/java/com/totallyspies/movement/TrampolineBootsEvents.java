package com.totallyspies.movement;

import com.totallyspies.TotallySpies;
import com.totallyspies.item.TrampolineBootsItem;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID)
public final class TrampolineBootsEvents {
    // With vanilla gravity (0.08) and vertical drag (0.98), this peaks at ~10.01 blocks.
    private static final double JUMP_VELOCITY = 1.344D;

    private TrampolineBootsEvents() {
    }

    public static boolean isWearingBoots(Player player) {
        return player.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof TrampolineBootsItem;
    }

    @SubscribeEvent
    public static void jump(LivingEvent.LivingJumpEvent event) {
        if (!(event.getEntity() instanceof Player player) || !isWearingBoots(player)
                || !player.isAlive() || !player.onGround() || player.isSpectator()
                || player.isPassenger() || player.getAbilities().flying || player.isFallFlying()
                || player.isInWaterOrBubble() || player.isInLava()) {
            return;
        }
        // Forge fires this on the controlling client and server after vanilla's
        // jump impulse. Preserve sprint momentum and any stronger jump ability.
        Vec3 motion = player.getDeltaMovement();
        player.setDeltaMovement(motion.x, Math.max(motion.y, JUMP_VELOCITY), motion.z);
    }

    @SubscribeEvent
    public static void fall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player player && isWearingBoots(player)) {
            // Check the feet slot at landing; unequipping leaves no lingering immunity.
            event.setCanceled(true);
        }
    }
}
