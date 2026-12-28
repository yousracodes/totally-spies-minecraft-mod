package com.totallyspies.gadget;

import com.mojang.authlib.GameProfile;
import com.totallyspies.TotallySpies;
import com.totallyspies.blockentity.GadgetDisplayBlockEntity;
import com.totallyspies.item.AllWeatherUmbrellaItem;
import com.totallyspies.registry.ModBlocks;
import com.totallyspies.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.UUID;

@GameTestHolder(TotallySpies.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GadgetPlacementGameTests {
    private static final String TEMPLATE = "trampoline_boots_test";
    private static final BlockPos FLOOR = new BlockPos(3, 1, 3);
    private static final BlockPos SPOT = FLOOR.above();

    private GadgetPlacementGameTests() {
    }

    @GameTest(template = TEMPLATE)
    public static void everyGadgetPlacesAndPicksUpIntact(GameTestHelper helper) {
        Player player = sneakingPlayer(helper);
        BlockPos pos = helper.absolutePos(SPOT);
        for (String id : GadgetPlacement.placeableIds()) {
            Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(TotallySpies.MOD_ID, id));
            helper.assertTrue(item != null && item != Items.AIR, id + " must be a registered item");
            ItemStack original = new ItemStack(item);
            original.getOrCreateTag().putString("PlacementTest", id);
            if (original.isDamageableItem()) {
                original.setDamageValue(3);
            }

            player.setShiftKeyDown(true);
            player.setItemInHand(InteractionHand.MAIN_HAND, original.copy());
            helper.assertTrue(click(helper, player, Direction.UP), id + " must place on a floor");
            helper.assertBlockPresent(ModBlocks.GADGET_DISPLAY.get(), SPOT);
            helper.assertTrue(player.getMainHandItem().isEmpty(), id + " must leave the hand");

            GadgetDisplayBlockEntity display = (GadgetDisplayBlockEntity) helper.getLevel().getBlockEntity(pos);
            GadgetDisplayBlockEntity reloaded = new GadgetDisplayBlockEntity(pos, display.getBlockState());
            reloaded.load(display.saveWithoutMetadata());
            helper.assertTrue(ItemStack.matches(original, reloaded.getGadget()), id + " must survive save and load");

            AABB box = helper.getBlockState(SPOT).getShape(helper.getLevel(), pos).bounds();
            helper.assertTrue(new AABB(0, 0, 0, 1, 1, 1).inflate(1.0E-4D).intersect(box).equals(box),
                    id + " must fit inside its block");

            player.setShiftKeyDown(false);
            helper.getBlockState(SPOT).use(helper.getLevel(), player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            helper.assertBlockPresent(Blocks.AIR, SPOT);
            helper.assertTrue(ItemStack.matches(original, player.getMainHandItem()), id + " must be picked up intact");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void breakingDropsTheSameGadget(GameTestHelper helper) {
        Player player = sneakingPlayer(helper);
        ItemStack original = new ItemStack(ModItems.HAIR_DRYER.get());
        original.setDamageValue(7);
        player.setItemInHand(InteractionHand.MAIN_HAND, original.copy());
        helper.assertTrue(click(helper, player, Direction.UP), "Hair dryer must place");
        BlockPos pos = helper.absolutePos(SPOT);
        helper.getLevel().destroyBlock(pos, true);
        List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1.0D));
        helper.assertTrue(drops.size() == 1 && ItemStack.matches(original, drops.get(0).getItem()),
                "Breaking must drop exactly the placed gadget");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void otherClicksKeepTheirGadgetAction(GameTestHelper helper) {
        Player player = sneakingPlayer(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.X_RAY_GLASSES.get()));
        helper.assertFalse(click(helper, player, Direction.NORTH), "Sneak-clicking a wall must not place");

        ItemStack umbrella = new ItemStack(ModItems.ALL_WEATHER_UMBRELLA.get());
        AllWeatherUmbrellaItem.setActive(umbrella, true, helper.getLevel().getGameTime());
        player.setItemInHand(InteractionHand.MAIN_HAND, umbrella);
        helper.assertFalse(click(helper, player, Direction.UP), "An active umbrella must keep its energy pulse");

        player.setShiftKeyDown(false);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.BINOCULARS.get()));
        helper.assertFalse(click(helper, player, Direction.UP), "A normal click must not place");
        helper.assertBlockPresent(Blocks.AIR, SPOT);
        helper.succeed();
    }

    private static boolean click(GameTestHelper helper, Player player, Direction face) {
        BlockPos pos = helper.absolutePos(FLOOR);
        return ForgeHooks.onRightClickBlock(player, InteractionHand.MAIN_HAND, pos,
                new BlockHitResult(Vec3.atCenterOf(pos), face, pos, false)).isCanceled();
    }

    private static Player sneakingPlayer(GameTestHelper helper) {
        helper.setBlock(FLOOR, Blocks.STONE);
        helper.setBlock(SPOT, Blocks.AIR);
        Player player = new Player(helper.getLevel(), helper.absolutePos(new BlockPos(1, 2, 1)), 0.0F,
                new GameProfile(UUID.randomUUID(), "placement-test")) {
            @Override
            public boolean isSpectator() {
                return false;
            }

            @Override
            public boolean isCreative() {
                return false;
            }
        };
        Vec3 spot = helper.absoluteVec(new Vec3(1.5D, 2.0D, 1.5D));
        player.setPos(spot.x, spot.y, spot.z);
        player.setShiftKeyDown(true);
        return player;
    }
}
