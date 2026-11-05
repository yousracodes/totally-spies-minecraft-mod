package com.totallyspies.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.totallyspies.TotallySpies;
import com.totallyspies.movement.SuctionBootsMovement;
import com.totallyspies.network.ModNetworking;
import com.totallyspies.network.SuctionBootsInputPacket;
import com.totallyspies.network.SyncSuctionBootsPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID, value = Dist.CLIENT)
public final class SuctionBootsClientEvents {
    private SuctionBootsClientEvents() {
    }

    @SubscribeEvent
    public static void input(MovementInputUpdateEvent event) {
        Player player = event.getEntity();
        if (!SuctionBootsMovement.isWearingBoots(player) && SuctionBootsMovement.getSurface(player) == null) {
            return;
        }
        Input input = event.getInput();
        boolean sprint = Minecraft.getInstance().options.keySprint.isDown();
        SuctionBootsMovement.setInput(player, input.forwardImpulse, input.leftImpulse, input.jumping, input.shiftKeyDown, sprint);
        if (SuctionBootsMovement.isWearingBoots(player)) {
            ModNetworking.CHANNEL.sendToServer(new SuctionBootsInputPacket(input.forwardImpulse, input.leftImpulse,
                    input.jumping, input.shiftKeyDown, sprint));
        }
        SuctionBootsMovement.tick(player);
        if (SuctionBootsMovement.getSurface(player) != null) {
            // Vanilla still handles collisions and travel; suppress its extra acceleration/jump.
            input.forwardImpulse = 0.0F;
            input.leftImpulse = 0.0F;
            input.jumping = false;
        }
    }

    public static void applySync(SyncSuctionBootsPacket packet) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || !minecraft.level.dimension().location().equals(packet.dimension())) {
            return;
        }
        Player player = minecraft.level.getPlayerByUUID(packet.playerId());
        if (player != null) {
            SuctionBootsMovement.applySyncedSurface(player, packet.surface());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void renderPre(RenderPlayerEvent.Pre event) {
        // Pair every push with Post, including when the face changes during a frame.
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        Player player = event.getEntity();
        Direction surface = SuctionBootsMovement.getSurface(player);
        if (surface == Direction.UP) {
            pose.translate(0.0D, player.getBbHeight(), 0.0D);
            pose.mulPose(Axis.ZP.rotationDegrees(180.0F));
        } else if (surface != null) {
            Vector3f up = new Vector3f(-surface.getStepX(), 0.0F, -surface.getStepZ());
            pose.translate(surface.getStepX() * player.getBbWidth() / 2.0D, player.getBbHeight() / 2.0D,
                    surface.getStepZ() * player.getBbWidth() / 2.0D);
            pose.mulPose(new Quaternionf().rotationTo(new Vector3f(0.0F, 1.0F, 0.0F), up));
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void renderPost(RenderPlayerEvent.Post event) {
        event.getPoseStack().popPose();
    }
}
