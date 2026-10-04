package com.totallyspies.world;

import com.totallyspies.TotallySpies;
import com.totallyspies.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID)
public final class WoohpIntroEvents {
    private static final String LETTER_RECEIVED_KEY = TotallySpies.MOD_ID + ".woohp_letter_received";

    private WoohpIntroEvents() {
    }

    @SubscribeEvent
    public static void playerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        ServerLevel overworld = player.getServer().getLevel(Level.OVERWORLD);
        if (overworld == null) {
            return;
        }

        WoohpWorldData data = WoohpWorldData.get(overworld);
        if (data.isGenerated()) {
            giveLetterIfNeeded(player);
        } else {
            giveLetterIfNeeded(player);
            WoohpLandmarkGenerator.ensureGenerated(player.getServer());
            player.sendSystemMessage(Component.literal("WOOHP is locating a safe headquarters site. Check your briefing letter shortly."));
        }
    }

    public static void giveLetterToOnlinePlayers(MinecraftServer server, BlockPos headquartersPos) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            giveLetterIfNeeded(player);
        }
    }

    public static void giveLetterIfNeeded(ServerPlayer player) {
        CompoundTag persistentData = player.getPersistentData();
        if (persistentData.getBoolean(LETTER_RECEIVED_KEY)) {
            return;
        }

        ItemStack letter = new ItemStack(ModItems.WOOHP_LETTER.get());
        if (!player.getInventory().add(letter)) {
            player.drop(letter, false);
        }

        persistentData.putBoolean(LETTER_RECEIVED_KEY, true);
        player.sendSystemMessage(Component.literal("A confidential WOOHP briefing has arrived."));
    }
}
