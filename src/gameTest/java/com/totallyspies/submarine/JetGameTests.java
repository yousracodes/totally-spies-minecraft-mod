package com.totallyspies.submarine;

import com.mojang.authlib.GameProfile;
import com.totallyspies.recipe.WoohpShapedRecipe;
import com.totallyspies.submarine.math.Box;
import com.totallyspies.submarine.math.LocalCollider;
import com.totallyspies.submarine.math.SubFrame;
import com.totallyspies.submarine.math.SubPhysics;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** The Heartwing Spy Jet on a real server, on a stone floor in the submarine's 31x14x31 arena. */
@GameTestHolder(SubmarineModule.MODID)
@PrefixGameTestTemplate(false)
public class JetGameTests {
    private static final String T = "submarine_arena";

    private static JetEntity jet(GameTestHelper h, double height) {
        for (int x = 0; x < 31; x++) for (int z = 0; z < 31; z++) {
            h.setBlock(x, 0, z, Blocks.STONE);
            for (int y = 1; y <= 14; y++) h.setBlock(x, y, z, Blocks.AIR);
        }
        JetEntity jet = SubmarineRegistry.JET.get().create(h.getLevel());
        Vec3 c = h.absoluteVec(new Vec3(15.5, 1.0 + height, 14.5));
        jet.moveTo(c.x, c.y, c.z, 0, 0);
        jet.syncYaw();
        h.getLevel().addFreshEntity(jet);
        return jet;
    }

