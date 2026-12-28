package com.totallyspies.mixin;

import com.totallyspies.submarine.SubmarineCollision;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Someone standing in a flying jet has no blocks below, which servers without allow-flight punish with a kick. */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class HullFloatingKickMixin {
    @Inject(method = "noBlocksAround", at = @At("HEAD"), cancellable = true)
    private void totallyspies$standingOnHull(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (SubmarineCollision.isAtHull(entity)) cir.setReturnValue(false);
    }
}
