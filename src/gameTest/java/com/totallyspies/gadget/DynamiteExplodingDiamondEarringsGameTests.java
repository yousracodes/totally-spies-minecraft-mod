package com.totallyspies.gadget;

import com.mojang.authlib.GameProfile;
import com.totallyspies.TotallySpies;
import com.totallyspies.entity.DynamiteExplodingDiamondEarringEntity;
import com.totallyspies.item.DynamiteExplodingDiamondEarringsItem;
import com.totallyspies.registry.ModItems;
import com.totallyspies.registry.ModRecipeTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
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
public final class DynamiteExplodingDiamondEarringsGameTests {
    private static final String TEMPLATE = "trampoline_boots_test";

    private DynamiteExplodingDiamondEarringsGameTests() {
    }

    @GameTest(template = TEMPLATE)
    public static void equipsThrowsFromWornAndCrafts(GameTestHelper helper) {
        Player player = survivalPlayer(helper, new BlockPos(1, 2, 4));
        ItemStack stack = new ItemStack(ModItems.DYNAMITE_EXPLODING_DIAMOND_EARRINGS.get());

        // Shift + right-click equips in the helmet fallback slot
        player.setShiftKeyDown(true);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        InteractionResultHolder<ItemStack> equipResult = stack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        player.setShiftKeyDown(false);

        helper.assertTrue(equipResult.getResult().consumesAction(),
                "Shift + right-clicking Dynamite Exploding Diamond Earrings must equip them");
        helper.assertTrue(DynamiteExplodingDiamondEarringsItem.isWearing(player),
                "Player must be recognized as wearing Dynamite Exploding Diamond Earrings");
        helper.assertTrue(player.getMainHandItem().isEmpty(),
                "Main hand should be empty after equipping Dynamite Exploding Diamond Earrings");

        // Throwing directly from worn earrings (WOOHP Gadget Wheel C path) consumes the single-use item
        helper.assertTrue(DynamiteExplodingDiamondEarringsItem.tryThrowFromWorn(player),
                "Throwing from worn Dynamite Exploding Diamond Earrings must succeed");
        helper.assertTrue(player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()
                        && !DynamiteExplodingDiamondEarringsItem.isWearing(player),
                "Throwing from worn earrings must consume the single-use earrings");
        helper.assertTrue(player.getCooldowns().isOnCooldown(ModItems.DYNAMITE_EXPLODING_DIAMOND_EARRINGS.get()),
                "Throwing from worn earrings must start item cooldown");

        AABB search = new AABB(helper.absolutePos(new BlockPos(0, 0, 0))).inflate(12.0D);
        List<DynamiteExplodingDiamondEarringEntity> thrown =
                helper.getLevel().getEntitiesOfClass(DynamiteExplodingDiamondEarringEntity.class, search);
        helper.assertTrue(thrown.size() == 1,
                "Throwing from worn earrings must spawn one DynamiteExplodingDiamondEarringEntity");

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
        grid.setItem(0, new ItemStack(Items.IRON_NUGGET));
        grid.setItem(2, new ItemStack(Items.IRON_NUGGET));
        grid.setItem(3, new ItemStack(Items.DIAMOND));
        grid.setItem(4, new ItemStack(Items.GUNPOWDER));
        grid.setItem(5, new ItemStack(Items.DIAMOND));
        grid.setItem(7, new ItemStack(Items.TNT));

        ItemStack crafted = helper.getLevel().getRecipeManager()
                .getRecipeFor(ModRecipeTypes.WOOHP_CRAFTING.get(), grid, helper.getLevel())
                .map(recipe -> recipe.assemble(grid, helper.getLevel().registryAccess()))
                .orElse(ItemStack.EMPTY);
        helper.assertTrue(crafted.is(ModItems.DYNAMITE_EXPLODING_DIAMOND_EARRINGS.get()),
                "Iron nuggets, diamonds, gunpowder, and TNT recipe must craft Dynamite Exploding Diamond Earrings");

        thrown.forEach(DynamiteExplodingDiamondEarringEntity::discard);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void explodesForHighMobDamageWithoutBreakingBlocks(GameTestHelper helper) {
        buildFloor(helper);
        // Place fragile and solid blocks right around the blast zone to verify zero block destruction
        helper.setBlock(5, 2, 3, Blocks.GLASS);
        helper.setBlock(5, 2, 5, Blocks.DIRT);
        helper.setBlock(6, 2, 4, Blocks.STONE);

        Player player = survivalPlayer(helper, new BlockPos(1, 2, 4));
        float playerStartHealth = player.getHealth();

        Zombie target = helper.spawn(EntityType.ZOMBIE, new BlockPos(5, 2, 4));
        Zombie nearby = helper.spawn(EntityType.ZOMBIE, new BlockPos(5, 2, 6));
        float nearbyStartHealth = nearby.getHealth();

        DynamiteExplodingDiamondEarringEntity earring = new DynamiteExplodingDiamondEarringEntity(helper.getLevel(), player);
        Vec3 blastCenter = target.getBoundingBox().getCenter();
        earring.setPos(blastCenter.x, blastCenter.y, blastCenter.z);
        helper.getLevel().addFreshEntity(earring);

        earring.detonate(blastCenter, target);

        helper.assertTrue(earring.isRemoved(), "Detonated earring projectile must be discarded");
        helper.assertTrue(!target.isAlive() || target.getHealth() <= 0.0F,
                "Direct explosion hit from Dynamite Exploding Diamond Earring must deal lethal high damage to a zombie");
        helper.assertTrue(nearby.getHealth() <= nearbyStartHealth - DynamiteExplodingDiamondEarringEntity.MIN_BLAST_DAMAGE,
                "Nearby mob within blast radius must take high explosion damage");
        helper.assertTrue(player.getHealth() == playerStartHealth,
                "Thrower must not be damaged by their own exploding diamond earring");

        // Verify zero blocks were broken
        helper.assertBlockPresent(Blocks.GLASS, 5, 2, 3);
        helper.assertBlockPresent(Blocks.DIRT, 5, 2, 5);
        helper.assertBlockPresent(Blocks.STONE, 6, 2, 4);
        helper.assertBlockPresent(Blocks.STONE, 5, 1, 4);

        target.discard();
        nearby.discard();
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
                new GameProfile(UUID.randomUUID(), "diamond-earrings-test")) {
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
