package com.totallyspies.network;

import com.totallyspies.capability.AgentRank;
import com.totallyspies.client.ClientAgentData;
import com.totallyspies.item.CompowderTheme;
import com.totallyspies.spy.SpyOutfit;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Supplier;

public record SyncAgentDataPacket(
        int level,
        int xp,
        int spyCredits,
        String rankName,
        String activeMissionId,
        int objectiveProgress,
        boolean missionComplete,
        Set<String> completedMissions,
        Set<String> unlockedGadgets,
        String compowderThemeId,
        boolean alertsMuted,
        boolean pendingJerryCall,
        boolean spyAgentEnabled,
        boolean hasReturnPoint,
        int teleportCooldownTicks,
        boolean hasWoohpHqPos,
        BlockPos woohpHqPos,
        SpyOutfit[] outfitPresets
) {
    public static void encode(SyncAgentDataPacket packet, FriendlyByteBuf buf) {
        buf.writeVarInt(packet.level);
        buf.writeVarInt(packet.xp);
        buf.writeVarInt(packet.spyCredits);
        buf.writeUtf(packet.rankName);
        buf.writeUtf(packet.activeMissionId);
        buf.writeVarInt(packet.objectiveProgress);
        buf.writeBoolean(packet.missionComplete);

        buf.writeVarInt(packet.completedMissions.size());
        for (String id : packet.completedMissions) {
            buf.writeUtf(id);
        }

        buf.writeVarInt(packet.unlockedGadgets.size());
        for (String id : packet.unlockedGadgets) {
            buf.writeUtf(id);
        }

        buf.writeUtf(packet.compowderThemeId);
        buf.writeBoolean(packet.alertsMuted);
        buf.writeBoolean(packet.pendingJerryCall);
        buf.writeBoolean(packet.spyAgentEnabled);
        buf.writeBoolean(packet.hasReturnPoint);
        buf.writeVarInt(packet.teleportCooldownTicks);
        buf.writeBoolean(packet.hasWoohpHqPos);
        if (packet.hasWoohpHqPos && packet.woohpHqPos != null) {
            buf.writeBlockPos(packet.woohpHqPos);
        }
        SpyOutfit[] presets = packet.outfitPresets;
        buf.writeVarInt(presets == null ? 0 : presets.length);
        if (presets != null) {
            for (SpyOutfit preset : presets) {
                (preset == null ? SpyOutfit.EMPTY : preset).encode(buf);
            }
        }
    }

    public static SyncAgentDataPacket decode(FriendlyByteBuf buf) {
        int level = buf.readVarInt();
        int xp = buf.readVarInt();
        int spyCredits = buf.readVarInt();
        String rankName = buf.readUtf();
        String activeMissionId = buf.readUtf();
        int objectiveProgress = buf.readVarInt();
        boolean missionComplete = buf.readBoolean();

        int completedCount = buf.readVarInt();
        Set<String> completedMissions = new LinkedHashSet<>();
        for (int i = 0; i < completedCount; i++) {
            completedMissions.add(buf.readUtf());
        }

        int gadgetCount = buf.readVarInt();
        Set<String> unlockedGadgets = new LinkedHashSet<>();
        for (int i = 0; i < gadgetCount; i++) {
            unlockedGadgets.add(buf.readUtf());
        }

        String themeId = buf.readUtf();
        boolean alertsMuted = buf.readBoolean();
        boolean pendingJerryCall = buf.readBoolean();
        boolean spyAgentEnabled = buf.readBoolean();
        boolean hasReturnPoint = buf.readBoolean();
        int teleportCooldownTicks = buf.readVarInt();
        boolean hasWoohpHqPos = buf.readBoolean();
        BlockPos woohpHqPos = hasWoohpHqPos ? buf.readBlockPos() : null;
        int presetCount = buf.readVarInt();
        SpyOutfit[] outfitPresets = new SpyOutfit[SpyOutfit.PRESET_COUNT];
        for (int i = 0; i < SpyOutfit.PRESET_COUNT; i++) {
            outfitPresets[i] = i < presetCount ? SpyOutfit.decode(buf) : SpyOutfit.defaultPreset(i);
        }
        for (int i = SpyOutfit.PRESET_COUNT; i < presetCount; i++) {
            SpyOutfit.decode(buf);
        }

        return new SyncAgentDataPacket(
                level, xp, spyCredits, rankName, activeMissionId, objectiveProgress, missionComplete,
                completedMissions, unlockedGadgets, themeId, alertsMuted, pendingJerryCall, spyAgentEnabled,
                hasReturnPoint, teleportCooldownTicks, hasWoohpHqPos, woohpHqPos, outfitPresets
        );
    }

    public static void handle(SyncAgentDataPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientAgentData.applySnapshot(
                packet.level,
                packet.xp,
                packet.spyCredits,
                AgentRank.bySerializedName(packet.rankName),
                packet.activeMissionId,
                packet.objectiveProgress,
                packet.missionComplete,
                packet.completedMissions,
                packet.unlockedGadgets,
                CompowderTheme.byId(packet.compowderThemeId),
                packet.alertsMuted,
                packet.pendingJerryCall,
                packet.spyAgentEnabled,
                packet.hasReturnPoint,
                packet.teleportCooldownTicks,
                packet.hasWoohpHqPos ? packet.woohpHqPos : null,
                packet.outfitPresets
        ));
        context.setPacketHandled(true);
    }
}
