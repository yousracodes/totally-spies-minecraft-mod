package com.totallyspies.world;

import com.totallyspies.TotallySpies;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID)
public final class WoohpLandmarkGenerator {
    private static final int[] SEARCH_RADII = {500, 750, 1000, 1250, 1500, 2000, 2500, 3000};
    private static final int ATTEMPTS_PER_RADIUS = 28;
    private static final int SITE_RADIUS = 18;
    private static final int MAX_SLOPE = 5;
    private static final int ATTEMPTS_PER_TICK = 4;
    private static final int FALLBACK_DISTANCE = 4000;
    private static final Map<MinecraftServer, SearchState> SEARCHES = new IdentityHashMap<>();

    private WoohpLandmarkGenerator() {
    }

    @SubscribeEvent
    public static void serverStarted(ServerStartedEvent event) {
        scheduleGeneration(event.getServer());
    }

    @SubscribeEvent
    public static void serverStopped(ServerStoppedEvent event) {
        SEARCHES.remove(event.getServer());
    }

    @SubscribeEvent
    public static void serverTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        SearchState search = SEARCHES.get(event.getServer());
        if (search == null) {
            return;
        }

        if (search.step()) {
            SEARCHES.remove(event.getServer());
        }
    }

    public static Optional<BlockPos> ensureGenerated(MinecraftServer server) {
        ServerLevel overworld = server.getLevel(Level.OVERWORLD);
        if (overworld == null) {
            return Optional.empty();
        }

        WoohpWorldData data = WoohpWorldData.get(overworld);
        if (data.isGenerated()) {
            return Optional.of(data.getHeadquartersPos());
        }

        scheduleGeneration(server);
        return Optional.empty();
    }

    public static Optional<Integer> getSearchProgress(MinecraftServer server) {
        SearchState search = SEARCHES.get(server);
        if (search == null) {
            return Optional.empty();
        }
        return Optional.of(search.progressPercent());
    }

    private static void scheduleGeneration(MinecraftServer server) {
        ServerLevel overworld = server.getLevel(Level.OVERWORLD);
        if (overworld == null) {
            return;
        }

        WoohpWorldData data = WoohpWorldData.get(overworld);
        if (!data.isGenerated()) {
            SEARCHES.computeIfAbsent(server, ignored -> new SearchState(overworld, data));
        }
    }

    private static BlockPos findSafeSurface(ServerLevel level, int x, int z) {
        ChunkPos chunkPos = new ChunkPos(new BlockPos(x, 0, z));
        level.getChunk(chunkPos.x, chunkPos.z);

        int centerY = surfaceY(level, x, z);
        if (centerY <= level.getMinBuildHeight() || centerY + 5 >= level.getMaxBuildHeight()) {
            return null;
        }

        int minY = centerY;
        int maxY = centerY;
        for (int dx = -SITE_RADIUS; dx <= SITE_RADIUS; dx += 4) {
            for (int dz = -SITE_RADIUS; dz <= SITE_RADIUS; dz += 4) {
                int sampleX = x + dx;
                int sampleZ = z + dz;
                int y = surfaceY(level, sampleX, sampleZ);
                minY = Math.min(minY, y);
                maxY = Math.max(maxY, y);

                if (maxY - minY > MAX_SLOPE || !isSafeColumn(level, sampleX, y, sampleZ)) {
                    return null;
                }
            }
        }

        return new BlockPos(x, centerY, z);
    }

    private static BlockPos findFallbackSurface(ServerLevel level, BlockPos spawn) {
        int x = spawn.getX() + FALLBACK_DISTANCE;
        int z = spawn.getZ() + FALLBACK_DISTANCE;
        level.getChunk(new ChunkPos(new BlockPos(x, 0, z)).x, new ChunkPos(new BlockPos(x, 0, z)).z);

        int y = surfaceY(level, x, z);
        BlockPos surface = new BlockPos(x, y, z);
        if (isBadFluid(level.getBlockState(surface)) || isBadFluid(level.getBlockState(surface.above()))) {
            y = Math.max(level.getSeaLevel() + 8, y + 8);
        }
        return new BlockPos(x, y, z);
    }

    private static int surfaceY(ServerLevel level, int x, int z) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
    }

    private static boolean isSafeColumn(ServerLevel level, int x, int y, int z) {
        BlockPos surface = new BlockPos(x, y, z);
        BlockState surfaceState = level.getBlockState(surface);
        BlockState aboveState = level.getBlockState(surface.above());

        if (!surfaceState.getFluidState().isEmpty() || !aboveState.getFluidState().isEmpty()) {
            return false;
        }
        if (surfaceState.is(Blocks.LAVA) || surfaceState.is(Blocks.WATER) || surfaceState.is(Blocks.ICE)) {
            return false;
        }
        if (surfaceState.getFluidState().is(FluidTags.LAVA) || surfaceState.getFluidState().is(FluidTags.WATER)) {
            return false;
        }
        if (!aboveState.canBeReplaced()) {
            return false;
        }

        for (int dy = -1; dy <= 4; dy++) {
            if (looksPlayerMade(level.getBlockState(surface.above(dy)))) {
                return false;
            }
        }

        return true;
    }

    private static boolean isBadFluid(BlockState state) {
        return !state.getFluidState().isEmpty()
                || state.is(Blocks.LAVA)
                || state.is(Blocks.WATER)
                || state.getFluidState().is(FluidTags.LAVA)
                || state.getFluidState().is(FluidTags.WATER);
    }

    private static boolean looksPlayerMade(BlockState state) {
        Block block = state.getBlock();
        return state.hasBlockEntity()
                || block instanceof BarrelBlock
                || block instanceof BedBlock
                || block instanceof ChestBlock
                || block instanceof DoorBlock
                || block instanceof FenceBlock
                || block instanceof FenceGateBlock
                || block instanceof SignBlock
                || block instanceof TrapDoorBlock
                || block instanceof WallBlock
                || state.is(Blocks.CRAFTING_TABLE)
                || state.is(Blocks.FURNACE)
                || state.is(Blocks.BLAST_FURNACE)
                || state.is(Blocks.SMOKER)
                || state.is(Blocks.COBBLESTONE)
                || state.is(Blocks.STONE_BRICKS)
                || state.is(Blocks.BRICKS)
                || state.is(Blocks.GLASS)
                || state.is(Blocks.WHITE_WOOL);
    }

    private static final class SearchState {
        private final ServerLevel level;
        private final WoohpWorldData data;
        private final BlockPos spawn;
        private final Random random;
        private int radiusIndex;
        private int attempt;

        private SearchState(ServerLevel level, WoohpWorldData data) {
            this.level = level;
            this.data = data;
            this.spawn = level.getSharedSpawnPos();
            this.random = new Random(level.getSeed() ^ 0x574f4f48504cL);
        }

        private boolean step() {
            if (data.isGenerated()) {
                return true;
            }

            for (int i = 0; i < ATTEMPTS_PER_TICK; i++) {
                if (radiusIndex >= SEARCH_RADII.length) {
                    BlockPos fallback = findFallbackSurface(level, spawn);
                    WoohpHeadquartersBuilder.create(level, fallback);
                    data.markGenerated(fallback);
                    WoohpIntroEvents.giveLetterToOnlinePlayers(level.getServer(), fallback);
                    TotallySpies.LOGGER.warn("Generated WOOHP Headquarters at fallback location {}, {}, {}", fallback.getX(), fallback.getY(), fallback.getZ());
                    return true;
                }

                int radius = SEARCH_RADII[radiusIndex];
                double angle = (Math.PI * 2.0D * attempt / ATTEMPTS_PER_RADIUS) + random.nextDouble() * 0.25D;
                int x = spawn.getX() + (int) Math.round(Math.cos(angle) * radius);
                int z = spawn.getZ() + (int) Math.round(Math.sin(angle) * radius);
                BlockPos candidate = findSafeSurface(level, x, z);
                if (candidate != null) {
                    WoohpHeadquartersBuilder.create(level, candidate);
                    data.markGenerated(candidate);
                    WoohpIntroEvents.giveLetterToOnlinePlayers(level.getServer(), candidate);
                    TotallySpies.LOGGER.info("Generated WOOHP Headquarters at {}, {}, {}", candidate.getX(), candidate.getY(), candidate.getZ());
                    return true;
                }

                attempt++;
                if (attempt >= ATTEMPTS_PER_RADIUS) {
                    attempt = 0;
                    radiusIndex++;
                }
            }

            return false;
        }

        private int progressPercent() {
            int total = SEARCH_RADII.length * ATTEMPTS_PER_RADIUS;
            int completed = Math.min(total, radiusIndex * ATTEMPTS_PER_RADIUS + attempt);
            return Math.max(1, Math.min(99, completed * 100 / total));
        }
    }
}
