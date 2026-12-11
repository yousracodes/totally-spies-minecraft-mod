package com.totallyspies.network;

import com.totallyspies.TotallySpies;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ModNetworking {
    private static final String PROTOCOL_VERSION = "5";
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

    }
}
