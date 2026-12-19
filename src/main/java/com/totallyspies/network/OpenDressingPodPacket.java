package com.totallyspies.network;

import com.totallyspies.client.ClientHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record OpenDressingPodPacket(BlockPos controllerPos, Direction facing) {
    public static void encode(OpenDressingPodPacket packet, FriendlyByteBuf buf) {
        buf.writeBlockPos(packet.controllerPos);
        buf.writeEnum(packet.facing);
    }

    public static OpenDressingPodPacket decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        Direction facing = buf.readEnum(Direction.class);
        return new OpenDressingPodPacket(pos, facing);
    }

    public static void handle(OpenDressingPodPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientHooks.openDressingPodScreen(packet.controllerPos, packet.facing));
        context.setPacketHandled(true);
    }
}
