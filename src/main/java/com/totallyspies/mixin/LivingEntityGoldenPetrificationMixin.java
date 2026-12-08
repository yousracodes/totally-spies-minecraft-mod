package com.totallyspies.mixin;

import com.totallyspies.effect.GoldenPetrificationState;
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
abstract class LivingEntityGoldenPetrificationMixin implements GoldenPetrificationState {
    @Unique
    private static final EntityDataAccessor<Boolean> TOTALLYSPIES_GOLDEN_PETRIFIED =
            SynchedEntityData.defineId(LivingEntity.class, EntityDataSerializers.BOOLEAN);

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void totallyspies$defineGoldenPetrification(CallbackInfo callback) {
        ((LivingEntity) (Object) this).getEntityData().define(TOTALLYSPIES_GOLDEN_PETRIFIED, false);
    }

    @Override
    public boolean totallyspies$isGoldenPetrified() {
        return ((LivingEntity) (Object) this).getEntityData().get(TOTALLYSPIES_GOLDEN_PETRIFIED);
    }

    @Override
    public void totallyspies$setGoldenPetrified(boolean petrified) {
        ((LivingEntity) (Object) this).getEntityData().set(TOTALLYSPIES_GOLDEN_PETRIFIED, petrified);
    }
}
