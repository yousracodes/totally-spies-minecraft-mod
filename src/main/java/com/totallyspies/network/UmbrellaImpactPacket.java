package com.totallyspies.network;

import com.totallyspies.client.AllWeatherUmbrellaRenderEvents;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Notifies nearby clients when an elemental hazard, projectile, explosion, or pulse
 * strikes an active All-Weather Umbrella barrier so a 3D ripple ring renders at the hit point.
 */
public final class UmbrellaImpactPacket {
    public static final byte KIND_PROJECTILE = 0;
    public static final byte KIND_FIRE = 1;
    public static final byte KIND_LIGHTNING = 2;
    public static final byte KIND_EXPLOSION = 3;
    public static final byte KIND_MOB = 4;
    public static final byte KIND_PULSE = 5;

    private final int holderEntityId;
    private final float dirX;
    private final float dirY;
    private final float dirZ;
    private final byte kind;

    public UmbrellaImpactPacket(int holderEntityId, float dirX, float dirY, float dirZ, byte kind) {
        this.holderEntityId = holderEntityId;
        this.dirX = dirX;
        this.dirY = dirY;
        this.dirZ = dirZ;
        this.kind = kind;
    }

    public static void encode(UmbrellaImpactPacket packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.holderEntityId);
        buffer.writeFloat(packet.dirX);
        buffer.writeFloat(packet.dirY);
        buffer.writeFloat(packet.dirZ);
        buffer.writeByte(packet.kind);
    }

    public static UmbrellaImpactPacket decode(FriendlyByteBuf buffer) {
        return new UmbrellaImpactPacket(
                buffer.readVarInt(),
                buffer.readFloat(),
                buffer.readFloat(),
                buffer.readFloat(),
                buffer.readByte()
        );
    }

    public static void handle(UmbrellaImpactPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(
                Dist.CLIENT,
                () -> () -> AllWeatherUmbrellaRenderEvents.recordImpact(
                        packet.holderEntityId,
                        packet.dirX,
                        packet.dirY,
                        packet.dirZ,
                        packet.kind
                )
        ));
        context.setPacketHandled(true);
    }
}
