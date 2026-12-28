package com.totallyspies.gadget;

import com.mojang.authlib.GameProfile;
import com.totallyspies.TotallySpies;
import com.totallyspies.entity.SoapBubbleEntity;
import com.totallyspies.item.GiantSoapBubbleBalloonItem;
import com.totallyspies.registry.ModItems;
import com.totallyspies.registry.ModRecipeTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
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
public final class GiantSoapBubbleBalloonGameTests {
    private static final String TEMPLATE = "trampoline_boots_test";

    private GiantSoapBubbleBalloonGameTests() {
    }

    @GameTest(template = TEMPLATE)
    public static void chargeForTwoSecondsReleasesBubbleAndCrafts(GameTestHelper helper) {
        buildFloor(helper);
        Player player = survivalPlayer(helper, new BlockPos(1, 2, 4));
        player.setYRot(-90.0F);
        player.setXRot(0.0F);

        ItemStack stack = new ItemStack(ModItems.GIANT_SOAP_BUBBLE_BALLOON.get());
        helper.assertTrue(stack.getUseDuration() == GiantSoapBubbleBalloonItem.CHARGE_TICKS
                        && GiantSoapBubbleBalloonItem.CHARGE_TICKS == 40,
                "Giant Soap Bubble Balloon must require a 2-second (40 tick) charge");

        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        InteractionResultHolder<ItemStack> useResult = stack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(useResult.getResult().consumesAction(), "Right-clicking gadget must start charging");
        helper.assertTrue(player.isUsingItem(), "Player must enter using-item state while charging");

        // Releasing too early cancels without spawning a bubble or consuming durability
        int earlyRemaining = stack.getUseDuration() - (GiantSoapBubbleBalloonItem.MIN_RELEASE_TICKS - 4);
        stack.releaseUsing(helper.getLevel(), player, earlyRemaining);
        AABB search = new AABB(helper.absolutePos(new BlockPos(0, 0, 0))).inflate(12.0D);
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(SoapBubbleEntity.class, search).isEmpty(),
                "Releasing before minimum charge ticks must not spawn a bubble");
        helper.assertTrue(stack.getDamageValue() == 0,
                "Canceling before minimum charge must not consume durability");

        // Completing the full 2-second charge spawns a flying SoapBubbleEntity
        stack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        stack.finishUsingItem(helper.getLevel(), player);

        List<SoapBubbleEntity> bubbles = helper.getLevel().getEntitiesOfClass(SoapBubbleEntity.class, search);
        helper.assertTrue(bubbles.size() == 1, "Completing 2-second charge must spawn one SoapBubbleEntity");
        SoapBubbleEntity spawned = bubbles.get(0);
        helper.assertTrue(!spawned.isTrapping() && spawned.getPhase() == SoapBubbleEntity.PHASE_FLYING,
                "Newly released bubble must start in flying phase");
        helper.assertTrue(stack.getDamageValue() == 1,
                "Releasing a bubble must consume 1 durability");
        helper.assertTrue(player.getCooldowns().isOnCooldown(ModItems.GIANT_SOAP_BUBBLE_BALLOON.get()),
                "Releasing a bubble must start item cooldown");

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
        grid.setItem(0, new ItemStack(Items.PINK_DYE));
        grid.setItem(1, new ItemStack(Items.GLASS));
        grid.setItem(2, new ItemStack(Items.PINK_DYE));
        grid.setItem(3, new ItemStack(Items.IRON_INGOT));
        grid.setItem(4, new ItemStack(Items.SLIME_BALL));
        grid.setItem(5, new ItemStack(Items.IRON_INGOT));
        grid.setItem(7, new ItemStack(Items.REDSTONE));
        grid.setItem(8, new ItemStack(Items.PINK_WOOL));

        ItemStack crafted = helper.getLevel().getRecipeManager()
                .getRecipeFor(ModRecipeTypes.WOOHP_CRAFTING.get(), grid, helper.getLevel())
                .map(recipe -> recipe.assemble(grid, helper.getLevel().registryAccess()))
                .orElse(ItemStack.EMPTY);
        helper.assertTrue(crafted.is(ModItems.GIANT_SOAP_BUBBLE_BALLOON.get()),
                "Shaped recipe must craft Giant Soap Bubble Balloon");

        spawned.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void flyingBubbleTrapsMobFloatsUpwardAndEventuallyPops(GameTestHelper helper) {
        buildFloor(helper);
        Player player = survivalPlayer(helper, new BlockPos(1, 2, 4));
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(5, 2, 4));
        double startY = zombie.getY();

        SoapBubbleEntity bubble = new SoapBubbleEntity(helper.getLevel(), player, 1.0F);
        Vec3 launchPos = helper.absoluteVec(new Vec3(2.0D, 2.5D, 4.5D));
        bubble.setPos(launchPos.x, launchPos.y, launchPos.z);
        Vec3 velocity = zombie.getBoundingBox().getCenter().subtract(launchPos).normalize().scale(0.62D);
        bubble.setDeltaMovement(velocity);
        helper.getLevel().addFreshEntity(bubble);

