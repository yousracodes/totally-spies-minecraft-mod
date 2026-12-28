package com.totallyspies.submarine;

import com.totallyspies.submarine.math.Box;
import com.totallyspies.submarine.math.LocalCollider;
import com.totallyspies.submarine.math.SubFrame;
import com.totallyspies.submarine.math.SubPhysics;
import com.totallyspies.registry.ModBlocks;
import com.mojang.authlib.GameProfile;
import net.minecraftforge.common.util.FakePlayerFactory;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * In-game tests on a real server: ./gradlew runGameTestServer
 * Each test builds a 31x14x31 water pool and puts a hull in the middle.
 */
@GameTestHolder(SubmarineModule.MODID)
@PrefixGameTestTemplate(false)
public class SubmarineGameTests {
    private static final String T = "submarine_arena";

    private static SubmarineEntity pool(GameTestHelper h, int waterTop) {
        for (int x = 0; x < 31; x++) for (int z = 0; z < 31; z++) {
            h.setBlock(x, 0, z, Blocks.STONE);
            for (int y = 1; y <= 14; y++) h.setBlock(x, y, z, y <= waterTop ? Blocks.WATER : Blocks.AIR);
        }
        SubmarineEntity sub = SubmarineRegistry.SUBMARINE.get().create(h.getLevel());
        Vec3 c = h.absoluteVec(new Vec3(15.5, 3.0, 15.5));
        sub.moveTo(c.x, c.y, c.z, 0, 0);
        sub.syncYaw();
        h.getLevel().addFreshEntity(sub);
        return sub;
    }

    @GameTest(template = T, timeoutTicks = 100)
    public static void hoversInWater(GameTestHelper h) {
        SubmarineEntity sub = pool(h, 13);
        double y0 = sub.getY();
        h.runAfterDelay(60, () -> {
            h.assertTrue(Math.abs(sub.getY() - y0) < 1e-6, "hull drifted while hovering: " + (sub.getY() - y0));
            h.succeed();
        });
    }

    @GameTest(template = T, timeoutTicks = 200)
    public static void carriesOccupantsWhileTurning(GameTestHelper h) {
        SubmarineEntity sub = pool(h, 13);
        SubFrame f = sub.frame();
        ArmorStand stand = EntityType.ARMOR_STAND.create(h.getLevel());
        stand.moveTo(f.worldX(-1, 0), f.worldY(1.0), f.worldZ(-1, 0), 0, 0);
        h.getLevel().addFreshEntity(stand);
        h.runAfterDelay(5, () -> sub.setInputForTest(SubPhysics.FORWARD | SubPhysics.RIGHT));
        h.runAfterDelay(80, () -> {
            SubFrame g = sub.frame();
            h.assertTrue(Math.abs(g.yaw) > 60, "hull should have turned, yaw=" + g.yaw);
            h.assertTrue(sub.feetInside(g, stand), "armour stand left the cabin");
            double ly = g.localY(stand.getY());
            h.assertTrue(Math.abs(ly - 1.0) < 0.05, "armour stand not on the floor, local y=" + ly);
            sub.setInputForTest(0);
            h.succeed();
        });
    }

    @GameTest(template = T, timeoutTicks = 200)
    public static void cabinIsDry(GameTestHelper h) {
        SubmarineEntity sub = pool(h, 13);
        SubFrame f = sub.frame();
        Pig pig = EntityType.PIG.create(h.getLevel());
        pig.moveTo(f.worldX(-1.5, 1.0), f.worldY(1.0), f.worldZ(-1.5, 1.0), 0, 0);
        h.getLevel().addFreshEntity(pig);
        pig.setAirSupply(100);
        h.runAfterDelay(120, () -> {
            SubFrame g = sub.frame();
            h.assertFalse(pig.isInWater(), "pig counts as in water inside the sealed cabin; local=" + g.localX(pig.getX(), pig.getZ())
                    + "," + g.localY(pig.getY()) + "," + g.localZ(pig.getX(), pig.getZ()) + " sealed=" + SubmarineCollision.isSealed(pig));
            h.assertTrue(pig.getAirSupply() == pig.getMaxAirSupply(), "pig did not get its air back: " + pig.getAirSupply());
            h.assertTrue(pig.isAlive(), "pig died");
            h.succeed();
        });
    }

    @GameTest(template = T, timeoutTicks = 260)
    public static void stopsAtWall(GameTestHelper h) {
        SubmarineEntity sub = pool(h, 13);
        for (int x = 0; x < 31; x++) for (int y = 1; y <= 13; y++) h.setBlock(x, y, 27, Blocks.STONE);   // wall ahead (+Z)
        h.runAfterDelay(5, () -> sub.setInputForTest(SubPhysics.FORWARD));
        h.runAfterDelay(200, () -> {
            h.assertFalse(sub.blocked(sub.frame()), "hull ended inside the wall");
            double bow = sub.getZ() + SubmarineGeometry.HALF_LENGTH;
            double wall = h.absolutePos(new BlockPos(0, 0, 27)).getZ();
            h.assertTrue(wall - bow < 0.6 && wall - bow >= -1e-3, "hull should rest against the wall, gap=" + (wall - bow));
            sub.setInputForTest(0);
            h.succeed();
        });
    }

