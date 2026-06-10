package com.totallyspies.entity;

import com.totallyspies.capability.AgentDataHelper;
import com.totallyspies.mission.Mission;
import com.totallyspies.mission.MissionRegistry;
import com.totallyspies.mission.MissionService;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.Level;

public class JerryEntity extends Villager {
    public JerryEntity(EntityType<? extends JerryEntity> entityType, Level level) {
        super(entityType, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Villager.createAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.0D);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (level().isClientSide) {
            return InteractionResult.SUCCESS;
        }

        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.CONSUME;
        }

        AgentDataHelper.get(player).ifPresent(agentData -> {
            if (agentData.hasActiveMission()) {
                Mission mission = MissionRegistry.get(agentData.getActiveMissionId()).orElse(MissionRegistry.ELIMINATE_10_ZOMBIES);
                if (agentData.getMissionState().isComplete()) {
                    MissionService.completeMission(serverPlayer, agentData, mission);
                } else {
                    player.displayClientMessage(Component.literal("Jerry: Your current mission is still active.").withStyle(ChatFormatting.LIGHT_PURPLE), false);
                    player.displayClientMessage(Component.literal("Mission: " + mission.title()).withStyle(ChatFormatting.AQUA), false);
                    player.displayClientMessage(Component.literal("Progress: "
                            + agentData.getMissionState().getObjectiveProgress()
                            + "/"
                            + mission.objective().requiredAmount()).withStyle(ChatFormatting.YELLOW), false);
                }
                return;
            }

            Mission mission = nextMissionFor(agentData.hasCompletedMission(MissionRegistry.ELIMINATE_10_ZOMBIES.id()));
            if (agentData.hasCompletedMission(mission.id())) {
                player.displayClientMessage(Component.literal("Jerry: No new missions yet. Keep your Compowder close.").withStyle(ChatFormatting.LIGHT_PURPLE), false);
                return;
            }

            player.displayClientMessage(Component.literal("Jerry: WOOHP has a mission ready.").withStyle(ChatFormatting.LIGHT_PURPLE), false);
            MissionService.assignMission(serverPlayer, agentData, mission);
        });

        return InteractionResult.CONSUME;
    }

    private Mission nextMissionFor(boolean completedFirstMission) {
        return completedFirstMission ? MissionRegistry.INFILTRATE_SECRET_BASE : MissionRegistry.ELIMINATE_10_ZOMBIES;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }
}
