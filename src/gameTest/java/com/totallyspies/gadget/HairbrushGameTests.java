package com.totallyspies.gadget;

import com.mojang.authlib.GameProfile;
import com.totallyspies.TotallySpies;
import com.totallyspies.entity.HairbrushGrappleEntity;
import com.totallyspies.item.HairbrushItem;
import com.totallyspies.registry.ModItems;
import com.totallyspies.registry.ModRecipeTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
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
public final class HairbrushGameTests {
    private static final String TEMPLATE = "trampoline_boots_test";

    private HairbrushGameTests() {
    }

    @GameTest(template = TEMPLATE)
    public static void firesHookSyncsOwnerAndCrafts(GameTestHelper helper) {
        Player player = survivalPlayer(helper, new BlockPos(2, 2, 4));
        player.setYRot(-90.0F);
        player.setXRot(-25.0F);

        ItemStack stack = new ItemStack(ModItems.HAIRBRUSH.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);

        InteractionResultHolder<ItemStack> result = stack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(result.getResult().consumesAction(),
                "Right-clicking Hairbrush must fire the grappling hook");
        helper.assertTrue(stack.getDamageValue() == 1,
                "Firing Hairbrush must consume 1 durability");

        HairbrushGrappleEntity hook = HairbrushGrappleEntity.getActiveHook(player);
        helper.assertTrue(hook != null && hook.isAlive(),
                "Firing Hairbrush must register an active HairbrushGrappleEntity for the player");
        helper.assertTrue(hook.getOwner() == player,
                "HairbrushGrappleEntity.getOwner() must resolve to the firing player");
        helper.assertTrue(hook.getOwnerEntityId() == player.getId(),
                "HairbrushGrappleEntity must sync DATA_OWNER_ID for client rendering and input");

        // Verify WOOHP crafting recipe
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
        grid.setItem(0, new ItemStack(Items.PINK_DYE));
        grid.setItem(1, new ItemStack(Items.IRON_INGOT));
        grid.setItem(2, new ItemStack(Items.PINK_DYE));
        grid.setItem(3, new ItemStack(Items.IRON_INGOT));
        grid.setItem(4, new ItemStack(Items.STRING));
        grid.setItem(5, new ItemStack(Items.IRON_INGOT));
        grid.setItem(7, new ItemStack(Items.REDSTONE));

        ItemStack crafted = helper.getLevel().getRecipeManager()
                .getRecipeFor(ModRecipeTypes.WOOHP_CRAFTING.get(), grid, helper.getLevel())
                .map(recipe -> recipe.assemble(grid, helper.getLevel().registryAccess()))
                .orElse(ItemStack.EMPTY);
        helper.assertTrue(crafted.is(ModItems.HAIRBRUSH.get()),
                "WOOHP recipe must craft the Pink Hairbrush");

        hook.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void latchesBlockReelsUpSwingsAndShiftReleases(GameTestHelper helper) {
        buildFloor(helper);
        // Place a solid ceiling 8 blocks above the player
        for (int x = 1; x <= 5; x++) {
            for (int z = 2; z <= 6; z++) {
                helper.setBlock(x, 10, z, Blocks.STONE);
            }
        }

        Player player = survivalPlayer(helper, new BlockPos(3, 2, 4));
        player.setOnGround(true);
        player.setYRot(0.0F);   // Facing +Z
        player.setXRot(-90.0F); // Looking straight up at the ceiling

        ItemStack stack = new ItemStack(ModItems.HAIRBRUSH.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);

        // 1. Right-click to fire up at ceiling
        InteractionResultHolder<ItemStack> fireResult = stack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(fireResult.getResult().consumesAction(), "Right-click must fire Hairbrush hook");

        HairbrushGrappleEntity hook = HairbrushGrappleEntity.getActiveHook(player);
        helper.assertTrue(hook != null, "Active hook must exist after firing");

        for (int i = 0; i < 12 && !hook.isLatchedToBlock(); i++) {
            hook.tick();
        }
        helper.assertTrue(hook.isLatchedToBlock(), "Hook fired at ceiling must latch onto the block");

        float initialRope = hook.getRopeLength();
        double startY = player.getY();

        // 2. Hold Right-click while latched -> must start using item and reel vertically up
        player.getCooldowns().removeCooldown(ModItems.HAIRBRUSH.get());
        InteractionResultHolder<ItemStack> holdResult = stack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(holdResult.getResult().consumesAction(),
                "Holding right-click while latched must consume action to start reeling");
        helper.assertTrue(HairbrushItem.isReelingUp(player),
                "Player must be in reeling-up state while holding right-click");

        hook.setPlayerInput(true, 0.0F, 0.0F);
        for (int i = 0; i < 6; i++) {
            hook.tick();
            Vec3 vel = player.getDeltaMovement();
            player.setPos(player.getX() + vel.x, player.getY() + vel.y, player.getZ() + vel.z);
        }

        helper.assertTrue(hook.getRopeLength() < initialRope - 1.0F,
                "Holding right-click must shorten the rope length");
        helper.assertTrue(player.getY() > startY + 1.0D,
                "Holding right-click must lift the player vertically upward");
        helper.assertTrue(!player.onGround(),
                "Player must be airborne while reeling up");

        // 3. Stop holding right-click while hanging -> hanging state + ZQSD/WASD slide-swing
        player.stopUsingItem();
        hook.setPlayerInput(false, 1.0F, 0.0F); // Press forward (Z/W) while facing +Z
        helper.assertTrue(hook.isHangingInAir(player),
                "Airborne player latched below ceiling must report hanging state");

        double startZ = player.getZ();
        for (int i = 0; i < 6; i++) {
            hook.tick();
            Vec3 vel = player.getDeltaMovement();
            player.setPos(player.getX() + vel.x, player.getY() + vel.y, player.getZ() + vel.z);
        }
        helper.assertTrue(player.getZ() > startZ + 0.3D,
                "Pressing forward (Z/W) while hanging must swing the player in the forward (+Z) direction");

        // 4. Shift + Right-click lets go of the hook
        player.setShiftKeyDown(true);
        InteractionResultHolder<ItemStack> releaseResult = stack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        player.setShiftKeyDown(false);

        helper.assertTrue(releaseResult.getResult().consumesAction(),
                "Shift + Right-click while latched must release the hook");
        helper.assertTrue(hook.isRemoved() && HairbrushGrappleEntity.getActiveHook(player) == null,
                "Shift + Right-click must discard the hook and clear active hook state");

        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void snatchesDroppedItemsToPlayer(GameTestHelper helper) {
        buildFloor(helper);
        Player player = survivalPlayer(helper, new BlockPos(1, 2, 4));
        player.setYRot(-90.0F); // Facing +X
        player.setXRot(8.0F);

        Vec3 itemPos = helper.absoluteVec(new Vec3(5.5D, 2.2D, 4.5D));
        ItemEntity dropped = new ItemEntity(helper.getLevel(), itemPos.x, itemPos.y, itemPos.z,
                new ItemStack(Items.DIAMOND));
        dropped.setDeltaMovement(Vec3.ZERO);
        helper.getLevel().addFreshEntity(dropped);

        ItemStack stack = new ItemStack(ModItems.HAIRBRUSH.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        stack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);

        HairbrushGrappleEntity hook = HairbrushGrappleEntity.getActiveHook(player);
        helper.assertTrue(hook != null, "Hook must spawn when firing at dropped item");

        for (int i = 0; i < 20 && !hook.isRemoved(); i++) {
            hook.tick();
            if (dropped.isAlive()) {
                Vec3 vel = dropped.getDeltaMovement();
                dropped.setPos(dropped.getX() + vel.x, dropped.getY() + vel.y, dropped.getZ() + vel.z);
            }
        }

        helper.assertTrue(dropped.distanceTo(player) < 2.0D,
                "Hairbrush grapple must snatch dropped items straight to the player");

        dropped.discard();
        if (!hook.isRemoved()) {
            hook.discard();
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void yanksAndStaggersMob(GameTestHelper helper) {
        buildFloor(helper);
        Player player = survivalPlayer(helper, new BlockPos(1, 2, 4));
        player.setYRot(-90.0F); // Facing +X
        player.setXRot(0.0F);

        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(6, 2, 4));
        float startHealth = zombie.getHealth();

        ItemStack stack = new ItemStack(ModItems.HAIRBRUSH.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        stack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);

        HairbrushGrappleEntity hook = HairbrushGrappleEntity.getActiveHook(player);
        helper.assertTrue(hook != null, "Hook must spawn when firing at a mob");

        for (int i = 0; i < 10 && hook.getHookState() == HairbrushGrappleEntity.STATE_FLYING; i++) {
            hook.tick();
        }

        helper.assertTrue(hook.getHookState() == HairbrushGrappleEntity.STATE_YANKED_MOB,
                "Hitting a zombie must transition hook into STATE_YANKED_MOB");
        helper.assertTrue(zombie.getHealth() < startHealth,
                "Hitting a zombie with Hairbrush grapple must deal light tap damage");
        helper.assertTrue(zombie.getDeltaMovement().x < -0.25D,
                "Yanking zombie at +X must pull it toward the player (-X direction)");
        helper.assertTrue(zombie.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
                "Yanked zombie must receive Slowness II stagger effect");

        zombie.discard();
        hook.discard();
        helper.succeed();
    }

    private static void buildFloor(GameTestHelper helper) {
        for (int x = 0; x <= 10; x++) {
            for (int z = 0; z <= 7; z++) {
                helper.setBlock(x, 1, z, Blocks.STONE);
            }
        }
    }

    private static Player survivalPlayer(GameTestHelper helper, BlockPos pos) {
        Player player = new Player(helper.getLevel(), helper.absolutePos(pos), 0.0F,
                new GameProfile(UUID.randomUUID(), "hairbrush-test")) {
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
