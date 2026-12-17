package com.totallyspies.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.totallyspies.TotallySpies;
import com.totallyspies.capability.AgentDataHelper;
import com.totallyspies.mission.MissionRegistry;
import com.totallyspies.mission.MissionService;
import com.totallyspies.registry.ModBlocks;
import com.totallyspies.registry.ModEntities;
import com.totallyspies.world.SecretBaseBuilder;
import com.totallyspies.world.WoohpHeadquartersBuilder;
import com.totallyspies.world.WoohpLandmarkGenerator;
import com.totallyspies.world.WoohpTeleportService;
import com.totallyspies.world.WoohpWorldData;
import com.totallyspies.network.AgentDataSync;
import net.minecraft.core.BlockPos;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Optional;

@Mod.EventBusSubscriber(modid = TotallySpies.MOD_ID)
public final class TotallySpiesCommands {
    private TotallySpiesCommands() {
    }

    @SubscribeEvent
    public static void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal(TotallySpies.MOD_ID)
                .then(Commands.literal("xp")
                        .then(Commands.literal("add")
                                .then(Commands.argument("amount", IntegerArgumentType.integer(1))
                                        .executes(context -> addXp(
                                                context.getSource().getPlayerOrException(),
                                                IntegerArgumentType.getInteger(context, "amount")
                                        ))
                                )
                        )
                )
                .then(Commands.literal("hq")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("create")
                                .executes(context -> createHeadquarters(context.getSource()))
                        )
                        .then(Commands.literal("locate")
                                .executes(context -> locateHeadquarters(context.getSource()))
                        )
                        .then(Commands.literal("rebuild")
                                .executes(context -> rebuildHeadquarters(context.getSource()))
                        )
                )
                .then(Commands.literal("woohp")
                        .executes(context -> teleportWoohp(context.getSource()))
                )
                .then(Commands.literal("base")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("create")
                                .executes(context -> createSecretBase(context.getSource()))
                        )
                )
                .then(Commands.literal("hack")
                        .then(Commands.literal("solve")
                                .then(Commands.argument("code", StringArgumentType.word())
                                        .executes(context -> solveHack(
                                                context.getSource().getPlayerOrException(),
                                                StringArgumentType.getString(context, "code")
                                        ))
                                )
                        )
                )
                .then(Commands.literal("mission")
                        .then(Commands.literal("assign")
                                .then(Commands.literal("infiltration")
                                        .executes(context -> assignInfiltration(context.getSource().getPlayerOrException()))
                                )
                        )
                )
                .then(Commands.literal("upgrade")
                        .then(Commands.argument("gadget", StringArgumentType.word())
                                .executes(context -> upgradeGadget(
                                        context.getSource().getPlayerOrException(),
                                        StringArgumentType.getString(context, "gadget")
                                ))
                        )
                )
                .then(Commands.literal("boss")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("spawn")
                                .then(Commands.literal("velvet_vortex")
                                        .executes(context -> spawnBoss(context.getSource(), ModEntities.VELVET_VORTEX.get(), "Velvet Vortex"))
                                )
                                .then(Commands.literal("dr_gloss")
                                        .executes(context -> spawnBoss(context.getSource(), ModEntities.DR_GLOSS.get(), "Dr. Gloss"))
                                )
                                .then(Commands.literal("chrome_duchess")
                                        .executes(context -> spawnBoss(context.getSource(), ModEntities.CHROME_DUCHESS.get(), "The Chrome Duchess"))
                                )
                        )
                )
        );
    }

    private static int addXp(ServerPlayer player, int amount) {
        AgentDataHelper.get(player).ifPresent(agentData -> {
            agentData.addXp(amount);
            player.sendSystemMessage(Component.literal("Gained " + amount + " Agent XP."));
            player.sendSystemMessage(Component.literal("Rank: " + agentData.getRank().getDisplayName()
                    + " | Level: " + agentData.getLevel()
                    + " | XP: " + agentData.getXp()
                    + " | Spy Credits: " + agentData.getSpyCredits()));
            AgentDataSync.sync(player, agentData);
        });
        return amount;
    }

    private static int createHeadquarters(CommandSourceStack source) throws CommandSyntaxException {
        ServerLevel level = source.getLevel();
        BlockPos pos = source.getPlayerOrException().blockPosition();
        WoohpHeadquartersBuilder.create(level, pos);
        if (level.dimension().equals(com.totallyspies.world.ModDimensions.WOOHP_LEVEL)) {
            WoohpWorldData.get(level).markGenerated(pos);
            source.sendSuccess(() -> Component.literal("WOOHP Headquarters created in WOOHP dimension at "
                    + formatPos(pos) + "."), true);
        } else {
            source.sendSuccess(() -> Component.literal("WOOHP Headquarters template placed at " + formatPos(pos) + "."), true);
        }
        return 1;
    }

    private static int locateHeadquarters(CommandSourceStack source) {
        Optional<BlockPos> hqOpt = WoohpLandmarkGenerator.ensureGenerated(source.getServer());
        if (hqOpt.isEmpty()) {
            source.sendFailure(Component.literal("WOOHP Headquarters dimension is not loaded."));
            return 0;
        }

        BlockPos pos = hqOpt.get();
        source.sendSuccess(() -> Component.literal("WOOHP Headquarters is in dimension totallyspies:woohp at " + formatPos(pos) + " (use /totallyspies woohp to beam there)."), false);
        return 1;
    }

    private static int rebuildHeadquarters(CommandSourceStack source) {
        Optional<BlockPos> hqOpt = WoohpLandmarkGenerator.forceRebuild(source.getServer());
        if (hqOpt.isEmpty()) {
            source.sendFailure(Component.literal("WOOHP Headquarters dimension is not loaded."));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("Rebuilt WOOHP Headquarters in totallyspies:woohp to v"
                + WoohpHeadquartersBuilder.CURRENT_HQ_VERSION + " at " + formatPos(hqOpt.get()) + "."), true);
        return 1;
    }

    private static int createSecretBase(CommandSourceStack source) throws CommandSyntaxException {
        ServerLevel level = source.getLevel();
        SecretBaseBuilder.create(level, source.getPlayerOrException().blockPosition());
        source.sendSuccess(() -> Component.literal("Secret villain base created."), true);
        return 1;
    }

    private static int teleportWoohp(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        return WoohpTeleportService.executeTeleport(player, false) ? 1 : 0;
    }

    private static String formatPos(BlockPos pos) {
        return "X: " + pos.getX() + ", Y: " + pos.getY() + ", Z: " + pos.getZ();
    }

    private static int solveHack(ServerPlayer player, String code) {
        AgentDataHelper.get(player).ifPresent(agentData -> {
            if (!agentData.hasActiveHack()) {
                player.sendSystemMessage(Component.literal("No active hack. Use the Hacking Device first."));
                return;
            }
            if (!agentData.getActiveHackCode().equals(code)) {
                player.sendSystemMessage(Component.literal("Hack failed. Incorrect code."));
                return;
            }
            if (!isNearHackingTerminal(player)) {
                player.sendSystemMessage(Component.literal("Hack code accepted, but no terminal is nearby."));
                return;
            }
            agentData.clearHack();
            player.sendSystemMessage(Component.literal("Hack successful. Terminal disabled."));
            MissionService.recordHack(player, agentData);
        });
        return 1;
    }

    private static boolean isNearHackingTerminal(ServerPlayer player) {
        BlockPos origin = player.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-3, -2, -3), origin.offset(3, 2, 3))) {
            if (player.level().getBlockState(pos).is(ModBlocks.HACKING_TERMINAL.get())) {
                return true;
            }
        }
        return false;
    }

    private static int assignInfiltration(ServerPlayer player) {
        AgentDataHelper.get(player).ifPresent(agentData ->
                MissionService.assignMission(player, agentData, MissionRegistry.INFILTRATE_SECRET_BASE)
        );
        return 1;
    }

    private static int upgradeGadget(ServerPlayer player, String gadgetId) {
        AgentDataHelper.get(player).ifPresent(agentData -> {
            int nextLevel = agentData.getGadgetUpgradeLevel(gadgetId) + 1;
            int cost = nextLevel * 50;
            if (!agentData.spendSpyCredits(cost)) {
                player.sendSystemMessage(Component.literal("Not enough Spy Credits. Need " + cost + "."));
                return;
            }
            int level = agentData.upgradeGadget(gadgetId);
            player.sendSystemMessage(Component.literal("Upgraded " + gadgetId + " to level " + level + "."));
        });
        return 1;
    }

    private static int spawnBoss(CommandSourceStack source, EntityType<? extends Mob> entityType, String name) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = source.getLevel();
        Mob boss = entityType.spawn(level, player.blockPosition().offset(3, 0, 3), MobSpawnType.COMMAND);
        if (boss != null) {
            boss.setCustomName(Component.literal(name));
            boss.setCustomNameVisible(true);
            source.sendSuccess(() -> Component.literal("Spawned boss: " + name), true);
            return 1;
        }
        source.sendFailure(Component.literal("Could not spawn boss: " + name));
        return 0;
    }
}
