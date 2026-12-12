package com.totallyspies.mission;

import com.totallyspies.TotallySpies;
import com.totallyspies.capability.AgentDataHelper;
import com.totallyspies.network.AgentDataSync;
import com.totallyspies.world.ModDimensions;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID)
public final class MissionEvents {
    private static final String TRAINING_TAG = "woohp_training_sim";
    private static final String VILLAIN_MINION_ID = TotallySpies.MOD_ID + ":villain_minion";

    private MissionEvents() {
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) {
            return;
        }

        ServerPlayer player = resolveKiller(event.getSource(), victim);
        if (player == null) {
            return;
        }

        ResourceLocation killedEntityId = ForgeRegistries.ENTITY_TYPES.getKey(victim.getType());
        if (killedEntityId == null) {
            return;
        }

        String entityIdStr = killedEntityId.toString();
        boolean isHostile = victim instanceof Enemy;
        boolean hasTrainingTag = victim.getTags().contains(TRAINING_TAG);
        boolean isMinionInWoohp = victim.level().dimension().equals(ModDimensions.WOOHP_LEVEL)
                && VILLAIN_MINION_ID.equals(entityIdStr);
        boolean isTrainingBot = hasTrainingTag || isMinionInWoohp;

        AgentDataHelper.get(player).ifPresent(agentData -> {
            if (hasTrainingTag) {
                agentData.addXp(15);
                agentData.addSpyCredits(10);
                player.displayClientMessage(Component.literal("Holo-Bot neutralized! (+15 XP, +10 Credits)").withStyle(ChatFormatting.AQUA), true);
                AgentDataSync.sync(player, agentData);
            }
            MissionService.recordKill(player, agentData, entityIdStr, isHostile, isTrainingBot);
        });
    }

    private static ServerPlayer resolveKiller(DamageSource source, LivingEntity victim) {
        if (source != null) {
            Entity attacker = source.getEntity();
            if (attacker instanceof ServerPlayer sp) {
                return sp;
            }
            if (attacker instanceof OwnableEntity ownable && ownable.getOwner() instanceof ServerPlayer sp) {
                return sp;
            }
            Entity direct = source.getDirectEntity();
            if (direct instanceof ServerPlayer sp) {
                return sp;
            }
            if (direct instanceof Projectile projectile && projectile.getOwner() instanceof ServerPlayer sp) {
                return sp;
            }
            if (direct instanceof OwnableEntity ownable && ownable.getOwner() instanceof ServerPlayer sp) {
                return sp;
            }
        }
        LivingEntity credit = victim.getKillCredit();
        if (credit instanceof ServerPlayer sp) {
            return sp;
        }
        LivingEntity lastHurtBy = victim.getLastHurtByMob();
        if (lastHurtBy instanceof ServerPlayer sp) {
            return sp;
        }
        return null;
    }
}
