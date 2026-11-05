package com.totallyspies.client;

import com.totallyspies.TotallySpies;
import com.totallyspies.entity.HoverboardEntity;
import com.totallyspies.network.HoverboardInputPacket;
import com.totallyspies.network.ModNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID, value = Dist.CLIENT)
public final class HoverboardClientEvents {
    private HoverboardClientEvents() {
    }

    @SubscribeEvent
    public static void input(MovementInputUpdateEvent event) {
        if (event.getEntity().getVehicle() instanceof HoverboardEntity board) {
            Input input = event.getInput();
            boolean inGame = Minecraft.getInstance().screen == null;
            ModNetworking.CHANNEL.sendToServer(new HoverboardInputPacket(board.getId(),
                    inGame ? input.forwardImpulse : 0.0F, inGame ? input.leftImpulse : 0.0F,
                    inGame && input.jumping, inGame && Minecraft.getInstance().options.keySprint.isDown()));
        }
    }
}
