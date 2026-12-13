package com.totallyspies.mixin.client;

import com.totallyspies.item.BinocularsItem;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Applies vanilla spyglass smooth optical mouse sensitivity while scoping with Totally Spies Binoculars.
 */
@Mixin(MouseHandler.class)
public abstract class BinocularsMouseHandlerMixin {

    @Redirect(
            method = "turnPlayer",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/player/LocalPlayer;isScoping()Z"
            )
    )
    private boolean totallyspies$isScopingWithBinoculars(LocalPlayer player) {
        return player.isScoping() || BinocularsItem.isScopingWithBinoculars(player);
    }
}
