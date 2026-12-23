package com.totallyspies.mission;

import com.mojang.authlib.GameProfile;
import com.totallyspies.TotallySpies;
import com.totallyspies.capability.AgentData;
import com.totallyspies.capability.AgentDataHelper;
import com.totallyspies.entity.IronFistEntity;
import com.totallyspies.registry.ModEntities;
import com.totallyspies.spy.SpySuit;
import com.totallyspies.world.ModDimensions;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder(TotallySpies.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MissionTrackingGameTests {
    private static final String TEMPLATE = "trampoline_boots_test";

    private MissionTrackingGameTests() {
    }

    @GameTest(template = TEMPLATE)
    public static void tracksHoloBotDrillFromConsoleAndManualWoohpSpawn(GameTestHelper helper) {
        ServerLevel overworld = helper.getLevel();
        MinecraftServer server = overworld.getServer();
        ServerLevel woohpLevel = server.getLevel(ModDimensions.WOOHP_LEVEL);
        helper.assertTrue(woohpLevel != null, "WOOHP dimension must be loaded");

        TestAgentPlayer player = new TestAgentPlayer(server, overworld, "SamTest");
        AgentData data = AgentDataHelper.get(player).orElseThrow();
        helper.assertTrue(MissionService.assignMission(player, data, MissionRegistry.HOLODECK_WARMUP),
                "Should assign HOLODECK_WARMUP mission");

        Vec3 pos = helper.absoluteVec(new Vec3(2.5D, 2.0D, 2.5D));

        // 1. Training Console Holo-Bot (tagged woohp_training_sim)
        Zombie consoleBot = EntityType.ZOMBIE.create(overworld);
        helper.assertTrue(consoleBot != null, "Training Holo-Bot must spawn");
        consoleBot.moveTo(pos.x, pos.y, pos.z);
        consoleBot.addTag("woohp_training_sim");
        overworld.addFreshEntity(consoleBot);
        consoleBot.hurt(overworld.damageSources().playerAttack(player), 100.0F);
        helper.assertTrue(data.getMissionState().getObjectiveProgress() == 1,
                "Console Holo-Bot kill must advance drill to 1/3, got " + data.getMissionState().getObjectiveProgress());

        // 2. Manually spawned hostile inside WOOHP dimension (no training tag!)
        Zombie manualWoohpBot1 = EntityType.ZOMBIE.create(woohpLevel);
        helper.assertTrue(manualWoohpBot1 != null, "Manual WOOHP bot 1 must spawn");
        manualWoohpBot1.moveTo(0.5D, 100.0D, 0.5D);
        woohpLevel.addFreshEntity(manualWoohpBot1);
        manualWoohpBot1.hurt(woohpLevel.damageSources().playerAttack(player), 100.0F);
        helper.assertTrue(data.getMissionState().getObjectiveProgress() == 2,
                "Manual WOOHP hostile kill must advance drill to 2/3, got " + data.getMissionState().getObjectiveProgress());

        // 3. Final kill in WOOHP using Laser Lipstick damage source -> auto-completes mission
        Zombie manualWoohpBot2 = EntityType.ZOMBIE.create(woohpLevel);
        helper.assertTrue(manualWoohpBot2 != null, "Manual WOOHP bot 2 must spawn");
        manualWoohpBot2.moveTo(1.5D, 100.0D, 0.5D);
        woohpLevel.addFreshEntity(manualWoohpBot2);
        manualWoohpBot2.hurt(woohpLevel.damageSources().indirectMagic(player, player), 100.0F);

        helper.assertTrue(!data.hasActiveMission(), "Drill mission must complete and clear active slot at 3/3");
        helper.assertTrue(data.hasCompletedMission(MissionRegistry.HOLODECK_WARMUP.id()),
                "HOLODECK_WARMUP must be recorded in completed missions");
        helper.assertTrue(data.getXp() >= MissionRegistry.HOLODECK_WARMUP.reward().xp(),
                "Agent must receive drill XP reward");
        helper.assertTrue(data.getSpyCredits() >= MissionRegistry.HOLODECK_WARMUP.reward().spyCredits(),
                "Agent must receive drill Credits reward");

        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void tracksGadgetKillsLaserEmpAndProjectile(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        TestAgentPlayer player = new TestAgentPlayer(level.getServer(), level, "CloverTest");
        Vec3 origin = helper.absoluteVec(new Vec3(2.5D, 2.0D, 2.5D));
        player.setPos(origin.x, origin.y, origin.z);

        AgentData data = AgentDataHelper.get(player).orElseThrow();
        MissionService.assignMission(player, data, MissionRegistry.NIGHT_SWEEP);

        // 1. Laser Lipstick indirectMagic kill
        Zombie bot1 = spawnTargetZombie(level, origin.add(1.0D, 0.0D, 0.0D), 2.0F);
        bot1.hurt(player.damageSources().indirectMagic(player, player), 10.0F);
        helper.assertTrue(data.getMissionState().getObjectiveProgress() == 1,
                "Laser Lipstick kill must advance progress to 1/12");

        // 2. Projectile kill (IronFist owned by player)
        Zombie bot2 = spawnTargetZombie(level, origin.add(0.0D, 0.0D, 2.0D), 2.0F);
        IronFistEntity fist = new IronFistEntity(ModEntities.IRON_FIST.get(), level);
        fist.setOwner(player);
        bot2.hurt(level.damageSources().thrown(fist, player), 10.0F);
        helper.assertTrue(data.getMissionState().getObjectiveProgress() == 2,
                "Iron Fist projectile kill must advance progress to 2/12");

        // 3. Indirect environmental death after player hit (killCredit attribution)
        Zombie bot3 = spawnTargetZombie(level, origin.add(-1.0D, 0.0D, 0.0D), 4.0F);
        bot3.hurt(level.damageSources().playerAttack(player), 1.0F);
        bot3.hurt(level.damageSources().fall(), 20.0F);
        helper.assertTrue(data.getMissionState().getObjectiveProgress() == 3,
                "Indirect fall kill after player hit must advance progress to 3/12");

        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void tracksZombieVariantsAndAnyHostileContracts(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        TestAgentPlayer player = new TestAgentPlayer(level.getServer(), level, "AlexTest");
        Vec3 pos = helper.absoluteVec(new Vec3(2.5D, 2.0D, 2.5D));

        AgentData data = AgentDataHelper.get(player).orElseThrow();
        MissionService.assignMission(player, data, MissionRegistry.ELIMINATE_10_ZOMBIES);

        Zombie zombie = EntityType.ZOMBIE.create(level);
        zombie.moveTo(pos.x, pos.y, pos.z);
        level.addFreshEntity(zombie);
        zombie.hurt(level.damageSources().playerAttack(player), 100.0F);

        Husk husk = EntityType.HUSK.create(level);
        husk.moveTo(pos.x, pos.y, pos.z);
        level.addFreshEntity(husk);
        husk.hurt(level.damageSources().playerAttack(player), 100.0F);

        Drowned drowned = EntityType.DROWNED.create(level);
        drowned.moveTo(pos.x, pos.y, pos.z);
        level.addFreshEntity(drowned);
        drowned.hurt(level.damageSources().playerAttack(player), 100.0F);

        Skeleton skeleton = EntityType.SKELETON.create(level);
        skeleton.moveTo(pos.x, pos.y, pos.z);
        level.addFreshEntity(skeleton);
        skeleton.hurt(level.damageSources().playerAttack(player), 100.0F);

        helper.assertTrue(data.getMissionState().getObjectiveProgress() == 3,
                "Zombie, Husk, and Drowned must all count (3/10), while Skeleton is ignored; got "
                        + data.getMissionState().getObjectiveProgress());

        // Abandon and switch to NIGHT_SWEEP (any_hostile)
        data.abandonActiveMission();
        helper.assertTrue(!data.hasActiveMission(), "Abandon must clear active mission");
        helper.assertTrue(MissionService.assignMission(player, data, MissionRegistry.NIGHT_SWEEP),
                "Should assign NIGHT_SWEEP after abandoning");

        Skeleton skeleton2 = EntityType.SKELETON.create(level);
        skeleton2.moveTo(pos.x, pos.y, pos.z);
        level.addFreshEntity(skeleton2);
        skeleton2.hurt(level.damageSources().playerAttack(player), 100.0F);
        helper.assertTrue(data.getMissionState().getObjectiveProgress() == 1,
                "NIGHT_SWEEP (any_hostile) must count Skeleton kill as 1/12");

        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void tracksHackingMissionAndGuardsDuplicateCompletion(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        TestAgentPlayer player = new TestAgentPlayer(level.getServer(), level, "HackerTest");
        AgentData data = AgentDataHelper.get(player).orElseThrow();

        MissionService.assignMission(player, data, MissionRegistry.INFILTRATE_SECRET_BASE);
        MissionService.recordHack(player, data);
        MissionService.recordHack(player, data);
        helper.assertTrue(data.getMissionState().getObjectiveProgress() == 2, "Hack progress must be 2/3");

        MissionService.recordHack(player, data);
        helper.assertTrue(!data.hasActiveMission(), "Infiltration mission must complete at 3/3");
        int xpAfterComplete = data.getXp();
        int creditsAfterComplete = data.getSpyCredits();
        helper.assertTrue(xpAfterComplete == MissionRegistry.INFILTRATE_SECRET_BASE.reward().xp(),
                "XP reward must match mission reward");

        // Extra hack call after completion must be a no-op
        MissionService.recordHack(player, data);
        helper.assertTrue(data.getXp() == xpAfterComplete && data.getSpyCredits() == creditsAfterComplete,
                "Extra hack calls after completion must not double-award rewards");

        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void decliningMissionRollsDifferentOfferAndRerollsBoard(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        TestAgentPlayer player = new TestAgentPlayer(level.getServer(), level, "RerollTest");
        AgentData data = AgentDataHelper.get(player).orElseThrow();

        Mission first = MissionService.getOrRollOfferedMission(data).orElseThrow();
        String prevId = first.id();
        for (int i = 0; i < 6; i++) {
            Mission next = MissionService.declineOfferedMission(data).orElseThrow();
            helper.assertTrue(!next.id().equals(prevId),
                    "Declining mission " + prevId + " must roll a different mission, got " + next.id());
            prevId = next.id();
        }

        java.util.List<Mission> board1 = MissionService.getOrRollBoardMissions(data);
        helper.assertTrue(board1.size() == AgentData.BOARD_MISSION_SLOTS,
                "Mission board must have " + AgentData.BOARD_MISSION_SLOTS + " rotating contracts");
        java.util.Set<String> board1Ids = new java.util.HashSet<>();
        for (Mission m : board1) {
            board1Ids.add(m.id());
        }
        helper.assertTrue(board1Ids.size() == board1.size(), "Board contracts must be distinct");

        java.util.List<Mission> board2 = MissionService.rerollBoardMissions(data);
        helper.assertTrue(board2.size() == AgentData.BOARD_MISSION_SLOTS, "Rerolled board must stay full");
        boolean changed = false;
        for (Mission m : board2) {
            if (!board1Ids.contains(m.id())) {
                changed = true;
                break;
            }
        }
        helper.assertTrue(changed, "Rerolling board must introduce fresh contracts");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void tracksNewGadgetCollectVehicleReconAndUndercoverObjectives(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        TestAgentPlayer player = new TestAgentPlayer(level.getServer(), level, "OpsVarietyTest");
        AgentData data = AgentDataHelper.get(player).orElseThrow();

        // 1. USE_GADGET
        MissionService.assignMission(player, data, MissionRegistry.OPERATION_DEEP_FREEZE);
        MissionService.recordGadgetUse(player, data, "totallyspies:laser_lipstick");
        helper.assertTrue(data.getMissionState().getObjectiveProgress() == 0, "Wrong gadget must not count");
        for (int i = 0; i < 5; i++) {
            MissionService.recordGadgetUse(player, data, "totallyspies:freeze_spray");
        }
        helper.assertTrue(!data.hasActiveMission() && data.hasCompletedMission(MissionRegistry.OPERATION_DEEP_FREEZE.id()),
                "Freeze Spray op must complete at 5 uses");

        // 2. COLLECT_ITEM
        MissionService.assignMission(player, data, MissionRegistry.RECOVER_ENDER_TECH);
        MissionService.recordItemCollected(player, data, "minecraft:ender_pearl", 3);
        helper.assertTrue(!data.hasActiveMission() && data.hasCompletedMission(MissionRegistry.RECOVER_ENDER_TECH.id()),
                "Ender Pearl retrieval must complete at 3 pearls");

        // 3. TRAVEL_VEHICLE
        MissionService.assignMission(player, data, MissionRegistry.HOVERBOARD_PURSUIT);
        MissionService.recordVehicleTravel(player, data, "submarine", 100);
        helper.assertTrue(data.getMissionState().getObjectiveProgress() == 0, "Wrong vehicle must not count");
        MissionService.recordVehicleTravel(player, data, "hoverboard", 200);
        helper.assertTrue(!data.hasActiveMission() && data.hasCompletedMission(MissionRegistry.HOVERBOARD_PURSUIT.id()),
                "Hoverboard pursuit must complete at 200 blocks");

        // 4. SURVEILLANCE
        MissionService.assignMission(player, data, MissionRegistry.BUG_THE_SECTOR);
        MissionService.recordSurveillance(player, data, "tracker");
        MissionService.recordSurveillance(player, data, "binoculars");
        MissionService.recordSurveillance(player, data, "xray");
        helper.assertTrue(!data.hasActiveMission() && data.hasCompletedMission(MissionRegistry.BUG_THE_SECTOR.id()),
                "Recon op must complete at 3 scans/trackers");

        // 5. UNDERCOVER_KILL
        MissionService.assignMission(player, data, MissionRegistry.UNDERCOVER_TAKEDOWN);
        data.setActiveSpySuit(SpySuit.NONE);
        MissionService.recordKill(player, data, "minecraft:zombie", true, false);
        helper.assertTrue(data.getMissionState().getObjectiveProgress() == 0, "Undercover kill requires Spy Suit");
        data.setActiveSpySuit(SpySuit.SAM);
        for (int i = 0; i < 6; i++) {
            MissionService.recordKill(player, data, "minecraft:zombie", true, false);
        }
        helper.assertTrue(!data.hasActiveMission() && data.hasCompletedMission(MissionRegistry.UNDERCOVER_TAKEDOWN.id()),
                "Undercover takedown must complete at 6 suited kills");

        helper.succeed();
    }

    private static Zombie spawnTargetZombie(ServerLevel level, Vec3 pos, float health) {
        Zombie zombie = EntityType.ZOMBIE.create(level);
        zombie.moveTo(pos.x, pos.y, pos.z);
        zombie.setHealth(health);
        level.addFreshEntity(zombie);
        return zombie;
    }

    private static final class TestAgentPlayer extends ServerPlayer {
        private TestAgentPlayer(MinecraftServer server, ServerLevel level, String name) {
            super(server, level, new GameProfile(UUID.randomUUID(), name));
        }

        @Override
        protected ItemCooldowns createItemCooldowns() {
            return new ItemCooldowns();
        }

        @Override
        public void sendSystemMessage(Component message) {
        }

        @Override
        public void sendSystemMessage(Component message, boolean actionBar) {
        }

        @Override
        public void displayClientMessage(Component message, boolean actionBar) {
        }
    }
}
