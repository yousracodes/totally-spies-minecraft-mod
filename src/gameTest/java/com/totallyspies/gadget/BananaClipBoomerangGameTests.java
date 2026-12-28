package com.totallyspies.gadget;

import com.mojang.authlib.GameProfile;
import com.totallyspies.TotallySpies;
import com.totallyspies.entity.BananaClipBoomerangEntity;
import com.totallyspies.item.BananaClipBoomerangItem;
import com.totallyspies.registry.ModItems;
import com.totallyspies.registry.ModRecipeTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;

@GameTestHolder(TotallySpies.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BananaClipBoomerangGameTests {
    private static final String TEMPLATE = "trampoline_boots_test";

    private BananaClipBoomerangGameTests() {
    }

    @GameTest(template = TEMPLATE)
    public static void equipsAsHairClipThrowsFromWornAndCrafts(GameTestHelper helper) {
        Player player = survivalPlayer(helper, new BlockPos(1, 2, 4));
        ItemStack stack = new ItemStack(ModItems.BANANA_CLIP_BOOMERANG.get());
        helper.assertTrue(Mob.getEquipmentSlotForItem(stack) == EquipmentSlot.HEAD,
                "Banana Clip Boomerang must equip in the helmet/head slot like a hair clip");

        // Shift + right-click equips it as a hair clip
        player.setShiftKeyDown(true);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        InteractionResultHolder<ItemStack> equipResult = stack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        player.setShiftKeyDown(false);

        helper.assertTrue(equipResult.getResult().consumesAction(),
                "Shift + right-clicking Banana Clip Boomerang must equip it");
        helper.assertTrue(BananaClipBoomerangItem.isWearing(player),
                "Player must be recognized as wearing Banana Clip Boomerang on head");
        helper.assertTrue(player.getMainHandItem().isEmpty(),
                "Main hand should be empty after equipping Banana Clip Boomerang as hair clip");

        // Throwing directly from worn hair clip (Gadget Wheel path)
        helper.assertTrue(BananaClipBoomerangItem.tryThrowFromWorn(player),
                "Throwing Banana Clip Boomerang from worn hair clip must succeed");
        helper.assertTrue(player.getItemBySlot(EquipmentSlot.HEAD).getDamageValue() == 1,
                "Throwing from worn hair clip must consume 1 durability");
        helper.assertTrue(player.getCooldowns().isOnCooldown(ModItems.BANANA_CLIP_BOOMERANG.get()),
                "Throwing from worn hair clip must start item cooldown");

        AABB search = new AABB(helper.absolutePos(new BlockPos(0, 0, 0))).inflate(12.0D);
        List<BananaClipBoomerangEntity> thrown = helper.getLevel().getEntitiesOfClass(BananaClipBoomerangEntity.class, search);
        helper.assertTrue(thrown.size() == 1, "Throwing from worn hair clip must spawn one BananaClipBoomerangEntity");
        helper.assertTrue(thrown.get(0).isOutbound(), "Newly thrown boomerang must start in outbound phase");

        // Verify crafting recipe
        AbstractContainerMenu dummyMenu = new AbstractContainerMenu(null, -1) {
            @Override
            public ItemStack quickMoveStack(Player p, int index) {
                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(Player p) {
                return true;
            }
        };
        CraftingContainer grid = new TransientCraftingContainer(dummyMenu, 3, 3);
        grid.setItem(0, new ItemStack(Items.GOLD_INGOT));
        grid.setItem(1, new ItemStack(Items.YELLOW_DYE));
        grid.setItem(4, new ItemStack(Items.IRON_INGOT));
        grid.setItem(5, new ItemStack(Items.YELLOW_DYE));
        grid.setItem(6, new ItemStack(Items.GOLD_INGOT));
        grid.setItem(7, new ItemStack(Items.PINK_DYE));

        ItemStack crafted = helper.getLevel().getRecipeManager()
                .getRecipeFor(ModRecipeTypes.WOOHP_CRAFTING.get(), grid, helper.getLevel())
                .map(recipe -> recipe.assemble(grid, helper.getLevel().registryAccess()))
                .orElse(ItemStack.EMPTY);
        helper.assertTrue(crafted.is(ModItems.BANANA_CLIP_BOOMERANG.get()),
                "Gold ingots, yellow dye, iron ingot, and pink dye recipe must craft Banana Clip Boomerang");

        thrown.forEach(BananaClipBoomerangEntity::discard);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void boomerangHitsEnemyAndReturnsToThrowerHand(GameTestHelper helper) {
        buildFloor(helper);
        Player player = survivalPlayer(helper, new BlockPos(1, 2, 4));
        player.setYRot(-90.0F);
        player.setXRot(0.0F);

        ItemStack boomerangStack = new ItemStack(ModItems.BANANA_CLIP_BOOMERANG.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, boomerangStack);

        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(5, 2, 4));
        float startHealth = zombie.getHealth();

        InteractionResultHolder<ItemStack> throwResult = boomerangStack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(throwResult.getResult().consumesAction(), "Right-clicking Banana Clip Boomerang must throw it");
        helper.assertTrue(player.getMainHandItem().isEmpty(),
                "Throwing Banana Clip Boomerang in survival must remove it from hand while in flight");

        AABB search = new AABB(helper.absolutePos(new BlockPos(0, 0, 0))).inflate(14.0D);
        List<BananaClipBoomerangEntity> thrown = helper.getLevel().getEntitiesOfClass(BananaClipBoomerangEntity.class, search);
        helper.assertTrue(thrown.size() == 1, "Throwing Banana Clip Boomerang must spawn one entity");
        BananaClipBoomerangEntity boomerang = thrown.get(0);

        for (int tick = 0; tick < BananaClipBoomerangEntity.MAX_OUTBOUND_TICKS + BananaClipBoomerangEntity.MAX_RETURN_TICKS; tick++) {
            if (!boomerang.isRemoved()) {
                boomerang.tick();
            }
            zombie.tick();
            if (boomerang.isRemoved()) {
                break;
            }
        }

        helper.assertTrue(zombie.getHealth() < startHealth,
                "Thrown Banana Clip Boomerang must deal damage to the zombie");
        helper.assertTrue(boomerang.isRemoved(),
                "Boomerang entity must discard once caught by its thrower");
        helper.assertTrue(player.getMainHandItem().is(ModItems.BANANA_CLIP_BOOMERANG.get()),
                "Caught Banana Clip Boomerang must return to the player's main hand");
        helper.assertTrue(player.getMainHandItem().getDamageValue() == 1,
                "Returned Banana Clip Boomerang must retain the 1 durability cost from throwing");

        zombie.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void boomerangReturnsOnBlockHitAndMaxRange(GameTestHelper helper) {
        buildFloor(helper);
        helper.setBlock(5, 3, 4, Blocks.STONE);
        Player player = survivalPlayer(helper, new BlockPos(1, 2, 4));

        BananaClipBoomerangEntity blockBoomerang = new BananaClipBoomerangEntity(helper.getLevel(), player);
        blockBoomerang.setPos(player.getX() + 0.5D, player.getEyeY(), player.getZ());
        blockBoomerang.shoot(1.0D, 0.0D, 0.0D, BananaClipBoomerangEntity.THROW_SPEED, 0.0F);
        helper.getLevel().addFreshEntity(blockBoomerang);

        for (int tick = 0; tick < 6; tick++) {
            if (!blockBoomerang.isRemoved()) {
                blockBoomerang.tick();
            }
        }
        helper.assertTrue(blockBoomerang.isRemoved() || blockBoomerang.isReturning(),
                "Boomerang hitting a solid block must switch to returning phase");

        BananaClipBoomerangEntity rangeBoomerang = new BananaClipBoomerangEntity(helper.getLevel(), player);
        rangeBoomerang.setPos(player.getX(), player.getEyeY(), player.getZ());
        rangeBoomerang.shoot(0.0D, 1.0D, 0.0D, BananaClipBoomerangEntity.THROW_SPEED, 0.0F);
        helper.getLevel().addFreshEntity(rangeBoomerang);

        for (int tick = 0; tick < BananaClipBoomerangEntity.MAX_OUTBOUND_TICKS; tick++) {
            if (!rangeBoomerang.isRemoved()) {
                rangeBoomerang.tick();
            }
        }
        helper.assertTrue(rangeBoomerang.isReturning(),
                "Boomerang reaching max outbound ticks must begin returning");

        blockBoomerang.discard();
        rangeBoomerang.discard();
        helper.succeed();
    }

    private static void buildFloor(GameTestHelper helper) {
        for (int x = 0; x <= 12; x++) {
            for (int z = 0; z <= 7; z++) {
                helper.setBlock(x, 1, z, Blocks.STONE);
            }
        }
    }

    private static Player survivalPlayer(GameTestHelper helper, BlockPos pos) {
        Player player = new Player(helper.getLevel(), helper.absolutePos(pos), 0.0F,
                new GameProfile(UUID.randomUUID(), "banana-boomerang-test")) {
            @Override
            public boolean isSpectator() {
                return false;
            }

            @Override
            public boolean isCreative() {
                return false;
            }
        };
        Vec3 centered = helper.absoluteVec(new Vec3(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D));
        player.setPos(centered.x, centered.y, centered.z);
        return player;
    }
}
