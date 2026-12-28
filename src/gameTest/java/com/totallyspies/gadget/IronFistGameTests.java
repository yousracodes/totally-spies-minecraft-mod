package com.totallyspies.gadget;

import com.mojang.authlib.GameProfile;
import com.totallyspies.TotallySpies;
import com.totallyspies.entity.IronFistEntity;
import com.totallyspies.item.IronFistItem;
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
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;

@GameTestHolder(TotallySpies.MOD_ID)
@PrefixGameTestTemplate(false)
public final class IronFistGameTests {
    private static final String TEMPLATE = "trampoline_boots_test";

    private IronFistGameTests() {
    }

    @GameTest(template = TEMPLATE)
    public static void equipsInChestSlotLaunchesOnAttackAndCrafts(GameTestHelper helper) {
        Player player = survivalPlayer(helper, new BlockPos(1, 2, 4));
        ItemStack fistStack = new ItemStack(ModItems.IRON_FIST.get());
        helper.assertTrue(Mob.getEquipmentSlotForItem(fistStack) == EquipmentSlot.CHEST,
                "Iron Fist must equip in the chestplate slot when worn in vanilla");

        player.setItemInHand(InteractionHand.MAIN_HAND, fistStack);
        InteractionResultHolder<ItemStack> equipResult = fistStack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(equipResult.getResult().consumesAction(), "Right-clicking Iron Fist must equip it");
        helper.assertTrue(IronFistItem.isWearing(player), "Player must be recognized as wearing Iron Fist in chest slot");
        helper.assertTrue(player.getMainHandItem().isEmpty(), "Main hand should be empty after equipping Iron Fist");
        helper.assertTrue(IronFistItem.canLaunchFromAttack(player),
                "Left-click attack with empty hand while wearing Iron Fist must be allowed to launch");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        helper.assertTrue(!IronFistItem.canLaunchFromAttack(player),
                "Holding a separate weapon should not override normal melee attacks");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);

        helper.assertTrue(IronFistItem.launch(player), "Launching worn Iron Fist on attack must succeed");
        ItemStack wornStack = player.getItemBySlot(EquipmentSlot.CHEST);
        helper.assertTrue(wornStack.getDamageValue() == 1, "Launching worn Iron Fist must consume 1 durability");
        helper.assertTrue(player.getCooldowns().isOnCooldown(ModItems.IRON_FIST.get()),
                "Launching Iron Fist must start item cooldown");

        AABB search = new AABB(helper.absolutePos(new BlockPos(0, 0, 0))).inflate(12.0D);
        List<IronFistEntity> launched = helper.getLevel().getEntitiesOfClass(IronFistEntity.class, search);
        helper.assertTrue(launched.size() == 1, "Launching Iron Fist must spawn one IronFistEntity");
        helper.assertTrue(launched.get(0).isOutbound(), "Newly launched IronFistEntity must start in outbound phase");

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
        grid.setItem(0, new ItemStack(Items.IRON_INGOT));
        grid.setItem(1, new ItemStack(Items.IRON_INGOT));
        grid.setItem(2, new ItemStack(Items.PISTON));
        grid.setItem(3, new ItemStack(Items.IRON_INGOT));
        grid.setItem(4, new ItemStack(Items.REDSTONE));
        grid.setItem(5, new ItemStack(Items.PINK_DYE));
        grid.setItem(7, new ItemStack(Items.IRON_INGOT));

        ItemStack crafted = helper.getLevel().getRecipeManager()
                .getRecipeFor(ModRecipeTypes.WOOHP_CRAFTING.get(), grid, helper.getLevel())
                .map(recipe -> recipe.assemble(grid, helper.getLevel().registryAccess()))
                .orElse(ItemStack.EMPTY);
        helper.assertTrue(crafted.is(ModItems.IRON_FIST.get()),
                "Iron ingots, piston, redstone, and pink dye recipe must craft Iron Fist");

