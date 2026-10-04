package com.totallyspies.network;

import com.totallyspies.capability.AgentDataHelper;
import com.totallyspies.spy.SpySuit;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record SetSpySuitPacket(String suitId) {
    public static void encode(SetSpySuitPacket packet, FriendlyByteBuf buffer) {
        buffer.writeUtf(packet.suitId);
    }

    public static SetSpySuitPacket decode(FriendlyByteBuf buffer) {
        return new SetSpySuitPacket(buffer.readUtf());
    }

    public static void handle(SetSpySuitPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        ServerPlayer player = context.getSender();
        if (player != null) {
            SpySuit suit = SpySuit.byId(packet.suitId);
            AgentDataHelper.get(player).ifPresent(agentData -> {
                agentData.setActiveSpySuit(suit);
                SpySuitSync.syncToTracking(player, suit);
            });
        }
        context.setPacketHandled(true);
    }
}
