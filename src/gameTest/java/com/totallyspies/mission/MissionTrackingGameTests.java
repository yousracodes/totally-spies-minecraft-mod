package com.totallyspies.mission;

import com.mojang.authlib.GameProfile;
import com.totallyspies.TotallySpies;
import com.totallyspies.capability.AgentData;
import com.totallyspies.capability.AgentDataHelper;
import com.totallyspies.entity.IronFistEntity;
import com.totallyspies.entity.VillainMinionEntity;
import com.totallyspies.registry.ModEntities;
import com.totallyspies.registry.ModItems;
import com.totallyspies.world.ModDimensions;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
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
        VillainMinionEntity consoleBot = ModEntities.VILLAIN_MINION.get().create(overworld);
        helper.assertTrue(consoleBot != null, "VillainMinion must spawn");
        consoleBot.moveTo(pos.x, pos.y, pos.z);
        consoleBot.addTag("woohp_training_sim");
        overworld.addFreshEntity(consoleBot);
        consoleBot.hurt(overworld.damageSources().playerAttack(player), 100.0F);
        helper.assertTrue(data.getMissionState().getObjectiveProgress() == 1,
                "Console Holo-Bot kill must advance drill to 1/3, got " + data.getMissionState().getObjectiveProgress());

        // 2. Manually spawned VillainMinion inside WOOHP dimension (no training tag!)
        VillainMinionEntity manualWoohpBot1 = ModEntities.VILLAIN_MINION.get().create(woohpLevel);
        helper.assertTrue(manualWoohpBot1 != null, "Manual WOOHP bot 1 must spawn");
        manualWoohpBot1.moveTo(0.5D, 100.0D, 0.5D);
        woohpLevel.addFreshEntity(manualWoohpBot1);
        manualWoohpBot1.hurt(woohpLevel.damageSources().playerAttack(player), 100.0F);
        helper.assertTrue(data.getMissionState().getObjectiveProgress() == 2,
                "Manual WOOHP minion kill must advance drill to 2/3, got " + data.getMissionState().getObjectiveProgress());

        // 3. Final kill in WOOHP using Laser Lipstick damage source -> auto-completes mission
        VillainMinionEntity manualWoohpBot2 = ModEntities.VILLAIN_MINION.get().create(woohpLevel);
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
        MissionService.assignMission(player, data, MissionRegistry.MINION_CRACKDOWN);

        // 1. Laser Lipstick indirectMagic kill
        VillainMinionEntity bot1 = spawnMinion(level, origin.add(1.0D, 0.0D, 0.0D), 2.0F);
        bot1.hurt(player.damageSources().indirectMagic(player, player), 10.0F);
        helper.assertTrue(data.getMissionState().getObjectiveProgress() == 1,
                "Laser Lipstick kill must advance progress to 1/6");

        // 2. EMP Device kill
        VillainMinionEntity bot2 = spawnMinion(level, origin.add(2.0D, 0.0D, 0.0D), 1.0F);
        ItemStack emp = new ItemStack(ModItems.EMP_DEVICE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, emp);
        emp.use(level, player, InteractionHand.MAIN_HAND);
        helper.assertTrue(!bot2.isAlive(), "EMP must neutralize 1 HP minion");
        helper.assertTrue(data.getMissionState().getObjectiveProgress() == 2,
                "EMP Device kill must advance progress to 2/6, got " + data.getMissionState().getObjectiveProgress());

        // 3. Projectile kill (IronFist owned by player)
        VillainMinionEntity bot3 = spawnMinion(level, origin.add(0.0D, 0.0D, 2.0D), 2.0F);
        IronFistEntity fist = new IronFistEntity(ModEntities.IRON_FIST.get(), level);
        fist.setOwner(player);
        bot3.hurt(level.damageSources().thrown(fist, player), 10.0F);
        helper.assertTrue(data.getMissionState().getObjectiveProgress() == 3,
                "Iron Fist projectile kill must advance progress to 3/6");

        // 4. Indirect environmental death after player hit (killCredit attribution)
        VillainMinionEntity bot4 = spawnMinion(level, origin.add(-1.0D, 0.0D, 0.0D), 4.0F);
        bot4.hurt(level.damageSources().playerAttack(player), 1.0F);
        bot4.hurt(level.damageSources().fall(), 20.0F);
        helper.assertTrue(data.getMissionState().getObjectiveProgress() == 4,
                "Indirect fall kill after player hit must advance progress to 4/6");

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

    private static VillainMinionEntity spawnMinion(ServerLevel level, Vec3 pos, float health) {
        VillainMinionEntity minion = ModEntities.VILLAIN_MINION.get().create(level);
        minion.moveTo(pos.x, pos.y, pos.z);
        minion.setHealth(health);
        level.addFreshEntity(minion);
        return minion;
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
