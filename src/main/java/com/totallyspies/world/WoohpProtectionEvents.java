package com.totallyspies.world;

import com.totallyspies.TotallySpies;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.EntityMobGriefingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Protects the WOOHP Headquarters dimension from block breaking, griefing, and explosions.
 * Creative-mode players can still edit the HQ freely to customize or export structure templates.
 */
@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID)
public final class WoohpProtectionEvents {
    private WoohpProtectionEvents() {
    }

    private static boolean isWoohpDimension(Level level) {
        return level != null && level.dimension().equals(ModDimensions.WOOHP_LEVEL);
    }

    private static boolean isCreativePlayer(Entity entity) {
        return entity instanceof Player player && player.isCreative();
    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        Player player = event.getEntity();
        if (player != null && !player.isCreative() && isWoohpDimension(player.level())) {
            event.setNewSpeed(0.0F);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof Level level && isWoohpDimension(level)) {
            if (!isCreativePlayer(event.getPlayer())) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel() instanceof Level level && isWoohpDimension(level)) {
            if (!isCreativePlayer(event.getEntity())) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onExplosionDetonate(ExplosionEvent.Detonate event) {
        if (isWoohpDimension(event.getLevel())) {
            event.getAffectedBlocks().clear();
        }
    }

    @SubscribeEvent
    public static void onMobGriefing(EntityMobGriefingEvent event) {
        Entity entity = event.getEntity();
        if (entity != null && isWoohpDimension(entity.level())) {
            event.setResult(Event.Result.DENY);
        }
    }
}
