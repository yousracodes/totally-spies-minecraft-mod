package com.totallyspies.network;

import com.totallyspies.item.BananaClipBoomerangItem;
import com.totallyspies.item.CatFightGloveItem;
import com.totallyspies.item.DynamiteExplodingDiamondEarringsItem;
import com.totallyspies.item.EjectabeaBraceletItem;
import com.totallyspies.item.GrapplingHookItem;
import com.totallyspies.item.HologramProjectingMoodRingItem;
import com.totallyspies.item.IronFistItem;
import com.totallyspies.item.JetpackItem;
import com.totallyspies.item.TitaniumSpiderWebItem;
import com.totallyspies.item.lasergadget.ButterflyLaserEmittingPendantItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Sent from the client when the player activates a gadget from the Totally Spies Gadget Wheel.
 */
public record UseWheelGadgetPacket(GadgetAction action) {
    public enum GadgetAction {
        GRAPPLING_HOOK,
        HOLOGRAM_RING,
        EJECTABEA_BRACELET,
        TITANIUM_SPIDER_WEB,
        IRON_FIST,
        JETPACK_FLIGHT,
        JETPACK_BACKPACK,
        CAT_FIGHT_GLOVE,
        BANANA_CLIP_BOOMERANG,
        DYNAMITE_EXPLODING_DIAMOND_EARRINGS,
        BUTTERFLY_LASER_EMITTING_PENDANT,
        FAUX_SNAKESKIN_PARACHUTE_PURSE,
        GEMSTONE_CUTTING_RING
    }

    public static void encode(UseWheelGadgetPacket packet, FriendlyByteBuf buf) {
        buf.writeEnum(packet.action);
    }

    public static UseWheelGadgetPacket decode(FriendlyByteBuf buf) {
        return new UseWheelGadgetPacket(buf.readEnum(GadgetAction.class));
    }

    public static void handle(UseWheelGadgetPacket packet, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ServerPlayer player = ctx.getSender();
        if (player == null || player.isSpectator()) {
            ctx.setPacketHandled(true);
            return;
        }

        switch (packet.action) {
            case GRAPPLING_HOOK -> GrapplingHookItem.tryFireFromPlayer(player);
            case HOLOGRAM_RING -> HologramProjectingMoodRingItem.tryProjectFromPlayer(player);
            case EJECTABEA_BRACELET -> EjectabeaBraceletItem.tryReleaseFromPlayer(player);
            case TITANIUM_SPIDER_WEB -> TitaniumSpiderWebItem.tryFireFromPlayer(player);
            case IRON_FIST -> IronFistItem.launchFromWheel(player);
            case JETPACK_FLIGHT -> JetpackItem.toggleFlightMode(player);
            case JETPACK_BACKPACK -> JetpackItem.openWornBackpack(player);
            case CAT_FIGHT_GLOVE -> CatFightGloveItem.toggleClawsFromWheel(player);
            case BANANA_CLIP_BOOMERANG -> BananaClipBoomerangItem.tryThrowFromWorn(player);
            case DYNAMITE_EXPLODING_DIAMOND_EARRINGS -> DynamiteExplodingDiamondEarringsItem.tryThrowFromWorn(player);
            case BUTTERFLY_LASER_EMITTING_PENDANT -> ButterflyLaserEmittingPendantItem.fireWornLaserPulse(player);
            case FAUX_SNAKESKIN_PARACHUTE_PURSE -> com.totallyspies.item.FauxSnakeskinParachutePurseItem.toggleFromWheel(player);
            case GEMSTONE_CUTTING_RING -> com.totallyspies.gadget.GemstoneCuttingRingEvents.laserTick(player);
        }

        ctx.setPacketHandled(true);
    }
}
