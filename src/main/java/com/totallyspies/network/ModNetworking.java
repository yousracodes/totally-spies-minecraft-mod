package com.totallyspies.network;

import com.totallyspies.TotallySpies;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ModNetworking {
    private static final String PROTOCOL_VERSION = "1";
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
    }
}
