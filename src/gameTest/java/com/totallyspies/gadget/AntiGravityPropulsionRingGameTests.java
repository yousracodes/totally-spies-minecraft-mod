package com.totallyspies.gadget;

import com.mojang.authlib.GameProfile;
import com.totallyspies.TotallySpies;
import com.totallyspies.item.AntiGravityPropulsionRingItem;
import com.totallyspies.registry.ModItems;
import com.totallyspies.registry.ModRecipeTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder(TotallySpies.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AntiGravityPropulsionRingGameTests {
    private static final String TEMPLATE = "trampoline_boots_test";
    private static final TagKey<Item> CURIOS_RING_TAG =
            TagKey.create(Registries.ITEM, new ResourceLocation("curios", "ring"));

    private AntiGravityPropulsionRingGameTests() {
    }

    @GameTest(template = TEMPLATE)
    public static void negatesFallDamageWhileWornAndRestoresWhenUnequipped(GameTestHelper helper) {
        Player player = survivalPlayer(helper, new BlockPos(3, 2, 3));
        ItemStack ring = new ItemStack(ModItems.ANTI_GRAVITY_PROPULSION_RING.get());

        // Equip in chestplate fallback slot
        player.setItemSlot(EquipmentSlot.CHEST, ring);
        helper.assertTrue(AntiGravityPropulsionRingItem.isWearing(player),
                "Anti-Gravity Propulsion Ring must register as worn in the chestplate slot");

        float healthBefore = player.getHealth();
        float[] fallResult = ForgeHooks.onLivingFall(player, 24.0F, 1.0F);
        helper.assertTrue(fallResult == null,
                "LivingFallEvent must be canceled while wearing the Anti-Gravity Propulsion Ring");
        player.causeFallDamage(24.0F, 1.0F, player.damageSources().fall());
        helper.assertTrue(player.getHealth() == healthBefore,
                "Player wearing Anti-Gravity Propulsion Ring must take zero fall damage");

        // Unequip and confirm fall damage returns immediately
        player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        helper.assertTrue(!AntiGravityPropulsionRingItem.isWearing(player),
                "Unequipping Anti-Gravity Propulsion Ring must clear worn state immediately");
        float[] unequippedResult = ForgeHooks.onLivingFall(player, 12.0F, 1.0F);
        helper.assertTrue(unequippedResult != null,
                "LivingFallEvent must not be canceled once the ring is unequipped");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void curiosTagZeroArmorAndCraftingRecipe(GameTestHelper helper) {
        ItemStack ring = new ItemStack(ModItems.ANTI_GRAVITY_PROPULSION_RING.get());
        helper.assertTrue(ring.is(CURIOS_RING_TAG),
                "Anti-Gravity Propulsion Ring must be in the curios:ring item tag");
        helper.assertTrue(!ring.isDamageableItem(),
                "Anti-Gravity Propulsion Ring must be unbreakable");
        helper.assertTrue(ring.getAttributeModifiers(EquipmentSlot.CHEST).isEmpty(),
                "Anti-Gravity Propulsion Ring must not grant vanilla armor defense attributes");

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
        grid.setItem(0, new ItemStack(Items.MAGENTA_DYE));
        grid.setItem(1, new ItemStack(Items.GOLD_INGOT));
        grid.setItem(2, new ItemStack(Items.MAGENTA_DYE));
        grid.setItem(3, new ItemStack(Items.IRON_INGOT));
        grid.setItem(4, new ItemStack(Items.FEATHER));
        grid.setItem(5, new ItemStack(Items.IRON_INGOT));
        grid.setItem(7, new ItemStack(Items.IRON_INGOT));

        ItemStack crafted = helper.getLevel().getRecipeManager()
                .getRecipeFor(ModRecipeTypes.WOOHP_CRAFTING.get(), grid, helper.getLevel())
                .map(r -> r.assemble(grid, helper.getLevel().registryAccess()))
                .orElse(ItemStack.EMPTY);
        helper.assertTrue(crafted.is(ModItems.ANTI_GRAVITY_PROPULSION_RING.get()),
                "Crafting recipe must assemble the Anti-Gravity Propulsion Ring");
        helper.succeed();
    }

    private static Player survivalPlayer(GameTestHelper helper, BlockPos relativePos) {
        BlockPos abs = helper.absolutePos(relativePos);
        Player player = new Player(helper.getLevel(), abs, 0.0F,
                new GameProfile(UUID.randomUUID(), "ag_ring_tester")) {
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
