package com.totallyspies.network;

import com.totallyspies.client.ClientCustomOutfitManager;
import com.totallyspies.client.ClientSpySuitData;
import com.totallyspies.spy.SpyOutfit;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

public record SyncSpySuitPacket(UUID playerId, SpyOutfit outfit, boolean animate, byte[] customPngBytes) {
    private static final byte[] EMPTY_BYTES = new byte[0];

    public static void encode(SyncSpySuitPacket packet, FriendlyByteBuf buffer) {
        buffer.writeUUID(packet.playerId);
        packet.outfit.encode(buffer);
        buffer.writeBoolean(packet.animate);
        byte[] bytes = packet.customPngBytes == null ? EMPTY_BYTES : packet.customPngBytes;
        if (bytes.length > SpyOutfit.MAX_CUSTOM_PNG_BYTES) {
            buffer.writeByteArray(EMPTY_BYTES);
        } else {
            buffer.writeByteArray(bytes);
        }
    }

    public static SyncSpySuitPacket decode(FriendlyByteBuf buffer) {
        UUID playerId = buffer.readUUID();
        SpyOutfit outfit = SpyOutfit.decode(buffer);
        boolean animate = buffer.readBoolean();
        byte[] bytes = buffer.readByteArray(SpyOutfit.MAX_CUSTOM_PNG_BYTES);
        return new SyncSpySuitPacket(playerId, outfit, animate, bytes);
    }

    public static void handle(SyncSpySuitPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            if (packet.outfit.hasCustomLayer()) {
                if (packet.customPngBytes != null && packet.customPngBytes.length > 0) {
                    ClientCustomOutfitManager.registerRemoteTexture(packet.playerId, packet.outfit.customTextureId(), packet.customPngBytes);
                }
            } else {
                ClientCustomOutfitManager.registerRemoteTexture(packet.playerId, "", EMPTY_BYTES);
            }
            ClientSpySuitData.setOutfit(packet.playerId, packet.outfit, packet.animate);
        }));
        context.setPacketHandled(true);
    }
}
