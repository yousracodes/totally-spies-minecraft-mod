package com.totallyspies.gadget;

import com.totallyspies.TotallySpies;
import com.totallyspies.item.AntiGravityPropulsionRingItem;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Negates all fall damage for any living entity wearing the Anti-Gravity Propulsion Ring
 * in either the Curios ring slot or the chestplate slot.
 */
@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID)
public final class AntiGravityPropulsionRingEvents {
    private AntiGravityPropulsionRingEvents() {
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity == null || !entity.isAlive() || entity.isSpectator()) {
            return;
        }
        if (!AntiGravityPropulsionRingItem.isWearing(entity)) {
            return;
        }

        float fallDistance = event.getDistance();
        event.setDamageMultiplier(0.0F);
        event.setCanceled(true);

        if (fallDistance >= 3.0F && entity.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(
                    ParticleTypes.END_ROD,
                    entity.getX(),
                    entity.getY() + 0.15D,
                    entity.getZ(),
                    8,
                    0.35D,
                    0.08D,
                    0.35D,
                    0.04D
            );
        }
    }
}
