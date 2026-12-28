package com.totallyspies.world;

import com.totallyspies.TotallySpies;
import com.totallyspies.blockentity.CompowderBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.EntityMobGriefingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.Set;

/**
 * Protects the WOOHP Headquarters dimension and WOOHP HQ blocks from block breaking,
 * gadget destruction (Laser Lipstick, Butterfly Laser, Sonic Boombox, Butterfly Bomb, etc.),
 * griefing, and explosions.
 * Creative-mode players can still manually edit the HQ by hand to customize or export templates.
 */
@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID)
public final class WoohpProtectionEvents {
    private static final Set<String> PROTECTED_HQ_PATHS = Set.of(
            "mission_terminal",
            "gadget_workbench",
            "training_console",
            "trophy_pedestal",
            "gladis_terminal"
    );

    private static final Set<String> PLACEABLE_GADGET_PATHS = Set.of(
            "compowder",
            "laser_lipstick",
            "freeze_spray",
            "instant_highly_concentrated_mega_fog_spray",
            "jetpack_backpack",
            "tracking_device",
            "butterfly_barrette_bomb",
            "gadget_display"
    );

    private WoohpProtectionEvents() {
    }

    public static boolean isWoohpDimension(@Nullable Level level) {
        return level != null && level.dimension().equals(ModDimensions.WOOHP_LEVEL);
    }

    public static boolean isWoohpBlock(BlockState state) {
        if (state == null || state.isAir()) {
            return false;
        }
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        if (id == null || !TotallySpies.MOD_ID.equals(id.getNamespace())) {
            return false;
        }
        String path = id.getPath();
        return path.startsWith("woohp_") || PROTECTED_HQ_PATHS.contains(path);
    }

    public static boolean isPlaceableGadgetBlock(BlockState state) {
        if (state == null || state.isAir()) {
            return false;
        }
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        return id != null && TotallySpies.MOD_ID.equals(id.getNamespace())
                && PLACEABLE_GADGET_PATHS.contains(id.getPath());
    }

    public static void markPlayerPlaced(@Nullable Level level, BlockPos pos) {
        if (level instanceof ServerLevel serverLevel && isWoohpDimension(serverLevel)) {
            WoohpWorldData.get(serverLevel).markPlayerPlaced(pos);
        }
    }

    public static void clearPlayerPlaced(@Nullable Level level, BlockPos pos) {
        if (level instanceof ServerLevel serverLevel && isWoohpDimension(serverLevel)) {
            WoohpWorldData.get(serverLevel).clearPlayerPlaced(pos);
        }
    }

    public static boolean isPlayerPlacedInWoohp(@Nullable Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel serverLevel) || !isWoohpDimension(serverLevel)) {
            return false;
        }
        if (WoohpWorldData.get(serverLevel).isPlayerPlaced(pos)) {
            return true;
        }
        // Fallback for player Compowders already placed in WOOHP before tracking was added
        return serverLevel.getBlockEntity(pos) instanceof CompowderBlockEntity be && be.hasFrequency();
    }

    /**
     * Returns true if the block at {@code pos} must never be destroyed or altered by any gadget/item
     * (Laser Lipstick, Butterfly Laser Pendant, Sonic Disintegrator Boombox, Butterfly Barrette Bomb,
     * Freeze Spray, Turbo Shovel, Drill Heel Boots, etc.).
     */
    public static boolean isProtectedFromGadgets(@Nullable Level level, BlockPos pos, @Nullable Entity actor) {
        if (level == null) {
            return false;
        }
        if (isWoohpDimension(level)) {
            return true;
        }
        return isWoohpBlock(level.getBlockState(pos));
    }

    private static boolean isCreativePlayer(Entity entity) {
        return entity instanceof Player player && player.isCreative();
    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        Player player = event.getEntity();
        if (player == null || player.isCreative() || !isWoohpDimension(player.level())) {
            return;
        }
        Level level = player.level();
        BlockPos pos = event.getPosition().orElse(null);
        if (level.isClientSide) {
            // Let the client mine placeable gadget blocks; the server verifies player ownership on break
            if (isPlaceableGadgetBlock(event.getState())) {
                return;
            }
        } else if (pos != null && isPlayerPlacedInWoohp(level, pos)) {
            return;
        }
        event.setNewSpeed(0.0F);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof Level level && isWoohpDimension(level)) {
            BlockPos pos = event.getPos();
            if (isPlayerPlacedInWoohp(level, pos)) {
                if (level instanceof ServerLevel serverLevel) {
                    WoohpWorldData.get(serverLevel).clearPlayerPlaced(pos);
                }
                return;
            }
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
        Level level = event.getLevel();
        if (isWoohpDimension(level)) {
            event.getAffectedBlocks().clear();
            return;
        }
        event.getAffectedBlocks().removeIf(pos -> isWoohpBlock(level.getBlockState(pos)));
    }

    @SubscribeEvent
    public static void onMobGriefing(EntityMobGriefingEvent event) {
        Entity entity = event.getEntity();
        if (entity != null && isWoohpDimension(entity.level())) {
            event.setResult(Event.Result.DENY);
        }
    }
}
