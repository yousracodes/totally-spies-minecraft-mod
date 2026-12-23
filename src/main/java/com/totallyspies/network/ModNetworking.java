package com.totallyspies.network;

import com.totallyspies.TotallySpies;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ModNetworking {
    private static final String PROTOCOL_VERSION = "16";
    public static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(new ResourceLocation(TotallySpies.MOD_ID, "main"))
            .networkProtocolVersion(() -> PROTOCOL_VERSION)
            .clientAcceptedVersions(PROTOCOL_VERSION::equals)
            .serverAcceptedVersions(PROTOCOL_VERSION::equals)
            .simpleChannel();

    private static int packetId;

    private ModNetworking() {
    }

    public static void register() {
        CHANNEL.messageBuilder(SetSpySuitPacket.class, packetId++)
                .encoder(SetSpySuitPacket::encode)
                .decoder(SetSpySuitPacket::decode)
                .consumerMainThread(SetSpySuitPacket::handle)
                .add();

        CHANNEL.messageBuilder(SyncSpySuitPacket.class, packetId++)
                .encoder(SyncSpySuitPacket::encode)
                .decoder(SyncSpySuitPacket::decode)
                .consumerMainThread(SyncSpySuitPacket::handle)
                .add();

        CHANNEL.messageBuilder(SuctionBootsInputPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SuctionBootsInputPacket::encode)
                .decoder(SuctionBootsInputPacket::decode)
                .consumerMainThread(SuctionBootsInputPacket::handle)
                .add();

        CHANNEL.messageBuilder(SyncSuctionBootsPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncSuctionBootsPacket::encode)
                .decoder(SyncSuctionBootsPacket::decode)
                .consumerMainThread(SyncSuctionBootsPacket::handle)
                .add();

        CHANNEL.messageBuilder(HoverboardInputPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(HoverboardInputPacket::encode)
                .decoder(HoverboardInputPacket::decode)
                .consumerMainThread(HoverboardInputPacket::handle)
                .add();

        CHANNEL.messageBuilder(LaunchIronFistPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(LaunchIronFistPacket::encode)
                .decoder(LaunchIronFistPacket::decode)
                .consumerMainThread(LaunchIronFistPacket::handle)
                .add();

        CHANNEL.messageBuilder(JetpackActionPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(JetpackActionPacket::encode)
                .decoder(JetpackActionPacket::decode)
                .consumerMainThread(JetpackActionPacket::handle)
                .add();

        CHANNEL.messageBuilder(SyncJetpackStatePacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncJetpackStatePacket::encode)
                .decoder(SyncJetpackStatePacket::decode)
                .consumerMainThread(SyncJetpackStatePacket::handle)
                .add();

        CHANNEL.messageBuilder(SyncAgentDataPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncAgentDataPacket::encode)
                .decoder(SyncAgentDataPacket::decode)
                .consumerMainThread(SyncAgentDataPacket::handle)
                .add();

        CHANNEL.messageBuilder(CompowderActionPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(CompowderActionPacket::encode)
                .decoder(CompowderActionPacket::decode)
                .consumerMainThread(CompowderActionPacket::handle)
                .add();

        CHANNEL.messageBuilder(WoohpTeleportPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(WoohpTeleportPacket::encode)
                .decoder(WoohpTeleportPacket::decode)
                .consumerMainThread(WoohpTeleportPacket::handle)
                .add();

        CHANNEL.messageBuilder(WoohpElevatorActionPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(WoohpElevatorActionPacket::encode)
                .decoder(WoohpElevatorActionPacket::decode)
                .consumerMainThread(WoohpElevatorActionPacket::handle)
                .add();

        CHANNEL.messageBuilder(WoohpElevatorRideSyncPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(WoohpElevatorRideSyncPacket::encode)
                .decoder(WoohpElevatorRideSyncPacket::decode)
                .consumerMainThread(WoohpElevatorRideSyncPacket::handle)
                .add();

        CHANNEL.messageBuilder(OpenJerryBriefingPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(OpenJerryBriefingPacket::encode)
                .decoder(OpenJerryBriefingPacket::decode)
                .consumerMainThread(OpenJerryBriefingPacket::handle)
                .add();

        CHANNEL.messageBuilder(JerryActionPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(JerryActionPacket::encode)
                .decoder(JerryActionPacket::decode)
                .consumerMainThread(JerryActionPacket::handle)
                .add();

        CHANNEL.messageBuilder(SendCompowderMessagePacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SendCompowderMessagePacket::encode)
                .decoder(SendCompowderMessagePacket::decode)
                .consumerMainThread(SendCompowderMessagePacket::handle)
                .add();

        CHANNEL.messageBuilder(ReceiveCompowderMessagePacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ReceiveCompowderMessagePacket::encode)
                .decoder(ReceiveCompowderMessagePacket::decode)
                .consumerMainThread(ReceiveCompowderMessagePacket::handle)
                .add();

        CHANNEL.messageBuilder(SyncTrackersPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncTrackersPacket::encode)
                .decoder(SyncTrackersPacket::decode)
                .consumerMainThread(SyncTrackersPacket::handle)
                .add();

        CHANNEL.messageBuilder(TrackerActionPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(TrackerActionPacket::encode)
                .decoder(TrackerActionPacket::decode)
                .consumerMainThread(TrackerActionPacket::handle)
                .add();

        CHANNEL.messageBuilder(ProjectHologramPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ProjectHologramPacket::encode)
                .decoder(ProjectHologramPacket::decode)
                .consumerMainThread(ProjectHologramPacket::handle)
                .add();

        CHANNEL.messageBuilder(UmbrellaImpactPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(UmbrellaImpactPacket::encode)
                .decoder(UmbrellaImpactPacket::decode)
                .consumerMainThread(UmbrellaImpactPacket::handle)
                .add();

        CHANNEL.messageBuilder(UseWheelGadgetPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(UseWheelGadgetPacket::encode)
                .decoder(UseWheelGadgetPacket::decode)
                .consumerMainThread(UseWheelGadgetPacket::handle)
                .add();

        CHANNEL.messageBuilder(SyncMegaFogConcealmentPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncMegaFogConcealmentPacket::encode)
                .decoder(SyncMegaFogConcealmentPacket::decode)
                .consumerMainThread(SyncMegaFogConcealmentPacket::handle)
                .add();

        CHANNEL.messageBuilder(OpenDressingPodPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(OpenDressingPodPacket::encode)
                .decoder(OpenDressingPodPacket::decode)
                .consumerMainThread(OpenDressingPodPacket::handle)
                .add();

        CHANNEL.messageBuilder(DressingPodActionPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(DressingPodActionPacket::encode)
                .decoder(DressingPodActionPacket::decode)
                .consumerMainThread(DressingPodActionPacket::handle)
                .add();

        CHANNEL.messageBuilder(WoohpCraftingActionPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(WoohpCraftingActionPacket::encode)
                .decoder(WoohpCraftingActionPacket::decode)
                .consumerMainThread(WoohpCraftingActionPacket::handle)
                .add();

        CHANNEL.messageBuilder(HairbrushGrappleInputPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(HairbrushGrappleInputPacket::encode)
                .decoder(HairbrushGrappleInputPacket::decode)
                .consumerMainThread(HairbrushGrappleInputPacket::handle)
                .add();

    }
}
