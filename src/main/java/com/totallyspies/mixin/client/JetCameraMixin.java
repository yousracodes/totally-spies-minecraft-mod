package com.totallyspies.mixin.client;

import com.totallyspies.submarine.JetEntity;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Third person from a jet seat: far enough back to see the jet instead of the inside of its cabin. */
@Mixin(Camera.class)
public abstract class JetCameraMixin {
    @Shadow private Entity entity;

    @ModifyArg(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getMaxZoom(D)D"))
    private double totallyspies$jetDistance(double distance) {
        return entity != null && entity.getVehicle() instanceof JetEntity ? Math.max(distance, 20.0D) : distance;
    }
}
