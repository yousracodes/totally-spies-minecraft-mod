package com.totallyspies.mixin;

import com.totallyspies.submarine.SubmarineCollision;
import it.unimi.dsi.fastutil.objects.Object2DoubleMap;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.fluids.FluidType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;

/**
 * Adds the Spy Submarine HQ's compound local-space collision after vanilla's block collision,
 * and marks entities inside the sealed cabin as dry (no swimming, drowning, underwater overlay, or mining penalty).
 */
@Mixin(Entity.class)
public abstract class SubmarineEntityMixin {
    @Shadow protected boolean wasTouchingWater;
    @Shadow protected boolean wasEyeInWater;
    @Shadow protected Object2DoubleMap<TagKey<Fluid>> fluidHeight;
    @Shadow @Final private Set<TagKey<Fluid>> fluidOnEyes;
    @Shadow(remap = false) protected Object2DoubleMap<FluidType> forgeFluidTypeHeight;
    @Shadow(remap = false) private FluidType forgeFluidTypeOnEyes;

    @Inject(method = "collide", at = @At("RETURN"), cancellable = true)
    private void totallyspies$hullCollision(Vec3 wanted, CallbackInfoReturnable<Vec3> cir) {
        Vec3 r = SubmarineCollision.collide((Entity) (Object) this, wanted, cir.getReturnValue());
        if (r != null) cir.setReturnValue(r);
    }

    @Inject(method = "updateInWaterStateAndDoFluidPushing", at = @At("HEAD"), cancellable = true)
    private void totallyspies$dryCabin(CallbackInfoReturnable<Boolean> cir) {
        if (SubmarineCollision.isSealed((Entity) (Object) this)) {
            fluidHeight.clear();
            forgeFluidTypeHeight.clear();
            wasTouchingWater = false;
            cir.setReturnValue(false);
        }
    }

    /** LivingEntity#checkFallDamage calls this directly after every move, so it needs the same guard. */
    @Inject(method = "updateInWaterStateAndDoWaterCurrentPushing", at = @At("HEAD"), cancellable = true)
    private void totallyspies$dryCabinAfterMove(CallbackInfo ci) {
        if (SubmarineCollision.isSealed((Entity) (Object) this)) {
            wasTouchingWater = false;
            ci.cancel();
        }
    }

    @Inject(method = "updateFluidOnEyes", at = @At("HEAD"), cancellable = true)
    private void totallyspies$dryEyes(CallbackInfo ci) {
        if (SubmarineCollision.isSealed((Entity) (Object) this)) {
            wasEyeInWater = false;
            fluidOnEyes.clear();
            forgeFluidTypeOnEyes = ForgeMod.EMPTY_TYPE.get();
            ci.cancel();
        }
    }
}
