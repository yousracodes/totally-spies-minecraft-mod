package com.totallyspies.mixin;

import com.totallyspies.effect.SlipState;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
abstract class LivingEntitySlipMixin implements SlipState {
    @Unique
    private static final EntityDataAccessor<Integer> TOTALLYSPIES_SLIP_TICKS =
            SynchedEntityData.defineId(LivingEntity.class, EntityDataSerializers.INT);

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void totallyspies$defineSlipTicks(CallbackInfo callback) {
        ((LivingEntity) (Object) this).getEntityData().define(TOTALLYSPIES_SLIP_TICKS, 0);
    }

    @Override
    public int totallyspies$getSlipTicks() {
        return ((LivingEntity) (Object) this).getEntityData().get(TOTALLYSPIES_SLIP_TICKS);
    }

    @Override
    public void totallyspies$setSlipTicks(int ticks) {
        ((LivingEntity) (Object) this).getEntityData().set(TOTALLYSPIES_SLIP_TICKS, Math.max(0, ticks));
    }
}
