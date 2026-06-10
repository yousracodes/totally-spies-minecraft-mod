package com.totallyspies.entity;

import com.totallyspies.registry.ModItems;
import com.totallyspies.villain.VillainReward;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public class DrGlossEntity extends BaseVillainBossEntity {
    private static final VillainReward REWARD = new VillainReward(350, 90, ModItems.REFLECTIVE_LENS);

    public DrGlossEntity(EntityType<? extends DrGlossEntity> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected void performVillainAbility() {
        addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 1));
        addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 0));
        LivingEntity target = targetOrNearestPlayer();
        if (target != null) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1));
        }
        messageNearbyPlayers("Dr. Gloss coats himself in reflective shine!");
    }

    @Override
    protected VillainReward getVillainReward() {
        return REWARD;
    }

    @Override
    protected String getVillainName() {
        return "Dr. Gloss";
    }
}
