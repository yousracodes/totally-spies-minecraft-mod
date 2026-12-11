package com.totallyspies.network;

import com.totallyspies.item.JetpackItem;
import com.totallyspies.movement.JetpackFlightHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public final class JetpackActionPacket {
    public static final int ACTION_OPEN_BACKPACK = 0;
    public static final int ACTION_TOGGLE_FLIGHT = 1;
    public static final int ACTION_THRUST_INPUT = 2;

    private final int action;
    private final boolean flag;
    private final float forward;
    private final float strafe;

    public JetpackActionPacket(int action, boolean flag) {
        this(action, flag, 0.0F, 0.0F);
    }

    public JetpackActionPacket(int action, boolean flag, float forward, float strafe) {
        this.action = action;
        this.flag = flag;
        this.forward = forward;
        this.strafe = strafe;
    }

    public static void encode(JetpackActionPacket packet, FriendlyByteBuf buf) {
        buf.writeByte(packet.action);
        buf.writeBoolean(packet.flag);
        if (packet.action == ACTION_THRUST_INPUT) {
            buf.writeFloat(packet.forward);
            buf.writeFloat(packet.strafe);
        }
    }

    public static JetpackActionPacket decode(FriendlyByteBuf buf) {
        int action = buf.readByte();
        boolean flag = buf.readBoolean();
        if (action == ACTION_THRUST_INPUT) {
            return new JetpackActionPacket(action, flag, buf.readFloat(), buf.readFloat());
        }
        return new JetpackActionPacket(action, flag);
    }

    public static void handle(JetpackActionPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        ServerPlayer player = context.getSender();
        if (player != null) {
            switch (packet.action) {
                case ACTION_OPEN_BACKPACK -> JetpackItem.openWornBackpack(player);
                case ACTION_TOGGLE_FLIGHT -> JetpackItem.toggleFlightMode(player);
                case ACTION_THRUST_INPUT -> JetpackFlightHandler.setThrustInput(
                        player, packet.flag, packet.forward, packet.strafe);
                default -> {
                }
            }
        }
        context.setPacketHandled(true);
    }
}
