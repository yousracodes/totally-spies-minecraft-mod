package com.totallyspies.network;

import com.totallyspies.capability.AgentDataHelper;
import com.totallyspies.mission.Mission;
import com.totallyspies.mission.MissionRegistry;
import com.totallyspies.mission.MissionService;
import com.totallyspies.mission.WoohpSupplyShop;
import com.totallyspies.world.WoohpTeleportService;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.Optional;
import java.util.function.Supplier;

public record JerryActionPacket(Action action, String targetId) {
    public enum Action {
        ACCEPT_CONTRACT,
        TURN_IN_CONTRACT,
        ABANDON_CONTRACT,
        REROLL_CONTRACTS,
        BUY_OFFER,
        TELEPORT_RETURN,
        MEDBAY_RESTORE
    }

    public JerryActionPacket(Action action) {
        this(action, "");
    }

    public static void encode(JerryActionPacket packet, FriendlyByteBuf buf) {
        buf.writeEnum(packet.action);
        buf.writeUtf(packet.targetId == null ? "" : packet.targetId, 128);
    }

    public static JerryActionPacket decode(FriendlyByteBuf buf) {
        return new JerryActionPacket(buf.readEnum(Action.class), buf.readUtf(128));
    }

    public static void handle(JerryActionPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        ServerPlayer player = context.getSender();
        if (player != null) {
            AgentDataHelper.get(player).ifPresent(data -> {
                switch (packet.action) {
                    case ACCEPT_CONTRACT -> {
                        Optional<Mission> missionOpt = MissionRegistry.get(packet.targetId);
                        if (missionOpt.isEmpty()) {
                            return;
                        }
                        if (data.hasActiveMission()) {
                            data.abandonActiveMission();
                        }
                        MissionService.assignMission(player, data, missionOpt.get());
                        player.level().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7F, 1.3F);
                    }
                    case TURN_IN_CONTRACT -> {
                        if (data.hasActiveMission() && data.getMissionState().isComplete()) {
                            MissionRegistry.get(data.getActiveMissionId())
                                    .ifPresent(mission -> MissionService.completeMission(player, data, mission));
                            player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7F, 1.2F);
                        }
                        AgentDataSync.sync(player, data);
                    }
                    case ABANDON_CONTRACT -> {
                        if (data.hasActiveMission()) {
                            data.abandonActiveMission();
                            player.displayClientMessage(Component.literal("Contract abandoned.").withStyle(ChatFormatting.YELLOW), true);
                        }
                        AgentDataSync.sync(player, data);
                    }
                    case REROLL_CONTRACTS -> {
                        MissionService.rerollBoardMissions(data);
                        player.level().playSound(null, player.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.7F, 1.35F);
                        player.displayClientMessage(Component.literal("Jerry: Fresh WOOHP contracts uploaded to your Mission Board!")
                                .withStyle(ChatFormatting.AQUA), true);
                        AgentDataSync.sync(player, data);
                    }
                    case BUY_OFFER -> {
                        Optional<WoohpSupplyShop.Offer> offerOpt = WoohpSupplyShop.byId(packet.targetId);
                        if (offerOpt.isEmpty()) {
                            return;
                        }
                        WoohpSupplyShop.Offer offer = offerOpt.get();
                        if (!data.spendSpyCredits(offer.costCredits())) {
                            player.displayClientMessage(Component.literal("Not enough Spy Credits! Need " + offer.costCredits() + ".")
                                    .withStyle(ChatFormatting.RED), true);
                            AgentDataSync.sync(player, data);
                            return;
                        }
                        ItemStack stack = offer.createStack();
                        if (!player.getInventory().add(stack)) {
                            player.drop(stack, false);
                        }
                        player.level().playSound(null, player.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.8F, 1.2F);
                        player.displayClientMessage(Component.literal("WOOHP Requisition delivered: " + offer.displayName() + " (-" + offer.costCredits() + " Credits)")
                                .withStyle(ChatFormatting.GREEN), true);
                        AgentDataSync.sync(player, data);
                    }
                    case TELEPORT_RETURN -> WoohpTeleportService.executeTeleport(player, false);
                    case MEDBAY_RESTORE -> {
                        player.setHealth(player.getMaxHealth());
                        player.getFoodData().setFoodLevel(20);
                        player.getFoodData().setSaturation(12.0F);
                        player.clearFire();
                        player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.5F, 1.5F);
                        player.displayClientMessage(Component.literal("Jerry: WOOHP Med-Bay restored you to peak condition!")
                                .withStyle(ChatFormatting.GREEN), true);
                    }
                }
            });
        }
        context.setPacketHandled(true);
    }
}