    private static ServerPlayer player(GameTestHelper h, JetEntity jet, double lx, double ly, double lz) {
        ServerPlayer p = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "jet_tester"));
        SubFrame f = jet.frame();
        p.moveTo(f.worldX(lx, lz), f.worldY(ly), f.worldZ(lx, lz), 0, 0);
        return p;
    }

    private static HullShape.Part part(HullShape.Action action, int index) {
        return HullShape.JET.parts.stream().filter(p -> p.action() == action && p.index() == index).findFirst().orElseThrow();
    }

    /** Really walks up the boarding steps from normal ground: no jumping, gravity already stopped by the floor blocks. */
    @GameTest(template = T, timeoutTicks = 60)
    public static void jetStepsClimbFromGround(GameTestHelper h) {
        JetEntity jet = jet(h, 0);
        jet.airlock.clickOuter();
        h.runAfterDelay(25, () -> {
            h.assertFalse(jet.airlock.outerSolid(), "door did not open");
            ArmorStand walker = walkAtDoor(h, jet);
            SubFrame f = jet.frame();
            double lx = f.localX(walker.getX(), walker.getZ()), ly = f.localY(walker.getY());
            h.assertTrue(Math.abs(lx) < 1 && ly > 2, "walker did not get up the steps, local x=" + lx + " y=" + ly);
            h.succeed();
        });
    }

    /** A low ceiling over the steps still stops the walker instead of letting the step-up push them into the blocks. */
    @GameTest(template = T, timeoutTicks = 60)
    public static void jetStepsRespectLowCeiling(GameTestHelper h) {
        JetEntity jet = jet(h, 0);
        jet.airlock.clickOuter();
        for (int x = 18; x < 31; x++) for (int z = 8; z < 18; z++) h.setBlock(x, 3, z, Blocks.STONE);   // 2 blocks of headroom
        h.runAfterDelay(25, () -> {
            h.assertFalse(jet.airlock.outerSolid(), "door did not open");
            ArmorStand walker = walkAtDoor(h, jet);
            h.assertTrue(!h.getLevel().getBlockCollisions(walker, walker.getBoundingBox()).iterator().hasNext(), "walker was pushed into the ceiling");
            h.assertTrue(jet.frame().localY(walker.getY()) < 0.3, "walker climbed through the ceiling");
            h.succeed();
        });
    }

    private static ArmorStand walkAtDoor(GameTestHelper h, JetEntity jet) {
        SubFrame f = jet.frame();
        ArmorStand walker = EntityType.ARMOR_STAND.create(h.getLevel());
        walker.setMaxUpStep(0.6F);   // like a player; armour stands do not step up on their own
        walker.moveTo(f.worldX(6, -1.5), h.absolutePos(new BlockPos(0, 1, 0)).getY(), f.worldZ(6, -1.5), 0, 0);
        h.getLevel().addFreshEntity(walker);
        double[] in = f.dirToWorld(-0.1, 0);
        for (int i = 0; i < 80; i++) {
            if (f.localX(walker.getX(), walker.getZ()) < 0.5) break;
            walker.move(MoverType.SELF, new Vec3(in[0], -0.08, in[1]));
        }
        return walker;
    }

    /** An empty jet left in the air comes down softly, stops on the ground and then costs nothing. */
    @GameTest(template = T, timeoutTicks = 200)
    public static void jetSettlesOnGround(GameTestHelper h) {
        JetEntity jet = jet(h, 4);
        double ground = h.absolutePos(new BlockPos(0, 1, 0)).getY();
        h.runAfterDelay(120, () -> {
            h.assertTrue(Math.abs(jet.getY() - ground) < 0.05, "jet should stand on the ground, height=" + (jet.getY() - ground));
            h.assertFalse(jet.blocked(jet.frame()), "jet sank into the ground");
            h.assertFalse(jet.isAirborne(), "landing gear still up");
            h.succeed();
        });
    }

    /** Hovers for its pilot, stays up without falling, and comes down once the pilot has left. */
    @GameTest(template = T, timeoutTicks = 260)
    public static void jetLandsAfterPilotLeaves(GameTestHelper h) {
        JetEntity jet = jet(h, 4);
        double ground = h.absolutePos(new BlockPos(0, 1, 0)).getY();
        CompoundTag data = new CompoundTag();
        jet.saveWithoutId(data);
        data.getList("EngineFuel", 10).add(new ItemStack(Items.COAL, 8).save(new CompoundTag()));
        jet.load(data);
        ServerPlayer p = player(h, jet, 1.125, 2.75, 3.5);
        h.assertTrue(jet.trySit(p, 0), "could not take the pilot seat");
        double[] hover = {0};
        h.runAfterDelay(40, () -> hover[0] = jet.getY());
        h.runAfterDelay(80, () -> {
            h.assertTrue(hover[0] > ground + 2, "dropped with a pilot aboard: " + (hover[0] - ground));
            h.assertTrue(Math.abs(jet.getY() - hover[0]) < 0.01, "does not hold its height");
            p.stopRiding();
            Vec3 away = h.absoluteVec(new Vec3(1.5, 1, 1.5));
            p.moveTo(away.x, away.y, away.z, 0, 0);
        });
        h.runAfterDelay(220, () -> {
            h.assertTrue(Math.abs(jet.getY() - ground) < 0.05, "empty jet still up: " + (jet.getY() - ground));
            h.assertFalse(jet.isAirborne(), "thrusters still on");
            h.succeed();
        });
    }

    /** Takes off, turns, and carries what is standing in the cabin. */
    @GameTest(template = T, timeoutTicks = 200)
    public static void jetFliesWithCargo(GameTestHelper h) {
        JetEntity jet = jet(h, 0);
        double y0 = jet.getY();
        SubFrame f = jet.frame();
        ArmorStand stand = EntityType.ARMOR_STAND.create(h.getLevel());
        stand.moveTo(f.worldX(0, -3), f.worldY(2.125), f.worldZ(0, -3), 0, 0);
        h.getLevel().addFreshEntity(stand);
        h.runAfterDelay(5, () -> jet.setInputForTest(SubPhysics.UP));
        h.runAfterDelay(20, () -> jet.setInputForTest(SubPhysics.RIGHT));
        h.runAfterDelay(50, () -> {
            SubFrame g = jet.frame();
            h.assertTrue(jet.getY() > y0 + 2, "no lift-off: " + (jet.getY() - y0));
            h.assertTrue(Math.abs(g.yaw) > 45, "did not turn, yaw=" + g.yaw);
            h.assertTrue(jet.isAirborne(), "landing gear still down");
            h.assertTrue(jet.feetInside(g, stand), "cargo left the cabin");
            h.assertTrue(Math.abs(g.localY(stand.getY()) - 2.125) < 0.05, "cargo not on the floor: " + g.localY(stand.getY()));
            jet.setInputForTest(0);
            jet.discard();
            h.succeed();
        });
    }

    /** From the foot of the steps a player can walk to every seat, locker and table; with the door shut they can't get in. */
    @GameTest(template = T, timeoutTicks = 20)
    public static void jetCabinIsWalkable(GameTestHelper h) {
        Set<Long> open = walk(HullShape.JET.solid(false, true)), closed = walk(HullShape.JET.solid(true, true));
        for (SubmarineGeometry.Seat s : HullShape.JET.seats) {
            double[] at = s.standSpots()[0];
            Box b = Box.feet(at[0], at[1], at[2], 0.3, 1.8);
            h.assertFalse(LocalCollider.anyIntersect(b, HullShape.JET.solid(true, true)), "stand-up spot of " + s.id() + " is blocked");
            h.assertTrue(near(open, at[0], at[2], 0.3), "cannot walk to " + s.id());
        }
        h.assertTrue(near(open, 1.3, -4.5, 0.3), "cannot walk to the port locker");
        h.assertTrue(near(open, -1.3, -4.5, 0.3), "cannot walk to the starboard locker");
        h.assertFalse(near(closed, 0, -3, 0.5), "closed door lets people in");
        h.succeed();
    }

    /** Flood fill with the real collision code: 0.2-block steps from outside the door, with gravity and step-up. */
    private static Set<Long> walk(List<Box> solid) {
        Set<Long> seen = new HashSet<>();
        ArrayDeque<double[]> todo = new ArrayDeque<>();
        todo.add(new double[]{6, 0, -1.6});
        while (!todo.isEmpty()) {
            double[] p = todo.poll();
            if (Math.abs(p[0]) > 7 || Math.abs(p[2]) > 7 || !seen.add(cell(p[0], p[2]) * 16 + Math.round(p[1] * 2))) continue;
            for (int i = 0; i < 4; i++) {
                double dx = i == 0 ? 0.2 : i == 1 ? -0.2 : 0, dz = i == 2 ? 0.2 : i == 3 ? -0.2 : 0;
                LocalCollider.Result r = LocalCollider.collide(Box.feet(p[0], p[1], p[2], 0.3, 1.8), dx, -0.08, dz, solid, 0.6, true);
                double y = p[1] + r.dy;
                y += LocalCollider.clip(1, Box.feet(p[0] + r.dx, y, p[2] + r.dz, 0.3, 1.8), -Math.max(0, y), solid);
                if (Math.abs(r.dx) + Math.abs(r.dz) > 0.19) todo.add(new double[]{p[0] + r.dx, Math.max(0, y), p[2] + r.dz});
            }
        }
        Set<Long> cells = new HashSet<>();
        for (long s : seen) if (Math.floorMod(s, 16) >= 4) cells.add(Math.floorDiv(s, 16L));   // at cabin floor height
        return cells;
    }

    private static long cell(double x, double z) { return Math.round(x * 5) * 1000 + Math.round(z * 5); }

    private static boolean near(Set<Long> cells, double x, double z, double r) {
        for (double dx = -r; dx <= r; dx += 0.1) for (double dz = -r; dz <= r; dz += 0.1) if (cells.contains(cell(x + dx, z + dz))) return true;
        return false;
    }

    /** Lockers, table items, fuel, paint and lights survive packing up and unpacking. */
    @GameTest(template = T, timeoutTicks = 60)
    public static void jetPacksWithContents(GameTestHelper h) {
        JetEntity jet = jet(h, 0);
        ServerPlayer p = player(h, jet, 0, 2.125, -3);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND, 2));
        jet.interactPart(p, part(HullShape.Action.TABLE, 7));
        h.assertTrue(jet.getTableItem(7).is(Items.DIAMOND) && p.getMainHandItem().getCount() == 1, "item not placed on the locker top");
        CompoundTag data = new CompoundTag();
        jet.saveWithoutId(data);
        CompoundTag stored = new ItemStack(Items.EMERALD, 5).save(new CompoundTag()), coal = new ItemStack(Items.COAL, 8).save(new CompoundTag());
        data.getList("PortStorage", 10).add(stored);
        data.getList("EngineFuel", 10).add(coal);
        jet.load(data);
        jet.setSkin(3);
        jet.toggleLights();
        ItemStack packed = jet.createPackedItem();
        jet.destroy(true);
        h.assertTrue(packed.is(SubmarineRegistry.JET_ITEM.get()), "packed as the wrong item");
        List<ItemEntity> drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, jet.getBoundingBox().inflate(3), e -> e.getItem().is(SubmarineRegistry.JET_ITEM.get()));
        h.assertTrue(drops.size() == 1 && ItemStack.isSameItemSameTags(drops.get(0).getItem(), packed), "jet should drop once, with its contents");
        drops.get(0).discard();

        JetEntity again = SubmarineRegistry.JET.get().create(h.getLevel());
        again.loadFromPackedItem(packed);
        CompoundTag out = new CompoundTag();
        again.saveWithoutId(out);
        h.assertTrue(again.getTableItem(7).is(Items.DIAMOND), "table item lost");
        h.assertTrue(ItemStack.of(out.getList("PortStorage", 10).getCompound(0)).getCount() == 5, "locker contents lost");
        h.assertTrue(again.hasFuelVisual() && again.hasFuel(), "fuel lost");
        h.assertTrue(again.skin() == 3 && again.lightsOn(), "paint or lights lost");
        h.succeed();
    }

    /** Sneak-free basics through the real packets' entry points: seats, containers, no jet inside a jet, dye. */
    @GameTest(template = T, timeoutTicks = 60)
    public static void jetInteractions(GameTestHelper h) {
        JetEntity jet = jet(h, 0);
        ServerPlayer pilot = player(h, jet, 0, 2.125, -3), guest = player(h, jet, 0, 2.125, -3);
        jet.interactPart(pilot, part(HullShape.Action.SEAT, 0));
        jet.interactPart(guest, part(HullShape.Action.SEAT, 4));
        h.assertTrue(jet.isPilot(pilot) && jet.seatOf(guest) == 4, "seats not taken");
        pilot.stopRiding();
        h.assertTrue(jet.feetInside(jet.frame(), pilot), "pilot stood up outside the jet");

        ServerPlayer painter = player(h, jet, 5, 0, 0);
        painter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.YELLOW_DYE));
        jet.interactHull(painter);
        h.assertTrue(jet.skin() == 5 && painter.getMainHandItem().isEmpty(), "dye did not repaint the jet");

        ServerPlayer nester = player(h, jet, 0, 2.125, -3);
        nester.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SubmarineRegistry.JET_ITEM.get()));
        jet.interactPart(nester, part(HullShape.Action.TABLE, 0));
        h.assertTrue(jet.getTableItem(0).isEmpty(), "a jet must not fit inside a jet");
        h.succeed();
    }

    /** Placing the item parks a jet clear of the ground with its steps at the clicked spot. */
    @GameTest(template = T, timeoutTicks = 60)
    public static void jetItemPlacesJet(GameTestHelper h) {
        jet(h, 0).discard();
        ServerPlayer p = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "jet_owner"));
        Vec3 at = h.absoluteVec(new Vec3(15.5, 1, 3.5));
        p.moveTo(at.x, at.y, at.z, 0, 40);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SubmarineRegistry.JET_ITEM.get()));
        p.getMainHandItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        List<JetEntity> jets = h.getLevel().getEntitiesOfClass(JetEntity.class, p.getBoundingBox().inflate(20));
        h.assertTrue(jets.size() == 1 && p.getMainHandItem().isEmpty(), "expected one jet, got " + jets.size());
        SubFrame f = jets.get(0).frame();
        h.assertTrue(f.localX(p.getX(), p.getZ()) > 5, "door side should face the player, local x=" + f.localX(p.getX(), p.getZ()));
        jets.get(0).discard();
        h.succeed();
    }

    @GameTest(template = T, timeoutTicks = 20)
    public static void jetRecipeLoads(GameTestHelper h) {
        var recipe = h.getLevel().getRecipeManager().byKey(new ResourceLocation(SubmarineModule.MODID, "heartwing_jet")).orElse(null);
        h.assertTrue(recipe instanceof WoohpShapedRecipe, "recipe missing: " + recipe);
        h.assertTrue(recipe.getResultItem(h.getLevel().registryAccess()).is(SubmarineRegistry.JET_ITEM.get()), "recipe makes the wrong item");
        h.assertTrue(recipe.getIngredients().size() == 9, "recipe should fill the grid");
        h.succeed();
    }
}
