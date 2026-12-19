package com.totallyspies.network;

import com.totallyspies.block.glam.GlamGadgetBlockEntity;
import com.totallyspies.block.glam.WoohpDressingPodBlock;
import com.totallyspies.spy.SpyOutfit;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Sent from DressingPodScreen when the player clicks Equip.
 * Starts the in-world sweeping holographic transformation inside the Mini WOOHP Dressing Pod.
 */
public record DressingPodActionPacket(BlockPos controllerPos, SpyOutfit outfit, byte[] customPngBytes) {
    private static final byte[] EMPTY_BYTES = new byte[0];

    public DressingPodActionPacket(BlockPos controllerPos, SpyOutfit outfit, byte[] customPngBytes) {
        this.controllerPos = controllerPos;
        this.outfit = outfit == null ? SpyOutfit.EMPTY : outfit;
        this.customPngBytes = customPngBytes == null ? EMPTY_BYTES : customPngBytes;
    }

    public static void encode(DressingPodActionPacket packet, FriendlyByteBuf buf) {
        buf.writeBlockPos(packet.controllerPos);
        packet.outfit.encode(buf);
        byte[] bytes = packet.customPngBytes;
        if (bytes.length > SpyOutfit.MAX_CUSTOM_PNG_BYTES) {
            buf.writeByteArray(EMPTY_BYTES);
        } else {
            buf.writeByteArray(bytes);
        }
    }

    public static DressingPodActionPacket decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        SpyOutfit outfit = SpyOutfit.decode(buf);
        byte[] bytes = buf.readByteArray(SpyOutfit.MAX_CUSTOM_PNG_BYTES);
        return new DressingPodActionPacket(pos, outfit, bytes);
    }

    public static void handle(DressingPodActionPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        ServerPlayer player = context.getSender();
        if (player != null) {
            Level level = player.level();
            if (level.isLoaded(packet.controllerPos)
                    && player.distanceToSqr(packet.controllerPos.getX() + 0.5D, packet.controllerPos.getY() + 0.5D, packet.controllerPos.getZ() + 0.5D) <= 64.0D
                    && level.getBlockState(packet.controllerPos).getBlock() instanceof WoohpDressingPodBlock
                    && level.getBlockEntity(packet.controllerPos) instanceof GlamGadgetBlockEntity be) {
                be.startTransformation(player, packet.outfit, packet.customPngBytes);
            }
        }
        context.setPacketHandled(true);
    }
}
