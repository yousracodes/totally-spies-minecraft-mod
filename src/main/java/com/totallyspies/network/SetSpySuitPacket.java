package com.totallyspies.network;

import com.totallyspies.capability.AgentDataHelper;
import com.totallyspies.spy.ServerCustomOutfitStore;
import com.totallyspies.spy.SpyOutfit;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record SetSpySuitPacket(SpyOutfit outfit, int savePresetSlot, byte[] customPngBytes) {
    private static final byte[] EMPTY_BYTES = new byte[0];

    public SetSpySuitPacket(SpyOutfit outfit) {
        this(outfit, -1, EMPTY_BYTES);
    }

    public SetSpySuitPacket(SpyOutfit outfit, byte[] customPngBytes) {
        this(outfit, -1, customPngBytes == null ? EMPTY_BYTES : customPngBytes);
    }

    public SetSpySuitPacket(SpyOutfit outfit, int savePresetSlot) {
        this(outfit, savePresetSlot, EMPTY_BYTES);
    }

    public static void encode(SetSpySuitPacket packet, FriendlyByteBuf buffer) {
        packet.outfit.encode(buffer);
        buffer.writeVarInt(packet.savePresetSlot);
        byte[] bytes = packet.customPngBytes == null ? EMPTY_BYTES : packet.customPngBytes;
        if (bytes.length > SpyOutfit.MAX_CUSTOM_PNG_BYTES) {
            buffer.writeByteArray(EMPTY_BYTES);
        } else {
            buffer.writeByteArray(bytes);
        }
    }

    public static SetSpySuitPacket decode(FriendlyByteBuf buffer) {
        SpyOutfit outfit = SpyOutfit.decode(buffer);
        int presetSlot = buffer.readVarInt();
        byte[] bytes = buffer.readByteArray(SpyOutfit.MAX_CUSTOM_PNG_BYTES);
        return new SetSpySuitPacket(outfit, presetSlot, bytes);
    }

    public static void handle(SetSpySuitPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        ServerPlayer player = context.getSender();
        if (player != null) {
            SpyOutfit safeOutfit = packet.outfit == null ? SpyOutfit.EMPTY : packet.outfit;
            AgentDataHelper.get(player).ifPresent(agentData -> {
                if (packet.savePresetSlot >= 0 && packet.savePresetSlot < SpyOutfit.PRESET_COUNT) {
                    agentData.setOutfitPreset(packet.savePresetSlot, safeOutfit);
                    AgentDataSync.sync(player, agentData);
                } else {
                    if (safeOutfit.hasCustomLayer() && ServerCustomOutfitStore.isValid64x64Png(packet.customPngBytes)) {
                        ServerCustomOutfitStore.put(player.getUUID(), safeOutfit.customTextureId(), packet.customPngBytes);
                    } else if (!safeOutfit.hasCustomLayer()) {
                        ServerCustomOutfitStore.clear(player.getUUID());
                    }
                    agentData.setActiveOutfit(safeOutfit);
                    SpySuitSync.syncToTracking(player, safeOutfit, true);
                }
            });
        }
        context.setPacketHandled(true);
    }
}