    @GameTest(template = T, timeoutTicks = 100)
    public static void sofaSitAndStand(GameTestHelper h) {
        SubmarineEntity sub = pool(h, 13);
        h.runAfterDelay(5, () -> { try { sofaBody(h, sub); } catch (NullPointerException e) { e.printStackTrace(); throw e; } });
    }

    private static void sofaBody(GameTestHelper h, SubmarineEntity sub) {
        {
            ServerPlayer p = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "sofa_a"));
            SubFrame f = sub.frame();
            p.moveTo(f.worldX(0, 0), f.worldY(1.0), f.worldZ(0, 0), 0, 0);
            h.assertTrue(sub.trySit(p, 2), "could not sit on sofa seat 2");
            h.assertTrue(p.getVehicle() == sub && sub.seatOf(p) == 2, "not seated in seat 2");
            ServerPlayer q = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "sofa_b"));
            q.moveTo(f.worldX(0, 0), f.worldY(1.0), f.worldZ(0, 0), 0, 0);
            h.assertFalse(sub.trySit(q, 2), "two players in one seat");
            h.assertTrue(sub.trySit(q, 3), "seat 3 should be free");
            p.stopRiding();
            SubFrame g = sub.frame();
            h.assertTrue(sub.feetInside(g, p), "stood up outside the cabin");
            Box b = Box.feet(g.localX(p.getX(), p.getZ()), g.localY(p.getY()), g.localZ(p.getX(), p.getZ()), 0.3, 1.8);
            h.assertFalse(LocalCollider.anyIntersect(b, sub.solidBoxes()), "stood up inside furniture");
            h.assertTrue(sub.seatOf(p) < 0, "seat not released");
            h.assertFalse(sub.trySit(q, 0), "seated player must not take the pilot chair without standing up");
            h.succeed();
        }
    }

    @GameTest(template = T, timeoutTicks = 120)
    public static void savesAndLoads(GameTestHelper h) {
        SubmarineEntity sub = pool(h, 13);
        h.runAfterDelay(5, () -> {
            sub.airlock.clickOuter();
            sub.toggleLights();
        });
        h.runAfterDelay(60, () -> {
            CompoundTag tag = new CompoundTag();
            sub.saveWithoutId(tag);
            SubmarineEntity copy = SubmarineRegistry.SUBMARINE.get().create(h.getLevel());
            copy.load(tag);
            h.assertTrue(copy.airlock.outerTarget && copy.airlock.water > 0.99F, "airlock state lost");
            h.assertTrue(copy.lightsOn(), "lights state lost");
            h.assertTrue(Math.abs(copy.getYRot() - sub.getYRot()) < 1e-4, "heading lost");
            h.succeed();
        });
    }

    /** Headlights light the terrain ahead, stop at walls, follow the hull and leave plain water behind. */
    @GameTest(template = T, timeoutTicks = 200)
    public static void headlightsLightTheWayAhead(GameTestHelper h) {
        SubmarineEntity sub = pool(h, 13);
        for (int x = 0; x < 31; x++) for (int y = 1; y <= 13; y++) h.setBlock(x, y, 29, Blocks.STONE);   // wall ahead (+Z)
        BlockPos floorAhead = h.absolutePos(new BlockPos(15, 1, 27));
        h.runAfterDelay(5, () -> {
            h.assertTrue(h.getLevel().getBrightness(LightLayer.BLOCK, floorAhead) == 0, "should start dark");
            h.assertTrue(headlightBlocks(h) == 0, "light blocks before switching on");
            sub.toggleLights();
        });
        h.runAfterDelay(35, () -> {
            int light = h.getLevel().getBrightness(LightLayer.BLOCK, floorAhead);
            h.assertTrue(light >= 10, "sea floor ahead too dark: " + light);
            h.assertTrue(headlightBlocks(h) > 0 && headlightBlocks(h) <= 4, "light blocks: " + headlightBlocks(h));
            sub.setInputForTest(SubPhysics.RIGHT);
        });
        h.runAfterDelay(50, () -> {
            sub.setInputForTest(0);
            h.assertTrue(headlightBlocks(h) <= 4, "lamps left behind while turning: " + headlightBlocks(h));
            sub.toggleLights();
        });
        h.runAfterDelay(65, () -> {
            h.assertTrue(headlightBlocks(h) == 0, "light blocks left after switching off: " + headlightBlocks(h));
            h.assertTrue(h.getLevel().getFluidState(floorAhead).isSource(), "water not restored");
            sub.toggleLights();
        });
        h.runAfterDelay(85, () -> {
            h.assertTrue(headlightBlocks(h) > 0, "lights did not come back on");
            sub.discard();
            h.assertTrue(headlightBlocks(h) == 0, "light blocks left after removal: " + headlightBlocks(h));
            h.succeed();
        });
    }

    private static int headlightBlocks(GameTestHelper h) {
        int n = 0;
        for (int x = 0; x < 31; x++) for (int y = 1; y <= 13; y++) for (int z = 0; z < 31; z++)
            if (h.getBlockState(new BlockPos(x, y, z)).is(ModBlocks.FLASHLIGHT_LIGHT.get())) n++;
        return n;
    }
}
