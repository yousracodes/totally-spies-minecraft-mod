package com.totallyspies.entity;

import com.totallyspies.registry.ModItems;
import com.totallyspies.villain.VillainReward;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class VelvetVortexEntity extends BaseVillainBossEntity {
    private static final VillainReward REWARD = new VillainReward(300, 75, ModItems.VELVET_CIRCUIT);

    public VelvetVortexEntity(EntityType<? extends VelvetVortexEntity> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected void performVillainAbility() {
        LivingEntity target = targetOrNearestPlayer();
        if (target != null) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 3));
            target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 0));
            messageNearbyPlayers("Velvet Vortex tangles the battlefield!");
        }
        summonMinions(2);
    }

    @Override
    protected VillainReward getVillainReward() {
        return REWARD;
    }

    @Override
    protected String getVillainName() {
        return "Velvet Vortex";
    }
}
