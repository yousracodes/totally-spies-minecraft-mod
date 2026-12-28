package com.totallyspies.entity;

import com.totallyspies.TotallySpies;
import com.totallyspies.menu.AntigravityMotorcycleMenu;
import com.totallyspies.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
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
public final class AntigravityMotorcycleGameTests {
    private static final String TEMPLATE = "hoverboard_test";

    @GameTest(template = TEMPLATE)
    public static void placementConsumesItemAndRestoresFuel(GameTestHelper helper) {
        floor(helper);
        Player player = player(helper);
        AntigravityMotorcycleEntity stored = new AntigravityMotorcycleEntity(helper.getLevel(), 0, 0, 0);
        stored.getFuelContainer().setItem(0, new ItemStack(Items.COAL, 3));
        ItemStack stack = stored.getDropStack();
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos block = helper.absolutePos(new BlockPos(4, 1, 4));
        Vec3 hit = helper.absoluteVec(new Vec3(4.5D, 2.0D, 4.5D));
        UseOnContext context = new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(hit, Direction.UP, block, false));
        helper.assertTrue(ModItems.ANTIGRAVITY_MOTORCYCLE.get().useOn(context).consumesAction(), "Motorcycle must place on a solid block");
        List<AntigravityMotorcycleEntity> bikes = helper.getLevel().getEntitiesOfClass(AntigravityMotorcycleEntity.class,
                player.getBoundingBox().inflate(4.0D));
        helper.assertTrue(bikes.size() == 1, "Placement must create exactly one motorcycle");
        helper.assertTrue(stack.isEmpty(), "Survival placement must consume the item");
        helper.assertTrue(bikes.get(0).getFuelContainer().getItem(0).getCount() == 3, "Placed motorcycle must keep its coal");
        bikes.get(0).discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void riderSitsOnTheSeatAndOnlyOneRides(GameTestHelper helper) {
        AntigravityMotorcycleEntity bike = bike(helper, 2.01D);
        Player rider = player(helper);
        helper.assertTrue(bike.interact(rider, InteractionHand.MAIN_HAND).consumesAction(), "Right-click must mount the motorcycle");
        helper.assertTrue(rider.getVehicle() == bike && bike.shouldRiderSit(), "Rider must sit on the motorcycle");
        bike.positionRider(rider);
        helper.assertTrue(Math.abs(rider.getY() - (bike.getY() + AntigravityMotorcycleEntity.RIDER_Y_OFFSET)) < 1.0E-6D,
                "Rider must be placed at seat height");
        helper.assertTrue(Math.abs(rider.yBodyRot - bike.getYRot()) < 1.0E-4F, "Rider's body must face along the bike");
        Player second = player(helper);
        bike.interact(second, InteractionHand.MAIN_HAND);
        helper.assertTrue(second.getVehicle() == null && bike.getPassengers().size() == 1, "Only one rider fits");
        rider.setShiftKeyDown(true);
        rider.rideTick();
        helper.assertTrue(bike.getControllingPassenger() == null, "Sneaking must dismount");
        bike.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void coalPowersThrustAndEmptyBikeFalls(GameTestHelper helper) {
        AntigravityMotorcycleEntity bike = bike(helper, 4.0D);
        Player rider = mount(helper, bike);
        bike.acceptInput(rider, 0.0F, 0.0F, true, false);
        bike.tick();
        helper.assertTrue(!bike.isPowered() && bike.getDeltaMovement().y < 0.0D, "An empty motorcycle must descend");
        bike.getFuelContainer().setItem(0, new ItemStack(Items.COAL, 2));
        bike.acceptInput(rider, 0.0F, 0.0F, true, false);
        bike.tick();
        bike.acceptInput(rider, 0.0F, 0.0F, true, false);
        bike.tick();
        helper.assertTrue(bike.isPowered() && bike.getDeltaMovement().y > 0.0D, "Holding jump with coal must lift the motorcycle");
        helper.assertTrue(bike.getBurnTicks() == AntigravityMotorcycleEntity.COAL_BURN_TICKS - 2
                && bike.getFuelContainer().getItem(0).getCount() == 1, "Thrust must burn one coal, one tick at a time");
        for (int tick = 0; tick < 6; tick++) {
            bike.acceptInput(rider, 0.0F, 0.0F, false, false);
            bike.tick();
        }
        helper.assertTrue(!bike.isPowered() && bike.getBurnTicks() == AntigravityMotorcycleEntity.COAL_BURN_TICKS - 2,
                "Idling must not burn fuel");
        bike.getFuelContainer().setItem(0, new ItemStack(Items.DIRT));
        helper.assertTrue(!AntigravityMotorcycleEntity.isFuel(new ItemStack(Items.DIRT))
                && AntigravityMotorcycleEntity.isFuel(new ItemStack(Items.CHARCOAL)), "Only coal and charcoal are fuel");
        bike.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void drivingForwardMovesAlongTheBikeHeading(GameTestHelper helper) {
        AntigravityMotorcycleEntity bike = bike(helper, 2.01D);
        Player rider = mount(helper, bike);
        bike.getFuelContainer().setItem(0, new ItemStack(Items.COAL));
        double startX = bike.getX();
        for (int tick = 0; tick < 5; tick++) {
            bike.acceptInput(rider, 0.0F, 1.0F, false, false);
            bike.tick();
        }
        helper.assertTrue(Math.abs(bike.getX() - startX) < 1.0E-3D && bike.getBurnTicks() == 0,
                "Left/right input steers (client side) and must not slide the bike or burn fuel");
        double startZ = bike.getZ();
        for (int tick = 0; tick < 10; tick++) {
            bike.acceptInput(rider, 1.0F, 0.0F, false, false);
            bike.tick();
        }
        // Yaw 0 faces +Z.
        helper.assertTrue(bike.getZ() > startZ + 0.5D, "Forward input must drive the motorcycle forward");
        helper.assertTrue(bike.getDeltaMovement().horizontalDistance() <= 0.55D + 1.0E-6D, "Normal speed must stay capped");
        bike.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void seatedRiderCannotBeDrivenThroughCeilings(GameTestHelper helper) {
        AntigravityMotorcycleEntity bike = bike(helper, 2.5D);
        Player rider = mount(helper, bike);
        bike.getFuelContainer().setItem(0, new ItemStack(Items.COAL, 4));
        helper.setBlock(4, 5, 4, Blocks.STONE);
        for (int tick = 0; tick < 25; tick++) {
            bike.acceptInput(rider, 0.0F, 0.0F, true, false);
            bike.tick();
        }
        double ceiling = helper.absolutePos(new BlockPos(4, 5, 4)).getY();
        helper.assertTrue(bike.getY() + AntigravityMotorcycleEntity.RIDER_Y_OFFSET + rider.getBbHeight() <= ceiling + 1.0E-5D,
                "Thrust must stop before the rider's head enters a ceiling");
        bike.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void fuelMenuSaveAndPickupKeepCoal(GameTestHelper helper) {
        AntigravityMotorcycleEntity bike = bike(helper, 2.01D);
        Player player = player(helper);
        AntigravityMotorcycleMenu menu = new AntigravityMotorcycleMenu(0, player.getInventory(), bike);
        player.getInventory().setItem(9, new ItemStack(Items.COAL, 5));
        menu.quickMoveStack(player, 1 + AntigravityMotorcycleEntity.STORAGE_SLOTS);
        helper.assertTrue(bike.getFuelContainer().getItem(0).getCount() == 5 && player.getInventory().countItem(Items.COAL) == 0,
                "Shift-click must move coal into the motorcycle");
        helper.assertTrue(!menu.getSlot(0).mayPlace(new ItemStack(Items.DIRT)), "The fuel slot must reject non-fuel items");

        CompoundTag saved = bike.saveWithoutId(new CompoundTag());
        AntigravityMotorcycleEntity loaded = new AntigravityMotorcycleEntity(helper.getLevel(), 0, 0, 0);
        loaded.load(saved);
        helper.assertTrue(loaded.getFuelContainer().getItem(0).getCount() == 5, "World saves must keep the coal");

        bike.hurt(player.damageSources().playerAttack(player), 1.0F);
        helper.assertTrue(bike.isRemoved() && player.getInventory().countItem(ModItems.ANTIGRAVITY_MOTORCYCLE.get()) == 1
                && motorcycleDrops(helper, player).isEmpty(), "Hitting it must put exactly one motorcycle in the inventory");
        helper.assertTrue(!menu.stillValid(player), "Picking it up must close the fuel menu");
        ItemStack picked = player.getInventory().items.stream()
                .filter(stack -> stack.is(ModItems.ANTIGRAVITY_MOTORCYCLE.get())).findFirst().orElse(ItemStack.EMPTY);
        AntigravityMotorcycleEntity restored = new AntigravityMotorcycleEntity(helper.getLevel(), 0, 0, 0);
        restored.restoreFromItem(picked);
        helper.assertTrue(restored.getFuelContainer().getItem(0).getCount() == 5, "The picked up item must keep its coal");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void fullInventoryDropsMotorcycleWithItsCoal(GameTestHelper helper) {
        AntigravityMotorcycleEntity bike = bike(helper, 2.01D);
        bike.getFuelContainer().setItem(0, new ItemStack(Items.COAL, 5));
        Player player = player(helper);
        for (int slot = 0; slot < player.getInventory().items.size(); slot++) {
            player.getInventory().items.set(slot, new ItemStack(Items.DIRT, 64));
        }
        player.getInventory().offhand.set(0, new ItemStack(Items.DIRT, 64));
        bike.hurt(player.damageSources().playerAttack(player), 1.0F);
        List<ItemEntity> drops = motorcycleDrops(helper, player);
        helper.assertTrue(bike.isRemoved() && drops.size() == 1, "A full inventory must drop exactly one motorcycle");
        AntigravityMotorcycleEntity restored = new AntigravityMotorcycleEntity(helper.getLevel(), 0, 0, 0);
        restored.restoreFromItem(drops.get(0).getItem());
        helper.assertTrue(restored.getFuelContainer().getItem(0).getCount() == 5, "The dropped item must keep its coal");
        drops.get(0).discard();
        helper.succeed();
    }

    private static List<ItemEntity> motorcycleDrops(GameTestHelper helper, Player player) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(4.0D),
                entity -> entity.getItem().is(ModItems.ANTIGRAVITY_MOTORCYCLE.get()));
    }

    private static void floor(GameTestHelper helper) {
        for (int x = 2; x <= 7; x++) {
            for (int z = 2; z <= 7; z++) {
                helper.setBlock(x, 1, z, Blocks.STONE);
            }
        }
    }

    private static AntigravityMotorcycleEntity bike(GameTestHelper helper, double y) {
        floor(helper);
        Vec3 position = helper.absoluteVec(new Vec3(4.5D, y, 4.5D));
        AntigravityMotorcycleEntity bike = new AntigravityMotorcycleEntity(helper.getLevel(), position.x, position.y, position.z);
        helper.getLevel().addFreshEntity(bike);
        return bike;
    }

    private static Player player(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        Vec3 position = helper.absoluteVec(new Vec3(4.5D, 2.0D, 6.5D));
        player.setPos(position.x, position.y, position.z);
        player.getAbilities().instabuild = false;
        return player;
    }

    private static Player mount(GameTestHelper helper, AntigravityMotorcycleEntity bike) {
        Player player = player(helper);
        helper.assertTrue(player.startRiding(bike), "Test rider must mount the motorcycle");
        return player;
    }
}
