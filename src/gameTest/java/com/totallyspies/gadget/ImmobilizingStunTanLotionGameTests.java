package com.totallyspies.gadget;

import com.totallyspies.TotallySpies;
import com.totallyspies.effect.GoldenPetrificationState;
import com.totallyspies.effect.ModEffects;
import com.totallyspies.item.ImmobilizingStunTanLotionItem;
import com.totallyspies.registry.ModItems;
import com.totallyspies.registry.ModRecipeTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(TotallySpies.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ImmobilizingStunTanLotionGameTests {
    private static final String TEMPLATE = "trampoline_boots_test";

    private ImmobilizingStunTanLotionGameTests() {
    }

    @GameTest(template = TEMPLATE)
    public static void lotionPetrifiesMobForTenSecondsAndRestoresAi(GameTestHelper helper) {
        helper.setBlock(4, 1, 4, Blocks.STONE);
        Cow cow = helper.spawn(EntityType.COW, new BlockPos(4, 2, 4));
        helper.assertTrue(!cow.isNoAi(), "Freshly spawned cow must start with AI enabled");

        Player player = helper.makeMockPlayer();
        ItemStack lotion = new ItemStack(ModItems.IMMOBILIZING_STUN_TAN_LOTION.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, lotion);

        InteractionResult result = player.interactOn(cow, InteractionHand.MAIN_HAND);
        helper.assertTrue(result.consumesAction(), "Right-clicking a mob with stun tan lotion must succeed");
        helper.assertTrue(lotion.getDamageValue() == 1, "Using stun tan lotion must consume 1 durability");
        helper.assertTrue(player.getCooldowns().isOnCooldown(ModItems.IMMOBILIZING_STUN_TAN_LOTION.get()),
                "Using stun tan lotion must start item cooldown");
        helper.assertTrue(cow.hasEffect(ModEffects.GOLDEN_PETRIFICATION.get()),
                "Target mob must receive Golden Petrification effect");
        helper.assertTrue(cow.getEffect(ModEffects.GOLDEN_PETRIFICATION.get()).getDuration()
                == ImmobilizingStunTanLotionItem.PETRIFICATION_TICKS,
                "Golden Petrification must last exactly 10 seconds (200 ticks)");
        helper.assertTrue(((GoldenPetrificationState) cow).totallyspies$isGoldenPetrified(),
                "Synced golden petrification state must be true");
        helper.assertTrue(cow.isNoAi(), "Petrified mob must have AI disabled");

        Vec3 lockedPos = cow.position();
        for (int tick = 0; tick < ImmobilizingStunTanLotionItem.PETRIFICATION_TICKS - 1; tick++) {
            cow.tick();
            helper.assertTrue(cow.hasEffect(ModEffects.GOLDEN_PETRIFICATION.get()),
                    "Effect must stay active through tick " + (tick + 1));
            helper.assertTrue(((GoldenPetrificationState) cow).totallyspies$isGoldenPetrified(),
                    "Synced golden state must stay true while petrified");
            helper.assertTrue(cow.isNoAi(), "Petrified mob must stay immobilized");
            helper.assertTrue(cow.position().distanceToSqr(lockedPos) < 1.0E-4D,
                    "Petrified mob must remain locked at its petrification coordinates");
        }

        // Advance past the final tick of the 200-tick (10-second) duration.
        cow.tick();
        cow.tick();

        helper.assertTrue(!cow.hasEffect(ModEffects.GOLDEN_PETRIFICATION.get()),
                "Golden Petrification must expire after 10 seconds");
        helper.assertTrue(!((GoldenPetrificationState) cow).totallyspies$isGoldenPetrified(),
                "Synced golden state must clear after expiration");
        helper.assertTrue(!cow.isNoAi(), "Original AI state must be restored after expiration");
        cow.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void petrifiedMobCannotMoveOrAttackAndPreservesOriginalNoAi(GameTestHelper helper) {
        helper.setBlock(4, 1, 4, Blocks.STONE);
        helper.setBlock(5, 1, 4, Blocks.STONE);
        helper.setBlock(3, 1, 4, Blocks.STONE);

        Zombie normalZombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(4, 2, 4));
        Cow victim = helper.spawn(EntityType.COW, new BlockPos(5, 2, 4));
        Zombie originallyNoAiZombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(3, 2, 4));
        originallyNoAiZombie.setNoAi(true);

        Player playerA = helper.makeMockPlayer();
        playerA.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.IMMOBILIZING_STUN_TAN_LOTION.get()));
        helper.assertTrue(playerA.interactOn(normalZombie, InteractionHand.MAIN_HAND).consumesAction(),
                "Lotion must petrify normal zombie");

        Player playerB = helper.makeMockPlayer();
        playerB.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.IMMOBILIZING_STUN_TAN_LOTION.get()));
        helper.assertTrue(playerB.interactOn(originallyNoAiZombie, InteractionHand.MAIN_HAND).consumesAction(),
                "Lotion must petrify originally NoAI zombie");

        Vec3 lockedPos = normalZombie.position();
        normalZombie.setDeltaMovement(0.6D, 0.5D, 0.6D);
        normalZombie.doHurtTarget(victim);
        for (int tick = 0; tick < 5; tick++) {
            normalZombie.tick();
        }

        helper.assertTrue(victim.getHealth() == victim.getMaxHealth(),
                "Petrified mob must not be able to deal attack damage");
        helper.assertTrue(normalZombie.position().distanceToSqr(lockedPos) < 1.0E-4D,
                "Petrified mob must resist velocity and stay locked in place");

        normalZombie.removeEffect(ModEffects.GOLDEN_PETRIFICATION.get());
        originallyNoAiZombie.removeEffect(ModEffects.GOLDEN_PETRIFICATION.get());

        helper.assertTrue(!((GoldenPetrificationState) normalZombie).totallyspies$isGoldenPetrified(),
                "Removing effect must clear golden state");
        helper.assertTrue(!normalZombie.isNoAi(),
                "Removing effect must restore AI for normal mobs");
        helper.assertTrue(originallyNoAiZombie.isNoAi(),
                "Removing effect must preserve NoAI=true if the mob originally had NoAI");

        normalZombie.discard();
        originallyNoAiZombie.discard();
        victim.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void lotionIgnoresNonMobsAndRespectsCooldown(GameTestHelper helper) {
        helper.setBlock(4, 1, 4, Blocks.STONE);
        Player user = helper.makeMockPlayer();
        Player otherPlayer = helper.makeMockPlayer();
        ItemStack lotion = new ItemStack(ModItems.IMMOBILIZING_STUN_TAN_LOTION.get());
        user.setItemInHand(InteractionHand.MAIN_HAND, lotion);

        InteractionResult playerResult = user.interactOn(otherPlayer, InteractionHand.MAIN_HAND);
        helper.assertTrue(playerResult == InteractionResult.PASS,
                "Stun tan lotion must not target non-mob players");
        helper.assertTrue(!otherPlayer.hasEffect(ModEffects.GOLDEN_PETRIFICATION.get()),
                "Non-mob players must not receive Golden Petrification");
        helper.assertTrue(lotion.getDamageValue() == 0,
                "Failed target check must not consume durability");

        Cow firstCow = helper.spawn(EntityType.COW, new BlockPos(4, 2, 4));
        Cow secondCow = helper.spawn(EntityType.COW, new BlockPos(5, 2, 4));

        helper.assertTrue(user.interactOn(firstCow, InteractionHand.MAIN_HAND).consumesAction(),
                "First mob interaction must succeed");
        helper.assertTrue(lotion.getDamageValue() == 1,
                "First interaction must consume 1 durability");

        InteractionResult cooldownResult = user.interactOn(secondCow, InteractionHand.MAIN_HAND);
        helper.assertTrue(cooldownResult == InteractionResult.PASS,
                "Interaction during cooldown must pass without petrifying");
        helper.assertTrue(!secondCow.hasEffect(ModEffects.GOLDEN_PETRIFICATION.get()),
                "Cooldown must prevent petrifying a second mob immediately");
        helper.assertTrue(lotion.getDamageValue() == 1,
                "Cooldown rejection must not consume durability");

        firstCow.discard();
        secondCow.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void craftsWithGlassBottleSurroundedByEightGoldIngotsAndBreaksAfterFourUses(GameTestHelper helper) {
        helper.setBlock(4, 1, 4, Blocks.STONE);
        AbstractContainerMenu dummyMenu = new AbstractContainerMenu(null, -1) {
            @Override
            public ItemStack quickMoveStack(Player player, int index) {
                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(Player player) {
                return true;
            }
        };
        CraftingContainer grid = new TransientCraftingContainer(dummyMenu, 3, 3);
        for (int slot = 0; slot < 9; slot++) {
            grid.setItem(slot, new ItemStack(slot == 4 ? Items.GLASS_BOTTLE : Items.GOLD_INGOT));
        }

        ItemStack crafted = helper.getLevel().getRecipeManager()
                .getRecipeFor(ModRecipeTypes.WOOHP_CRAFTING.get(), grid, helper.getLevel())
                .map(recipe -> recipe.assemble(grid, helper.getLevel().registryAccess()))
                .orElse(ItemStack.EMPTY);

        helper.assertTrue(crafted.is(ModItems.IMMOBILIZING_STUN_TAN_LOTION.get()),
                "Glass bottle surrounded by 8 gold ingots must craft Immobilizing Stun Tan Lotion");
        helper.assertTrue(crafted.getCount() == 1, "Recipe must output 1 lotion item");
        helper.assertTrue(crafted.getMaxDamage() == 4, "Stun tan lotion must have durability 4");

        Player player = helper.makeMockPlayer();
        player.setItemInHand(InteractionHand.MAIN_HAND, crafted);
        for (int use = 0; use < 4; use++) {
            Cow cow = helper.spawn(EntityType.COW, new BlockPos(4, 2, 4));
            player.getCooldowns().removeCooldown(ModItems.IMMOBILIZING_STUN_TAN_LOTION.get());
            helper.assertTrue(player.interactOn(cow, InteractionHand.MAIN_HAND).consumesAction(),
                    "Use " + (use + 1) + " of 4 must succeed");
            cow.discard();
        }
        helper.assertTrue(player.getMainHandItem().isEmpty(),
                "Stun tan lotion must break after 4 uses");
        helper.succeed();
    }
}
