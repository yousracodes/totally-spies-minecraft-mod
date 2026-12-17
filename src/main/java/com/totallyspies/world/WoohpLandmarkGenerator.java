package com.totallyspies.world;

import com.totallyspies.TotallySpies;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Optional;

/**
 * Ensures the single unique WOOHP Headquarters exists in the dedicated totallyspies:woohp dimension.
 */
@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID)
public final class WoohpLandmarkGenerator {
    private WoohpLandmarkGenerator() {
    }

    @SubscribeEvent
    public static void serverStarted(ServerStartedEvent event) {
        ensureGenerated(event.getServer());
    }

    public static Optional<BlockPos> ensureGenerated(MinecraftServer server) {
        if (server == null) {
            return Optional.empty();
        }
        ServerLevel overworld = server.getLevel(Level.OVERWORLD);
        ServerLevel woohpLevel = server.getLevel(ModDimensions.WOOHP_LEVEL);
        if (overworld == null || woohpLevel == null) {
            return Optional.empty();
        }

        WoohpWorldData data = WoohpWorldData.get(overworld);
        boolean wasGenerated = data.isGenerated();
        if (wasGenerated
                && data.getHeadquartersPos().equals(WoohpHeadquartersBuilder.HQ_ORIGIN)
                && data.getHqVersion() >= WoohpHeadquartersBuilder.CURRENT_HQ_VERSION) {
            return Optional.of(data.getHeadquartersPos());
        }

        WoohpHeadquartersBuilder.create(woohpLevel, WoohpHeadquartersBuilder.HQ_ORIGIN);
        data.markGenerated(WoohpHeadquartersBuilder.HQ_ORIGIN, WoohpHeadquartersBuilder.CURRENT_HQ_VERSION);
        if (wasGenerated) {
            TotallySpies.LOGGER.info("Upgraded existing WOOHP Headquarters to version {}", WoohpHeadquartersBuilder.CURRENT_HQ_VERSION);
        } else {
            WoohpIntroEvents.giveLetterToOnlinePlayers(server, WoohpHeadquartersBuilder.HQ_ORIGIN);
        }
        return Optional.of(WoohpHeadquartersBuilder.HQ_ORIGIN);
    }

    public static Optional<BlockPos> forceRebuild(MinecraftServer server) {
        if (server == null) {
            return Optional.empty();
        }
        ServerLevel overworld = server.getLevel(Level.OVERWORLD);
        ServerLevel woohpLevel = server.getLevel(ModDimensions.WOOHP_LEVEL);
        if (overworld == null || woohpLevel == null) {
            return Optional.empty();
        }
        WoohpHeadquartersBuilder.create(woohpLevel, WoohpHeadquartersBuilder.HQ_ORIGIN);
        WoohpWorldData.get(overworld).markGenerated(WoohpHeadquartersBuilder.HQ_ORIGIN, WoohpHeadquartersBuilder.CURRENT_HQ_VERSION);
        return Optional.of(WoohpHeadquartersBuilder.HQ_ORIGIN);
    }

    public static Optional<Integer> getSearchProgress(MinecraftServer server) {
        return Optional.of(100);
    }
}