        launched.forEach(IronFistEntity::discard);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void attackEventWhileWearingFistLaunchesInsteadOfWeakMelee(GameTestHelper helper) {
        buildFloor(helper);
        Player player = survivalPlayer(helper, new BlockPos(1, 2, 4));
        player.setYRot(-90.0F);
        player.setXRot(0.0F);
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.IRON_FIST.get()));

        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(3, 2, 4));
        AttackEntityEvent attackEvent = new AttackEntityEvent(player, zombie);
        MinecraftForge.EVENT_BUS.post(attackEvent);

        helper.assertTrue(attackEvent.isCanceled(),
                "AttackEntityEvent must be canceled so Iron Fist launch replaces weak bare-hand hit");
        helper.assertTrue(player.getItemBySlot(EquipmentSlot.CHEST).getDamageValue() == 1,
                "Attacking while wearing Iron Fist must consume 1 durability");

        AABB search = new AABB(helper.absolutePos(new BlockPos(0, 0, 0))).inflate(12.0D);
        List<IronFistEntity> launched = helper.getLevel().getEntitiesOfClass(IronFistEntity.class, search);
        helper.assertTrue(launched.size() == 1, "AttackEntityEvent must spawn one IronFistEntity");

        launched.forEach(IronFistEntity::discard);
        zombie.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void fistPunchesDistantEnemyDealsDamageKnockbackAndRetracts(GameTestHelper helper) {
        buildFloor(helper);
        Player player = survivalPlayer(helper, new BlockPos(1, 2, 4));
        player.setYRot(-90.0F);
        player.setXRot(0.0F);

        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(6, 2, 4));
        float startHealth = zombie.getHealth();
        Vec3 startPos = zombie.position();

        IronFistEntity fist = new IronFistEntity(helper.getLevel(), player);
        Vec3 aim = zombie.getBoundingBox().getCenter().subtract(fist.position()).normalize();
        fist.shoot(aim.x, aim.y, aim.z, IronFistItem.LAUNCH_SPEED, 0.0F);
        helper.getLevel().addFreshEntity(fist);

        for (int tick = 0; tick < 10; tick++) {
            if (!fist.isRemoved()) {
                fist.tick();
            }
            zombie.tick();
        }

        float healthAfterHit = zombie.getHealth();
        helper.assertTrue(healthAfterHit < startHealth,
                "Iron Fist must deal punch damage to the distant zombie");
        helper.assertTrue(zombie.position().x > startPos.x + 0.25D,
                "Iron Fist punch must knock the zombie away from the attacker");
        helper.assertTrue(fist.isRemoved() || fist.getPhase() == IronFistEntity.PHASE_RETRACTING,
                "Iron Fist must enter retracting phase or finish retracting after punching");

        for (int tick = 0; tick < IronFistEntity.MAX_RETRACT_TICKS + 4; tick++) {
            if (!fist.isRemoved()) {
                fist.tick();
            }
        }
        helper.assertTrue(zombie.getHealth() == healthAfterHit,
                "Retracting Iron Fist must not punch the zombie a second time");
        helper.assertTrue(fist.isRemoved(), "Iron Fist must discard once retracted back to its owner");

        zombie.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void fistRetractsOnBlockHitAndMaxRange(GameTestHelper helper) {
        buildFloor(helper);
        helper.setBlock(5, 3, 4, Blocks.STONE);
        Player player = survivalPlayer(helper, new BlockPos(1, 2, 4));

        IronFistEntity blockFist = new IronFistEntity(helper.getLevel(), player);
        blockFist.shoot(1.0D, 0.0D, 0.0D, IronFistItem.LAUNCH_SPEED, 0.0F);
        helper.getLevel().addFreshEntity(blockFist);

        for (int tick = 0; tick < 6; tick++) {
            if (!blockFist.isRemoved()) {
                blockFist.tick();
            }
        }
        helper.assertTrue(blockFist.isRemoved() || blockFist.getPhase() == IronFistEntity.PHASE_RETRACTING,
                "Iron Fist hitting a solid block must retract");

        IronFistEntity rangeFist = new IronFistEntity(helper.getLevel(), player);
        rangeFist.shoot(0.0D, 1.0D, 0.0D, IronFistItem.LAUNCH_SPEED, 0.0F);
        helper.getLevel().addFreshEntity(rangeFist);

        for (int tick = 0; tick < IronFistEntity.MAX_OUTBOUND_TICKS; tick++) {
            if (!rangeFist.isRemoved()) {
                rangeFist.tick();
            }
        }
        helper.assertTrue(rangeFist.getPhase() == IronFistEntity.PHASE_RETRACTING,
                "Iron Fist reaching max range must begin retracting");

        blockFist.discard();
        rangeFist.discard();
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
                new GameProfile(UUID.randomUUID(), "iron-fist-test")) {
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
