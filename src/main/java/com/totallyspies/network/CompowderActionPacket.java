package com.totallyspies.network;

import com.totallyspies.capability.AgentDataHelper;
import com.totallyspies.mission.Mission;
import com.totallyspies.mission.MissionRegistry;
import com.totallyspies.mission.MissionService;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.Optional;
import java.util.function.Supplier;

public record CompowderActionPacket(Action action) {
    public enum Action {
        OPEN_SYNC,
        ACCEPT_JERRY_MISSION,
        DECLINE_JERRY_CALL,
        TURN_IN_MISSION,
        ABANDON_MISSION,
        CYCLE_THEME,
        TOGGLE_MUTE
    }

    public static void encode(CompowderActionPacket packet, FriendlyByteBuf buf) {
        buf.writeEnum(packet.action);
    }

    public static CompowderActionPacket decode(FriendlyByteBuf buf) {
        return new CompowderActionPacket(buf.readEnum(Action.class));
    }

    public static void handle(CompowderActionPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        ServerPlayer player = context.getSender();
        if (player != null) {
            AgentDataHelper.get(player).ifPresent(data -> {
                switch (packet.action) {
                    case OPEN_SYNC -> {
                        if (!data.hasActiveMission() && MissionService.nextAvailableMission(data).isPresent() && !data.hasPendingJerryCall()) {
                            data.setPendingJerryCall(true);
                        }
                        AgentDataSync.sync(player, data);
                    }
                    case ACCEPT_JERRY_MISSION -> {
                        data.setPendingJerryCall(false);
                        if (!data.hasActiveMission()) {
                            Optional<Mission> next = MissionService.nextAvailableMission(data);
                            next.ifPresent(mission -> MissionService.assignMission(player, data, mission));
                        }
                        AgentDataSync.sync(player, data);
                    }
                    case DECLINE_JERRY_CALL -> {
                        data.setPendingJerryCall(false);
                        AgentDataSync.sync(player, data);
                    }
                    case TURN_IN_MISSION -> {
                        if (data.hasActiveMission() && data.getMissionState().isComplete()) {
                            Mission mission = MissionRegistry.get(data.getActiveMissionId()).orElse(null);
                            if (mission != null) {
                                MissionService.completeMission(player, data, mission);
                            }
                        }
                        data.setPendingJerryCall(false);
                        AgentDataSync.sync(player, data);
                    }
                    case ABANDON_MISSION -> {
                        if (data.hasActiveMission()) {
                            data.abandonActiveMission();
                            player.displayClientMessage(Component.literal("Mission abandoned.").withStyle(ChatFormatting.YELLOW), true);
                        }
                        AgentDataSync.sync(player, data);
                    }
                    case CYCLE_THEME -> {
                        data.setCompowderTheme(data.getCompowderTheme().next());
                        AgentDataSync.sync(player, data);
                    }
                    case TOGGLE_MUTE -> {
                        data.setAlertsMuted(!data.isAlertsMuted());
                        AgentDataSync.sync(player, data);
                    }
                }
            });
        }
        context.setPacketHandled(true);
    }
}
