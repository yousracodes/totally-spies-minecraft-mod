package com.totallyspies.entity;

import com.totallyspies.capability.AgentDataHelper;
import com.totallyspies.registry.ModEntities;
import com.totallyspies.villain.VillainReward;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public abstract class BaseVillainBossEntity extends Zombie {
    private int abilityCooldown = 80;

    protected BaseVillainBossEntity(EntityType<? extends BaseVillainBossEntity> entityType, Level level) {
        super(entityType, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createBossAttributes() {
        return Zombie.createAttributes()
                .add(Attributes.MAX_HEALTH, 120.0D)
                .add(Attributes.ATTACK_DAMAGE, 8.0D)
                .add(Attributes.ARMOR, 6.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.FOLLOW_RANGE, 40.0D);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || !isAlive()) {
            return;
        }

        abilityCooldown--;
        if (abilityCooldown <= 0) {
            performVillainAbility();
            abilityCooldown = getAbilityInterval();
        }
    }

    @Override
    protected void dropCustomDeathLoot(net.minecraft.world.damagesource.DamageSource damageSource, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(damageSource, looting, recentlyHit);
        VillainReward reward = getVillainReward();
        spawnAtLocation(new ItemStack(reward.trophyItem().get()));

        if (damageSource.getEntity() instanceof ServerPlayer player) {
            AgentDataHelper.get(player).ifPresent(agentData -> {
                agentData.addXp(reward.xp());
                agentData.addSpyCredits(reward.spyCredits());
                player.displayClientMessage(Component.literal(getVillainName() + " defeated!").withStyle(ChatFormatting.GREEN), false);
                player.displayClientMessage(Component.literal("Boss Reward: " + reward.xp() + " XP, " + reward.spyCredits() + " Spy Credits").withStyle(ChatFormatting.GOLD), false);
            });
        }
    }

    protected void summonMinions(int count) {
        if (!(level() instanceof ServerLevel serverLevel)) {
            return;
        }

        for (int index = 0; index < count; index++) {
            VillainMinionEntity minion = ModEntities.VILLAIN_MINION.get().spawn(serverLevel, blockPosition().offset(random.nextInt(5) - 2, 0, random.nextInt(5) - 2), MobSpawnType.MOB_SUMMONED);
            if (minion != null && getTarget() != null) {
                minion.setTarget(getTarget());
            }
        }
    }

    protected void messageNearbyPlayers(String message) {
        if (!(level() instanceof ServerLevel serverLevel)) {
            return;
        }

        for (ServerPlayer player : serverLevel.players()) {
            if (player.distanceToSqr(this) <= 48.0D * 48.0D) {
                player.displayClientMessage(Component.literal(message).withStyle(ChatFormatting.LIGHT_PURPLE), true);
            }
        }
    }

    protected LivingEntity targetOrNearestPlayer() {
        LivingEntity target = getTarget();
        if (target != null) {
            return target;
        }
        Player nearest = level().getNearestPlayer(this, 32.0D);
        if (nearest != null) {
            setTarget(nearest);
        }
        return nearest;
    }

    protected int getAbilityInterval() {
        return 100;
    }

    protected abstract void performVillainAbility();

    protected abstract VillainReward getVillainReward();

    protected abstract String getVillainName();
}
