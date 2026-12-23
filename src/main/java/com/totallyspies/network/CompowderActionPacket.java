package com.totallyspies.network;

import com.totallyspies.capability.AgentDataHelper;
import com.totallyspies.mission.Mission;
import com.totallyspies.mission.MissionRegistry;
import com.totallyspies.mission.MissionService;
import com.totallyspies.tracker.TrackerEvents;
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
        TOGGLE_MUTE,
        TOGGLE_SPY_DUTY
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
                        if (data.isSpyAgentEnabled()
                                && !data.hasActiveMission()
                                && MissionService.nextAvailableMission(data).isPresent()
                                && !data.hasPendingJerryCall()) {
                            data.setPendingJerryCall(true);
                        } else if (!data.isSpyAgentEnabled()) {
                            data.setPendingJerryCall(false);
                        }
                        AgentDataSync.sync(player, data);
                        TrackerEvents.syncToPlayer(player);
                    }
                    case ACCEPT_JERRY_MISSION -> {
                        data.setPendingJerryCall(false);
                        if (!data.isSpyAgentEnabled()) {
                            player.displayClientMessage(Component.literal("You are on Vacation Mode! Switch to On Duty in your Compowder to accept missions.")
                                    .withStyle(ChatFormatting.YELLOW), true);
                            AgentDataSync.sync(player, data);
                        TrackerEvents.syncToPlayer(player);
                            break;
                        }
                        if (!data.hasActiveMission()) {
                            Optional<Mission> next = MissionService.nextAvailableMission(data);
                            next.ifPresent(mission -> MissionService.assignMission(player, data, mission));
                        }
                        AgentDataSync.sync(player, data);
                        TrackerEvents.syncToPlayer(player);
                    }
                    case DECLINE_JERRY_CALL -> {
                        MissionService.declineOfferedMission(data);
                        player.displayClientMessage(Component.literal("Jerry: Understood, agent. I'll prepare a different assignment next time!")
                                .withStyle(ChatFormatting.YELLOW), true);
                        AgentDataSync.sync(player, data);
                        TrackerEvents.syncToPlayer(player);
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
                        TrackerEvents.syncToPlayer(player);
                    }
                    case ABANDON_MISSION -> {
                        if (data.hasActiveMission()) {
                            data.abandonActiveMission();
                            player.displayClientMessage(Component.literal("Mission abandoned.").withStyle(ChatFormatting.YELLOW), true);
                        }
                        AgentDataSync.sync(player, data);
                        TrackerEvents.syncToPlayer(player);
                    }
                    case CYCLE_THEME -> {
                        data.setCompowderTheme(data.getCompowderTheme().next());
                        AgentDataSync.sync(player, data);
                        TrackerEvents.syncToPlayer(player);
                    }
                    case TOGGLE_MUTE -> {
                        data.setAlertsMuted(!data.isAlertsMuted());
                        AgentDataSync.sync(player, data);
                        TrackerEvents.syncToPlayer(player);
                    }
                    case TOGGLE_SPY_DUTY -> {
                        boolean enabled = !data.isSpyAgentEnabled();
                        data.setSpyAgentEnabled(enabled);
                        if (!enabled) {
                            data.setPendingJerryCall(false);
                            player.displayClientMessage(Component.literal("Vacation Mode ON — WOOHP missions & surprise WOOHPing paused.")
                                    .withStyle(ChatFormatting.GOLD), true);
                        } else {
                            if (!data.hasActiveMission() && MissionService.nextAvailableMission(data).isPresent()) {
                                data.setPendingJerryCall(true);
                            }
                            player.displayClientMessage(Component.literal("Spy Agent Mode ON — Back on WOOHP duty!")
                                    .withStyle(ChatFormatting.AQUA), true);
                        }
                        AgentDataSync.sync(player, data);
                        TrackerEvents.syncToPlayer(player);
                    }
                }
            });
        }
        context.setPacketHandled(true);
    }
}
