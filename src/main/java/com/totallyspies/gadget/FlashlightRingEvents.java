package com.totallyspies.gadget;

import com.totallyspies.TotallySpies;
import com.totallyspies.block.FlashlightLightBlock;
import com.totallyspies.config.TotallySpiesConfig;
import com.totallyspies.item.FlashlightRingItem;
import com.totallyspies.item.HeadbandIlluminatorItem;
import com.totallyspies.registry.ModBlocks;
import com.totallyspies.submarine.SubmarineHeadlights;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Maintains a dynamic, invisible light block around players holding or wearing the Flashlight Ring
 * or the Headband Illuminator.
 */
@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID)
public final class FlashlightRingEvents {
    private static final Map<UUID, TrackedLight> TRACKED_LIGHTS = new HashMap<>();

    private FlashlightRingEvents() {
    }

    public static boolean isPositionTracked(ServerLevel level, BlockPos pos) {
        ResourceKey<Level> dimension = level.dimension();
        for (TrackedLight tracked : TRACKED_LIGHTS.values()) {
            if (tracked.dimension().equals(dimension) && tracked.pos().equals(pos)) {
                return true;
            }
        }
        return SubmarineHeadlights.isTracked(level, pos);
    }

    /** Removes a light block unless a player or submarine still uses it. */
    public static void removeUntrackedLight(ServerLevel level, BlockPos pos) {
        if (level.isLoaded(pos) && !isPositionTracked(level, pos)) {
            FlashlightLightBlock.removeLightBlock(level, pos, level.getBlockState(pos));
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }

        UUID playerId = player.getUUID();
        if (!TotallySpiesConfig.flashlightDynamicLight()
                || (!FlashlightRingItem.isLightActive(player) && !HeadbandIlluminatorItem.isLightActive(player))) {
            clearPlayerLight(player.server, playerId);
            return;
        }

        ServerLevel level = player.serverLevel();
        TrackedLight current = TRACKED_LIGHTS.get(playerId);

        // Keep existing light block until the player moves at least 2 blocks away (or switches dimension)
        // to avoid triggering two chunk light/mesh rebuilds on every single block boundary crossed.
        if (current != null && current.dimension().equals(level.dimension())) {
            double dx = player.getX() - (current.pos().getX() + 0.5D);
            double dy = player.getEyeY() - (current.pos().getY() + 0.5D);
            double dz = player.getZ() - (current.pos().getZ() + 0.5D);
            if (dx * dx + dy * dy + dz * dz < 4.0D) {
                if ((player.tickCount & 3) == 0) {
                    BlockState existing = level.getBlockState(current.pos());
                    if (!existing.is(ModBlocks.FLASHLIGHT_LIGHT.get())) {
                        placeLight(level, current.pos());
                    } else if (player.tickCount % 20 == 0) {
                        level.scheduleTick(current.pos(), ModBlocks.FLASHLIGHT_LIGHT.get(), FlashlightLightBlock.CLEANUP_CHECK_TICKS);
                    }
                }
                return;
            }
        }

        BlockPos targetPos = findLightPosition(level, player);
        if (targetPos == null) {
            clearPlayerLight(player.server, playerId);
            return;
        }

        if (current != null && current.dimension().equals(level.dimension()) && current.pos().equals(targetPos)) {
            BlockState existing = level.getBlockState(targetPos);
            if (!existing.is(ModBlocks.FLASHLIGHT_LIGHT.get())) {
                placeLight(level, targetPos);
            } else if (player.tickCount % 20 == 0) {
                level.scheduleTick(targetPos, ModBlocks.FLASHLIGHT_LIGHT.get(), FlashlightLightBlock.CLEANUP_CHECK_TICKS);
            }
            return;
        }

        clearPlayerLight(player.server, playerId);
        if (placeLight(level, targetPos)) {
            TRACKED_LIGHTS.put(playerId, new TrackedLight(level.dimension(), targetPos.immutable()));
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            clearPlayerLight(player.server, player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            clearPlayerLight(player.server, player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            clearPlayerLight(player.server, player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        MinecraftServer server = event.getServer();
        for (TrackedLight tracked : TRACKED_LIGHTS.values()) {
            removeLightAt(server, tracked);
        }
        TRACKED_LIGHTS.clear();
    }

    @Nullable
    private static BlockPos findLightPosition(ServerLevel level, ServerPlayer player) {
        BlockPos eyePos = BlockPos.containing(player.getX(), player.getEyeY(), player.getZ());
        if (canHostLight(level, eyePos)) {
            return eyePos;
        }

        BlockPos feetPos = player.blockPosition();
        if (!feetPos.equals(eyePos) && canHostLight(level, feetPos)) {
            return feetPos;
        }

        BlockPos abovePos = eyePos.above();
        if (canHostLight(level, abovePos)) {
            return abovePos;
        }

        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos sidePos = eyePos.relative(direction);
            if (canHostLight(level, sidePos)) {
                return sidePos;
            }
        }
        return null;
    }

    public static boolean canHostLight(ServerLevel level, BlockPos pos) {
        if (!level.isInWorldBounds(pos) || !level.isLoaded(pos)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        if (state.is(ModBlocks.FLASHLIGHT_LIGHT.get()) || state.isAir()) {
            return true;
        }
        return state.is(Blocks.WATER) && state.getFluidState().isSource();
    }

    public static boolean placeLight(ServerLevel level, BlockPos pos) {
        BlockState existing = level.getBlockState(pos);
        if (existing.is(ModBlocks.FLASHLIGHT_LIGHT.get())) {
            level.scheduleTick(pos, ModBlocks.FLASHLIGHT_LIGHT.get(), FlashlightLightBlock.CLEANUP_CHECK_TICKS);
            return true;
        }

        boolean waterlogged;
        if (existing.isAir()) {
            waterlogged = false;
        } else if (existing.is(Blocks.WATER) && existing.getFluidState().isSource()) {
            waterlogged = true;
        } else {
            return false;
        }

        BlockState lightState = ModBlocks.FLASHLIGHT_LIGHT.get()
                .defaultBlockState()
                .setValue(FlashlightLightBlock.WATERLOGGED, waterlogged);
        if (level.setBlock(pos, lightState, Block.UPDATE_CLIENTS)) {
            level.scheduleTick(pos, ModBlocks.FLASHLIGHT_LIGHT.get(), FlashlightLightBlock.CLEANUP_CHECK_TICKS);
            return true;
        }
        return false;
    }

    private static void clearPlayerLight(@Nullable MinecraftServer server, UUID playerId) {
        TrackedLight previous = TRACKED_LIGHTS.remove(playerId);
        if (previous == null || server == null) {
            return;
        }
        for (TrackedLight other : TRACKED_LIGHTS.values()) {
            if (other.dimension().equals(previous.dimension()) && other.pos().equals(previous.pos())) {
                return;
            }
        }
        removeLightAt(server, previous);
    }

    private static void removeLightAt(MinecraftServer server, TrackedLight tracked) {
        ServerLevel level = server.getLevel(tracked.dimension());
        if (level == null || !level.isLoaded(tracked.pos())) {
            return;
        }
        BlockState state = level.getBlockState(tracked.pos());
        if (state.is(ModBlocks.FLASHLIGHT_LIGHT.get())) {
            FlashlightLightBlock.removeLightBlock(level, tracked.pos(), state);
        }
    }

    private record TrackedLight(ResourceKey<Level> dimension, BlockPos pos) {
    }
}
