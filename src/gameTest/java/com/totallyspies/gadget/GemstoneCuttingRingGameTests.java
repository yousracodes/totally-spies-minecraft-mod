package com.totallyspies.gadget;

import com.mojang.authlib.GameProfile;
import com.totallyspies.TotallySpies;
import com.totallyspies.item.GemstoneCuttingRingItem;
import com.totallyspies.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import com.totallyspies.registry.ModRecipeTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder(TotallySpies.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GemstoneCuttingRingGameTests {
    private static final String TEMPLATE = "trampoline_boots_test";
    private static final TagKey<Item> CURIOS_RING_TAG =
            TagKey.create(Registries.ITEM, new ResourceLocation("curios", "ring"));

    private GemstoneCuttingRingGameTests() {
    }

    @GameTest(template = TEMPLATE)
    public static void bareHandMinesLikeDiamondPickaxeOnlyWhileWorn(GameTestHelper helper) {
        Player player = survivalPlayer(helper, new BlockPos(3, 2, 3));
        BlockState diamondOre = Blocks.DIAMOND_ORE.defaultBlockState();
        BlockState obsidian = Blocks.OBSIDIAN.defaultBlockState();
        BlockState stone = Blocks.STONE.defaultBlockState();

        helper.assertTrue(!player.hasCorrectToolForDrops(diamondOre),
                "Bare hand must not harvest diamond ore without the ring");
        float bareSpeed = player.getDestroySpeed(stone);

        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.GEMSTONE_CUTTING_RING.get()));
        helper.assertTrue(GemstoneCuttingRingItem.isWearing(player), "Ring must register as worn in the chestplate slot");
        helper.assertTrue(player.hasCorrectToolForDrops(diamondOre), "Worn ring must harvest diamond ore bare-handed");
        helper.assertTrue(player.hasCorrectToolForDrops(obsidian), "Worn ring must harvest obsidian (diamond tier)");
        helper.assertTrue(player.getDestroySpeed(stone) >= bareSpeed * GemstoneCuttingRingItem.CUT_SPEED - 0.001F,
                "Worn ring must mine stone at diamond pickaxe speed");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        helper.assertTrue(!player.hasCorrectToolForDrops(diamondOre),
                "Ring must only cut when the main hand is empty");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void curiosTagDurabilityAndCraftingRecipe(GameTestHelper helper) {
        ItemStack ring = new ItemStack(ModItems.GEMSTONE_CUTTING_RING.get());
        helper.assertTrue(ring.is(CURIOS_RING_TAG), "Gemstone Cutting Ring must be in the curios:ring item tag");
        helper.assertTrue(ring.getMaxDamage() == GemstoneCuttingRingItem.MAX_DURABILITY,
                "Gemstone Cutting Ring must have diamond pickaxe durability");
        helper.assertTrue(ring.getAttributeModifiers(EquipmentSlot.CHEST).isEmpty(),
                "Gemstone Cutting Ring must not grant armor attributes");

        CraftingContainer grid = new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {
            @Override
            public ItemStack quickMoveStack(Player player, int index) {
                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(Player player) {
                return true;
            }
        }, 3, 3);
        grid.setItem(0, new ItemStack(Items.PURPLE_DYE));
        grid.setItem(1, new ItemStack(Items.AMETHYST_SHARD));
        grid.setItem(2, new ItemStack(Items.PURPLE_DYE));
        grid.setItem(3, new ItemStack(Items.IRON_INGOT));
        grid.setItem(4, new ItemStack(Items.DIAMOND_PICKAXE));
        grid.setItem(5, new ItemStack(Items.IRON_INGOT));
        grid.setItem(7, new ItemStack(Items.IRON_INGOT));

        ItemStack crafted = helper.getLevel().getRecipeManager()
                .getRecipeFor(ModRecipeTypes.WOOHP_CRAFTING.get(), grid, helper.getLevel())
                .map(r -> r.assemble(grid, helper.getLevel().registryAccess()))
                .orElse(ItemStack.EMPTY);
        helper.assertTrue(crafted.is(ModItems.GEMSTONE_CUTTING_RING.get()),
                "Crafting recipe must assemble the Gemstone Cutting Ring");
        helper.succeed();
    }

    private static Player survivalPlayer(GameTestHelper helper, BlockPos relativePos) {
        BlockPos abs = helper.absolutePos(relativePos);
        Player player = new Player(helper.getLevel(), abs, 0.0F,
                new GameProfile(UUID.randomUUID(), "gem_ring_tester")) {
            @Override
            public boolean isSpectator() {
                return false;
            }

            @Override
            public boolean isCreative() {
                return false;
            }
        };
        player.setPos(abs.getX() + 0.5D, abs.getY(), abs.getZ() + 0.5D);
        return player;
    }
}