        // Tick until bubble hits and traps the zombie
        for (int tick = 0; tick < 20 && !bubble.isTrapping() && !bubble.isRemoved(); tick++) {
            bubble.tick();
        }
        helper.assertTrue(bubble.isTrapping(), "Flying bubble must transition to trapping phase on hitting zombie");
        helper.assertTrue(zombie.getVehicle() == bubble, "Hit zombie must ride inside the trapping bubble");

        // Tick 30 ticks while trapping to confirm scaling and upward floating
        for (int tick = 0; tick < 30 && !bubble.isRemoved(); tick++) {
            bubble.tick();
        }
        helper.assertTrue(!bubble.isRemoved(), "Bubble must still be intact 1.5 seconds after trapping");
        helper.assertTrue(bubble.getBubbleScale() > 1.3F,
                "Trapping bubble must expand to wrap around the zombie");
        helper.assertTrue(bubble.getY() > startY + 0.5D,
                "Trapping bubble must float upward with the trapped zombie");

        // Tick remaining trap duration until the bubble pops
        for (int tick = 0; tick < SoapBubbleEntity.DEFAULT_TRAP_TICKS && !bubble.isRemoved(); tick++) {
            bubble.tick();
        }
        helper.assertTrue(bubble.isRemoved(), "Trapping bubble must eventually pop and be removed");
        helper.assertTrue(zombie.getVehicle() == null, "Popping the bubble must release the trapped zombie");

        zombie.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void attackingBubblePopsEarlyAndReleasesTrappedMob(GameTestHelper helper) {
        buildFloor(helper);
        Player player = survivalPlayer(helper, new BlockPos(1, 2, 4));
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(4, 2, 4));

        SoapBubbleEntity bubble = new SoapBubbleEntity(helper.getLevel(), player, 1.0F);
        Vec3 launchPos = helper.absoluteVec(new Vec3(3.0D, 2.5D, 4.5D));
        bubble.setPos(launchPos.x, launchPos.y, launchPos.z);
        bubble.setDeltaMovement(new Vec3(0.5D, 0.0D, 0.0D));
        helper.getLevel().addFreshEntity(bubble);

        for (int tick = 0; tick < 15 && !bubble.isTrapping() && !bubble.isRemoved(); tick++) {
            bubble.tick();
        }
        helper.assertTrue(bubble.isTrapping() && zombie.getVehicle() == bubble,
                "Bubble must trap the zombie before attack pop test");

        // Trapped mob hitting its own bubble should not pop it
        boolean selfHit = bubble.hurt(helper.getLevel().damageSources().mobAttack(zombie), 2.0F);
        helper.assertTrue(!selfHit && !bubble.isRemoved(),
                "Trapped passenger's own attacks must not pop its bubble");

        // External player attack pops the bubble early and releases the zombie
        boolean playerHit = bubble.hurt(helper.getLevel().damageSources().playerAttack(player), 1.0F);
        helper.assertTrue(playerHit && bubble.isRemoved(),
                "External player attack must pop the bubble early");
        helper.assertTrue(zombie.getVehicle() == null,
                "Early pop must release the trapped zombie");

        zombie.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void flyingBubblePopsOnSolidBlockCollision(GameTestHelper helper) {
        buildFloor(helper);
        for (int y = 2; y <= 4; y++) {
            for (int z = 3; z <= 5; z++) {
                helper.setBlock(new BlockPos(5, y, z), Blocks.STONE);
            }
        }

        Player player = survivalPlayer(helper, new BlockPos(1, 2, 4));
        SoapBubbleEntity bubble = new SoapBubbleEntity(helper.getLevel(), player, 1.0F);
        Vec3 start = helper.absoluteVec(new Vec3(2.5D, 2.5D, 4.5D));
        bubble.setPos(start.x, start.y, start.z);
        bubble.setDeltaMovement(new Vec3(0.6D, 0.0D, 0.0D));
        helper.getLevel().addFreshEntity(bubble);

        for (int tick = 0; tick < 15 && !bubble.isRemoved(); tick++) {
            bubble.tick();
        }
        helper.assertTrue(bubble.isRemoved(),
                "Flying soap bubble must pop when colliding with a solid block wall");
        helper.succeed();
    }

    private static void buildFloor(GameTestHelper helper) {
        for (int x = 0; x <= 7; x++) {
            for (int z = 2; z <= 6; z++) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
            }
        }
    }

    private static Player survivalPlayer(GameTestHelper helper, BlockPos relativePos) {
        Vec3 absolute = helper.absoluteVec(Vec3.atBottomCenterOf(relativePos));
        Player player = new Player(helper.getLevel(), helper.absolutePos(relativePos), 0.0F,
                new GameProfile(UUID.randomUUID(), "soap_bubble_tester")) {
            @Override
            public boolean isSpectator() {
                return false;
            }

            @Override
            public boolean isCreative() {
                return false;
            }
        };
        player.setPos(absolute.x, absolute.y, absolute.z);
        return player;
    }
}
