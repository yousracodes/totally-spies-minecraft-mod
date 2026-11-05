package com.totallyspies.entity;

import com.totallyspies.TotallySpies;
import com.totallyspies.menu.HoverboardMenu;
import com.totallyspies.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder(TotallySpies.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HoverboardGameTests {
    private static final String TEMPLATE = "hoverboard_test";

    @GameTest(template = TEMPLATE)
    public static void placementConsumesItemAndRestoresFuel(GameTestHelper helper) {
        floor(helper);
        Player player = player(helper);
        HoverboardEntity stored = new HoverboardEntity(helper.getLevel(), 0, 0, 0);
        stored.getFuelContainer().setItem(0, new ItemStack(Items.COAL, 3));
        ItemStack stack = stored.getDropStack();
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos block = helper.absolutePos(new BlockPos(4, 1, 4));
        Vec3 hit = helper.absoluteVec(new Vec3(4.5D, 2.0D, 4.5D));
        UseOnContext context = new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(hit, Direction.UP, block, false));
        helper.assertTrue(ModItems.HOVERBOARD.get().useOn(context).consumesAction(), "Board must place on a solid block");
        List<HoverboardEntity> boards = helper.getLevel().getEntitiesOfClass(HoverboardEntity.class,
                player.getBoundingBox().inflate(4.0D));
        helper.assertTrue(boards.size() == 1, "Placement must create exactly one board");
        helper.assertTrue(stack.isEmpty(), "Survival placement must consume one board item");
        helper.assertTrue(boards.get(0).getFuelContainer().getItem(0).getCount() == 3, "Placed board must retain its stored coal");
        boards.get(0).discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void rightClickMountsOnlyOneStandingRider(GameTestHelper helper) {
        HoverboardEntity board = board(helper, 2.01D);
        Player rider = player(helper);
        helper.assertTrue(board.interact(rider, InteractionHand.MAIN_HAND).consumesAction(), "Right-click must mount the board");
        helper.assertTrue(rider.getVehicle() == board && !board.shouldRiderSit(), "Rider must stand on the board");
        Player second = player(helper);
        board.interact(second, InteractionHand.MAIN_HAND);
        helper.assertTrue(second.getVehicle() == null && board.getPassengers().size() == 1, "A board only supports one rider");
        rider.setShiftKeyDown(true);
        rider.rideTick();
        helper.assertTrue(board.getControllingPassenger() == null, "Dismounting must clear the rider");
        board.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void emptyBoardCannotThrust(GameTestHelper helper) {
        HoverboardEntity board = board(helper, 4.0D);
        Player rider = mount(helper, board);
        board.acceptInput(rider, 0.0F, 0.0F, true);
        board.tick();
        helper.assertTrue(!board.isPowered() && board.getDeltaMovement().y < 0.0D, "An empty board must descend instead of thrusting");
        helper.assertTrue(!rider.getAbilities().flying && !rider.getAbilities().mayfly, "Riding must not grant creative flight");
        board.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void holdingJumpSustainsThrustAndReleaseStopsIt(GameTestHelper helper) {
        HoverboardEntity board = board(helper, 4.0D);
        Player rider = mount(helper, board);
        board.getFuelContainer().setItem(0, new ItemStack(Items.COAL, 2));
        board.acceptInput(rider, 0.0F, 0.0F, true);
        board.tick();
        helper.assertTrue(board.isPowered() && board.getDeltaMovement().y > 0.0D, "Holding jump with fuel must lift the board");
        helper.assertTrue(board.getBurnTicks() == 1599 && board.getFuelContainer().getItem(0).getCount() == 1,
                "Starting thrust must consume exactly one coal and one powered tick");
        for (int tick = 0; tick < 12; tick++) {
            board.acceptInput(rider, 0.0F, 0.0F, true);
            board.tick();
        }
        helper.assertTrue(board.isPowered() && board.getBurnTicks() == 1587 && board.getDeltaMovement().y > 0.0D,
                "Holding jump must sustain lift and consume fuel every tick");
        double upwardSpeed = board.getDeltaMovement().y;
        board.acceptInput(rider, 0.0F, 0.0F, false);
        board.tick();
        helper.assertTrue(!board.isPowered() && board.getBurnTicks() == 1587
                && board.getDeltaMovement().y < upwardSpeed, "Release must stop thrust immediately and restore gravity");
        board.acceptInput(rider, 0.0F, 0.0F, true);
        board.tick();
        helper.assertTrue(board.isPowered() && board.getBurnTicks() == 1586, "Holding again must resume thrust");
        rider.stopRiding();
        int remaining = board.getBurnTicks();
        board.tick();
        helper.assertTrue(!board.isPowered() && board.getBurnTicks() == remaining, "Dismounting must stop fuel use immediately");
        board.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void idleAndInvalidFuelAreNotConsumed(GameTestHelper helper) {
        HoverboardEntity board = board(helper, 4.0D);
        Player rider = mount(helper, board);
        board.getFuelContainer().setItem(0, new ItemStack(Items.CHARCOAL, 2));
        for (int tick = 0; tick < 8; tick++) {
            board.acceptInput(rider, 0.0F, 0.0F, false);
            board.tick();
        }
        helper.assertTrue(board.getFuelContainer().getItem(0).getCount() == 2 && board.getBurnTicks() == 0,
                "Idle boards must not burn stored charcoal");
        board.getFuelContainer().setItem(0, new ItemStack(Items.DIRT, 2));
        board.acceptInput(rider, 0.0F, 0.0F, true);
        board.tick();
        helper.assertTrue(!board.isPowered() && board.getFuelContainer().getItem(0).getCount() == 2,
                "Invalid fuel must not power the board or be consumed");
        board.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void outsidersAndNonFiniteControlsAreIgnored(GameTestHelper helper) {
        HoverboardEntity board = board(helper, 4.0D);
        Player rider = mount(helper, board);
        board.getFuelContainer().setItem(0, new ItemStack(Items.COAL, 2));
        board.acceptInput(player(helper), 1.0F, 1.0F, true);
        board.tick();
        board.acceptInput(rider, Float.NaN, Float.POSITIVE_INFINITY, true);
        board.tick();
        helper.assertTrue(!board.isPowered() && board.getBurnTicks() == 0, "Only finite controls from the actual rider may power the board");
        helper.assertTrue(Double.isFinite(board.getX()) && Double.isFinite(board.getY()), "Invalid controls must not corrupt positions");
        board.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void worldSaveAndItemPickupPreserveFuel(GameTestHelper helper) {
        HoverboardEntity board = board(helper, 4.0D);
        Player rider = mount(helper, board);
        board.setCustomName(Component.literal("Test Hoverboard"));
        board.getFuelContainer().setItem(0, new ItemStack(Items.CHARCOAL, 4));
        board.acceptInput(rider, 0.0F, 0.0F, true);
        board.tick();
        CompoundTag saved = board.saveWithoutId(new CompoundTag());
        HoverboardEntity loaded = new HoverboardEntity(helper.getLevel(), 0, 0, 0);
        loaded.load(saved);
        helper.assertTrue(loaded.getBurnTicks() == 1599 && loaded.getFuelContainer().getItem(0).getCount() == 3,
                "World saves must preserve unused charcoal and burn time");
        helper.assertTrue(!loaded.isPowered(), "Loading must not restart the engine without input");
        HoverboardEntity replaced = new HoverboardEntity(helper.getLevel(), 0, 0, 0);
        replaced.restoreFromItem(board.getDropStack());
        helper.assertTrue(replaced.getBurnTicks() == 1599 && replaced.getFuelContainer().getItem(0).getCount() == 3,
                "Pickup items must preserve fuel and stored burn time");
        helper.assertTrue(replaced.getName().getString().equals("Test Hoverboard"), "Pickup must preserve the custom name");
        board.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void fuelMenuTransfersWithoutDuplication(GameTestHelper helper) {
        HoverboardEntity board = board(helper, 2.01D);
        Player player = player(helper);
        HoverboardMenu menu = new HoverboardMenu(0, player.getInventory(), board);
        player.getInventory().setItem(9, new ItemStack(Items.COAL, 5));
        menu.quickMoveStack(player, 1);
        helper.assertTrue(board.getFuelContainer().getItem(0).getCount() == 5 && player.getInventory().countItem(Items.COAL) == 0,
                "Shift-click must transfer coal into the board");
        menu.quickMoveStack(player, 0);
        helper.assertTrue(board.getFuelContainer().isEmpty() && player.getInventory().countItem(Items.COAL) == 5,
                "Removing fuel must return exactly the original count");
        helper.assertTrue(!menu.getSlot(0).mayPlace(new ItemStack(Items.DIRT)), "The fuel slot must reject non-fuel items");
        Player rider = mount(helper, board);
        helper.assertTrue(!menu.stillValid(player) && menu.stillValid(rider), "Only the current rider may access a mounted board");
        board.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void pickupDropsOneBoardAndClearsTheOldInventory(GameTestHelper helper) {
        HoverboardEntity board = board(helper, 2.01D);
        Player player = player(helper);
        board.getFuelContainer().setItem(0, new ItemStack(Items.COAL, 3));
        HoverboardMenu menu = new HoverboardMenu(0, player.getInventory(), board);
        board.hurt(player.damageSources().playerAttack(player), 1.0F);
        List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(4.0D),
                entity -> entity.getItem().is(ModItems.HOVERBOARD.get()));
        helper.assertTrue(board.isRemoved() && drops.size() == 1, "Pickup must remove the entity and drop exactly one board");
        helper.assertTrue(board.getFuelContainer().isEmpty() && !menu.stillValid(player), "Pickup must invalidate the menu and clear its old fuel reference");
        HoverboardEntity restored = new HoverboardEntity(helper.getLevel(), 0, 0, 0);
        restored.restoreFromItem(drops.get(0).getItem());
        helper.assertTrue(restored.getFuelContainer().getItem(0).getCount() == 3, "Dropped board must contain its fuel");
        drops.get(0).discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void riderCannotBeDrivenThroughCeilingsOrWalls(GameTestHelper helper) {
        HoverboardEntity board = board(helper, 2.5D);
        Player rider = mount(helper, board);
        board.getFuelContainer().setItem(0, new ItemStack(Items.COAL, 4));
        helper.setBlock(4, 5, 4, Blocks.STONE);
        for (int tick = 0; tick < 25; tick++) {
            board.acceptInput(rider, 0.0F, 0.0F, tick % 6 == 0);
            board.tick();
        }
        double ceiling = helper.absolutePos(new BlockPos(4, 5, 4)).getY();
        helper.assertTrue(board.getY() + board.getBbHeight() + rider.getBbHeight() <= ceiling + 1.0E-5D,
                "Thrust must stop before the rider's head enters a ceiling");
        helper.setBlock(4, 5, 4, Blocks.AIR);
        for (int y = 1; y <= 6; y++) {
            helper.setBlock(4, y, 6, Blocks.STONE);
        }
        for (int tick = 0; tick < 25; tick++) {
            board.acceptInput(rider, 1.0F, 0.0F, false);
            board.tick();
        }
        double wall = helper.absolutePos(new BlockPos(4, 2, 6)).getZ();
        helper.assertTrue(board.getBoundingBox().maxZ <= wall + 1.0E-5D, "Driving must not pass through a wall");
        board.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void boostSpeedsUpFlightAndReleaseRestoresLimits(GameTestHelper helper) {
        HoverboardEntity board = board(helper, 4.0D);
        Player rider = mount(helper, board);
        board.getFuelContainer().setItem(0, new ItemStack(Items.COAL));
        board.setDeltaMovement(0.0D, 0.55D, 0.5D);
        board.acceptInput(rider, 1.0F, 0.0F, true, true);
        board.tick();
        helper.assertTrue(board.getDeltaMovement().y > 0.55D
                && board.getDeltaMovement().horizontalDistance() > 0.5D,
                "Boost must accelerate climbing and forward flight beyond normal limits");
        board.acceptInput(rider, 1.0F, 0.0F, true, false);
        board.tick();
        helper.assertTrue(board.getDeltaMovement().y <= 0.55D
                && board.getDeltaMovement().horizontalDistance() <= 0.500001D,
                "Releasing boost must restore normal speed limits");
        rider.stopRiding();
        board.getFuelContainer().clearContent();
        board.discard();
        HoverboardEntity empty = board(helper, 4.0D);
        Player emptyRider = mount(helper, empty);
        empty.acceptInput(emptyRider, 1.0F, 0.0F, true, true);
        empty.tick();
        helper.assertTrue(!empty.isPowered() && empty.getDeltaMovement().y < 0.0D,
                "Boost must not grant flight without fuel");
        empty.discard();
        helper.succeed();
    }

    private static void floor(GameTestHelper helper) {
        for (int x = 2; x <= 7; x++) {
            for (int z = 2; z <= 7; z++) {
                helper.setBlock(x, 1, z, Blocks.STONE);
            }
        }
    }

    private static HoverboardEntity board(GameTestHelper helper, double y) {
        floor(helper);
        Vec3 position = helper.absoluteVec(new Vec3(4.5D, y, 4.5D));
        HoverboardEntity board = new HoverboardEntity(helper.getLevel(), position.x, position.y, position.z);
        helper.getLevel().addFreshEntity(board);
        return board;
    }

    private static Player player(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        Vec3 position = helper.absoluteVec(new Vec3(4.5D, 2.0D, 6.5D));
        player.setPos(position.x, position.y, position.z);
        player.getAbilities().instabuild = false;
        return player;
    }

    private static Player mount(GameTestHelper helper, HoverboardEntity board) {
        Player player = player(helper);
        helper.assertTrue(player.startRiding(board), "Test rider must mount the board");
        return player;
    }
}
