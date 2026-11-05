package com.totallyspies.movement;

import com.totallyspies.TotallySpies;
import com.totallyspies.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder(TotallySpies.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SuctionBootsGameTests {
    private static final String TEMPLATE = "suction_boots_test";

    @GameTest(template = TEMPLATE)
    public static void equipsInFeetSlot(GameTestHelper helper) {
        for (Item item : bootVariants()) {
            Player player = helper.makeMockPlayer();
            ItemStack boots = new ItemStack(item);
            helper.assertTrue(Mob.getEquipmentSlotForItem(boots) == EquipmentSlot.FEET, "Boots must belong in the feet slot");
            helper.assertTrue(boots.getMaxStackSize() == 1, "Boots must not stack");
            player.setItemInHand(InteractionHand.MAIN_HAND, boots);
            boots.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
            helper.assertTrue(SuctionBootsMovement.isWearingBoots(player), "Right-click must equip every boot color");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void attachesToEveryWallAndHoldsStill(GameTestHelper helper) {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            Player player = wallPlayer(helper, direction);
            for (Item item : bootVariants()) {
                player.setItemSlot(EquipmentSlot.FEET, new ItemStack(item));
                input(player, 1.0F, false, false);
                SuctionBootsMovement.tick(player);
                helper.assertTrue(SuctionBootsMovement.getSurface(player) == direction, "Every boot color must attach to " + direction);
                helper.assertTrue(player.isNoGravity(), "An attached player must not fall");
                input(player, 0.0F, false, false);
                player.fallDistance = 15.0F;
                SuctionBootsMovement.tick(player);
                helper.assertTrue(SuctionBootsMovement.getSurface(player) == direction, "Idle input must keep suction");
                helper.assertTrue(player.fallDistance == 0.0F, "Attachment must reset fall distance");
                SuctionBootsMovement.reset(player);
            }
            clearWall(helper, direction);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void wallToCeilingRemainsStable(GameTestHelper helper) {
        Player player = wallPlayer(helper, Direction.SOUTH);
        input(player, 1.0F, false, false);
        SuctionBootsMovement.tick(player);
        helper.assertTrue(SuctionBootsMovement.getSurface(player) == Direction.SOUTH, "Must begin on the wall");
        helper.setBlock(4, 4, 4, Blocks.STONE);
        Vec3 position = player.position();
        player.setPos(position.x, position.y + 0.15D, position.z);
        for (int tick = 0; tick < 5; tick++) {
            SuctionBootsMovement.tick(player);
            helper.assertTrue(SuctionBootsMovement.getSurface(player) == Direction.UP, "Inside corner must stay on the ceiling");
        }
        helper.assertTrue(player.isNoGravity(), "Ceiling walking must suspend gravity");
        SuctionBootsMovement.reset(player);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void removingBootsOrSupportRestoresGravity(GameTestHelper helper) {
        Player player = wallPlayer(helper, Direction.EAST);
        input(player, 1.0F, false, false);
        SuctionBootsMovement.tick(player);
        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        SuctionBootsMovement.tick(player);
        assertReleased(helper, player);

        player = wallPlayer(helper, Direction.WEST);
        input(player, 1.0F, false, false);
        SuctionBootsMovement.tick(player);
        clearWall(helper, Direction.WEST);
        SuctionBootsMovement.tick(player);
        assertReleased(helper, player);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void cannotAttachFromHandOrEmptyAir(GameTestHelper helper) {
        Player player = wallPlayer(helper, Direction.NORTH);
        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.SUCTION_BOOTS.get()));
        input(player, 1.0F, false, false);
        SuctionBootsMovement.tick(player);
        assertReleased(helper, player);

        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.SUCTION_BOOTS.get()));
        clearWall(helper, Direction.NORTH);
        input(player, 1.0F, false, false);
        SuctionBootsMovement.tick(player);
        assertReleased(helper, player);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void jumpAndSneakReleaseWithoutImmediateReattachment(GameTestHelper helper) {
        Player player = wallPlayer(helper, Direction.SOUTH);
        input(player, 1.0F, true, false);
        SuctionBootsMovement.tick(player);
        SuctionBootsMovement.tick(player);
        helper.assertTrue(SuctionBootsMovement.getSurface(player) != null, "Held entry jump must not detach");
        input(player, 1.0F, false, false);
        SuctionBootsMovement.tick(player);
        input(player, 1.0F, true, false);
        SuctionBootsMovement.tick(player);
        assertReleased(helper, player);
        helper.assertTrue(player.getDeltaMovement().z < 0.0D, "Jump must push away from the wall");
        input(player, 1.0F, false, false);
        for (int tick = 0; tick < 7; tick++) {
            SuctionBootsMovement.tick(player);
            helper.assertTrue(SuctionBootsMovement.getSurface(player) == null, "Release cooldown must prevent reattachment");
        }
        SuctionBootsMovement.reset(player);
        player = wallPlayer(helper, Direction.SOUTH);
        input(player, 1.0F, false, false);
        SuctionBootsMovement.tick(player);
        input(player, 1.0F, false, true);
        SuctionBootsMovement.tick(player);
        assertReleased(helper, player);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void liquidAndFlightReleaseSuction(GameTestHelper helper) {
        Player player = wallPlayer(helper, Direction.SOUTH);
        input(player, 1.0F, false, false);
        SuctionBootsMovement.tick(player);
        helper.setBlock(4, 2, 4, Blocks.WATER);
        SuctionBootsMovement.tick(player);
        assertReleased(helper, player);
        helper.setBlock(4, 2, 4, Blocks.AIR);
        SuctionBootsMovement.reset(player);

        player = wallPlayer(helper, Direction.SOUTH);
        input(player, 1.0F, false, false);
        SuctionBootsMovement.tick(player);
        player.getAbilities().flying = true;
        SuctionBootsMovement.tick(player);
        assertReleased(helper, player);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void preservesExistingGravityAndResetsOnReload(GameTestHelper helper) {
        Player player = wallPlayer(helper, Direction.EAST);
        player.setNoGravity(true);
        input(player, 1.0F, false, false);
        SuctionBootsMovement.tick(player);
        input(player, 0.0F, false, true);
        SuctionBootsMovement.tick(player);
        helper.assertTrue(player.isNoGravity(), "Releasing must preserve another source of no gravity");
        SuctionBootsMovement.reset(player);

        player = wallPlayer(helper, Direction.WEST);
        input(player, 1.0F, false, false);
        SuctionBootsMovement.tick(player);
        SuctionBootsMovement.reset(player);
        assertReleased(helper, player);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void playersWithTheSameEntityIdHaveIndependentState(GameTestHelper helper) {
        Player serverPlayer = wallPlayer(helper, Direction.SOUTH);
        Player clientCopy = wallPlayer(helper, Direction.SOUTH);
        clientCopy.setId(serverPlayer.getId());
        helper.assertTrue(serverPlayer.equals(clientCopy), "Regression setup must reproduce Minecraft entity equality");
        input(serverPlayer, 1.0F, false, false);
        SuctionBootsMovement.tick(serverPlayer);
        helper.assertTrue(SuctionBootsMovement.getSurface(clientCopy) == null, "Server attachment must not leak to the client copy");
        input(clientCopy, 1.0F, false, true);
        SuctionBootsMovement.tick(clientCopy);
        SuctionBootsMovement.reset(clientCopy);
        helper.assertTrue(SuctionBootsMovement.getSurface(serverPlayer) == Direction.SOUTH, "Resetting one copy must not detach the other");
        helper.assertTrue(serverPlayer.isNoGravity(), "One copy must not alter the other's gravity");
        SuctionBootsMovement.reset(serverPlayer);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void movementStaysTangentAndDiagonalSpeedIsLimited(GameTestHelper helper) {
        double speed = 0.18D;
        for (Direction direction : Direction.values()) {
            if (direction == Direction.DOWN) {
                continue;
            }
            Vec3 normal = Vec3.atLowerCornerOf(direction.getNormal());
            Vec3 straight = SuctionBootsMovement.surfaceVelocity(direction, 35.0F, 1.0F, 0.0F, speed);
            Vec3 diagonal = SuctionBootsMovement.surfaceVelocity(direction, 35.0F, 1.0F, 1.0F, speed);
            helper.assertTrue(Math.abs(straight.dot(normal) - 0.08D) < 1.0E-6D, "Motion must push toward the support");
            helper.assertTrue(Math.abs(straight.length() - diagonal.length()) < 1.0E-6D, "Diagonal motion must not increase speed");
            Vec3 tangent = straight.subtract(normal.scale(straight.dot(normal)));
            helper.assertTrue(Math.abs(tangent.length() - speed) < 1.0E-6D, "Surface motion must retain walking speed");
        }
        Player player = wallPlayer(helper, Direction.NORTH);
        SuctionBootsMovement.setInput(player, Float.NaN, Float.POSITIVE_INFINITY, false, false, false);
        SuctionBootsMovement.tick(player);
        assertReleased(helper, player);
        helper.succeed();
    }

    private static List<Item> bootVariants() {
        return List.of(ModItems.SUCTION_BOOTS.get(), ModItems.RED_SUCTION_BOOTS.get(), ModItems.YELLOW_SUCTION_BOOTS.get());
    }

    private static Player wallPlayer(GameTestHelper helper, Direction direction) {
        BlockPos wall = new BlockPos(4, 2, 4).relative(direction);
        helper.setBlock(wall, Blocks.STONE);
        helper.setBlock(wall.above(), Blocks.STONE);
        Player player = helper.makeMockPlayer();
        Vec3 position = helper.absoluteVec(new Vec3(4.5D + direction.getStepX() * 0.15D, 2.0D,
                4.5D + direction.getStepZ() * 0.15D));
        player.setPos(position.x, position.y, position.z);
        player.setYRot(direction.toYRot());
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.SUCTION_BOOTS.get()));
        return player;
    }

    private static void clearWall(GameTestHelper helper, Direction direction) {
        BlockPos wall = new BlockPos(4, 2, 4).relative(direction);
        helper.setBlock(wall, Blocks.AIR);
        helper.setBlock(wall.above(), Blocks.AIR);
    }

    private static void input(Player player, float forward, boolean jump, boolean release) {
        SuctionBootsMovement.setInput(player, forward, 0.0F, jump, release, false);
    }

    private static void assertReleased(GameTestHelper helper, Player player) {
        helper.assertTrue(SuctionBootsMovement.getSurface(player) == null, "Player must be detached");
        helper.assertTrue(!player.isNoGravity(), "Normal gravity must be restored");
    }
}
