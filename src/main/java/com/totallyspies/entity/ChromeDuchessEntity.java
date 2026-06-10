package com.totallyspies.entity;

import com.totallyspies.registry.ModItems;
import com.totallyspies.villain.VillainReward;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class ChromeDuchessEntity extends BaseVillainBossEntity {
    private static final VillainReward REWARD = new VillainReward(400, 100, ModItems.CHROME_PLATING);

    public ChromeDuchessEntity(EntityType<? extends ChromeDuchessEntity> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected void performVillainAbility() {
        LivingEntity target = targetOrNearestPlayer();
        if (target != null) {
            Vec3 push = target.position().subtract(position()).normalize().scale(1.2D);
            target.setDeltaMovement(push.x, 0.45D, push.z);
            target.hurtMarked = true;
            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
        }
        summonMinions(1);
        messageNearbyPlayers("The Chrome Duchess flashes a blinding mirror burst!");
    }

    @Override
    protected int getAbilityInterval() {
        return 80;
    }

    @Override
    protected VillainReward getVillainReward() {
        return REWARD;
    }

    @Override
    protected String getVillainName() {
        return "The Chrome Duchess";
    }
}
