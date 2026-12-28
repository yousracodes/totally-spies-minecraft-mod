package com.totallyspies.submarine;

import com.totallyspies.submarine.math.Box;
import com.totallyspies.submarine.math.SubFrame;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/** Three small packets. Everything the client sends is re-validated on the server. */
public final class SubmarineNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(SubmarineModule.MODID, "submarine"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private SubmarineNetwork() {}

    static void register() {
        int id = 0;
        CHANNEL.registerMessage(id++, PilotInputPacket.class, PilotInputPacket::encode, PilotInputPacket::decode,
                PilotInputPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, PartActionPacket.class, PartActionPacket::encode, PartActionPacket::decode,
                PartActionPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, PlaceLocalPacket.class, PlaceLocalPacket::encode, PlaceLocalPacket::decode,
                PlaceLocalPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    /** Pilot key state. Sent only when it changes (plus an edge bit for the headlight toggle). */
    public record PilotInputPacket(int entityId, byte bits) {
        void encode(FriendlyByteBuf b) { b.writeVarInt(entityId); b.writeByte(bits); }
        static PilotInputPacket decode(FriendlyByteBuf b) { return new PilotInputPacket(b.readVarInt(), b.readByte()); }
        void handle(Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer sender = ctx.get().getSender();
            ctx.get().enqueueWork(() -> {
                if (sender == null) return;
                Entity e = sender.level().getEntity(entityId);
                // only the player actually sitting in the pilot chair of this hull may steer it
                if (e instanceof SubmarineEntity sub && sub.isAlive() && sub.isPilot(sender)) sub.setPilotInput(sender, bits & 0xFF);
            });
            ctx.get().setPacketHandled(true);
        }
    }

    /** Use or attack on a hull part found by the client's local-space raycast. part = -1 means bare hull. */
    public record PartActionPacket(int entityId, byte part, boolean attack) {
        void encode(FriendlyByteBuf b) { b.writeVarInt(entityId); b.writeByte(part); b.writeBoolean(attack); }
        static PartActionPacket decode(FriendlyByteBuf b) { return new PartActionPacket(b.readVarInt(), b.readByte(), b.readBoolean()); }
        void handle(Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer sender = ctx.get().getSender();
            ctx.get().enqueueWork(() -> {
                if (sender == null || sender.isSpectator()) return;
                Entity e = sender.level().getEntity(entityId);
                if (!(e instanceof SubmarineEntity sub) || !sub.isAlive()) return;
                List<HullShape.Part> parts = sub.shape().parts;
                if (part < -1 || part >= parts.size()) return;
                SubFrame f = sub.frame();
                Box target = part >= 0 ? parts.get(part).box() : sub.shape().extent;
                // reach check in local space, with slack for the client's interpolation lag on a moving hull
                double ex = f.localX(sender.getX(), sender.getZ()), ey = f.localY(sender.getEyeY()), ez = f.localZ(sender.getX(), sender.getZ());
                double dx = Math.max(Math.max(target.minX - ex, 0), ex - target.maxX);
                double dy = Math.max(Math.max(target.minY - ey, 0), ey - target.maxY);
                double dz = Math.max(Math.max(target.minZ - ez, 0), ez - target.maxZ);
                double slack = 1.5 + sub.serverSpeed() * 4;
                if (Math.sqrt(dx * dx + dy * dy + dz * dz) > sender.getBlockReach() + slack) return;
                if (attack) {
                    boolean inside = sender.getVehicle() == sub || sub.feetInside(f, sender);
                    if (inside) return;   // the hull can't be broken from inside
                    if (sender.isShiftKeyDown()) {
                        sub.destroy(true);
                        return;
                    }
                    float dmg = (float) sender.getAttributeValue(Attributes.ATTACK_DAMAGE) * sender.getAttackStrengthScale(0.5F);
                    sender.resetAttackStrengthTicker();
                    sub.hurt(sender.damageSources().playerAttack(sender), Math.max(1F, dmg));
                } else if (part >= 0) {
                    sub.interactPart(sender, parts.get(part));
                } else {
                    sub.interactHull(sender);
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    /** Server -> client: "stand at this LOCAL position of hull #id". The client resolves it against its own
     *  interpolated copy of the hull, so the player lands in the same spot of the cabin despite the lag. */
    public record PlaceLocalPacket(int entityId, float lx, float ly, float lz, float localYaw) {
        void encode(FriendlyByteBuf b) { b.writeVarInt(entityId); b.writeFloat(lx); b.writeFloat(ly); b.writeFloat(lz); b.writeFloat(localYaw); }
        static PlaceLocalPacket decode(FriendlyByteBuf b) { return new PlaceLocalPacket(b.readVarInt(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat()); }
        void handle(Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> com.totallyspies.submarine.client.SubmarineClientEvents.schedulePlacement(this)));
            ctx.get().setPacketHandled(true);
        }
    }
}
