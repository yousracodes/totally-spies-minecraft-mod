package com.totallyspies.gadget;

import com.mojang.authlib.GameProfile;
import com.totallyspies.TotallySpies;
import com.totallyspies.effect.ModEffects;
import com.totallyspies.effect.SlipState;
import com.totallyspies.entity.EjectabeaMarbleEntity;
import com.totallyspies.item.EjectabeaBraceletItem;
import com.totallyspies.registry.ModItems;
import com.totallyspies.registry.ModRecipeTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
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
public final class EjectabeaBraceletGameTests {
    private static final String TEMPLATE = "trampoline_boots_test";
    private static final TagKey<Item> CURIOS_BRACELET_TAG =
            TagKey.create(Registries.ITEM, new ResourceLocation("curios", "bracelet"));

    private EjectabeaBraceletGameTests() {
    }

    @GameTest(template = TEMPLATE)
    public static void releasesMarblesAndTripsPursuer(GameTestHelper helper) {
        buildFloor(helper);
        Player player = survivalPlayer(helper, new BlockPos(2, 2, 4));
        player.setYRot(-90.0F); // Facing +X toward the pursuer
        player.setXRot(15.0F);

        ItemStack bracelet = new ItemStack(ModItems.EJECTABEA_BRACELET.get());
        helper.assertTrue(bracelet.getMaxDamage() == EjectabeaBraceletItem.MAX_DURABILITY,
                "Ejectabea Bracelet must have 64 durability");
        player.setItemInHand(InteractionHand.MAIN_HAND, bracelet);

        // Right-click while held in hand releases several marbles onto the floor
        InteractionResultHolder<ItemStack> useResult = bracelet.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(useResult.getResult().consumesAction(),
                "Right-clicking Ejectabea Bracelet in hand must release marbles");
        helper.assertTrue(bracelet.getDamageValue() == 1,
                "Releasing marbles in survival must consume 1 durability");
        helper.assertTrue(player.getCooldowns().isOnCooldown(ModItems.EJECTABEA_BRACELET.get()),
                "Releasing marbles must start item cooldown");

        AABB search = new AABB(helper.absolutePos(new BlockPos(0, 0, 0))).inflate(12.0D);
        List<EjectabeaMarbleEntity> marbles = helper.getLevel().getEntitiesOfClass(EjectabeaMarbleEntity.class, search);
        helper.assertTrue(marbles.size() == EjectabeaBraceletItem.MARBLE_COUNT,
                "Right-clicking Ejectabea Bracelet must spawn " + EjectabeaBraceletItem.MARBLE_COUNT + " marbles");

        // Tick marbles so they bounce and settle on the floor; owner must not slip on own marbles
        for (int i = 0; i < 16; i++) {
            for (EjectabeaMarbleEntity marble : marbles) {
                if (!marble.isRemoved()) {
                    marble.tick();
                }
            }
        }
        helper.assertTrue(!player.hasEffect(ModEffects.SLIPPED.get()),
                "Owner must not slip on their own Ejectabea Bracelet marbles");

        // Spawn a pursuing zombie right onto one of the grounded marbles
        EjectabeaMarbleEntity activeMarble = marbles.stream()
                .filter(m -> !m.isRemoved())
                .findFirst()
                .orElseThrow(() -> new AssertionError("Expected at least one active marble on the floor"));

        Zombie pursuer = helper.spawn(EntityType.ZOMBIE, new BlockPos(5, 2, 4));
        pursuer.setPos(activeMarble.getX(), activeMarble.getY(), activeMarble.getZ());
        pursuer.setOnGround(true);
        pursuer.setTarget(player);
        helper.assertTrue(pursuer.getTarget() == player, "Pursuer should initially target the player");

        activeMarble.tick();

        helper.assertTrue(pursuer.hasEffect(ModEffects.SLIPPED.get()),
                "Pursuer stepping on Ejectabea marbles must receive the Slipped effect");
        helper.assertTrue(((SlipState) pursuer).totallyspies$getSlipTicks() > 0,
                "Slipped pursuer must have synced slip ticks > 0 for fall-down animation");
        helper.assertTrue(pursuer.getTarget() == null,
                "Slipped pursuer must lose its target to distract pursuit");
        helper.assertTrue(activeMarble.isRemoved(),
                "Triggered marble should scatter/pop once it trips a pursuer");

        // Retargeting and attacking while slipped must be blocked
        pursuer.setTarget(player);
        helper.assertTrue(pursuer.getTarget() == null,
                "Slipped pursuer must not immediately re-acquire target while fallen");

        float playerHp = player.getHealth();
        player.hurt(helper.getLevel().damageSources().mobAttack(pursuer), 4.0F);
        helper.assertTrue(player.getHealth() == playerHp,
                "Slipped pursuer must not be able to deal attack damage while fallen");

        // Clean up entities and verify effect expiration clears synced slip ticks
        pursuer.removeEffect(ModEffects.SLIPPED.get());
        helper.assertTrue(((SlipState) pursuer).totallyspies$getSlipTicks() == 0,
                "Clearing Slipped effect must reset synced slip ticks to 0");

        pursuer.discard();
        for (EjectabeaMarbleEntity marble : marbles) {
            if (!marble.isRemoved()) {
                marble.discard();
            }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void equipsInBraceletTagAndChestFallbackAndCrafts(GameTestHelper helper) {
        buildFloor(helper);
        ItemStack bracelet = new ItemStack(ModItems.EJECTABEA_BRACELET.get());
        helper.assertTrue(bracelet.is(CURIOS_BRACELET_TAG),
                "Ejectabea Bracelet must be tagged in curios:bracelet for the Curios bracelet slot");

        // Verify sneak-right-click equips bracelet in vanilla chest fallback slot
        Player player = survivalPlayer(helper, new BlockPos(2, 2, 4));
        player.setItemInHand(InteractionHand.MAIN_HAND, bracelet);
        player.setShiftKeyDown(true);
        InteractionResultHolder<ItemStack> equipResult = bracelet.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(equipResult.getResult().consumesAction(),
                "Sneak-right-click in air must equip Ejectabea Bracelet in fallback slot");
        helper.assertTrue(EjectabeaBraceletItem.isWearing(player),
                "Player must be recognized as wearing the Ejectabea Bracelet");
        helper.assertTrue(player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.EJECTABEA_BRACELET.get()),
                "Vanilla fallback must place Ejectabea Bracelet in chest slot");
        player.setShiftKeyDown(false);

        // Verify crafting recipe: gold ring studded with 4 redstone beads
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
        grid.setItem(0, new ItemStack(Items.REDSTONE));
        grid.setItem(1, new ItemStack(Items.GOLD_INGOT));
        grid.setItem(2, new ItemStack(Items.REDSTONE));
        grid.setItem(3, new ItemStack(Items.GOLD_INGOT));
        grid.setItem(5, new ItemStack(Items.GOLD_INGOT));
        grid.setItem(6, new ItemStack(Items.REDSTONE));
        grid.setItem(7, new ItemStack(Items.GOLD_INGOT));
        grid.setItem(8, new ItemStack(Items.REDSTONE));

        ItemStack crafted = helper.getLevel().getRecipeManager()
                .getRecipeFor(ModRecipeTypes.WOOHP_CRAFTING.get(), grid, helper.getLevel())
                .map(recipe -> recipe.assemble(grid, helper.getLevel().registryAccess()))
                .orElse(ItemStack.EMPTY);
        helper.assertTrue(crafted.is(ModItems.EJECTABEA_BRACELET.get()),
                "Gold ingots and redstone must craft the Ejectabea Bracelet");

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
                new GameProfile(UUID.randomUUID(), "ejectabea-bracelet-test")) {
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
